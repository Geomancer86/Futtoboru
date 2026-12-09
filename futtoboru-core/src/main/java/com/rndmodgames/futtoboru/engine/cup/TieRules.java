package com.rndmodgames.futtoboru.engine.cup;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * C2-10 (COMPETITIONS_V2 2.3, D73): how a cup tie is settled on a date, from the dated {@code ties} blocks of the
 * competition's record ({@code competitions.json}):
 *
 * <pre>
 * "ties": [ { "from": "1888-89", "legs": 1, "tie": ["REPLAY:SWAP", "REPLAY:NEUTRAL*"] },
 *           { "from": "1965-66", "legs": 2, "awayGoalsFrom": "1965-66", "tie": ["AWAY_GOALS", "PLAYOFF_NEUTRAL"] } ]
 * </pre>
 *
 * {@code legs} 1 or 2 (two legs are always decided on aggregate first); {@code tie} the ordered steps tried after
 * normal time ({@link Step}); {@code REPLAY:<venue>} is one replay, {@code REPLAY:<venue>*} replays until decided
 * (capped at {@link #UNLIMITED_REPLAY_CAP}, then lots); {@code AWAY_GOALS} counts only from the block's
 * {@code awayGoalsFrom} season. C2-11: a block may name its {@code rounds} (a two-legged semi-final, a final) and wins
 * for those rounds over the competition's round-less block. Steps exhausted: lots. {@link #LEGACY} is the FA Cup's path before this card (one
 * replay at the other ground, then the {@code replay-decider:} coin), kept for every save whose {@code tieRules} is
 * not {@code dated} (older careers, D73 Q4) and for a competition with no block.
 */
public final class TieRules {

    /** A step of a tie's resolution list. */
    public enum Step {
        /** Thirty more minutes in the match just played. */
        EXTRA_TIME,
        /** Two legs level on aggregate: more goals away wins (from the block's {@code awayGoalsFrom}). */
        AWAY_GOALS,
        /** One more match ({@code venue}); {@code repeat}: again until decided. */
        REPLAY,
        /** One deciding match on a neutral ground. */
        PLAYOFF_NEUTRAL,
        /** The toss of a coin (the {@code replay-decider:} stream). */
        COIN_TOSS,
        /** Drawing lots (the same stream). */
        LOTS,
        /** C2-11: kicks from the penalty mark; placeholder (D30): a seeded lot on the same stream, no shoot-out yet. */
        PENALTIES,
        /** The upper side keeps its place (test matches). */
        UPPER_STAYS,
        /** Both sides hold the trophy (a shield). */
        SHARED
    }

    /** Where a replay is played. */
    public enum Venue {
        /** At the other club's ground (home and away swapped; a neutral ground stays neutral). */
        SWAP,
        /** At the same ground, same home side. */
        SAME,
        /** On a neutral ground. */
        NEUTRAL
    }

    /** One step with its replay details. */
    public static final class Rule {
        public final Step step;
        public final Venue venue;
        public final boolean repeat;

        public Rule(Step step, Venue venue, boolean repeat) {
            this.step = step;
            this.venue = venue;
            this.repeat = repeat;
        }

        @Override
        public String toString() {
            return step == Step.REPLAY ? "REPLAY:" + venue + (repeat ? "*" : "") : step.name();
        }
    }

    /** Placeholder (D30): a "replay until decided" tie goes to lots after this many replays (FA Cup record 5). */
    public static final int UNLIMITED_REPLAY_CAP = 6;

    /** {@link SaveGame#getTieRules()} of a career that reads the dated data. */
    public static final String DATED = "dated";

    /** {@link SaveGame#getTieRules()} of a career that keeps the legacy path (also null). */
    public static final String LEGACY_FLAG = "legacy";

    /** The pre-C2-10 path: one replay with home and away swapped, then the coin. */
    public static final TieRules LEGACY = new TieRules(1, List.of(new Rule(Step.REPLAY, Venue.SWAP, false),
            new Rule(Step.LOTS, null, false)), Integer.MAX_VALUE, true);

    private final int legs;
    private final List<Rule> steps;
    private final int awayGoalsFrom;
    private final boolean legacy;
    /** ER66-09: true when the era settles a lot, coin or penalties step by a real shoot-out ({@code tie.decider}). */
    private final boolean shootout;

    public TieRules(int legs, List<Rule> steps, int awayGoalsFrom, boolean legacy) {
        this(legs, steps, awayGoalsFrom, legacy, false);
    }

    private TieRules(int legs, List<Rule> steps, int awayGoalsFrom, boolean legacy, boolean shootout) {
        this.legs = legs == 2 ? 2 : 1;
        this.steps = Collections.unmodifiableList(new ArrayList<>(steps));
        this.awayGoalsFrom = awayGoalsFrom;
        this.legacy = legacy;
        this.shootout = shootout;
    }

    /**
     * ER66-09: these rules with a lot, coin or penalties step played as kicks from the penalty mark when
     * {@code shootout} (the era's {@code tie.decider} is {@code SHOOTOUT}); this one when nothing changes.
     */
    public TieRules withShootout(boolean shootout) {
        return shootout == this.shootout ? this : new TieRules(legs, steps, awayGoalsFrom, legacy, shootout);
    }

    /** ER66-09: true when a lot, coin or penalties step is a shoot-out. */
    public boolean shootout() {
        return shootout;
    }

    /** Rules from words ({@code "REPLAY:SWAP"}, {@code "EXTRA_TIME"}); unknown words are skipped. */
    public static TieRules of(int legs, int awayGoalsFrom, String... words) {
        List<Rule> list = new ArrayList<>();
        for (String w : words) {
            Rule r = rule(w);
            if (r != null) {
                list.add(r);
            }
        }
        return new TieRules(legs, list, awayGoalsFrom, false);
    }

    public int legs() {
        return legs;
    }

    public List<Rule> steps() {
        return steps;
    }

    /** The first season (start year) away goals count in. */
    public int awayGoalsFrom() {
        return awayGoalsFrom;
    }

    public boolean legacy() {
        return legacy;
    }

    /** True when this save keeps the legacy path whatever the data says. */
    public static boolean legacySave(SaveGame game) {
        return game == null || !DATED.equals(game.getTieRules());
    }

    /**
     * The rules of {@code competition} for the season of {@code date} in {@code game}: {@link #LEGACY} for a legacy
     * save or a competition with no block for that season.
     */
    public static TieRules at(SaveGame game, LocalDate date, String competition) {
        if (legacySave(game)) {
            return LEGACY;
        }
        TieRules t = at(date, competition);
        return t != null ? t : LEGACY;
    }

    /**
     * C2-11: the rules of {@code competition} for the round {@code round} ({@code "3"}, {@code "QF"}, {@code "SF"},
     * {@code "F"}; null: any round) of the season of {@code date} in {@code game}.
     */
    public static TieRules at(SaveGame game, LocalDate date, String competition, String round) {
        if (legacySave(game)) {
            return LEGACY;
        }
        TieRules t = at(date, competition, round);
        return t != null ? t : LEGACY;
    }

    /** The competition's dated block for the season of {@code date}, or null when it has none. */
    public static TieRules at(LocalDate date, String competition) {
        return at(date, competition, null);
    }

    /**
     * C2-11: the competition's dated block for the season of {@code date} and the round {@code round}, or null. A block
     * with {@code rounds} (one round or a range, as stage blocks) wins over a block without for the rounds it names and
     * is skipped for the others (and for a null round); among equals the latest {@code from} wins.
     */
    public static TieRules at(LocalDate date, String competition, String round) {
        if (competition == null) {
            return null;
        }
        JsonValue blocks = blocks(competition);
        if (blocks == null || !blocks.isArray() || blocks.child == null) {
            return null;
        }
        String country = EraRules.competitionScope(competition)[0];
        TieRules t = fromBlocks(blocks, date != null ? SeasonCalendar.startYearOf(date, country) : null, round);
        // ER66-09: the era's decider (a shoot-out from 1970-71 where the cup took it up)
        return t != null ? t.withShootout(PenaltyShootout.inForce(date, competition)) : null;
    }

    /**
     * CONT-09: the block of {@code blocks} (a dated {@code ties} list, the shape above) for the season starting in
     * {@code season} (null: the first block) and the round {@code round}, or null. A continental competition keeps its
     * blocks in its own file ({@code continental/<id>.json}), not in {@code competitions.json}.
     */
    public static TieRules fromBlocks(JsonValue blocks, Integer seasonYear, String round) {
        if (blocks == null || !blocks.isArray() || blocks.child == null) {
            return null;
        }
        boolean undated = seasonYear == null;
        int season = undated ? Integer.MIN_VALUE : seasonYear;
        JsonValue found = null;
        for (JsonValue b = blocks.child; b != null; b = b.next) {
            int start = seasonYear(b.getString("from", null));
            String untilKey = b.getString("until", null);
            int until = untilKey != null ? seasonYear(untilKey) : Integer.MAX_VALUE;
            boolean covers = undated ? found == null : start <= season && season <= until;
            String rounds = b.getString("rounds", null);
            if (rounds != null && !roundIn(round, rounds)) {
                continue;
            }
            if (!covers) {
                continue;
            }
            boolean foundHasRounds = found != null && found.getString("rounds", null) != null;
            if (found == null || (rounds != null && !foundHasRounds)
                    || ((rounds != null) == foundHasRounds && start >= seasonYear(found.getString("from", null)))) {
                found = b;
            }
        }
        if (found == null) {
            return null;
        }
        List<String> words = new ArrayList<>();
        JsonValue tie = found.get("tie");
        for (JsonValue x = tie != null ? tie.child : null; x != null; x = x.next) {
            words.add(x.asString());
        }
        String agf = found.getString("awayGoalsFrom", null);
        return of(found.getInt("legs", 1), agf != null ? seasonYear(agf) : Integer.MAX_VALUE,
                words.toArray(new String[0]));
    }

    /** One step from its data word, or null when unreadable. */
    static Rule rule(String word) {
        if (word == null) {
            return null;
        }
        String w = word.trim().toUpperCase(Locale.ROOT);
        boolean repeat = w.endsWith("*");
        if (repeat) {
            w = w.substring(0, w.length() - 1);
        }
        String venue = null;
        int colon = w.indexOf(':');
        if (colon >= 0) {
            venue = w.substring(colon + 1);
            w = w.substring(0, colon);
        }
        try {
            Step step = Step.valueOf(w);
            if (step != Step.REPLAY) {
                return new Rule(step, step == Step.PLAYOFF_NEUTRAL ? Venue.NEUTRAL : null, false);
            }
            return new Rule(step, venue != null ? Venue.valueOf(venue) : Venue.SWAP, repeat);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * C2-11: the order of a round token: {@code Q1..} first, then numbered rounds, then {@code QF}, {@code SF},
     * {@code F}; -1 when unreadable.
     */
    static int roundOrder(String token) {
        if (token == null) {
            return -1;
        }
        String t = token.trim().toUpperCase(Locale.ROOT);
        switch (t) {
        case "QF":
            return 10_000;
        case "SF":
            return 10_001;
        case "F":
            return 10_002;
        case "G":
            return 500; // C2-12: a groups stage, after any qualifying round and before the first round proper
        default:
            break;
        }
        try {
            return t.startsWith("Q") ? Integer.parseInt(t.substring(1)) : 1_000 + Integer.parseInt(t);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** C2-11: round {@code round} of a bracket whose last round is {@code lastRound} as a token (F, SF, QF, else n). */
    public static String roundToken(int round, int lastRound) {
        int back = lastRound - round;
        return back == 0 ? "F" : back == 1 ? "SF" : back == 2 ? "QF" : String.valueOf(round);
    }

    /** C2-11: true when {@code round} is in {@code rounds} (one token or a range {@code a-b}); false for a null round. */
    static boolean roundIn(String round, String rounds) {
        int r = roundOrder(round);
        if (r < 0 || rounds == null) {
            return false;
        }
        int dash = rounds.indexOf('-');
        int lo = roundOrder(dash >= 0 ? rounds.substring(0, dash) : rounds);
        int hi = dash >= 0 ? roundOrder(rounds.substring(dash + 1)) : lo;
        return lo >= 0 && hi >= 0 && lo <= r && r <= hi;
    }

    static int seasonYear(String key) {
        if (key == null || key.length() < 4) {
            return Integer.MAX_VALUE;
        }
        try {
            return Integer.parseInt(key.substring(0, 4));
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
    }

    @Override
    public String toString() {
        return (legacy ? "legacy " : "") + legs + " leg(s) " + steps + (shootout ? " shoot-out" : "");
    }

    // ------------------------------------------------------------------------------------------------ data

    /** Test hook: a competition's {@code ties} blocks, over the data. */
    static volatile Map<String, JsonValue> testBlocks;

    /** Test hook: sets the {@code ties} blocks of one competition from JSON text (null clears every hook). */
    public static void testBlocks(String competition, String json) {
        if (json == null) {
            testBlocks = null;
            return;
        }
        Map<String, JsonValue> m = testBlocks != null ? new HashMap<>(testBlocks) : new HashMap<>();
        m.put(competition, new JsonReader().parse(json));
        testBlocks = m;
    }

    private static JsonValue blocks(String competition) {
        Map<String, JsonValue> forTest = testBlocks;
        if (forTest != null && forTest.containsKey(competition)) {
            return forTest.get(competition);
        }
        DatabaseLoader loader = DatabaseLoader.getInstance();
        GameData data = loader != null ? loader.getGameData() : null;
        if (data != null) {
            DataRecord c = data.get(GameData.COMPETITION, competition);
            if (c != null) {
                return c.raw("ties");
            }
        }
        return null;
    }
}
