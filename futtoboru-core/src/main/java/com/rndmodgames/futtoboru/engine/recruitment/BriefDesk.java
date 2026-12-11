package com.rndmodgames.futtoboru.engine.recruitment;

import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.SigningBrief;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.inbox.DelegateTrust;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Attr;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Range;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * BRIEF-02 (docs/design/QOL_SIGNINGS_1210.md section 3): the club's recruitment desk works each open
 * {@link SigningBrief} on the day tick, with the logic AI clubs use: the men of other clubs come from the same
 * buyer-side filter as {@link AiOffers} ({@link AiOffers#sellsTo}, {@link AiOffers#buyable}), the judges are the
 * club's own ({@link ClubJudges}: what its staff make of a man, never his true values), a fee goes through
 * {@link OpenBid#bid} and a free man's terms through {@link Signings#send} (the fair terms of {@link FairOffer}).
 * <p>
 * Every {@link #SEARCH_DAYS} days an unfilled brief is searched: the men that fit (places, role, ages, nationality,
 * attribute floors as the staff see them) and cost inside the fee and wage caps are ranked by the staff's estimate,
 * and the best {@link #SHORTLIST} go to the secretary in one letter with stars and a why line each. He approves one
 * ({@link #approve}); with "sign automatically" (and for any club the player does not run) the desk signs the best
 * itself. An outcome is a letter; the brief closes when filled or when its deadline passes, and the result joins the
 * holder's record in {@link DelegateTrust} like any delegated deed. Nothing here names an era or a country.
 */
public final class BriefDesk {

    /** the desk's shortlist: at most this many men */
    public static final int SHORTLIST = 3;
    /** days between two searches of an unfilled brief (placeholder, D30) */
    public static final int SEARCH_DAYS = 7;
    /** the record kind in {@link DelegateTrust} (the recruitment letters' kind) */
    static final String RULE = "recruitment";
    public static final String MSG_SHORTLIST = "brief_shortlist";
    public static final String MSG_OUTCOME = "brief_outcome";

    private BriefDesk() {
    }

    /** a man the desk found: where he is, what he costs and why */
    public record Find(Player man, Club seller, double fit, long feeBooks, long weeklyBooks, String why) {
    }

    // ------------------------------------------------------------------------------------------------ the search

    /**
     * The men that fit the brief on the day, best first: his own fit by the club's judges (a prospect's youth counts
     * for him as for a youth-minded AI manager), inside the fee and wage caps, none already passed over.
     */
    public static List<Find> search(SaveGame game, Club club, SigningBrief brief, LocalDate day, RandomSource root) {
        List<Find> out = new ArrayList<>();
        if (game == null || club == null || brief == null || day == null) {
            return out;
        }
        ClubJudges judges = ClubJudges.of(game, club, root);
        Map<Position.Line, Double> weakest = SigningBrief.ROLE_FIRST.equals(brief.getRole())
                ? Signings.weakestRegulars(club, judges::ability) : null;
        List<Long> passed = brief.passedIds();
        LocalDateTime at = day.atTime(10, 0);
        // the men of other clubs: the AI clubs' own filter, then his club's price
        for (Club own : ContractManager.uniqueClubs(game)) {
            if (!AiOffers.sellsTo(game, club, own, day) || TransferWindow.closed(game, club, own, day)) {
                continue;
            }
            for (Player p : own.getPlayers()) {
                if (p == null || passed.contains(p.getId()) || !AiOffers.buyable(game, club, own, p, day)
                        || !fits(game, club, brief, judges, weakest, p, day)) {
                    continue;
                }
                AskingPrice.Ask ask = AskingPrice.of(game, own, p, day);
                if (ask.pence() == null || !ask.willSell() || TransferFees.overCap(club, own, ask.pence(), day)
                        || (!Shortlists.isHuman(game, own) && !Poaching.canLose(own, p))) {
                    continue;
                }
                long fee = books(club, ask.pence());
                long wage = books(club, transferWeekly(club, own, p));
                if (!within(brief.getFeeCap(), fee, game, club, true) || !within(brief.getWageCap(), wage, game, club, false)) {
                    continue;
                }
                add(out, find(game, club, brief, judges, own, p, fee, wage, day));
            }
        }
        // the free men of every pool, by the same eligibility the secretary's own offer form asks
        for (PoolRegion region : CandidatePools.regions(game)) {
            for (Candidate c : CandidatePools.inRegion(game, region.dataId())) {
                Player p = c.getPlayer();
                if (p == null || p.getId() == null || p.getPerson() == null || passed.contains(p.getId())
                        || Signings.whyNot(game, club, p, day) != null || !fits(game, club, brief, judges, weakest, p, day)) {
                    continue;
                }
                Offer terms = freeTerms(game, club, p, at);
                long wage = terms.isPaid() ? books(club, terms.getWeeklyPence()) : 0L;
                if (!within(brief.getWageCap(), wage, game, club, false)) {
                    continue;
                }
                add(out, find(game, club, brief, judges, null, p, 0L, wage, day));
            }
        }
        out.sort(Comparator.comparingDouble((Find f) -> -f.fit()).thenComparing(f -> f.man().getId()));
        return out.size() > SHORTLIST ? new ArrayList<>(out.subList(0, SHORTLIST)) : out;
    }

    private static void add(List<Find> out, Find f) {
        for (Find o : out) {
            if (o.man().getId().equals(f.man().getId())) {
                return;
            }
        }
        out.add(f);
    }

    /** the places, ages, nationality and attribute floors of the brief, as the club's staff see the man */
    static boolean fits(SaveGame game, Club club, SigningBrief brief, ClubJudges judges,
            Map<Position.Line, Double> weakest, Player p, LocalDate day) {
        if (p.getPerson() == null || p.getPosition() == null
                || (!brief.getPositions().isEmpty() && !brief.getPositions().contains(p.getPosition().name()))) {
            return false;
        }
        int age = ContractTerms.age(p, day);
        if (age < brief.getMinAge() || age > brief.getMaxAge() || !nationOk(club, brief.getNation(), p.getPerson().getCountry())) {
            return false;
        }
        Map<Attr, Range> view = null;
        for (String s : brief.getMinStars()) {
            String attr = s.substring(0, s.indexOf(':'));
            Attr a = null;
            for (Attr x : Perception.ATTRIBUTES) {
                if (x.id().equals(attr)) {
                    a = x;
                }
            }
            if (a == null) {
                continue;
            }
            if (view == null) {
                view = judges.view(p, true);
            }
            Range r = view.get(a);
            // never the true value: the estimate of the club's own judges; a man they have not seen cannot clear a floor
            if (r == null || !r.seen() || r.centre() < SigningBriefs.floorValue(brief.starsOf(attr))) {
                return false;
            }
        }
        if (weakest != null) { // a first-choice man must beat the regular the club has in his line
            Double w = weakest.get(Signings.line(p));
            if (w != null && judges.ability(p) <= w + Signings.AI_IMPROVE_MARGIN) {
                return false;
            }
        }
        return true;
    }

    static boolean nationOk(Club club, String nation, Country his) {
        if (nation == null || SigningBrief.NATION_ANY.equals(nation)) {
            return true;
        }
        String home = club.getCountry() != null ? club.getCountry().getDataId() : null;
        String mine = his != null ? his.getDataId() : null;
        if (SigningBrief.NATION_HOME.equals(nation)) {
            return mine != null && mine.equals(home);
        }
        if (SigningBrief.NATION_ABROAD.equals(nation)) {
            return mine != null && !mine.equals(home);
        }
        if (nation.startsWith("country:")) {
            return mine != null && mine.equals(nation.substring("country:".length()));
        }
        if (nation.startsWith("continent:")) {
            return his != null && his.getContinent() != null
                    && his.getContinent().getDataId().equals(nation.substring("continent:".length()));
        }
        return true;
    }

    /** a cap of nothing means "no cap" only where the board sets no ceiling at all */
    private static boolean within(long cap, long cost, SaveGame game, Club club, boolean fee) {
        SigningBriefs.Caps ceiling = SigningBriefs.caps(game, club);
        if (cap <= 0 && (fee ? ceiling.fee() : ceiling.wage()) == null) {
            return true;
        }
        return cost <= cap;
    }

    private static Find find(SaveGame game, Club club, SigningBrief brief, ClubJudges judges, Club seller, Player p,
            long fee, long wage, LocalDate day) {
        double fit = judges.ability(p);
        if (SigningBrief.ROLE_PROSPECT.equals(brief.getRole())) {
            fit += AiOffers.YOUTH_AGE_WEIGHT * Math.max(0, AiOffers.YOUTH_PIVOT - ContractTerms.age(p, day));
        }
        String stars = PerceptionStars.text(PerceptionStars.of(judges.quality(p)));
        String name = CandidateSources.name(p.getPerson());
        String place = LanguageModLoader.getValue(p.getPosition().labelKey(day));
        String where = seller != null ? LetterTokens.club(seller) : LanguageModLoader.getValue("brief_desk_free");
        String why = LanguageModLoader.format("brief_desk_why", LetterTokens.player(p, name), stars.isEmpty()
                ? LanguageModLoader.getValue("brief_desk_unrated") : stars, ContractTerms.age(p, day), place, where,
                SigningBriefs.money(club, fee), SigningBriefs.money(club, wage));
        return new Find(p, seller, fit, fee, wage, why);
    }

    // ------------------------------------------------------------------------------------------------ the money

    private static long books(Club club, int pence) {
        return BookMoney.toBooks(club, Shortlists.pounds(pence)).setScale(0, RoundingMode.HALF_UP).longValue();
    }

    /** the wage {@link OpenBid#bid} would put to a man of another club (weekly engine pence) */
    static int transferWeekly(Club buyer, Club seller, Player p) {
        com.rndmodgames.futtoboru.data.PlayerContract c = seller.getContractForPlayer(p.getId());
        int wage = c != null ? com.rndmodgames.futtoboru.data.ContractBand.shillings(c.getWeeklyWage()) : 1;
        return TransferMoney.shillings(seller, buyer, (int) Math.ceil(Math.max(1, wage) * Poaching.RAISE_MIN)) * 12;
    }

    /** a free man's fair terms for the club (the engine's, the form's first click) */
    static Offer freeTerms(SaveGame game, Club club, Player p, LocalDateTime now) {
        return freeTerms(game, club, p, null, now);
    }

    /** the secretary's own form's first click: the draft held to what the committee will carry (his ask, if he named one) */
    static Offer freeTerms(SaveGame game, Club club, Player p, Offer last, LocalDateTime now) {
        Offer o = Signings.redraft(game, club, p, last, now);
        if (!o.isPaid()) {
            FairOffer.fairTerms(game, club, p, o, now.toLocalDate());
        }
        com.rndmodgames.futtoboru.tables.recruitment.NegotiationView.applyDefault(game, club, p, o, last, now);
        return o;
    }

    // ------------------------------------------------------------------------------------------------ the day tick

    /** Works every open brief (the day step, after the signings): deadlines, a chosen man's talks, then the search. */
    public static void daily(SaveGame game, LocalDateTime now, RandomSource root) {
        if (game == null || now == null || root == null || game.getSigningBriefs().isEmpty()) {
            return;
        }
        LocalDate day = now.toLocalDate();
        for (SigningBrief b : new ArrayList<>(game.getSigningBriefs())) {
            Club club = b.isOpen() && b.getClubId() != null ? game.getClubById(b.getClubId()) : null;
            if (club == null) {
                continue;
            }
            LocalDate by = b.getDeadline() == null ? null : LocalDate.parse(b.getDeadline());
            if (b.getChosen() != null) {
                talks(game, club, b, now, root);
            }
            if (!b.isOpen()) {
                continue;
            }
            if (by != null && day.isAfter(by)) {
                lapse(game, club, b, now);
                continue;
            }
            if (b.getChosen() != null || (!b.shortlistIds().isEmpty() && recent(b, day))) {
                continue; // talks under way, or the shortlist waits for the secretary
            }
            if (b.getLastSearch() == null || !recent(b, day)) {
                work(game, club, b, now, root);
            }
        }
    }

    private static boolean recent(SigningBrief b, LocalDate day) {
        return b.getLastSearch() != null
                && ChronoUnit.DAYS.between(LocalDate.parse(b.getLastSearch()), day) < SEARCH_DAYS;
    }

    /** one search: a shortlist letter, or (automatic) the best man signed at once */
    static void work(SaveGame game, Club club, SigningBrief b, LocalDateTime now, RandomSource root) {
        LocalDate day = now.toLocalDate();
        b.setLastSearch(day.toString());
        List<Find> found = search(game, club, b, day, root);
        if (found.isEmpty()) {
            b.setShortlistIds(new ArrayList<>());
            if (!b.isNoneTold() && Shortlists.isHuman(game, club)) {
                b.setNoneTold(true);
                letter(game, club, now, MSG_OUTCOME, "brief_desk_none_title",
                        LanguageModLoader.format("brief_desk_none_body", SigningBriefs.summary(game, club, b)));
            }
            return;
        }
        List<Long> ids = new ArrayList<>();
        List<String> whys = new ArrayList<>();
        for (Find f : found) {
            ids.add(f.man().getId());
            whys.add(f.why());
        }
        boolean same = ids.equals(b.shortlistIds());
        b.setShortlistIds(ids);
        b.setShortlistWhy(whys);
        boolean human = Shortlists.isHuman(game, club);
        if (b.isAutoSign() || !human) {
            for (Find f : found) { // the best first; the next when his club or he says no
                if (b.isOpen() && b.getChosen() == null && approve(game, b, f.man().getId(), now, root) == null) {
                    return;
                }
            }
            return;
        }
        if (same) {
            return; // the same men: the letter already said so
        }
        StringBuilder body = new StringBuilder(LanguageModLoader.format("brief_desk_list_intro",
                SigningBriefs.summary(game, club, b))).append("\n\n");
        int n = 1;
        for (Find f : found) {
            body.append(n++).append(". ").append(f.why()).append("\n");
        }
        body.append("\n").append(LanguageModLoader.getValue("brief_desk_list_how"));
        Message asked = letter(game, club, now, MSG_SHORTLIST, "brief_desk_list_title", body.toString());
        if (asked != null) { // UXP-13: the letter asks, and the secretary answers inside it
            asked.setActionData(LETTER_DATA + b.getId());
            LocalDate by = deadlineOf(b);
            ReplyMarks.mark(asked, by != null && by.isAfter(day) ? by : day.plusDays(ReplyMarks.CANDIDATE_REPLY_DAYS));
        }
    }

    // ------------------------------------------------------------------------------------------------ approving

    /**
     * The secretary approves one man of the shortlist (one click): the desk bids for him, or puts fair terms to him,
     * through the normal flow ({@link OpenBid#bid}, {@link Signings#send}), and the brief closes when he is signed.
     *
     * @return null when it is under way (or done), else the bundle key of why not (he is gone, his club will not sell...)
     */
    public static String approve(SaveGame game, SigningBrief b, long manId, LocalDateTime now, RandomSource root) {
        Club club = b != null && b.isOpen() && b.getClubId() != null ? game.getClubById(b.getClubId()) : null;
        Player man = club != null ? manById(game, manId) : null;
        if (man == null || man.getPerson() == null || b.getChosen() != null) {
            return "brief_desk_problem_gone";
        }
        LocalDate day = now.toLocalDate();
        String name = CandidateSources.name(man.getPerson());
        Club seller = man.getPerson().getCurrentClubId() == null ? null
                : game.getClubById(man.getPerson().getCurrentClubId());
        if (seller != null && seller.getPlayers().contains(man) && !club.getPlayers().contains(man)) {
            return bid(game, club, b, seller, man, name, now);
        }
        if (Signings.whyNot(game, club, man, day) != null) {
            b.pass(manId);
            return "brief_desk_problem_gone";
        }
        Offer terms = freeTerms(game, club, man, now);
        String sent = Signings.send(game, club, terms, now, root);
        if (!Signings.SENT.equals(sent)) {
            b.pass(manId);
            report(game, club, b, man, now, LanguageModLoader.format(
                    Signings.VOTED_DOWN.equals(sent) ? "brief_desk_voted_down" : "brief_desk_not_sent",
                    LetterTokens.player(man, name)));
            return "brief_desk_problem_" + sent;
        }
        b.setChosen(manId);
        b.setShortlistIds(new ArrayList<>());
        report(game, club, b, man, now, LanguageModLoader.format("brief_desk_talks", LetterTokens.player(man, name),
                Signings.terms(terms)));
        return null;
    }

    /** the fee route: bid at his club's price (a counter of the club is met once, inside the cap) */
    private static String bid(SaveGame game, Club club, SigningBrief b, Club seller, Player man, String name,
            LocalDateTime now) {
        LocalDate day = now.toLocalDate();
        Integer fair = FairOffer.fairFee(game, seller, man, day);
        if (fair == null || !within(b.getFeeCap(), books(club, fair), game, club, true)) {
            b.pass(man.getId());
            report(game, club, b, man, now, LanguageModLoader.format("brief_desk_over", LetterTokens.player(man, name)));
            return "brief_desk_problem_over";
        }
        OpenBid.Answer a = OpenBid.bid(game, club, seller, man, fair, null, now);
        if (a.outcome() == OpenBid.Outcome.COUNTER && a.counter() != null
                && within(b.getFeeCap(), books(club, a.counter()), game, club, true)) {
            a = OpenBid.bid(game, club, seller, man, a.counter(), a.counter(), now);
        }
        if (a.outcome() == OpenBid.Outcome.ACCEPTED) {
            fill(game, club, b, man, now, LanguageModLoader.format("brief_desk_bought", LetterTokens.player(man, name),
                    LetterTokens.club(seller)));
            return null;
        }
        b.pass(man.getId());
        report(game, club, b, man, now, LanguageModLoader.format("brief_desk_declined", LetterTokens.player(man, name),
                LetterTokens.club(seller)));
        return "brief_desk_problem_declined";
    }

    /** a free man's talks: his answer closes the brief, mends it with his own terms once, or passes him over */
    private static void talks(SaveGame game, Club club, SigningBrief b, LocalDateTime now, RandomSource root) {
        Player man = manById(game, b.getChosen());
        if (man == null) {
            b.setChosen(null);
            return;
        }
        String name = CandidateSources.name(man.getPerson());
        if (club.getPlayers().contains(man)) {
            fill(game, club, b, man, now, LanguageModLoader.format("brief_desk_signed", LetterTokens.player(man, name)));
            return;
        }
        if (Signings.openOffer(game, club.getId(), man.getId()) != null) {
            return;
        }
        Offer last = Signings.lastOffer(game, club.getId(), man.getId());
        if (last != null && Offer.ACCEPTED.equals(last.getStatus())) {
            return; // registered in a day or two
        }
        if (last != null && Offer.ASKED.equals(last.getStatus())) {
            Offer again = freeTerms(game, club, man, last, now);
            long wage = again.isPaid() ? books(club, again.getWeeklyPence()) : 0L;
            if (within(b.getWageCap(), wage, game, club, false)
                    && Signings.SENT.equals(Signings.send(game, club, again, now, root))) {
                return;
            }
        }
        b.pass(man.getId());
        report(game, club, b, man, now, LanguageModLoader.format("brief_desk_refused", LetterTokens.player(man, name)));
    }

    /** the man by id: the pools' and free men first, else the squad of the club that holds him */
    public static Player manById(SaveGame game, Long id) {
        Player p = Shortlists.man(game, id);
        if (p != null || id == null) {
            return p;
        }
        for (Club c : ContractManager.uniqueClubs(game)) {
            for (Player q : c.getPlayers()) {
                if (q != null && id.equals(q.getId())) {
                    return q;
                }
            }
        }
        return null;
    }

    private static void fill(SaveGame game, Club club, SigningBrief b, Player man, LocalDateTime now, String line) {
        b.setStatus(SigningBrief.FILLED);
        b.setChosen(null);
        b.setShortlistIds(new ArrayList<>());
        letter(game, club, now, MSG_OUTCOME, "brief_desk_filled_title", line);
        DelegateTrust.note(game, club.getId(), b.getHolder(), RULE, DelegateTrust.WON);
    }

    private static void lapse(SaveGame game, Club club, SigningBrief b, LocalDateTime now) {
        b.setStatus(SigningBrief.LAPSED);
        b.setChosen(null);
        b.setShortlistIds(new ArrayList<>());
        letter(game, club, now, MSG_OUTCOME, "brief_desk_lapsed_title",
                LanguageModLoader.format("brief_desk_lapsed_body", SigningBriefs.summary(game, club, b)));
        DelegateTrust.note(game, club.getId(), b.getHolder(), RULE, DelegateTrust.LOST);
    }

    private static void report(SaveGame game, Club club, SigningBrief b, Player man, LocalDateTime now, String line) {
        letter(game, club, now, MSG_OUTCOME, "brief_desk_update_title", line);
    }

    /** a letter to the player's club only (an AI club's desk is silent), opening the Transfers screen */
    private static Message letter(SaveGame game, Club club, LocalDateTime now, String type, String titleKey, String body) {
        if (!Shortlists.isHuman(game, club)) {
            return null;
        }
        Message m = Signings.post(game, club, now, type, LanguageModLoader.getValue(titleKey), body);
        m.setActionScreen(GameScreenId.TRANSFERS);
        return m;
    }

    /** UXP-13: the action data of a shortlist letter names its brief: this prefix and the brief's id */
    public static final String LETTER_DATA = "brief:";

    /** UXP-13: the brief a shortlist letter belongs to, or null (not a shortlist letter, or no such brief) */
    public static SigningBrief briefOf(SaveGame game, Message letter) {
        if (game == null || letter == null || !MSG_SHORTLIST.equals(letter.getMessageType())
                || !(letter.getActionData() instanceof String data) || !data.startsWith(LETTER_DATA)) {
            return null;
        }
        for (SigningBrief b : game.getSigningBriefs()) {
            if (data.equals(LETTER_DATA + b.getId())) {
                return b;
            }
        }
        return null;
    }

    /** UXP-13: the brief's deadline day, or null when it has none */
    public static LocalDate deadlineOf(SigningBrief b) {
        try {
            return b.getDeadline() == null || b.getDeadline().isBlank() ? null : LocalDate.parse(b.getDeadline());
        } catch (java.time.format.DateTimeParseException e) {
            return null;
        }
    }

    /**
     * UXP-13: a shortlist letter is answered when the brief is closed, talks are under way, no man is left on the list,
     * or a newer shortlist letter of the same brief replaced it.
     */
    public static boolean answered(SaveGame game, Message letter) {
        SigningBrief b = briefOf(game, letter);
        if (b == null || !b.isOpen() || b.getChosen() != null || b.shortlistIds().isEmpty()) {
            return true;
        }
        for (Message m : game.getAllMessages()) {
            if (m != null && m != letter && MSG_SHORTLIST.equals(m.getMessageType())
                    && letter.getActionData().equals(m.getActionData()) && m.getId() != null && letter.getId() != null
                    && m.getId() > letter.getId()) {
                return true;
            }
        }
        return false;
    }
}
