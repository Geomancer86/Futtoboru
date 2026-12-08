package com.rndmodgames.futtoboru.engine.simulation;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import com.rndmodgames.futtoboru.engine.era.EraRules;

/**
 * CAL65-FIX (D78): the post-war scoring level of both engines (the instant result here, the ECS engine through
 * {@link #ecsTuning} in {@code EcsMatchEngineAdapter}). Both engines are tuned on 1888-89 (CAL-00, E-20:
 * 4.45 goals a game); the League after 1946 scored far less, and the 1965-66 squads played 4.7-5.1 goals a game on the
 * 1888 numbers (instant; ECS 3.7-4.1 in England) against the real 2.95-3.15 (England, four divisions) and 3.7 (Scotland). From the first post-war season
 * a match's goal expectation and the home side's edge are scaled here; before it the factors are exactly 1, so every
 * match of 1888-1939 is draw for draw the same. Every club, the player's and the AI's, plays by the same numbers.
 * CAL-65d (D80): the instant result's knobs (goals, home edge, strength exponent, draw pull) are dated rows per
 * country and competition in {@link #RESOURCE}. Numbers are placeholders (D30), measured by {@code Cal65AdvisoryTest}
 * against the real 1965 bands (the docs/data results files, read by that test only, D17).
 */
public final class EraScoring {

    /** DC-04b: the first post-war League season starts on {@code league.postwarFrom} (era baseline, 1946-07-01). */
    static LocalDate postwarFrom() {
        return com.rndmodgames.futtoboru.engine.era.EraRules.dateParam(null, null, "league.postwarFrom");
    }

    /**
     * CAL-65d (D78, D80): the instant result's scoring level per date, country and competition, read from
     * {@code gamedata/core/engine/scoring.json} (no country or competition literal here). Every row is dated
     * ({@code from}); the rows that hold on the day are laid one over the other, the general ones first, then the home
     * club's country, then the match's competition, each setting only the knobs it names. No row before 1946: every
     * factor is exactly 1 and every 1888-1939 match is draw for draw the same.
     */
    public static final String RESOURCE = "gamedata/core/engine/scoring.json";

    /**
     * placeholder (D30): the ECS engine's cover man (second defender) after 1946, metres goal-side of the ball (CAL-E's
     * floor {@code ai.coverBehindMinM} is 4.0 from 1897): the post-war back line covers tighter. Real 1965-66 England:
     * 2.95-3.15 goals a game, draws 22-28% (Cal65AdvisoryTest).
     */
    static final double POSTWAR_ECS_COVER_M = 2.8;
    /** placeholder (D30): as {@link #POSTWAR_ECS_COVER_M} in Scotland (real 1965-66: 3.7 goals a game). */
    static final double POSTWAR_ECS_COVER_M_SCOTLAND = 3.5;
    /**
     * CAL65-FIXb placeholder (D30): the worst keeper's dive reach after 1946, metres (engine/ticks.json: 0.22). The cover
     * floor stops taking goals off below 2.8 m and the dry roll drag barely moves them (1.4 against the clock's 2.1: under
     * 0.05 goals), so the post-war keeper, gloved and trained, reaches further: England's four divisions 3.33-3.66 to
     * 2.9-3.2 goals a game with {@link #POSTWAR_ECS_DIVE_REACH_MAX_M} (real 1965-66: 2.95-3.15, Cal65AdvisoryTest).
     */
    static final double POSTWAR_ECS_DIVE_REACH_MIN_M = 0.40;
    /** CAL65-FIXb placeholder (D30): the best keeper's dive reach after 1946, metres (engine/ticks.json: 0.45). */
    static final double POSTWAR_ECS_DIVE_REACH_MAX_M = 0.62;
    /**
     * CAL65-FIXb placeholder (D30): the away side's noise gain after 1946 (engine/ticks.json: 0.45; higher, the away side
     * plays the ball worse). The better keepers took the home edge down with the goals (Division 4 home wins 49.5 %);
     * at 0.6 England's home wins sit at 48-55 % and the home goal share at 0.60-0.64 (real 1965-66: 52-55 %, 0.60-0.63).
     */
    static final double POSTWAR_ECS_AWAY_NOISE = 0.6;
    /**
     * CAL65-FIXb placeholder (D30): Scotland's away noise gain after 1946: its home goal share ran about +0.04 over the real
     * 0.57-0.59 at the clock's 0.45. Scotland keeps the clock's keeper (its goals sit at the real 3.7 already).
     */
    static final double POSTWAR_ECS_AWAY_NOISE_SCOTLAND = 0.4;

    private EraScoring() {
    }

    /**
     * The ECS engine's post-war tuning for a match on {@code date} at a club of {@code homeCountry} (paths of
     * {@code PhysicsParams#withTuning}); empty before 1946 (or with no date), so 1888-1939 play bit for bit the same.
     * The adapter lays it over the clock's calibration (engine/ticks.json sets its own keeper and noise values), so these
     * win after 1946.
     */
    public static Map<String, Double> ecsTuning(LocalDate date, String homeCountry) {
        if (!postwar(date)) {
            return Map.of();
        }
        if ("scotland".equals(homeCountry)) {
            return Map.of("ai.coverBehindMinM", POSTWAR_ECS_COVER_M_SCOTLAND,
                    "action.awayNoiseGain", POSTWAR_ECS_AWAY_NOISE_SCOTLAND);
        }
        return Map.of("ai.coverBehindMinM", POSTWAR_ECS_COVER_M,
                "action.diveReachMinM", POSTWAR_ECS_DIVE_REACH_MIN_M,
                "action.diveReachMaxM", POSTWAR_ECS_DIVE_REACH_MAX_M,
                "action.awayNoiseGain", POSTWAR_ECS_AWAY_NOISE);
    }

