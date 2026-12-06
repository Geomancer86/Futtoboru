package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.club.ClubStature;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * GB-2 (GOVERNING_BODIES 4.1, WORLD_SETTINGS 9, D61 Q-3, D64): the Football League management committee, the second
 * rung of the governing-body career beside the GB-1 delegate seat ({@link Delegate}). Fourteen days before the League
 * AGM a secretary of a League club whose Standing reaches {@link #THRESHOLD} is asked to stand; at the AGM every seat
 * is elected by Standing plus the club's record, and AI secretaries stand by the same rule (D31: their Standing is
 * their club's stature). A sitting member stands again each year; losing, or three seasons with all five judged
 * values low, drops him one rung back to the delegate's seat (D64-6). At most two offices at once, one per route
 * (D64-7). Once elected he gets a committee question in the autumn, winter and spring as a letter with two or three
 * answers; each answer moves the judged values (Safety, Spectacle, Solvency, Fairness, Standing). The questions are
 * matters of the committee, not dated laws, so they count in every setting; in Historical the seat's votes on dated
 * laws stay ceremonial (D63-1, the minutes of {@link Delegate}). Sandbox has no seats. Every number is a placeholder
 * (D30). No draws.
 * <p>
 * All of it lives in {@link SaveGame#getDelegateBook()} (keys {@code office ...}, {@code committee ...},
 * {@code question ...}, {@code index ...}), so the save format does not change.
 */
public final class Committee {

    public static final String BODY = "football-league";
    public static final String OFFICE = "committee";
    public static final String MSG_INVITE = "COMMITTEE_INVITE";
    public static final String MSG_RESULT = "COMMITTEE_RESULT";
    public static final String MSG_QUESTION = "COMMITTEE_QUESTION";

    /** Standing that earns the invitation to stand (placeholder, D30). */
    static final int THRESHOLD = 55;
    /** The Standing that earns the invitation to stand. */
    public static int threshold() {
        return THRESHOLD;
    }

    /** Seats on the committee when the body's {@code offices} gives none (placeholder, D30). */
    static final int SEATS = 6;
    /** Club stature an AI secretary needs to stand (placeholder, D30: a club with no stature yet reads 40). */
    static final double AI_LINE = 40;
    /** Weight of Standing and of the club's record in the election (placeholder, D30). */
    static final double W_STANDING = 0.6;
    static final double W_RECORD = 0.4;
    /** Standing on first election (placeholder, D30). */
    static final int ELECTED = 5;
    /** The most offices one man holds (D64-7). */
    public static final int MAX_OFFICES = 2;
    /** A judged value at or under this many stars is low; three low seasons lose the seat (WORLD_SETTINGS 9). */
    static final int LOW_STARS = 2;
    static final int LOW_SEASONS = 3;
    /** Days before the AGM the invitation comes, and days a question waits for an answer (placeholder, D30). */
    static final int LETTER_DAYS = 14;
    static final int REPLY_DAYS = 21;
    /** Start of every judged value (placeholder, D30). */
    static final int INDEX_START = 50;

    /** The five judged values (WORLD_SETTINGS 9). Standing is the delegate's Standing. */
    public enum Index {
        SAFETY, SPECTACLE, SOLVENCY, FAIRNESS, STANDING;

        public String key() {
            return "gb_index_" + name().toLowerCase(Locale.ROOT);
        }
    }

    /** One answer to a question and what it moves (Safety, Spectacle, Solvency, Fairness, Standing). */
    public record Option(String id, int[] moves) {
        public String labelKey(String questionId) {
            return "committee_q_" + questionId + "_" + id;
        }
    }

    /** One committee question: its id, the day it comes and its answers. */
    public record Question(String id, int month, int day, List<Option> options) {
    }

    /** A candidate at the AGM: who, the Standing and record that count, the score. */
    public record Candidate(String id, Club club, boolean player, int standing, double record, double score) {
    }

    /** A judged value: points and words + 1-5 stars (D46). */
    public record Reading(Index index, int points, int stars) {
        public String wordKey() {
            return "gb_index_word_" + stars;
        }

        public PerceptionStars.Rating rating() {
            return new PerceptionStars.Rating(true, stars * 2, stars * 2);
        }
    }

    /** The letter's question: the question, the season, the club it concerns. */
    public record Asked(Question question, int season, Club club) {
    }

    private static Option opt(String id, int safety, int spectacle, int solvency, int fairness, int standing) {
        return new Option(id, new int[] { safety, spectacle, solvency, fairness, standing });
    }

    /** The questions of a season, in date order (placeholder moves, D30). */
    public static final List<Question> QUESTIONS = List.of(
            new Question("fixture", 10, 20, List.of(
                    opt("play", 0, -2, 0, 6, 2),
                    opt("rearrange", 0, 4, 1, -4, 0),
                    opt("award", 0, -3, -3, 4, -2))),
            new Question("levy", 12, 15, List.of(
                    opt("time", 0, 0, 6, -3, 0),
                    opt("fine", 0, 0, -4, 4, 1),
                    opt("suspend", 0, -2, -8, 6, -2))),
            new Question("ineligible", 2, 10, List.of(
                    opt("replay", 0, 2, -2, 6, 0),
                    opt("fine", 0, 0, 2, -2, 1),
                    opt("points", 0, -1, 0, 8, -3))),
            new Question("crowd", 3, 20, List.of(
                    opt("barriers", 8, 0, -4, 0, 0),
                    opt("warn", 2, 0, 0, 0, 1),
                    opt("close", 6, -3, -3, 0, -1))));

    private Committee() {
    }

    // ------------------------------------------------------------------------------------------------ offices

    private static String officeKey(String bodyId, String officeId) {
        return "office " + bodyId + " " + officeId;
    }

    /** The offices held, as "bodyId officeId" (the GB-1 delegate seat is the club's, not an office). */
    public static List<String> offices(SaveGame game) {
        List<String> out = new ArrayList<>();
        if (game == null) {
            return out;
        }
        for (String k : game.getDelegateBook().keySet()) {
            if (k.startsWith("office ")) {
                out.add(k.substring("office ".length()));
            }
        }
        out.sort(null);
        return out;
    }

    /** The season he took an office, or null when he does not hold it. */
    public static Integer since(SaveGame game, String bodyId, String officeId) {
        String v = game == null ? null : game.getDelegateBook().get(officeKey(bodyId, officeId));
        try {
            return v == null ? null : Integer.valueOf(v);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /** True when the secretary sits on the League management committee. */
    public static boolean seated(SaveGame game) {
        return since(game, BODY, OFFICE) != null;
    }

    /** The route of a body's offices: "league" or "association" (D64-7: one office per route). */
    static String route(String bodyId) {
        return bodyId != null && bodyId.endsWith("league") ? "league" : "association";
    }

    /** True when the office cap allows one more office at {@code bodyId}: under two, and none on the same route. */
    public static boolean mayTake(SaveGame game, String bodyId) {
        List<String> held = offices(game);
        if (held.size() >= MAX_OFFICES) {
            return false;
        }
        for (String o : held) {
            if (route(o.substring(0, o.indexOf(' '))).equals(route(bodyId))) {
                return false;
            }
        }
        return true;
    }

    private static void take(SaveGame game, int season) {
        game.getDelegateBook().put(officeKey(BODY, OFFICE), String.valueOf(season));
    }

    /** Drops the committee seat: one rung down, back to the delegate's seat; Standing stays (D64-6). */
    static void drop(SaveGame game, int year, String why) {
        game.getDelegateBook().remove(officeKey(BODY, OFFICE));
        game.getDelegateBook().put("committee " + year + " dropped", why);
        game.getDelegateBook().remove("committee low");
    }

    private static boolean active(SaveGame game) {
        return game != null && WorldOptions.worldMode(game) != WorldMode.SANDBOX;
    }

    // ------------------------------------------------------------------------------------------------ judged values

    /** A judged value now. */
    public static Reading reading(SaveGame game, Index index) {
        int p;
        if (index == Index.STANDING) {
            p = Delegate.standing(game).points();
        } else {
            String v = game == null ? null : game.getDelegateBook().get("index " + index.name().toLowerCase(Locale.ROOT));
            p = v == null ? INDEX_START : Integer.parseInt(v);
        }
        return new Reading(index, p, PressureLedger.stars(p / 100.0));
    }

    private static void move(SaveGame game, Index index, int delta) {
        if (delta == 0) {
            return;
        }
        if (index == Index.STANDING) {
            Delegate.adjust(game, delta);
            return;
        }
        int p = Math.max(0, Math.min(100, reading(game, index).points() + delta));
        game.getDelegateBook().put("index " + index.name().toLowerCase(Locale.ROOT), String.valueOf(p));
    }

    private static boolean allLow(SaveGame game) {
        for (Index i : Index.values()) {
            if (reading(game, i).stars() > LOW_STARS) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------------------------------------ the election

    /** The League body, or null when the data has none. */
    static Body body(LivingHistoryData data) {
        return data == null ? null : data.body(BODY);
    }

    /** Seats on the committee: the body's {@code committee} office when it gives a number, else {@link #SEATS}. */
    static int seats(Body body) {
        for (LivingHistoryData.Office o : body.offices()) {
            if (OFFICE.equals(o.id()) && o.seats() > 0) {
                return o.seats();
            }
        }
        return SEATS;
    }

    /** True when the player was asked to stand at the AGM of {@code year} and said yes. */
    public static boolean standing(SaveGame game, int year) {
        return "yes".equals(game.getDelegateBook().get("committee stand " + year));
    }

    /** Records the player's answer to the invitation (before the AGM). */
    public static boolean stand(SaveGame game, int year, boolean yes) {
        if (game == null || game.getDelegateBook().containsKey("committee stand " + year)) {
            return false;
        }
        game.getDelegateBook().put("committee stand " + year, yes ? "yes" : "no");
        return true;
    }

    /** True once the invitation of {@code year} is answered. */
    public static boolean answeredInvite(SaveGame game, int year) {
        return game.getDelegateBook().containsKey("committee stand " + year);
    }

    /** The record that counts: 1 for the top of the last table, 0 for its foot, a half when unknown. */
    static double record(Stances.ClubState s) {
        if (s == null || s.position() <= 0 || s.tableSize() <= 1) {
            return 0.5;
        }
        return 1.0 - (s.position() - 1) / (double) (s.tableSize() - 1);
    }

    /**
     * The candidates at the AGM of {@code year}, best first: every League club's AI secretary whose club stature reaches
     * {@link #AI_LINE}, and the player when he answered yes or sits already (he stands again each year).
     */
    public static List<Candidate> candidates(SaveGame game, LivingHistoryData data, int year) {
        List<Candidate> out = new ArrayList<>();
        Body body = body(data);
        if (body == null || !active(game) || !body.meets()) {
            return out;
        }
        LocalDate meeting = body.meeting(year);
        Map<Long, Stances.ClubState> states = Stances.states(game, meeting);
        Club mine = game.getCurrentClub();
        for (Club c : Meetings.clubsOf(game, body, meeting)) {
            boolean player = mine != null && mine.getId() != null && mine.getId().equals(c.getId());
            double rec = record(states.get(c.getId()));
            int st;
            if (player) {
                if (!standing(game, year) && !seated(game)) {
                    continue;
                }
                st = Delegate.standing(game).points();
            } else {
                double stature = ClubStature.points(c);
                if (stature < AI_LINE) {
                    continue;
                }
                st = (int) Math.round(stature);
            }
            double score = W_STANDING * st / 100.0 + W_RECORD * rec;
            out.add(new Candidate("club:" + c.getId(), c, player, st, rec, score));
        }
        out.sort(Comparator.comparingDouble(Candidate::score).reversed().thenComparing(Candidate::id));
        return out;
    }

    /**
     * Holds the election at the AGM of {@code year}: the low-values rule first, then the best {@link #seats} candidates
     * sit. Records the committee and the player's result.
     *
     * @return the player's result ("elected", "re-elected", "defeated", "dropped") or null when he did not stand
     */
    public static String elect(SaveGame game, LivingHistoryData data, int year) {
        Body body = body(data);
        if (body == null || !active(game) || game.getDelegateBook().containsKey("committee " + year)) {
            return null;
        }
        boolean sat = seated(game);
        if (sat) {
            int low = allLow(game) ? Integer.parseInt(game.getDelegateBook().getOrDefault("committee low", "0")) + 1 : 0;
            if (low >= LOW_SEASONS) {
                drop(game, year, "low");
                game.getDelegateBook().put("committee " + year + " player", "dropped");
                sat = false;
            } else {
                game.getDelegateBook().put("committee low", String.valueOf(low));
            }
        }
        List<Candidate> cands = candidates(game, data, year);
        int n = Math.min(seats(body), cands.size());
        StringBuilder ids = new StringBuilder();
        boolean playerStood = false;
        boolean playerWon = false;
        for (int i = 0; i < cands.size(); i++) {
            Candidate c = cands.get(i);
            if (i < n) {
                ids.append(ids.length() == 0 ? "" : ",").append(c.club().getId());
            }
            if (c.player()) {
                playerStood = true;
                playerWon = i < n;
            }
        }
        game.getDelegateBook().put("committee " + year, ids.toString());
        if (!playerStood) {
            return game.getDelegateBook().get("committee " + year + " player");
        }
        String result;
        if (playerWon && !mayTake(game, BODY) && !sat) {
            result = "defeated"; // the cap: he may not take a third office or a second on the League route
        } else if (playerWon) {
            result = sat ? "re-elected" : "elected";
            if (!sat) {
                take(game, year);
                Delegate.adjust(game, ELECTED);
            }
        } else {
            result = "defeated";
            if (sat) {
                drop(game, year, "defeated");
            }
        }
        game.getDelegateBook().put("committee " + year + " player", result);
        return result;
    }

    /** The clubs elected at the AGM of {@code year} (empty before it). */
    public static List<Long> members(SaveGame game, int year) {
        List<Long> out = new ArrayList<>();
        String v = game == null ? null : game.getDelegateBook().get("committee " + year);
        if (v == null || v.isEmpty()) {
            return out;
        }
        for (String s : v.split(",")) {
            out.add(Long.valueOf(s.trim()));
        }
        return out;
    }

    /** The latest AGM year with a recorded committee, at or before {@code year}, or 0. */
    public static int lastElection(SaveGame game, int year) {
        for (int y = year; y > year - 5; y--) {
            if (game.getDelegateBook().containsKey("committee " + y)) {
                return y;
            }
        }
        return 0;
    }

    // ------------------------------------------------------------------------------------------------ questions

    /** The season (its first year) a day belongs to: July onward starts a season. */
    static int season(LocalDate d) {
        return SeasonWindow.yearOf(d, java.time.Month.JULY); // ARG-PLAY-2
    }

    public static Question question(String id) {
        for (Question q : QUESTIONS) {
            if (q.id().equals(id)) {
                return q;
            }
        }
        return null;
    }

    /** The League club a question concerns: one of the other member clubs, the same for a season (no draw). */
    static Club subject(SaveGame game, LivingHistoryData data, int season, int qIndex) {
        Body body = body(data);
        if (body == null) {
            return null;
        }
        Club mine = game.getCurrentClub();
        List<Club> clubs = new ArrayList<>();
        for (Club c : Meetings.clubsOf(game, body, SeasonWindow.leagueMonthsStart(season))) {
            if (mine == null || !c.getId().equals(mine.getId())) {
                clubs.add(c);
            }
        }
        if (clubs.isEmpty()) {
            return null;
        }
        clubs.sort(Comparator.comparing(Club::getId));
        return clubs.get(Math.floorMod(season * 7 + qIndex * 3, clubs.size()));
    }

    /** The answer given to a question, or null. */
    public static String answer(SaveGame game, int season, String questionId) {
        return game.getDelegateBook().get("answer " + season + " " + questionId);
    }

    /**
     * Answers a question once: the answer's moves land on the judged values at once.
     *
     * @return true when it was answered now
     */
    public static boolean answer(SaveGame game, int season, String questionId, String optionId) {
        Question q = question(questionId);
        if (game == null || q == null || answer(game, season, questionId) != null || !seated(game)) {
            return false;
        }
        for (Option o : q.options()) {
            if (o.id().equals(optionId)) {
                game.getDelegateBook().put("answer " + season + " " + questionId, optionId);
                Index[] idx = Index.values();
                for (int i = 0; i < idx.length; i++) {
                    move(game, idx[i], o.moves()[i]);
                }
                return true;
            }
        }
        return false;
    }

    /** The question a letter carries (action data "questionId|season|clubId"), or null. */
    public static Asked ofLetter(SaveGame game, Message letter) {
        if (game == null || letter == null || !MSG_QUESTION.equals(letter.getMessageType())
                || !(letter.getActionData() instanceof String s)) {
            return null;
        }
        String[] p = s.split("\\|");
        if (p.length < 3 || question(p[0]) == null) {
            return null;
        }
        try {
            Club club = null;
            long id = Long.parseLong(p[2]);
            for (Club c : game.getAllClubs()) {
                if (c != null && c.getId() != null && c.getId() == id) {
                    club = c;
                    break;
                }
            }
            return new Asked(question(p[0]), Integer.parseInt(p[1]), club);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /** The invitation's AGM year (action data), or null. */
    public static Integer inviteYear(Message letter) {
        if (letter == null || !MSG_INVITE.equals(letter.getMessageType())
                || !(letter.getActionData() instanceof String s)) {
            return null;
        }
        try {
            return Integer.valueOf(s);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /** True once a committee letter needs nothing more (ReplyMarks). */
    public static boolean answered(SaveGame game, Message letter) {
        Integer y = inviteYear(letter);
        if (y != null) {
            return answeredInvite(game, y);
        }
        Asked a = ofLetter(game, letter);
        return a == null || answer(game, a.season(), a.question().id()) != null || !seated(game);
    }

    /** "Fairness +6, Spectacle -2": what an answer moves, in words. */
    public static String movesText(Option o) {
        StringBuilder sb = new StringBuilder();
        Index[] idx = Index.values();
        for (int i = 0; i < idx.length; i++) {
            int m = o.moves()[i];
            if (m != 0) {
                sb.append(sb.length() == 0 ? "" : ", ").append(LanguageModLoader.getValue(idx[i].key())).append(' ')
                        .append(m > 0 ? "+" : "").append(m);
            }
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------------------------------------ the day

    /** The daily hook with the loaded bodies. */
    public static List<Message> daily(SaveGame game, LocalDate today, MessageManager messages) {
        return daily(game, today, messages, Meetings.data());
    }

    /**
     * The invitation fourteen days before the AGM, the election on the AGM day (with its result letter), and the
     * committee questions on their days while he sits. Returns the letters sent.
     */
    public static List<Message> daily(SaveGame game, LocalDate today, MessageManager messages,
            LivingHistoryData data) {
        List<Message> sent = new ArrayList<>();
        Body body = body(data);
        if (!active(game) || today == null || game.getCurrentClub() == null || body == null || !body.meets()) {
            return sent;
        }
        LocalDate ahead = today.plusDays(LETTER_DAYS);
        int year = ahead.getYear();
        if (ahead.equals(body.meeting(year)) && !seated(game) && mayTake(game, BODY)
                && Delegate.standing(game).points() >= THRESHOLD && Delegate.seatClub(game, body, ahead) != null
                && !game.getDelegateBook().containsKey("committee invite " + year)) {
            game.getDelegateBook().put("committee invite " + year, "sent");
            Message m = letter(MSG_INVITE, LanguageModLoader.format("committee_invite_title", body.name()),
                    LanguageModLoader.format("committee_invite_text", body.name(), GameFormat.mediumDate(ahead),
                            THRESHOLD),
                    String.valueOf(year), today);
            ReplyMarks.mark(m, ahead.minusDays(1));
            deliver(messages, m, sent);
        }
        if (today.equals(body.meeting(today.getYear())) && !today.isBefore(body.from())) {
            String result = elect(game, data, today.getYear());
            if (result != null) {
                String resultKey = "committee_result_" + result.replace('-', '_');
                deliver(messages, letter(MSG_RESULT, LanguageModLoader.format("committee_result_title", body.name()),
                        LanguageModLoader.format(resultKey, body.name()),
                        String.valueOf(today.getYear()), today), sent);
            }
        }
        if (seated(game)) {
            for (int i = 0; i < QUESTIONS.size(); i++) {
                Question q = QUESTIONS.get(i);
                int season = season(today);
                if (today.getMonthValue() == q.month() && today.getDayOfMonth() == q.day()
                        && !game.getDelegateBook().containsKey("question " + season + " " + q.id())) {
                    Club club = subject(game, data, season, i);
                    if (club == null) {
                        continue;
                    }
                    game.getDelegateBook().put("question " + season + " " + q.id(), "sent");
                    String prefix = "committee_q_" + q.id();
                    Message m = letter(MSG_QUESTION, LanguageModLoader.getValue(prefix + "_title"),
                            LanguageModLoader.format(prefix + "_text", club.getName()) + "\n\n"
                                    + LanguageModLoader.getValue(ceremonialNote(game)),
                            q.id() + "|" + season + "|" + club.getId(), today);
                    ReplyMarks.mark(m, today.plusDays(REPLY_DAYS));
                    deliver(messages, m, sent);
                }
            }
        }
        return sent;
    }

    private static String ceremonialNote(SaveGame game) {
        return Delegate.ceremonial(game) ? "committee_q_ask_historical" : "committee_q_ask";
    }

    private static void deliver(MessageManager messages, Message m, List<Message> sent) {
        if (messages != null) {
            messages.deliverMessage(m);
        }
        sent.add(m);
    }

    private static Message letter(String type, String title, String text, String data, LocalDate today) {
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(type);
        m.setSender(BODY);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setMessageTime(today.atStartOfDay());
        m.setActionData(data);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
