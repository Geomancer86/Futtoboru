package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * VOTE-91: the June 1891 penalty-kick vote. In spring 1891 (the letter of {@link #letter()}) the secretary may lobby
 * For or Against William McCrum's penalty kick, put off by the Board in 1890 (RULE-90), at the League AGM and through
 * the club's delegate seat (GB-1, {@link Delegate}). The AI clubs take their positions the same day (D31): each
 * League club's stance is how hard its men were hurt (a club whose men were hacked wants the kick) and where it
 * finished, plus a lean for the papers' cry and a draw.
 * <ul>
 * <li><b>Historical</b>: the Board adopts the kick on 2 June 1891 as history records (in force 1891-92); the
 * delegate's vote is minuted and judged like any ceremonial vote.</li>
 * <li><b>Living History</b>: the League's share for the kick (the player's word weighted by his Standing) plus a
 * draw decides it: at {@link #EARLY_LINE} a special meeting on {@link #special()} brings the kick in at once (the rest
 * of 1890-91); at {@link #PASS_LINE} the June meeting adopts it for 1891-92; below it the Board puts it off another
 * year (1892-93). The result goes in the game's era schedule, so {@link EraRules} (and every match) reads it.</li>
 * </ul>
 * Sandbox has no meetings and no letter. The state lives in {@link SaveGame#getDelegateBook()} under
 * {@code penalty-vote ...} keys. All numbers are placeholders (D30).
 */
public final class PenaltyVote {

    /** The era event the vote decides. */
    public static final String EVENT = "ifab-1891-penalty-kick";
    public static final String MSG_LETTER = "PENALTY_VOTE";
    public static final String MSG_RESULT = "PENALTY_VOTE_RESULT";

    /** The outcome of the vote. */
    public enum Outcome {
        /** Living: a special meeting adopted it at once */
        PASSED_EARLY,
        /** Living: the June meeting adopted it for 1891-92 */
        PASSED,
        /** Living: the June meeting put it off another year */
        FAILED,
        /** Historical: adopted on 2 June 1891 as history records */
        HISTORY;

        public boolean passed() {
            return this != FAILED;
        }

        static Outcome parse(String word) {
            for (Outcome o : values()) {
                if (o.name().equals(word)) {
                    return o;
                }
            }
            return null;
        }
    }

    /** The spring letter (placeholder day, D30), the last day to answer and the Living special meeting. */
    /** DC-04a: these days are dated rows of core/era/events.json (effects none), read by id. */
    static final String LETTER_ROW = "ifab-1891-penalty-vote-letter";
    static final String REPLY_BY_ROW = "ifab-1891-penalty-vote-reply-by";
    static final String SPECIAL_ROW = "ifab-1891-penalty-vote-special";
    /** The Board's 1891 meeting when the data has none: the day its penalty-kick row was announced (2 June 1891). */
    static final String BOARD_ROW = "ifab-1891-penalty-kick";

    static LocalDate letter() {
        return EraRules.eventDate(LETTER_ROW);
    }

    static LocalDate replyBy() {
        return EraRules.eventDate(REPLY_BY_ROW);
    }

    static LocalDate special() {
        return EraRules.eventDate(SPECIAL_ROW);
    }

    /** Placeholders (D30): the papers' lean, a club's draw band, the Board's draw band and the lines. */
    static final double PRESS_LEAN = 0.10;
    static final double CLUB_BAND = 0.25;
    static final double BOARD_BAND = 0.08;
    static final double EARLY_LINE = 0.85;
    static final double PASS_LINE = 0.55;
    /** The player's word weighs this many club votes, plus {@link #LOBBY_SPAN} at full Standing. */
    static final double LOBBY_MIN = 2;
    static final double LOBBY_SPAN = 4;

    /** The bodies where the club's delegate may speak on the kick (the League AGM first). */
    private static final List<String> SEATS = List.of("football-league", "fa", "sfa", "faw", "ifa");

    private static final String K = "penalty-vote ";
    private static final String K_LETTER = K + "letter";
    private static final String K_CHOICE = K + "choice";
    private static final String K_CLUBS = K + "clubs";
    private static final String K_RESULT = K + "result";
    private static final String K_SHARE = K + "share";

    /** One AI club's position: its id, name, for or against, and why ("" when no stake beyond the lean). */
    public record Position(long clubId, String name, boolean forIt, String why) {
    }

    private PenaltyVote() {
    }

    // ------------------------------------------------------------------------------------------------ the book

    /** True once the letter was sent in this career. */
    public static boolean sent(SaveGame game) {
        return game != null && game.getDelegateBook().containsKey(K_LETTER);
    }

    /** True when the scene decides {@code eventId} in this career ({@link Meetings} leaves it alone). */
    public static boolean owns(SaveGame game, String eventId) {
        return EVENT.equals(eventId) && sent(game);
    }

    /** The secretary's position; abstain when he gave none. */
    public static Delegate.Choice choice(SaveGame game) {
        return Delegate.Choice.parse(game.getDelegateBook().get(K_CHOICE));
    }

    /** Records the secretary's position (For or Against); ignored once the vote is decided. */
    public static void choose(SaveGame game, Delegate.Choice c) {
        if (game != null && c != null && outcome(game) == null) {
            game.getDelegateBook().put(K_CHOICE, c.name());
        }
    }

    /** The outcome, or null while pending. */
    public static Outcome outcome(SaveGame game) {
        return game == null ? null : Outcome.parse(game.getDelegateBook().get(K_RESULT));
    }

    /** True once the letter needs nothing more: a position taken, or the vote decided. */
    public static boolean answered(SaveGame game) {
        return game == null || game.getDelegateBook().containsKey(K_CHOICE) || outcome(game) != null;
    }

    /** The AI clubs' positions taken on the letter's day (empty before it). */
    public static List<Position> positions(SaveGame game) {
        List<Position> out = new ArrayList<>();
        String s = game == null ? null : game.getDelegateBook().get(K_CLUBS);
        if (s == null || s.isEmpty()) {
            return out;
        }
        for (String part : s.split("\\|")) {
            String[] f = part.split(":", 4);
            if (f.length == 4) {
                try {
                    out.add(new Position(Long.parseLong(f[0]), f[2], "for".equals(f[1]), f[3]));
                } catch (NumberFormatException ex) {
                    // skip an unreadable entry
                }
            }
        }
        return out;
    }

    /** The clubs for the kick among {@code positions}. */
    public static int forCount(List<Position> positions) {
        int n = 0;
        for (Position p : positions) {
            n += p.forIt() ? 1 : 0;
        }
        return n;
    }

    /** The weight of the secretary's word in club votes: {@link #LOBBY_MIN} plus the share of his Standing. */
    public static double lobbyWeight(SaveGame game) {
        return LOBBY_MIN + LOBBY_SPAN * Delegate.standing(game).points() / 100.0;
    }

    /** The League's share for the kick: the AI clubs plus the secretary's weighted word (abstain: not cast). */
    public static double share(SaveGame game) {
        List<Position> ps = positions(game);
        double forW = forCount(ps);
        double cast = ps.size();
        Delegate.Choice c = choice(game);
        if (c != Delegate.Choice.ABSTAIN) {
            double w = lobbyWeight(game);
            cast += w;
            forW += c == Delegate.Choice.FOR ? w : 0;
        }
        return cast <= 0 ? 0.5 : forW / cast;
    }

    /** The decision for a score (the share plus the Board's draw). */
    static Outcome decide(double score) {
        return score >= EARLY_LINE ? Outcome.PASSED_EARLY : score >= PASS_LINE ? Outcome.PASSED : Outcome.FAILED;
    }

    /** The day the kick is in force for an outcome (the sourced day {@code effective} for a June pass). */
    static LocalDate inForce(Outcome o, LocalDate effective) {
        return switch (o) {
            case PASSED_EARLY -> special().plusDays(1);
            case FAILED -> effective.plusYears(1);
            default -> effective;
        };
    }

    // ------------------------------------------------------------------------------------------------ the day

    /** The daily hook with the loaded bodies and era. Returns true when the era schedule changed today. */
    public static boolean daily(SaveGame game, LocalDate today, RandomSource root, MessageManager messages) {
        return daily(game, today, root, messages, Meetings.data(), EraRules.loadedProfile());
    }

    static boolean daily(SaveGame game, LocalDate today, RandomSource root, MessageManager messages,
            LivingHistoryData data, EraProfile era) {
        if (game == null || today == null || game.getCurrentClub() == null
                || WorldOptions.worldMode(game) == WorldMode.SANDBOX) {
            return false;
        }
        if (!sent(game)) {
            if (letter() != null && !today.isBefore(letter()) && !today.isAfter(replyBy()) && pending(game) && seated(game, data, today)) {
                takePositions(game, today, root, data);
                game.getDelegateBook().put(K_LETTER, today.toString());
                deliver(messages, letter(game, today));
            }
            return false;
        }
        if (outcome(game) != null) {
            return false;
        }
        boolean living = Meetings.living(game);
        if (living && today.equals(special())) {
            double score = score(game, root);
            if (decide(score) == Outcome.PASSED_EARLY) {
                apply(game, today, Outcome.PASSED_EARLY, score, era, messages);
                return true;
            }
        }
        if (today.equals(board(data))) {
            if (!living) {
                apply(game, today, Outcome.HISTORY, share(game), era, messages);
                return false;
            }
            double score = score(game, root);
            Outcome o = decide(score);
            apply(game, today, o == Outcome.PASSED_EARLY ? Outcome.PASSED : o, score, era, messages);
            return true;
        }
        return false;
    }

    /** The Board's 1891 meeting day. */
    static LocalDate board(LivingHistoryData data) {
        Body ifab = data == null ? null : data.body("ifab");
        LocalDate d = ifab == null ? null : ifab.meeting(1891);
        return d == null ? EraRules.eventAnnounced(BOARD_ROW) : d;
    }

    /** True when the kick is still to be decided: always in Historical 1890-91; pending in the Living schedule. */
    static boolean pending(SaveGame game) {
        if (!Meetings.living(game)) {
            return true;
        }
        Map<String, LocalDate> dates = EraSchedule.dates(game);
        return dates.containsKey(EVENT) && dates.get(EVENT) == null;
    }

    /** True when the club has a delegate's seat where the kick is argued (League AGM or its national association). */
    static boolean seated(SaveGame game, LivingHistoryData data, LocalDate date) {
        for (String id : SEATS) {
            Body b = data.body(id);
            if (b != null && Delegate.seatClub(game, b, date) != null) {
                return true;
            }
        }
        return false;
    }

    /** The AI clubs where the club sits (the League first) take their positions; stored for the screen and the vote. */
    static void takePositions(SaveGame game, LocalDate date, RandomSource root, LivingHistoryData data) {
        List<Club> clubs = List.of();
        for (String id : SEATS) {
            Body b = data.body(id);
            if (b != null && Delegate.seatClub(game, b, date) != null) {
                clubs = Meetings.clubsOf(game, b, date);
                if (!clubs.isEmpty()) {
                    break;
                }
            }
        }
        Map<Long, Stances.ClubState> states = Stances.states(game, date);
        double meanInjury = Stances.meanInjury(states);
        double unit = data.constants().ownState();
        Club mine = game.getCurrentClub();
        StringBuilder sb = new StringBuilder();
        for (Club c : clubs) {
            if (mine.getId() != null && mine.getId().equals(c.getId())) {
                continue;
            }
            Meetings.Voter v = new Meetings.Voter("club:" + c.getId(), 1, c);
            Stances.Stance hurt = Stances.of(v, PressureLedger.INJURIES, states, meanInjury, unit, data);
            Stances.Stance top = Stances.of(v, PressureLedger.COMPETITIVENESS, states, meanInjury, unit, data);
            double draw = (root.fork("penalty-vote").fork(String.valueOf(c.getId())).nextDouble() * 2 - 1) * CLUB_BAND;
            double support = PRESS_LEAN + hurt.value() + top.value() + draw;
            String why = hurt.why().isEmpty() ? top.why() : hurt.why();
            String name = c.getName() == null ? String.valueOf(c.getId()) : c.getName().replace('|', '/').replace(':', ' ');
            sb.append(sb.length() == 0 ? "" : "|").append(c.getId()).append(':').append(support >= 0 ? "for" : "against")
                    .append(':').append(name).append(':').append(why.replace('|', '/'));
        }
        game.getDelegateBook().put(K_CLUBS, sb.toString());
    }

    /** The League's share plus the Board's draw (the same draw on every day of this career). */
    static double score(SaveGame game, RandomSource root) {
        return share(game) + (root.fork("penalty-vote").fork("board").nextDouble() * 2 - 1) * BOARD_BAND;
    }

    /** Applies the outcome: the schedule (Living), the delegate's Standing, the book and the result letter. */
    static void apply(SaveGame game, LocalDate today, Outcome o, double score, EraProfile era,
            MessageManager messages) {
        if (o != Outcome.HISTORY) {
            LocalDate effective = sourced(era);
            LocalDate when = inForce(o, effective);
            EraSchedule.schedule(game, EVENT, when);
            EraSchedule.record(game, EVENT, when, EraSchedule.How.VOTE);
        }
        Delegate.judge(game, today.getYear(), choice(game), o.passed(), false);
        game.getDelegateBook().put(K_RESULT, o.name());
        game.getDelegateBook().put(K_SHARE, String.valueOf(Math.round(share(game) * 100)));
        deliver(messages, result(game, today, o));
    }

    private static LocalDate sourced(EraProfile era) {
        for (EraProfile.Event e : era.events()) {
            if (EVENT.equals(e.id())) {
                return e.effective();
            }
        }
        return LocalDate.of(1891, 9, 1);
    }

    private static void deliver(MessageManager messages, Message m) {
        if (messages != null) {
            messages.deliverMessage(m);
        }
    }

    // ------------------------------------------------------------------------------------------------ the letters

    /** The "why" line of the choice: how the clubs lean and what the secretary's word weighs. */
    public static String whyLine(SaveGame game) {
        List<Position> ps = positions(game);
        int f = forCount(ps);
        String weight = GameFormat.decimal(lobbyWeight(game), 1);
        return LanguageModLoader.format(Meetings.living(game) ? "penalty_vote_why" : "penalty_vote_why_history", f,
                ps.size() - f, weight, LanguageModLoader.getValue(Delegate.standing(game).wordKey()));
    }

    /** The "why" line of the result. */
    public static String resultWhy(SaveGame game) {
        List<Position> ps = positions(game);
        int f = forCount(ps);
        String spoke = LanguageModLoader.getValue(switch (choice(game)) {
            case FOR -> "penalty_vote_spoke_for";
            case AGAINST -> "penalty_vote_spoke_against";
            default -> "penalty_vote_spoke_none";
        });
        String share = game.getDelegateBook().getOrDefault(K_SHARE, String.valueOf(Math.round(share(game) * 100)));
        return LanguageModLoader.format("penalty_vote_result_why", f, ps.size() - f, spoke, share);
    }

    static Message letter(SaveGame game, LocalDate today) {
        StringBuilder text = new StringBuilder(LanguageModLoader.getValue(
                Meetings.living(game) ? "penalty_vote_body" : "penalty_vote_body_history"));
        text.append("\n\n").append(whyLine(game));
        List<Position> ps = positions(game);
        for (int i = 0; i < Math.min(4, ps.size()); i++) {
            Position p = ps.get(i);
            text.append("\n- ").append(p.name()).append(": ").append(LanguageModLoader.getValue(
                    p.forIt() ? "penalty_vote_club_for" : "penalty_vote_club_against"));
            if (!p.why().isEmpty()) {
                text.append(" (").append(p.why()).append(')');
            }
        }
        text.append("\n\n").append(LanguageModLoader.format("penalty_vote_ask", GameFormat.mediumDate(replyBy())));
        Message m = base(today, MSG_LETTER, LanguageModLoader.getValue("penalty_vote_title"), text.toString());
        ReplyMarks.mark(m, replyBy());
        return m;
    }

    static Message result(SaveGame game, LocalDate today, Outcome o) {
        String key = switch (o) {
            case PASSED_EARLY -> "penalty_vote_result_early";
            case PASSED -> "penalty_vote_result_passed";
            case FAILED -> "penalty_vote_result_failed";
            default -> "penalty_vote_result_history";
        };
        String text = LanguageModLoader.getValue(key) + "\n\n" + resultWhy(game);
        Message m = base(today, MSG_RESULT, LanguageModLoader.getValue(key + "_title"), text);
        return m;
    }

    private static Message base(LocalDate today, String type, String title, String text) {
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(type);
        m.setSender("ifab");
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setMessageTime(today.atStartOfDay());
        m.setActionData(EVENT);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