    /** The day is after the war (a null day is 1888-89). */
    static boolean postwar(LocalDate date) {
        return date != null && !date.isBefore(postwarFrom());
    }

    private static LocalDate dayOf(MatchFixture fixture) {
        return fixture.kickOff() != null ? fixture.kickOff().toLocalDate() : null;
    }

    /** The goal factor of the fixture's day, home country and competition (exactly 1 before 1946). */
    public static double goals(MatchFixture fixture) {
        return level(fixture).goals;
    }

    /** The goal factor on {@code date} at a club of {@code homeCountry} in {@code competition} (1 before 1946). */
    static double goals(LocalDate date, String homeCountry, String competition) {
        return level(date, homeCountry, competition).goals;
    }

    /** The strength exponent: {@code base} before 1946, the data's after (when a row sets one). */
    public static double strengthExponent(MatchFixture fixture, double base) {
        double v = level(fixture).strengthExponent;
        return Double.isNaN(v) ? base : v;
    }

    /** The home side's multiplier: {@code base} before 1946, the data's after (when a row sets one). */
    public static double homeAdvantage(MatchFixture fixture, double base) {
        double v = level(fixture).homeAdvantage;
        return Double.isNaN(v) ? base : v;
    }

    /**
     * CAL-65d: the draw pull of the fixture's day (0 before 1946): in a later part of the match the side ahead scores
     * at {@code 1 - pull} of its mean and the side behind at {@code 1 + pull} (more equalisers, more draws; a negative
     * pull the other way). No new draw is taken, so a pull of 0 leaves every match bit for bit the same.
     */
    public static double drawPull(MatchFixture fixture) {
        return level(fixture).drawPull;
    }

    /** The knobs of one match; NaN: the engine's own value. */
    record Level(double goals, double homeAdvantage, double strengthExponent, double drawPull) {
        static final Level NONE = new Level(1.0, Double.NaN, Double.NaN, 0.0);
    }

    /** One dated row of scoring.json; NaN for a knob it does not set. */
    record Row(LocalDate from, String country, String competition, double goals, double homeAdvantage,
            double strengthExponent, double drawPull) {
    }

    private static volatile List<Row> rows;

    static Level level(MatchFixture fixture) {
        return level(dayOf(fixture), EraRules.countryOf(fixture.home()), fixture.competition());
    }

    static Level level(LocalDate date, String homeCountry, String competition) {
        return level(rows(), date, homeCountry, competition);
    }

    /** The knobs {@code rows} give a match on {@code date} (null: 1888-89) at a club of {@code homeCountry}. */
    static Level level(List<Row> rows, LocalDate date, String homeCountry, String competition) {
        if (date == null) {
            return Level.NONE;
        }
        double[] v = { Level.NONE.goals, Level.NONE.homeAdvantage, Level.NONE.strengthExponent, Level.NONE.drawPull };
        // 0 general rows, 1 the home country's, 2 the competition's; each in file order (dated ascending)
        for (int pass = 0; pass < 3; pass++) {
            for (Row r : rows) {
                if (r.from.isAfter(date) || specificity(r) != pass) {
                    continue;
                }
                if (pass == 1 && !r.country.equals(homeCountry) || pass == 2 && !r.competition.equals(competition)) {
                    continue;
                }
                double[] knobs = { r.goals, r.homeAdvantage, r.strengthExponent, r.drawPull };
                for (int i = 0; i < knobs.length; i++) {
                    if (!Double.isNaN(knobs[i])) {
                        v[i] = knobs[i];
                    }
                }
            }
        }
        return new Level(v[0], v[1], v[2], v[3]);
    }

    private static int specificity(Row r) {
        return r.competition != null ? 2 : r.country != null ? 1 : 0;
    }

    static List<Row> rows() {
        List<Row> r = rows;
        if (r == null) {
            r = parse(readResource(RESOURCE));
            rows = r;
        }
        return r;
    }

    /** The rows of a scoring.json text (null or empty: none). */
    static List<Row> parse(String json) {
        List<Row> out = new ArrayList<>();
        if (json == null || json.isBlank()) {
            return out;
        }
        JsonValue root = new JsonReader().parse(json);
        JsonValue list = root.get("rows");
        for (JsonValue r = list == null ? null : list.child; r != null; r = r.next) {
            out.add(new Row(LocalDate.parse(r.getString("from")), r.getString("country", null),
                    r.getString("competition", null), r.getDouble("goals", Double.NaN),
                    r.getDouble("homeAdvantage", Double.NaN), r.getDouble("strengthExponent", Double.NaN),
                    r.getDouble("drawPull", Double.NaN)));
        }
        out.sort(java.util.Comparator.comparing(Row::from)); // stable: same day keeps file order
        return List.copyOf(out);
    }

    private static String readResource(String path) {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = EraScoring.class.getClassLoader();
        }
        try (InputStream in = cl.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
}
