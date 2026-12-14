package com.rndmodgames.futtoboru.engine.contracts;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.WageClaim;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.BetterTerms;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-17 (D73, TRANSFERS_ABROAD 11): the 1961 wage rush. On the day the League's maximum wage is abolished
 * ({@link WageCap#onDay}: a cap the day before, none today, 18 January 1961) every club the cap bound (its League
 * clubs) gets a wave of claims for new terms: each professional may ask, the better men (the club's own judges,
 * {@link ClubJudges}) more often, earlier and for more, spread over {@link #WAVE_DAYS} days. A man writes on his day:
 * the player's club gets a letter that needs a reply (Accept / Negotiate / Refuse), an AI club answers at once by its
 * wealth ({@link #advise}, D31), and an unanswered letter is answered the same way by the committee after
 * {@link #REPLY_DAYS} days. Every answer goes through the existing contract code ({@link BetterTerms#raise}: the
 * committee's vote on a wage past the band or the means); a refusal lowers his spirits with a why line. A country
 * without the abolition (no cap that ends) never has a wave. Draws: {@code trf17:ask:<club>:<man>} (the claim) and
 * {@code trf17:haggle:<club>:<claim>} (his answer to the half-way offer). Every number is a placeholder (D30).
 */
public final class WageRush {

    public static final String MSG_CLAIM = "WAGE_RUSH_CLAIM";

    public enum Answer { ACCEPT, NEGOTIATE, REFUSE, VOID }

    /** the best man asks with this chance (placeholder, D30) */
    static final double ASK_TOP = 0.9;
    /** the last man of the squad asks with this chance (placeholder) */
    static final double ASK_BOTTOM = 0.15;
    /** the wave spreads over this many days after the abolition, best men first (placeholder) */
    public static final int WAVE_DAYS = 35;
    /** a man's day moves by up to this many days (placeholder) */
    static final int JITTER_DAYS = 4;
    /** he asks his wage times at least this ... (placeholder) */
    static final double ASK_MIN = 1.3;
    /** ... and up to this more (better men ask more) (placeholder) */
    static final double ASK_SPAN = 0.7;
    /** days the letter waits; then the committee answers by the club's means (placeholder) */
    public static final int REPLY_DAYS = 7;
    /** he takes the half-way offer with this chance (placeholder) */
    static final double HAGGLE_TAKES = 0.6;
    /** spirits change when the club refuses (placeholder; MOR-01a scale 0..100) */
    public static final double REFUSE_SHIFT = -10.0;
    /** spirits change when he will not take the half-way offer (placeholder) */
    public static final double HALF_REFUSED_SHIFT = -5.0;

    private WageRush() {
    }

    // ------------------------------------------------------------------------------------------------ the day

    /** @return true when the League's maximum wage binds on the day before {@code day} and not on {@code day} */
    public static boolean abolishedOn(LocalDate day) {
        return day != null && WageCap.onDay(day) == null && WageCap.onDay(day.minusDays(1)) != null;
    }

    /**
     * Called once a day after the date moved: on the abolition day the wave is planned; unanswered letters past their
     * day are answered by the committee; the men due today write.
     */
    public static void daily(SaveGame game, LocalDateTime now, RandomSource root, MessageManager messages) {
        if (game == null || now == null || root == null) {
            return;
        }
        LocalDate today = now.toLocalDate();
        if (abolishedOn(today)) {
            plan(game, today, root);
        }
        if (game.getWageClaims().isEmpty()) {
            return;
        }
        for (WageClaim w : new ArrayList<>(game.getWageClaims())) {
            if (w.isOpen() && w.getReplyBy() != null && today.isAfter(w.getReplyBy().toLocalDate())) {
                settle(game, w, now, root, messages); // unanswered: the committee by the club's means
            }
        }
        for (WageClaim w : new ArrayList<>(game.getWageClaims())) {
            if (w.isPending() && w.getDueOn() != null && !w.getDueOn().toLocalDate().isAfter(today)) {
                raise(game, w, now, root, messages);
            }
        }
    }

    /**
     * The wave: for every club the cap bound the day before (its League clubs), each professional may ask, by his
     * rank in the club's judges' eyes. A club that already has claims is skipped.
     *
     * @return the claims planned
     */
    public static List<WageClaim> plan(SaveGame game, LocalDate abolition, RandomSource root) {
        List<WageClaim> planned = new ArrayList<>();
        if (game == null || abolition == null || root == null) {
            return planned;
        }
        long next = nextId(game);
        int season = ContractCalendar.seasonOf(abolition.minusDays(1));
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getId() == null || club.getPlayers() == null || hasClaims(game, club)
                    || !ContractBand.LEAGUE.equals(ContractManager.leagueStanding(game, club, season, true))) {
                continue;
            }
            List<Player> men = professionals(club);
            if (men.isEmpty()) {
                continue;
            }
            ClubJudges judges = ClubJudges.of(game, club, root);
            men.sort(Comparator.comparingDouble((Player p) -> -judges.ability(p)).thenComparing(Player::getId));
            for (int rank = 0; rank < men.size(); rank++) {
                Player p = men.get(rank);
                double share = men.size() == 1 ? 0 : rank / (double) (men.size() - 1);
                RandomSource rng = root.fork("trf17:ask:" + club.getId() + ":" + p.getId());
                if (rng.nextDouble() >= ASK_TOP - (ASK_TOP - ASK_BOTTOM) * share) {
                    continue;
                }
                int now = Signings.pence(club.getContractForPlayer(p.getId()).getWeeklyWage()) / 12;
                double factor = ASK_MIN + ASK_SPAN * (0.5 * (1 - share) + 0.5 * rng.nextDouble());
                int asked = Math.max(now + 1, (int) Math.ceil(now * factor));
                WageClaim w = new WageClaim();
                w.setId(next++);
                w.setClubId(club.getId());
                w.setPlayerId(p.getId());
                w.setDueOn(abolition.plusDays(1 + Math.round(share * WAVE_DAYS) + rng.nextInt(JITTER_DAYS + 1)).atTime(12, 0));
                w.setAskedPence(asked * 12);
                game.getWageClaims().add(w);
                planned.add(w);
            }
        }
        return planned;
    }

    private static List<Player> professionals(Club club) {
        List<Player> men = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            PlayerContract c = p != null && p.getId() != null ? club.getContractForPlayer(p.getId()) : null;
            if (c != null && !c.isAmateur() && c.getWeeklyWage() != null) {
                men.add(p);
            }
        }
        return men;
    }

    private static boolean hasClaims(SaveGame game, Club club) {
        for (WageClaim w : game.getWageClaims()) {
            if (club.getId().equals(w.getClubId())) {
                return true;
            }
        }
        return false;
    }

    private static long nextId(SaveGame game) {
        long max = 0;
        for (WageClaim w : game.getWageClaims()) {
            if (w.getId() != null) {
                max = Math.max(max, w.getId());
            }
        }
        return max + 1;
    }

    /**
     * He writes: the player's club gets the letter, an AI club answers at once. A man gone, no longer a professional,
     * raised lately or already paid what he asks has no claim (void, nothing sent).
     */
    static void raise(SaveGame game, WageClaim w, LocalDateTime now, RandomSource root, MessageManager messages) {
        Club club = game.getClubById(w.getClubId());
        Player p = playerOf(game, w);
        PlayerContract c = p != null ? club.getContractForPlayer(p.getId()) : null;
        if (c == null || BetterTerms.whyNot(club, p, now.toLocalDate()) != null || w.getAskedPence() == null
                || w.getAskedPence() <= Signings.pence(c.getWeeklyWage())) {
            close(w, Answer.VOID, now, null, null);
            return;
        }
        w.setRaisedOn(now);
        if (TeamSheets.isManaged(club, game)) {
            w.setReplyBy(now.toLocalDate().plusDays(REPLY_DAYS).atTime(23, 59, 59));
            Message letter = letter(game, club, p, c, w, now);
            if (messages != null) {
                messages.deliverMessage(letter);
            }
            w.setLetterId(letter.getId());
        } else {
            settle(game, w, now, root, messages); // D31: the AI club by its wealth, same function
            com.rndmodgames.futtoboru.engine.report.AiLedger.hit(club, com.rndmodgames.futtoboru.engine.report.AiLedger.Kind.LETTER);
        }
    }

    // ------------------------------------------------------------------------------------------------ the answer

    /**
     * The club's answer by its wealth (D31: every AI club, and the committee for an unanswered letter): what he asks
     * when the club has it in hand ({@link Signings#affords}: a season of the wage on top of its reserve), the half-way
     * offer when it has that, else a refusal.
     */
    public static Answer advise(SaveGame game, WageClaim w) {
        Club club = game != null && w != null ? game.getClubById(w.getClubId()) : null;
        Player p = club != null ? playerOf(game, w) : null;
        if (p == null || w.getAskedPence() == null) {
            return Answer.VOID;
        }
        if (Signings.affords(club, w.getAskedPence())) {
            return Answer.ACCEPT;
        }
        return Signings.affords(club, halfWayPence(club, p, w)) ? Answer.NEGOTIATE : Answer.REFUSE;
    }

    /** Advises and answers; an answer that cannot be carried out (voted down) is a refusal. */
    public static void settle(SaveGame game, WageClaim w, LocalDateTime now, RandomSource root,
            MessageManager messages) {
        if (w == null || !w.isOpen()) {
            return;
        }
        if (answer(game, w, advise(game, w), now, root, messages) != null) {
            answer(game, w, Answer.REFUSE, now, root, messages);
        }
    }

    /** @return the half-way weekly wage in pence between his present wage and what he asks, whole shillings */
    public static int halfWayPence(Club club, Player p, WageClaim w) {
        PlayerContract c = club != null && p != null ? club.getContractForPlayer(p.getId()) : null;
        int now = c != null ? Signings.pence(c.getWeeklyWage()) / 12 : 0;
        int asked = w.getAskedPence() != null ? w.getAskedPence() / 12 : now;
        return Math.max(now + 1, now + (asked - now + 1) / 2) * 12;
    }

    /**
     * Applies an answer through the existing contract code ({@link BetterTerms#raise}).
     *
     * @return null when the claim is closed, else the bundle key of why it could not be done (the claim stays open;
     *         {@link Answer#REFUSE} always closes it)
     */
    public static String answer(SaveGame game, WageClaim w, Answer a, LocalDateTime now, RandomSource root,
            MessageManager messages) {
        if (game == null || w == null || a == null || now == null || !w.isOpen()) {
            return null;
        }
        Club club = game.getClubById(w.getClubId());
        Player p = playerOf(game, w);
        if (p == null || club == null || a == Answer.VOID) {
            close(w, Answer.VOID, now, null, null);
            return null;
        }
        switch (a) {
            case ACCEPT -> {
                String failed = raiseTo(game, club, p, w.getAskedPence(), now);
                if (failed != null) {
                    return failed;
                }
                close(w, a, now, w.getAskedPence(), "trf17_why_accepted");
            }
            case NEGOTIATE -> {
                int half = halfWayPence(club, p, w);
                RandomSource rng = root != null ? root.fork("trf17:haggle:" + club.getId() + ":" + w.getId()) : null;
                if (rng != null && rng.nextDouble() < HAGGLE_TAKES) {
                    String failed = raiseTo(game, club, p, half, now);
                    if (failed != null) {
                        return failed;
                    }
                    close(w, a, now, half, "trf17_why_met_half");
                } else {
                    Spirits.shift(p, HALF_REFUSED_SHIFT);
                    close(w, a, now, null, "trf17_why_half_refused");
                }
            }
            default -> {
                Spirits.shift(p, REFUSE_SHIFT);
                close(w, Answer.REFUSE, now, null, "trf17_why_refused");
            }
        }
        return null;
    }

    private static String raiseTo(SaveGame game, Club club, Player p, Integer pence, LocalDateTime now) {
        String result = BetterTerms.raise(game, club, p, pence != null ? pence : 0, now);
        if (BetterTerms.RAISED.equals(result)) {
            return null;
        }
        return BetterTerms.VOTED_DOWN.equals(result) ? "trf17_failed_vote" : result;
    }

    private static void close(WageClaim w, Answer a, LocalDateTime now, Integer settled, String why) {
        w.setAnswer(a.name());
        w.setAnsweredOn(now);
        w.setSettledPence(settled);
        w.setWhy(why);
    }

    // ------------------------------------------------------------------------------------------------ lookups

    public static Player playerOf(SaveGame game, WageClaim w) {
        Club club = game.getClubById(w.getClubId());
        if (club == null || club.getPlayers() == null || w.getPlayerId() == null) {
            return null;
        }
        for (Player p : club.getPlayers()) {
            if (p != null && w.getPlayerId().equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    /** The claim a letter asks about (its action data is the claim id), or null. */
    public static WageClaim ofLetter(SaveGame game, Message letter) {
        if (game == null || letter == null || !MSG_CLAIM.equals(letter.getMessageType())
                || !(letter.getActionData() instanceof Number)) {
            return null;
        }
        long id = ((Number) letter.getActionData()).longValue();
        for (WageClaim w : game.getWageClaims()) {
            if (w.getId() != null && w.getId() == id) {
                return w;
            }
        }
        return null;
    }

    /** @return true once the claim of this letter is answered (or gone) */
    public static boolean answered(SaveGame game, Message letter) {
        WageClaim w = ofLetter(game, letter);
        return w == null || !w.isOpen();
    }

    /** @return the claims of this club, in plan order (for tests and screens) */
    public static List<WageClaim> of(SaveGame game, Club club) {
        List<WageClaim> out = new ArrayList<>();
        for (WageClaim w : game.getWageClaims()) {
            if (club != null && club.getId() != null && club.getId().equals(w.getClubId())) {
                out.add(w);
            }
        }
        return out;
    }

    /** The outcome in words, with its why line, for the answered letter. */
    public static String doneText(SaveGame game, WageClaim w) {
        Player p = playerOf(game, w);
        String name = p != null ? TeamSheets.nameOf(p) : "";
        String money = w.getSettledPence() != null ? Signings.money(w.getClubId(), w.getSettledPence()) : "";
        String head = LanguageModLoader.format(switch (w.getAnswer() == null ? "" : w.getAnswer()) {
            case "ACCEPT" -> "trf17_done_accept";
            case "NEGOTIATE" -> w.getSettledPence() != null ? "trf17_done_half" : "trf17_done_half_refused";
            case "VOID" -> "trf17_done_void";
            default -> "trf17_done_refuse";
        }, name, money);
        return w.getWhy() != null ? head + " " + LanguageModLoader.getValue(w.getWhy()) : head;
    }

    // ------------------------------------------------------------------------------------------------ letter

    private static Message letter(SaveGame game, Club club, Player p, PlayerContract c, WageClaim w,
            LocalDateTime now) {
        String name = TeamSheets.nameOf(p);
        Message m = new Message();
        m.setCategory(MessageCategory.SYSTEM);
        m.setMessageType(MSG_CLAIM);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("trf17_title", name));
        m.setPlainTextMessage(LanguageModLoader.format("trf17_body", name,
                Signings.money(club.getId(), w.getAskedPence()),
                Signings.money(club.getId(), Signings.pence(c.getWeeklyWage())),
                Signings.money(club.getId(), halfWayPence(club, p, w)),
                GameFormat.mediumDate(w.getReplyBy().toLocalDate())));
        m.setMessageTime(now);
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setActionData(w.getId());
        ReplyMarks.mark(m, w.getReplyBy().toLocalDate());
        return m;
    }
}
