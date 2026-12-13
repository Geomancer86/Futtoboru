package com.rndmodgames.futtoboru.engine.morale;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.UnrestRequest;
import com.rndmodgames.futtoboru.data.WordPromise;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.MidSeasonRelease;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.BetterTerms;
import com.rndmodgames.futtoboru.engine.recruitment.OpenToOffers;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MOR-02: the unhappy man. When a man's spirits ({@link Spirits}) stay under {@link #LOW_BELOW} for {@link #LOW_DAYS}
 * days, on a Monday he may write: he asks for his release, or says he will go home, and names his main reason
 * ({@link #reasonOf}: his wage short of what he asked, being left out, a broken promise ({@link Words}), or results).
 * The secretary answers by the actions that already exist: release him ({@link MidSeasonRelease}), better terms
 * ({@link BetterTerms#raise}), promise him a place ({@link Words#speak}), list him open to offers ({@link OpenToOffers})
 * or refuse (his spirits fall; a man who said he would go home goes, and is unavailable for {@link #AWAY_DAYS} days).
 * An unanswered letter takes the default (refuse) after {@link #REPLY_DAYS} days so Continue never stalls. The player's
 * club gets a letter that needs a reply (BUG-01 {@link ReplyMarks}); an AI club's request is answered at once by
 * {@link #settle}, the same function the PlayerBot uses (D31). Draws come from {@code unrest:<club>:<man>:<day>} (the
 * request) and {@code unrest-answer:<club>:<request>} (the advice). All numbers are placeholders (D30). Nothing here
 * reaches a match result except through availability.
 */
public final class UnrestRequests {

    public static final String MSG_REQUEST = "UNREST_REQUEST";

    public static final String WAGE = "wage";
    public static final String LEFT_OUT = "left-out";
    public static final String BROKEN_PROMISE = "broken-promise";
    public static final String RESULTS = "results";
    public static final String GENERAL = "general";

    public enum Answer { RELEASE, TERMS, PROMISE, LIST, REFUSE, VOID }

    /** Spirits under this count as low (placeholder, D30). */
    static final double LOW_BELOW = 30.0;
    /** Days he must have stayed low before he writes (placeholder). */
    static final int LOW_DAYS = 28;
    /** The weekly chance he writes once he qualifies (placeholder). */
    static final double WEEK_CHANCE = 0.5;
    /** Share of requests that are "I will go home" rather than "release me" (placeholder). */
    static final double HOME_SHARE = 0.4;
    /** Days the letter waits; then the default (refuse) is taken (placeholder). */
    public static final int REPLY_DAYS = 5;
    /** Days before he may write again (placeholder). */
    static final int COOLDOWN_DAYS = 90;
    /** Days a man who went home is away (placeholder). */
    public static final int AWAY_DAYS = 14;
    /** Spirits change when the secretary refuses (placeholder). */
    static final double REFUSE_SHIFT = -5.0;
    /** Spirits change when he is listed open to offers (placeholder). */
    static final double LIST_GAIN = 2.0;
    /** The look back for his reason, in days (placeholder). */
    static final int LOOKBACK_DAYS = 28;
    /** Share of AI secretaries that simply refuse (placeholder). */
    static final double AI_REFUSE = 0.2;

    /** FIX-REQUESTS-FLOOD: most letters a club's men may raise in {@link #CAP_DAYS} days, all kinds together (placeholder, D30). */
    static final int CAP_PER_MONTH = 2;
    /** The window of that cap, in days (placeholder). */
    static final int CAP_DAYS = 30;
    /** A man signed this recently never asks (placeholder). */
    static final int NEW_SIGNING_DAYS = 56;

    private UnrestRequests() {
    }

    // ------------------------------------------------------------------------------------------------ the day

    /**
     * Called once a day, after the date moved: men come back from home, unanswered letters take the default, and on
     * Mondays the men long low in spirits may write.
     */
    public static void daily(SaveGame game, LocalDateTime today, RandomSource root, MessageManager messages) {
        if (game == null || today == null || game.getAllClubs() == null) {
            return;
        }
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getPlayers() == null) {
                continue;
            }
            for (Player p : club.getPlayers()) {
                if (p != null && p.getAwayUntil() != null
                        && today.toLocalDate().isAfter(p.getAwayUntil().toLocalDate())) {
                    p.setAwayUntil(null);
                }
            }
        }
        for (UnrestRequest r : new ArrayList<>(game.getUnrestRequests())) {
            if (r.isOpen() && r.getReplyBy() != null && today.toLocalDate().isAfter(r.getReplyBy().toLocalDate())) {
                answer(game, r, Answer.REFUSE, today, messages); // unanswered: the default
            }
        }
        if (today.getDayOfWeek() != DayOfWeek.MONDAY || root == null) {
            return;
        }
        for (Club club : ContractManager.uniqueClubs(game)) {
            weekly(game, club, today, root, messages);
            TransferRequests.weekly(game, club, today, root, messages); // GP-02: the man who asks to be sold
        }
    }

    /** One club's Monday: counts each man's days low and lets a qualified man write (at most one a week per club). */
    static UnrestRequest weekly(SaveGame game, Club club, LocalDateTime today, RandomSource root,
            MessageManager messages) {
        if (club.getPlayers() == null || club.getId() == null) {
            return null;
        }
        UnrestRequest made = null;
        for (Player p : new ArrayList<>(club.getPlayers())) {
            if (p == null || p.getId() == null) {
                continue;
            }
            if (Spirits.of(p) >= LOW_BELOW) {
                p.setLowSince(null);
                continue;
            }
            if (p.getLowSince() == null) {
                p.setLowSince(today);
                continue;
            }
            if (made != null || ChronoUnit.DAYS.between(p.getLowSince(), today) < LOW_DAYS || !mayWrite(game, club, p, today)
                    || causeOf(game, club, p, today) == null) {
                continue;
            }
            RandomSource r = root.fork("unrest:" + club.getId() + ":" + p.getId() + ":" + today.toLocalDate());
            if (r.nextDouble() >= WEEK_CHANCE) {
                continue;
            }
            made = raise(game, club, p, r.nextDouble() < HOME_SHARE ? UnrestRequest.HOME : UnrestRequest.RELEASE, today,
                    root, messages);
        }
        return made;
    }

    /** FIX-REQUESTS-FLOOD: his real cause (wage, left out, broken promise, results), or null: low spirits alone are no cause. */
    static String causeOf(SaveGame game, Club club, Player p, LocalDateTime today) {
        String why = reasonOf(game, club, p, today);
        return GENERAL.equals(why) ? null : why;
    }

    /** A man picked for the club's last match, or signed lately, never asks. */
    static boolean settledOrPicked(Club club, Player p, LocalDateTime today) {
        var c = club.getContractForPlayer(p.getId());
        if (c != null && c.getStartDate() != null && ChronoUnit.DAYS.between(c.getStartDate(), today) < NEW_SIGNING_DAYS) {
            return true;
        }
        Match last = null;
        if (club.getPlayedMatches() != null) {
            for (Match m : club.getPlayedMatches()) {
                if (m != null && m.getMatchDateTime() != null && !m.getMatchDateTime().isAfter(today)
                        && (last == null || m.getMatchDateTime().isAfter(last.getMatchDateTime()))) {
                    last = m;
                }
            }
        }
        if (last == null) {
            return false;
        }
        boolean home = club.getId() != null && club.getId().equals(last.getHomeClubId());
        TeamSheet sheet = home ? last.getHomeSheet() : last.getAwaySheet();
        return sheet != null && sheet.slotOf(p.getId()) >= 0;
    }

    static boolean mayWrite(SaveGame game, Club club, Player p, LocalDateTime today) {
        if (p.getAwayUntil() != null || club.getPlayers().size() <= MidSeasonRelease.MIN_MEN
                || club.getContractForPlayer(p.getId()) == null || settledOrPicked(club, p, today)) {
            return false;
        }
        int lately = 0;
        for (UnrestRequest q : game.getUnrestRequests()) {
            if (club.getId().equals(q.getClubId()) && q.getRaisedOn() != null
                    && ChronoUnit.DAYS.between(q.getRaisedOn(), today) < CAP_DAYS && !q.getRaisedOn().isAfter(today)) {
                lately++;
            }
        }
        if (lately >= CAP_PER_MONTH) {
            return false;
        }
        for (UnrestRequest q : game.getUnrestRequests()) {
            if (p.getId().equals(q.getPlayerId()) && club.getId().equals(q.getClubId()) && (q.isOpen()
                    || q.getRaisedOn() != null && ChronoUnit.DAYS.between(q.getRaisedOn(), today) < COOLDOWN_DAYS)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Opens a request for this man (the player's club gets the letter, an AI club's is settled at once).
     *
     * @return the request
     */
    public static UnrestRequest raise(SaveGame game, Club club, Player p, String kind, LocalDateTime today,
            RandomSource root, MessageManager messages) {
        return raise(game, club, p, kind, null, today, root, messages);
    }

    /** As {@link #raise} with his reason given (null: worked out from his spirits' movers). */
    static UnrestRequest raise(SaveGame game, Club club, Player p, String kind, String reason, LocalDateTime today,
            RandomSource root, MessageManager messages) {
        UnrestRequest r = new UnrestRequest();
        r.setId(nextId(game));
        r.setClubId(club.getId());
        r.setPlayerId(p.getId());
        r.setKind(kind);
        r.setReason(reason != null ? reason : reasonOf(game, club, p, today));
        r.setRaisedOn(today);
        game.getUnrestRequests().add(r);
        if (TeamSheets.isManaged(club, game)) {
            r.setReplyBy(today.toLocalDate().plusDays(REPLY_DAYS).atTime(23, 59, 59));
            Message letter = letter(r, p, today);
            if (messages != null) {
                messages.deliverMessage(letter);
            }
            r.setLetterId(letter.getId());
        } else {
            settle(game, r, root, today, messages); // D31: the AI secretary, same function
        }
        return r;
    }

    private static long nextId(SaveGame game) {
        long max = 0;
        for (UnrestRequest r : game.getUnrestRequests()) {
            if (r.getId() != null) {
                max = Math.max(max, r.getId());
            }
        }
        return max + 1;
    }

    // ------------------------------------------------------------------------------------------------ his reason

    /**
     * His main reason from what moved his spirits over the last {@link #LOOKBACK_DAYS} days: the biggest of his wage
     * short of what he asked, matches he was fit for but left out of, a promise broken, and defeats with the eleven.
     */
    public static String reasonOf(SaveGame game, Club club, Player p, LocalDateTime today) {
        java.util.Map<String, Double> rules = Spirits.rules();
        LocalDateTime from = today.minusDays(LOOKBACK_DAYS);
        double wage = 0;
        double ratio = Spirits.wageRatio(game, club, p, today.toLocalDate());
        if (!Double.isNaN(ratio) && ratio < 1.0) {
            wage = -rules.get(Spirits.WAGE_SHORT) * (1.0 - Math.max(0, ratio)) * (LOOKBACK_DAYS / 7);
        }
        double left = 0;
        double lost = 0;
        if (club.getPlayedMatches() != null) {
            for (Match m : club.getPlayedMatches()) {
                if (m == null || m.getMatchDateTime() == null || m.getMatchDateTime().isBefore(from)
                        || m.getMatchDateTime().isAfter(today)) {
                    continue;
                }
                if (Spirits.wasLeftOut(club, p, m)) {
                    left -= rules.get(Spirits.LEFT_OUT);
                } else if (lostWith(club, p, m)) {
                    lost -= rules.get(Spirits.LOSS);
                }
            }
        }
        double broken = 0;
        for (WordPromise w : game.getPromises()) {
            if (w != null && WordPromise.BROKEN.equals(w.getState()) && p.getId().equals(w.getPlayerId())
                    && w.getClosedOn() != null && !w.getClosedOn().isBefore(from)) {
                broken = -Words.BROKEN_LOSS;
            }
        }
        String best = GENERAL;
        double top = 0;
        // ties go to the cause the secretary can mend most directly: wage, place, promise, results
        double[] size = { wage, left, broken, lost };
        String[] name = { WAGE, LEFT_OUT, BROKEN_PROMISE, RESULTS };
        for (int i = 0; i < size.length; i++) {
            if (size[i] > top) {
                top = size[i];
                best = name[i];
            }
        }
        return best;
    }

    private static boolean lostWith(Club club, Player p, Match m) {
        boolean home = club.getId() != null && club.getId().equals(m.getHomeClubId());
        TeamSheet sheet = home ? m.getHomeSheet() : m.getAwaySheet();
        if (sheet == null || sheet.slotOf(p.getId()) < 0) {
            return false;
        }
        int mine = goals(home ? m.getHomeGoals() : m.getAwayGoals());
        int theirs = goals(home ? m.getAwayGoals() : m.getHomeGoals());
        return mine < theirs;
    }

    private static int goals(Integer g) {
        return g == null ? 0 : g;
    }

    // ------------------------------------------------------------------------------------------------ the answer

    /**
     * What a sensible secretary does: the very function of every AI club and of the PlayerBot. His reason picks the
     * remedy (wage: better terms; left out: promise a place; broken promise: better terms; else release him when the
     * squad can spare him); what cannot be done lists him open to offers. A small share simply refuse. Draws on
     * {@code unrest-answer:<club>:<request>}.
     */
    public static Answer advise(SaveGame game, UnrestRequest r, RandomSource root) {
        RandomSource d = root.fork("unrest-answer:" + r.getClubId() + ":" + r.getId());
        double refuse = d.nextDouble();
        Club club = game.getClubById(r.getClubId());
        Player p = playerOf(game, r);
        if (p == null || club == null) {
            return Answer.VOID;
        }
        if (UnrestRequest.TRANSFER.equals(r.getKind())) {
            return TransferRequests.advise(game, club, p); // GP-02: one rule
        }
        if (refuse < AI_REFUSE) {
            return Answer.REFUSE;
        }
        LocalDateTime now = game.getGameDate();
        LocalDate day = now != null ? now.toLocalDate() : null;
        String reason = r.getReason() != null ? r.getReason() : GENERAL;
        switch (reason) {
            case WAGE, BROKEN_PROMISE -> {
                return BetterTerms.whyNot(game, club, p, day) == null ? Answer.TERMS : Answer.LIST; // RULE-WAGE: and the cap
            }
            case LEFT_OUT -> {
                return Words.whyNotPromise(game, club, p, now) == null ? Answer.PROMISE : Answer.LIST;
            }
            default -> {
                return UnrestRequest.RELEASE.equals(r.getKind()) && MidSeasonRelease.whyNot(club, p) == null
                        && club.getPlayers().size() > MidSeasonRelease.MIN_MEN + 1 ? Answer.RELEASE : Answer.LIST;
            }
        }
    }

    /** Advises and answers; an answer that cannot be carried out is a refusal. D31: the AI secretaries' own path. */
    public static void settle(SaveGame game, UnrestRequest r, RandomSource root, LocalDateTime today,
            MessageManager messages) {
        if (r == null || !r.isOpen()) {
            return;
        }
        if (answer(game, r, advise(game, r, root), today, messages) != null) {
            answer(game, r, Answer.REFUSE, today, messages);
        }
    }

    /**
     * Applies an answer through the existing actions.
     *
     * @return null when the request is closed, else the bundle key of why the action could not be done (the request
     *         stays open; {@link Answer#REFUSE} always closes it)
     */
    public static String answer(SaveGame game, UnrestRequest r, Answer a, LocalDateTime today, MessageManager messages) {
        if (game == null || r == null || a == null || today == null || !r.isOpen()) {
            return null;
        }
        Player p = playerOf(game, r);
        Club club = game.getClubById(r.getClubId());
        if (p == null || club == null) {
            close(r, Answer.VOID, today);
            return null;
        }
        boolean human = TeamSheets.isManaged(club, game);
        if (UnrestRequest.TRANSFER.equals(r.getKind())) {
            return TransferRequests.answer(game, r, club, p, a, today, human); // GP-02: list him or refuse
        }
        String failed = null;
        switch (a) {
            case RELEASE -> failed = MidSeasonRelease.whyNot(club, p) != null ? MidSeasonRelease.whyNot(club, p)
                    : MidSeasonRelease.release(game, club, p, today, human) ? null : "unrest_failed_release";
            case TERMS -> {
                String result = BetterTerms.raise(game, club, p, today);
                failed = BetterTerms.RAISED.equals(result) ? null
                        : BetterTerms.VOTED_DOWN.equals(result) ? "unrest_failed_terms" : result;
            }
            case PROMISE -> failed = Words.speak(game, club, p, Words.PROMISE, Words.DEFAULT_MATCHES, today);
            case LIST -> {
                if (OpenToOffers.set(club, p, true)) {
                    Spirits.shift(p, LIST_GAIN);
                } else {
                    failed = "unrest_failed_list";
                }
            }
            case REFUSE -> {
                Spirits.shift(p, REFUSE_SHIFT);
                if (UnrestRequest.HOME.equals(r.getKind())) {
                    p.setAwayUntil(today.toLocalDate().plusDays(AWAY_DAYS).atTime(23, 59, 59));
                }
            }
            default -> {
            }
        }
        if (failed != null) {
            return failed;
        }
        if (a != Answer.REFUSE) {
            p.setLowSince(null); // he starts the count again
        }
        close(r, a, today);
        return null;
    }

    private static void close(UnrestRequest r, Answer a, LocalDateTime today) {
        r.setAnswer(a.name());
        r.setAnsweredOn(today);
    }

    // ------------------------------------------------------------------------------------------------ lookups

    public static Player playerOf(SaveGame game, UnrestRequest r) {
        Club club = game.getClubById(r.getClubId());
        if (club == null || club.getPlayers() == null) {
            return null;
        }
        for (Player p : club.getPlayers()) {
            if (p != null && r.getPlayerId() != null && r.getPlayerId().equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    /** The request a letter asks about (its action data is the request id), or null. */
    public static UnrestRequest ofLetter(SaveGame game, Message letter) {
        if (game == null || letter == null || !(letter.getActionData() instanceof Number)) {
            return null;
        }
        long id = ((Number) letter.getActionData()).longValue();
        for (UnrestRequest r : game.getUnrestRequests()) {
            if (r.getId() != null && r.getId() == id) {
                return r;
            }
        }
        return null;
    }

    /** @return the open requests of this club, oldest first (for tests and screens) */
    public static List<UnrestRequest> open(SaveGame game, Club club) {
        List<UnrestRequest> out = new ArrayList<>();
        for (UnrestRequest r : game.getUnrestRequests()) {
            if (r.isOpen() && club != null && club.getId() != null && club.getId().equals(r.getClubId())) {
                out.add(r);
            }
        }
        return out;
    }

    /** @return the sentence of his reason (the bundle text) */
    public static String reasonText(String reason) {
        return LanguageModLoader.getValue(switch (reason == null ? GENERAL : reason) {
            case WAGE -> "unrest_reason_wage";
            case LEFT_OUT -> "unrest_reason_left_out";
            case BROKEN_PROMISE -> "unrest_reason_broken_promise";
            case TransferRequests.BIGGER_CLUB -> "gp02_reason_bigger_club";
            case RESULTS -> "unrest_reason_results";
            default -> "unrest_reason_general";
        });
    }

    // ------------------------------------------------------------------------------------------------ letter

    private static final String SAID_PREFIX = "He ";
    private static final String REQUEST_KEY = "gp02_text";
    private static final String REQUEST_KEY_SAID = "gp02_text_said";

    /** ENGREV-06: a reason that already begins "He says" is not led in by "He says:" again */
    public static String requestTextKey(String reason) {
        return reason.startsWith(SAID_PREFIX) ? REQUEST_KEY_SAID : REQUEST_KEY;
    }

    private static Message letter(UnrestRequest r, Player p, LocalDateTime today) {
        String name = TeamSheets.nameOf(p);
        String linked = LetterTokens.player(p, name); // LINK-ALL-03
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(MSG_REQUEST);
        m.setPriority(MessagePriority.NORMAL);
        String reason = reasonText(r.getReason());
        if (UnrestRequest.TRANSFER.equals(r.getKind())) {
            m.setTitle(LanguageModLoader.format("gp02_title", name));
            LetterTokens.set(m, LanguageModLoader.format(requestTextKey(reason), linked, reason));
        } else if (UnrestRequest.HOME.equals(r.getKind())) {
            m.setTitle(LanguageModLoader.format("unrest_title_home", name));
            LetterTokens.set(m, LanguageModLoader.format("unrest_text_home", linked, reason));
        } else {
            m.setTitle(LanguageModLoader.format("unrest_title_release", name));
            LetterTokens.set(m, LanguageModLoader.format("unrest_text_release", linked, reason));
        }
        m.setMessageTime(today);
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setActionData(r.getId());
        ReplyMarks.mark(m, r.getReplyBy().toLocalDate());
        return m;
    }
}
