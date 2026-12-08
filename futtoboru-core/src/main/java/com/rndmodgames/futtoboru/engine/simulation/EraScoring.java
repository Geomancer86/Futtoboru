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
 * {@link #ecsTuning} in {@code EcsMatchEngineAdapter}; CAL-65e: its knobs are the rows' {@code ecs} blocks). Both engines are tuned on 1888-89 (CAL-00, E-20:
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

    private EraScoring() {
    }

    /**
     * CAL-65e (D78, D80): the ECS engine's post-war tuning for a match on {@code date} at a club of {@code homeCountry}
     * in {@code competition} (paths of {@code PhysicsParams#withTuning}): the {@code ecs} blocks of the scoring.json rows
     * that hold on the day, laid as the instant knobs are (general, then country, then competition; each path the most
     * specific row names wins). Empty before 1946 (or with no date), so 1888-1939 play bit for bit the same. The adapter
     * lays it over the clock's calibration (engine/ticks.json sets its own keeper and noise values), so these win.
     */
    public static Map<String, Double> ecsTuning(LocalDate date, String homeCountry, String competition) {
        return ecsTuning(rows(), date, homeCountry, competition);
    }

    /** The ECS tuning {@code rows} give a match on {@code date} (null: 1888-89). */
    static Map<String, Double> ecsTuning(List<Row> rows, LocalDate date, String homeCountry, String competition) {
        if (date == null) {
            return Map.of();
        }
        Map<String, Double> out = new java.util.LinkedHashMap<>();
        for (int pass = 0; pass < 3; pass++) {
            for (Row r : rows) {
                if (applies(r, pass, date, homeCountry, competition)) {
                    out.putAll(r.ecs);
                }
            }
        }
        return Map.copyOf(out);
    }

    private static boolean applies(Row r, int pass, LocalDate date, String homeCountry, String competition) {
        if (r.from.isAfter(date) || specificity(r) != pass) {
            return false;
        }
        return !(pass == 1 && !r.country.equals(homeCountry) || pass == 2 && !r.competition.equals(competition));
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
            double strengthExponent, double drawPull, Map<String, Double> ecs) {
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
                if (!applies(r, pass, date, homeCountry, competition)) {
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
                    r.getDouble("drawPull", Double.NaN), ecsOf(r.get("ecs"))));
        }
        out.sort(java.util.Comparator.comparing(Row::from)); // stable: same day keeps file order
        return List.copyOf(out);
    }

    /** A row's {@code ecs} block: tuning path to value, file order (none: empty). */
    private static Map<String, Double> ecsOf(JsonValue ecs) {
        Map<String, Double> out = new java.util.LinkedHashMap<>();
        for (JsonValue v = ecs == null ? null : ecs.child; v != null; v = v.next) {
            out.put(v.name, v.asDouble());
        }
        return java.util.Collections.unmodifiableMap(out);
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
