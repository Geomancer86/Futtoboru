package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.engine.club.BoardTraits;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.finances.TransferBudget;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-01c (Council FUT-05, producer Q-4: "AI clubs bid for the player's men; 'will not sell' stays a real answer"). On
 * Mondays, in the existing AI transfer day step ({@link Poaching#daily}), an AI club that needs a man looks over the
 * other clubs' men, the player's included: a man in a place it has nobody for, or better than any man it has there
 * (its own judges). Stream {@code recruit:offer:<club>:<day>}; the fee is read from his asking price
 * ({@link AskingPrice}, {@link OpenBid#aiOpening}).
 * <p>
 * For the player's man the bid comes as a dated letter with its why; the secretary accepts ({@link #accept}: the
 * existing move path, the fee in his club's own money), asks more ({@link #counter}: the AI takes a figure up to his
 * asking price, else walks, by {@link OpenBid}'s rule that a seller never counters above the ask), or answers "will not
 * sell" ({@link #willNotSell}: held {@link AskingPrice#HOLD_DAYS} days, no club bids for him meanwhile). Unanswered,
 * the bid lapses after {@link #LAPSE_DAYS} days; its letter needs a reply only on that day. Between AI clubs the bid
 * is settled at once by the same haggle ({@link OpenBid#aiFee}, D31). Numbers are placeholders (D30).
 */
public final class AiOffers {

    /** an AI club bids for a man with this chance a week (placeholder, D30) */
    static final double OFFER_A_WEEK = 0.02;
    /** an unanswered bid lapses after this many days (placeholder) */
    public static final int LAPSE_DAYS = 10;
    /** at most this many bids open to the player's club at once (placeholder) */
    static final int MAX_OPEN_TO_PLAYER = 2;

    static final String KEY = "gp01c_";

    /** why the club wants him */
    public enum Need {
        /** it has nobody in his place */
        GAP,
        /** he is better than any man it has in his place */
        BETTER
    }

    /** a man a club would bid for, and why */
    record Target(Player man, Club own, Need need, Position place, double ability) {
    }

    private AiOffers() {
    }

    // ------------------------------------------------------------------------------------------------ the scan

    /** ENG65MC-04: a club holding more than this many weeks of its wage bill is rich enough to bid more often (placeholder, D30) */
    static final double RICH_WEEKS = 40;
    /** ENG65MC-04: the most a rich club multiplies its weekly chance of a bid (placeholder, D30) */
    static final double RICH_MAX = 8;
    /** FIX-AIBUY: one more times the chance for each this many weeks held over {@link #RICH_WEEKS} (placeholder, D30; was 40, so Everton at 80 weeks over bid only 3x) */
    static final double RICH_STEP_WEEKS = 20;

    /**
     * ENG65MC-04 (D31): the weekly chance of a bid grows with the club's means: the flat chance left a rich club's
     * balance to double in nine months (Burnley 75k to 173k) while a poor club bid as often. One more times the chance
     * for each {@link #RICH_STEP_WEEKS} weeks of the wage bill held over the first, to {@link #RICH_MAX}. 1 for any other club.
     */
    public static double richFactor(Club club) {
        java.math.BigDecimal bill = ContractTerms.wageBill(club, false);
        if (bill == null || bill.signum() <= 0) {
            return 1.0;
        }
        double weeks = com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club).doubleValue() / bill.doubleValue();
        return weeks <= RICH_WEEKS ? 1.0 : Math.min(RICH_MAX, 1 + (weeks - RICH_WEEKS) / RICH_STEP_WEEKS);
    }

    /** Mondays: each AI club, by its own draw, may bid for one man it needs. */
    static void weekly(SaveGame game, LocalDateTime now, RandomSource root) {
        LocalDate day = now.toLocalDate();
        for (Club rival : ContractManager.uniqueClubs(game)) {
            if (rival.getId() == null || Shortlists.isHuman(game, rival) || TransferDeadline.passed(game, rival, day)
                    || !TransferFees.retainAndTransfer(game, rival, day)) {
                continue;
            }
            RandomSource rng = root.fork("recruit:offer:" + CandidateSources.clubKey(rival) + ":" + day);
            if (rng.nextDouble() >= OFFER_A_WEEK * richFactor(rival) * TransferBudget.bidRate(game, rival, DatabaseLoader.getInstance() != null ? DatabaseLoader.getInstance().getGameData() : null)) { // GP-09b: the manager's trait
                continue;
            }
            AiBidTally.hit("0 bid rolled");
            bid(game, rival, now, rng, root);
        }
    }

    /**
     * {@code rival} bids for one man it needs (no weekly chance): the player's man gets a letter, an AI club's man is
     * settled at once. {@code rng} picks among its best {@link Poaching#LOOKS_AT} targets.
     *
     * @return the approach made (open for the player's man, settled between AI clubs), or null when none
     */
    static Approach bid(SaveGame game, Club rival, LocalDateTime now, RandomSource rng, RandomSource root) {
        LocalDate day = now.toLocalDate();
        if (rival == null || rival.getId() == null || !TransferFees.retainAndTransfer(game, rival, day)
                || TransferWindow.closed(game, rival, day)) {
            AiBidTally.hit("1 window closed");
            return null; // ARGD-07: no bid while its window is closed
        }
        ClubJudges judges = ClubJudges.of(game, rival, root);
        List<Target> targets = targets(game, rival, judges, day);
        if (targets.isEmpty()) {
            AiBidTally.hit("2 no target");
            return null;
        }
        rank(rival, targets, day);
        Target t = targets.get(rng.nextInt(Math.min(Poaching.LOOKS_AT, targets.size())));
        AiBidTally.hit("3 target chosen");
        Approach made = offer(game, rival, t, now, root);
        if (made != null) {
            AiBidTally.hit("9 COMPLETED/OPEN");
        }
        return made;
    }

    /** an AI manager of this trait looks younger (GAPS-1; the trait's name is data in {@link BoardTraits#MANAGER}) */
    public static final String YOUTH_MINDED = "youth-minded";
    /** a youth-minded manager adds this much ability (0-1 scale) for each year a man is under {@link #YOUTH_PIVOT} (placeholder, D30) */
    static final double YOUTH_AGE_WEIGHT = 0.01;
    /** the age above which a youth-minded manager's weight is nil (placeholder) */
    static final int YOUTH_PIVOT = 30;

    /** the target's worth to {@code rival}: his ability, and a youth-minded manager's lean to younger men */
    static double appeal(Club rival, Target t, LocalDate day) {
        double youth = YOUTH_MINDED.equals(BoardTraits.managerOf(rival))
                ? YOUTH_AGE_WEIGHT * Math.max(0, YOUTH_PIVOT - ContractTerms.age(t.man(), day)) : 0;
        return t.ability() + youth;
    }

    /** sorts the targets best first by {@link #appeal}, lowest man id on a tie */
    static void rank(Club rival, List<Target> targets, LocalDate day) {
        targets.sort(Comparator.comparingDouble((Target t) -> -appeal(rival, t, day)).thenComparing(t -> t.man().getId()));
    }

    /**
     * BRIEF-02 (D31, one search for every buyer): true when {@code own} is a club {@code buyer} may buy men from on the
     * day (another club with men, a fee asked between them). The player's recruitment desk reads this too.
     */
    static boolean sellsTo(SaveGame game, Club buyer, Club own, LocalDate day) {
        return own.getId() != null && !own.getId().equals(buyer.getId()) && LeagueDetail.hasMen(game, own)
                && Poaching.feeAsked(game, buyer, own, day);
    }

    /** BRIEF-02: true when {@code p} of {@code own} may be bought by {@code buyer} (on the market, not agreed away, the gates open) */
    static boolean buyable(SaveGame game, Club buyer, Club own, Player p, LocalDate day) {
        return p != null && p.getId() != null && p.getPosition() != null && Poaching.onMarket(game, own, p)
                && Registrations.pendingOf(game, p.getId()) == null // SIGN-E2E: his move is agreed already
                && !BidTalks.owesTerms(game, p.getId()) // SIGN-FIX: his fee is agreed, terms are owed
                && TransferGates.allowed(p, own, buyer, day);
    }

    /** the men of other clubs {@code rival} needs and could bid for on the day */
    static List<Target> targets(SaveGame game, Club rival, ClubJudges judges, LocalDate day) {
        List<Target> out = new ArrayList<>();
        Club human = game.getCurrentClub();
        boolean humanFull = human != null && openTo(game, human) >= MAX_OPEN_TO_PLAYER;
        for (Club own : ContractManager.uniqueClubs(game)) {
            if (!sellsTo(game, rival, own, day)) {
                continue;
            }
            boolean mine = Shortlists.isHuman(game, own);
            if (mine && humanFull) {
                continue;
            }
            for (Player p : own.getPlayers()) {
                if (!buyable(game, rival, own, p, day)) {
                    AiBidTally.hit("t0 man not buyable");
                    continue;
                }
                // the player's man: only his own "will not sell" stops a bid; an AI club's: its asking price's answer
                if (mine) {
                    if (AskingPrice.heldOn(own, p, day)) {
                        AiBidTally.hit("t1 held not for sale");
                        continue;
                    }
                } else if (!Poaching.canLose(own, p)) {
                    AiBidTally.hit("t2 seller cannot lose (squad shape)");
                    continue;
                } else if (!AskingPrice.aiMayBuy(game, rival, own, p, day)) {
                    // ENG65C-01: which half of the gate stopped it (a rich buyer must never fail on its balance)
                    AiBidTally.hit(AiBidTally.on() && !AskingPrice.of(game, own, p, day).willSell()
                            ? "t3a not for sale (key man / recent signing)" : "t3b buyer balance < ask");
                    continue;
                }
                double ability = judges.ability(p);
                Need need = need(rival, judges, p, ability, day); // POS-c: by place in a modern era
                if (need == null) {
                    AiBidTally.hit("t4 no need (has better)");
                }
                if (need != null) {
                    out.add(new Target(p, own, need, p.getPosition(), ability));
                }
            }
        }
        return out;
    }

    /**
     * POS-c (D31): the club's need of {@code p}: in a modern era for its country by the place he would play for it
     * (a full back read as a centre back fills a club with no centre back), else by his stored position as before.
     */
    static Need need(Club rival, ClubJudges judges, Player p, double ability, LocalDate day) {
        String country = com.rndmodgames.futtoboru.engine.country.CountryContext.of(rival);
        if (!com.rndmodgames.futtoboru.engine.positions.Places.modernAt(day, country)) {
            return need(rival, judges, p.getPosition(), ability);
        }
        com.rndmodgames.futtoboru.engine.positions.Place his = com.rndmodgames.futtoboru.engine.positions.Places.of(p,
                country, day);
        double best = -1;
        for (Map.Entry<Player, com.rndmodgames.futtoboru.engine.positions.Place> e : com.rndmodgames.futtoboru.engine
                .positions.Places.ofSquad(rival.getPlayers(), country, day).entrySet()) {
            if (e.getValue().id().equals(his.id())) {
                best = Math.max(best, judges.ability(e.getKey()));
            }
        }
        if (best < 0) {
            return Need.GAP;
        }
        return ability > best ? Need.BETTER : null;
    }

    /** @return the club's need of a man of {@code ability} in {@code place}, or null when it has better there */
    static Need need(Club rival, ClubJudges judges, Position place, double ability) {
        double best = -1;
        for (Player m : rival.getPlayers()) {
            if (m != null && m.getPosition() == place) {
                best = Math.max(best, judges.ability(m));
            }
        }
        if (best < 0) {
            return Need.GAP;
        }
        return ability > best ? Need.BETTER : null;
    }

    /** the bid on {@code t}: a letter to the player, or settled at once between AI clubs */
    private static Approach offer(SaveGame game, Club rival, Target t, LocalDateTime now, RandomSource root) {
        LocalDate day = now.toLocalDate();
        Player p = t.man();
        Club own = t.own();
        AskingPrice.Ask ask = AskingPrice.of(game, own, p, day);
        PlayerContract c = own.getContractForPlayer(p.getId());
        if (ask.pence() == null || c == null || TransferWindow.closed(game, own, day)) {
            AiBidTally.hit("o0 no ask / seller window");
            return null; // ARGD-07: nor from a club whose window is closed
        }
        int wage = ContractBand.shillings(c.getWeeklyWage());
        int offered = TransferMoney.shillings(own, rival, (int) Math.ceil(Math.max(1, wage) * Poaching.RAISE_MIN));
        if (!Poaching.canPay(game, rival, offered, day)) {
            AiBidTally.hit("o1 canPay (wage cap / affords / committee)");
            return null;
        }
        boolean mine = Shortlists.isHuman(game, own);
        Integer fee = mine ? Integer.valueOf(OpenBid.aiOpening(ask.pence(), rival, p, day, root))
                : OpenBid.aiFee(game, rival, own, p, day, root);
        if (fee == null || fee <= 0) {
            AiBidTally.hit("o2 seller refuses haggle");
            return null;
        }
        if (TransferFees.overCap(rival, own, fee, day)) {
            AiBidTally.hit("o3 over fee cap");
            return null;
        }
        if (!TransferFees.affords(rival, offered * 12, fee)) {
            AiBidTally.hit("o4 affords(fee + season wage)");
            return null;
        }
        if (TransferBudget.verdict(game, rival, Shortlists.pounds(fee), // GP-09b: an AI chairman holds his purse too
                DatabaseLoader.getInstance() != null ? DatabaseLoader.getInstance().getGameData() : null)
                == TransferBudget.Verdict.REFUSE) {
            AiBidTally.hit("o5 TransferBudget refuses");
            return null;
        }
        String whyMarked = whyMarked(rival, own, p, t.need(), t.place(), fee, day);
        String why = LetterTokens.strip(whyMarked);
        if (!mine) {
            // D31: between AI clubs the haggle already ran (aiFee): the fee is agreed and he moves
            // SIGN-FIX decision 7 (D31): his agreedWage is what he agrees to by the terms logic the player's offers meet
            Integer agreedWage = aiTerms(game, rival, p, day, now, root);
            if (agreedWage == null) {
                AiBidTally.hit("o6 player refuses terms");
                return null;
            }
            if (!Poaching.canPay(game, rival, Math.max(1, agreedWage / 12), day)
                    || !TransferFees.affords(rival, agreedWage, fee)) {
                AiBidTally.hit("o7 agreed wage canPay/affords");
                return null;
            }
            Approach a = Poaching.make(game, rival, own, p, agreedWage, now, fee);
            a.setOffer(true);
            a.setWhy(why);
            OpenBid.register(game, a, rival, own, p, now);
            com.rndmodgames.futtoboru.engine.report.AiLedger.hit(rival, com.rndmodgames.futtoboru.engine.report.AiLedger.Kind.BID);
            com.rndmodgames.futtoboru.engine.report.AiLedger.hit(rival, com.rndmodgames.futtoboru.engine.report.AiLedger.Kind.DEAL);
            return a;
        }
        Approach a = new Approach(rival.getId(), own.getId(), p.getId(), offered * 12, now,
                day.plusDays(LAPSE_DAYS).atStartOfDay());
        a.setId(game.getIdAllocator().nextId());
        a.setFeePence(fee);
        a.setOffer(true);
        a.setWhy(why);
        game.getApproaches().add(a);
        String name = CandidateSources.name(p.getPerson());
        Message m = Signings.postAbout(game, own, now, Poaching.MSG_APPROACH,
                LanguageModLoader.format(KEY + "title", rival.getName(), name),
                why + "\n\n" + (ask.why() != null ? ask.why() + "\n\n" : "")
                        + LanguageModLoader.format(KEY + "answer_by", GameFormat.mediumDate(a.getDue().toLocalDate())),
                p, rival);
        a.setLetter(m.getId());
        com.rndmodgames.futtoboru.engine.report.AiLedger.hit(rival, com.rndmodgames.futtoboru.engine.report.AiLedger.Kind.BID);
        return a;
    }

    /**
     * SIGN-FIX decision 7: the weekly wage (engine pence) {@code p} agrees to with {@code rival}: the fair terms put to
     * him through {@link Signings#decide} (one round; what he asks he is given), or null when he refuses them.
     */
    static Integer aiTerms(SaveGame game, Club rival, Player p, LocalDate day, LocalDateTime now, RandomSource root) {
        com.rndmodgames.futtoboru.data.recruitment.Offer o = Signings.draft(game, rival, p, now);
        o.setKind(com.rndmodgames.futtoboru.data.recruitment.Offer.PROFESSIONAL);
        FairOffer.fairTerms(game, rival, p, o, day);
        o.setClub(rival.getId());
        o.setPlayer(p.getId());
        o.setRound(1);
        Signings.Answer a = Signings.decide(game, rival, o, p, day, root);
        if (com.rndmodgames.futtoboru.data.recruitment.Offer.ACCEPTED.equals(a.status())
                || (Signings.REASON_SIGNING_ON.equals(a.reason()))) {
            return o.getWeeklyPence();
        }
        return com.rndmodgames.futtoboru.data.recruitment.Offer.ASKED.equals(a.status()) ? a.askedPence() : null;
    }

    /** "Leeds United offer £30,000 for Collins: they have no inside right of their own." */
    static String why(Club rival, Club own, Player p, Need need, Position place, int fee, LocalDate day) {
        return LetterTokens.strip(whyMarked(rival, own, p, need, place, fee, day));
    }

    /** LINK-ALL-02: the same line with the rival club and the man marked as links (for the letter; stored plain) */
    static String whyMarked(Club rival, Club own, Player p, Need need, Position place, int fee, LocalDate day) {
        // POS-c: the place he would play for the rival, in the day's words for its country (old words before)
        String where = (p.getPosition() == place
                ? com.rndmodgames.futtoboru.engine.positions.PlaceWords.name(p, com.rndmodgames.futtoboru.engine.country.CountryContext.of(rival), day)
                : com.rndmodgames.futtoboru.engine.positions.PlaceWords.name(place, rival, day)).toLowerCase(Locale.ROOT);
        return LanguageModLoader.format(KEY + "why", LetterTokens.club(rival), TransferMoney.sellerText(rival, own, fee, day),
                LetterTokens.player(p, CandidateSources.name(p.getPerson())),
                LanguageModLoader.format(KEY + "need_" + need.name().toLowerCase(Locale.ROOT), where));
    }

    /** @return the bids open to {@code club}'s men */
    static int openTo(SaveGame game, Club club) {
        int n = 0;
        for (Approach a : Poaching.open(game, club)) {
            if (a.isOffer()) {
                n++;
            }
        }
        return n;
    }

    // ------------------------------------------------------------------------------------------------ the answers

    /**
     * The secretary accepts the bid: the registration passes by the existing move path (the fee into the club's
     * books in its own money), or waits for the council's consent where that is the rule.
     *
     * @return the answer in words
     */
    public static String accept(SaveGame game, Approach a, LocalDateTime now) {
        Parties x = parties(game, a);
        if (x == null) {
            return LanguageModLoader.getValue("poach_counter_result_gone");
        }
        LocalDate day = now.toLocalDate();
        String gate = TransferGates.refusal(x.man(), x.own(), x.rival(), day);
        if (gate != null) {
            a.setStatus(Approach.STAYED);
            return said(game, x, now, gate);
        }
        if (!TransferFees.affords(x.rival(), a.getOfferedPence(), a.getFeePence())) {
            a.setStatus(Approach.STAYED);
            return said(game, x, now, LanguageModLoader.format(KEY + "withdrawn", x.rivalT(), x.manT()));
        }
        boolean moved = OpenBid.register(game, a, x.rival(), x.own(), x.man(), now);
        String money = TransferMoney.sellerText(x.rival(), x.own(), a.getFeePence(), day);
        return said(game, x, now, LanguageModLoader.format(moved ? KEY + "accepted" : KEY + "accepted_council",
                x.rivalT(), x.manT(), money));
    }

    /**
     * The secretary asks {@code feePence} instead. The bidder answers at once: a figure up to his asking price (or
     * its own bid, if that was more) it pays, within the day's limit and its means, and he goes; more, it walks.
     *
     * @return the answer in words
     */
    public static String counter(SaveGame game, Approach a, int feePence, LocalDateTime now) {
        Parties x = parties(game, a);
        if (x == null) {
            return LanguageModLoader.getValue("poach_counter_result_gone");
        }
        LocalDate day = now.toLocalDate();
        AskingPrice.Ask ask = AskingPrice.of(game, x.own(), x.man(), day);
        int most = Math.max(ask.pence() != null ? ask.pence() : 0, a.getFeePence());
        if (feePence <= most && !TransferFees.overCap(x.rival(), x.own(), feePence, day)
                && TransferFees.affords(x.rival(), a.getOfferedPence(), feePence)) {
            a.setFeePence(feePence);
            a.setAskedFeePence(null);
            return accept(game, a, now);
        }
        a.setStatus(Approach.STAYED);
        return said(game, x, now, LanguageModLoader.format(KEY + "walked", x.rivalT(), x.manT(),
                TransferMoney.sellerText(x.rival(), x.own(), feePence, day)));
    }

    /**
     * The secretary answers "will not sell": the bid is declined and the answer held on his engagement for
     * {@link AskingPrice#HOLD_DAYS} days; no club bids for him meanwhile.
     *
     * @return the answer in words
     */
    public static String willNotSell(SaveGame game, Approach a, LocalDateTime now) {
        Parties x = parties(game, a);
        if (x == null) {
            return LanguageModLoader.getValue("poach_counter_result_gone");
        }
        a.setStatus(Approach.STAYED);
        AskingPrice.refuse(x.own(), x.man(), now);
        return said(game, x, now, LanguageModLoader.format(KEY + "will_not_sell", x.rivalT(), x.manT(),
                GameFormat.mediumDate(now.toLocalDate().plusDays(AskingPrice.HOLD_DAYS))));
    }

    /**
     * The bid's day comes ({@link Poaching#resolve}): one the secretary let go (the committee on his holiday) is
     * accepted, any other lapses.
     */
    static void due(SaveGame game, Approach a, LocalDateTime now) {
        if (a.isReleased()) {
            accept(game, a, now);
            return;
        }
        Parties x = parties(game, a);
        a.setStatus(Approach.STAYED);
        if (x != null) {
            said(game, x, now, LanguageModLoader.format(KEY + "lapsed", x.rivalT(), x.manT()));
        }
    }

    private record Parties(Club rival, Club own, Player man, String name) {
        /** LINK-ALL-02: the rival club and the man as link marks for the letter text */
        String rivalT() {
            return LetterTokens.club(rival);
        }

        String manT() {
            return LetterTokens.player(man, name);
        }
    }

    private static Parties parties(SaveGame game, Approach a) {
        if (game == null || a == null || !a.isOffer() || !a.isOpen() || a.getFeePence() == null) {
            return null;
        }
        Club own = game.getClubById(a.getOwnClub());
        Club rival = game.getClubById(a.getClub());
        Player p = own != null ? Registrations.findMan(game, a.getPlayer()) : null;
        if (rival == null || p == null || !own.getPlayers().contains(p) || own.getContractForPlayer(p.getId()) == null) {
            a.setStatus(Approach.STAYED);
            return null;
        }
        return new Parties(rival, own, p, CandidateSources.name(p.getPerson()));
    }

    /** the answer as a letter to the player's club (the record), and back in words */
    private static String said(SaveGame game, Parties x, LocalDateTime now, String line) {
        if (Shortlists.isHuman(game, x.own())) {
            Signings.postAbout(game, x.own(), now, Poaching.MSG_OUTCOME,
                    LanguageModLoader.format(KEY + "outcome_title", x.name(), x.rival().getName()), line, x.man(),
                    x.rival());
        }
        return LetterTokens.strip(line);
    }
}
