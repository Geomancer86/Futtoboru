package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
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
 * GB-3 shares the machinery: the per-seat logic lives in {@link Seat} ({@link #LEAGUE} here, {@link Council#FA}), and
 * this class keeps the man's offices, the cap, the five judged values every seat moves, and GB-2's static API.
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

    /** One question: its id, the day it comes and its answers. */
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

    static Option opt(String id, int safety, int spectacle, int solvency, int fairness, int standing) {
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

    /** GB-2's seat: the Football League management committee (the saved keys of GB-2 unchanged). */
    public static final Seat LEAGUE = new Seat(BODY, OFFICE, "committee", "", g -> THRESHOLD, SEATS, AI_LINE,
            QUESTIONS);

    private Committee() {
    }

    // ------------------------------------------------------------------------------------------------ offices

    static String officeKey(String bodyId, String officeId) {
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
        return LEAGUE.seated(game);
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

    /** Drops the committee seat: one rung down, back to the delegate's seat; Standing stays (D64-6). */
    static void drop(SaveGame game, int year, String why) {
        LEAGUE.drop(game, year, why);
    }

    /** Sandbox has no seats. */
    static boolean active(SaveGame game) {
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

    static void move(SaveGame game, Index index, int delta) {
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

    static boolean allLow(SaveGame game) {
        for (Index i : Index.values()) {
            if (reading(game, i).stars() > LOW_STARS) {
                return false;
            }
        }
        return true;
    }

    /** The record that counts: 1 for the top of the last table, 0 for its foot, a half when unknown. */
    static double record(Stances.ClubState s) {
        if (s == null || s.position() <= 0 || s.tableSize() <= 1) {
            return 0.5;
        }
        return 1.0 - (s.position() - 1) / (double) (s.tableSize() - 1);
    }

    /** The season (its first year) a day belongs to: July onward starts a season. */
    static int season(LocalDate d) {
        return SeasonWindow.yearOf(d, java.time.Month.JULY); // ARG-PLAY-2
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

    // ------------------------------------------------------------------------------------------------ GB-2's API

    /** True when the player was asked to stand at the AGM of {@code year} and said yes. */
    public static boolean standing(SaveGame game, int year) {
        return LEAGUE.standing(game, year);
    }

    /** Records the player's answer to the invitation (before the AGM). */
    public static boolean stand(SaveGame game, int year, boolean yes) {
        return LEAGUE.stand(game, year, yes);
    }

    public static boolean answeredInvite(SaveGame game, int year) {
        return LEAGUE.answeredInvite(game, year);
    }

    public static List<Candidate> candidates(SaveGame game, LivingHistoryData data, int year) {
        return LEAGUE.candidates(game, data, year);
    }

    public static String elect(SaveGame game, LivingHistoryData data, int year) {
        return LEAGUE.elect(game, data, year);
    }

    public static List<Long> members(SaveGame game, int year) {
        return LEAGUE.members(game, year);
    }

    public static int lastElection(SaveGame game, int year) {
        return LEAGUE.lastElection(game, year);
    }

    /**
     * QOL-DESK: the middle answer of a question (of three, the second), the one a delegate or the committee gives in
     * the secretary's place.
     */
    public static Option middle(Question q) {
        return q == null || q.options().isEmpty() ? null : q.options().get((q.options().size() - 1) / 2);
    }

    public static Question question(String id) {
        return LEAGUE.question(id);
    }

    public static String answer(SaveGame game, int season, String questionId) {
        return LEAGUE.answer(game, season, questionId);
    }

    public static boolean answer(SaveGame game, int season, String questionId, String optionId) {
        return LEAGUE.answer(game, season, questionId, optionId);
    }

    public static Asked ofLetter(SaveGame game, Message letter) {
        return LEAGUE.ofLetter(game, letter);
    }

    public static Integer inviteYear(Message letter) {
        return LEAGUE.inviteYear(letter);
    }

    public static boolean answered(SaveGame game, Message letter) {
        return LEAGUE.answered(game, letter);
    }

    /** The daily hook with the loaded bodies. */
    public static List<Message> daily(SaveGame game, LocalDate today, MessageManager messages) {
        return daily(game, today, messages, Meetings.data());
    }

    public static List<Message> daily(SaveGame game, LocalDate today, MessageManager messages,
            LivingHistoryData data) {
        return LEAGUE.daily(game, today, messages, data);
    }
}
