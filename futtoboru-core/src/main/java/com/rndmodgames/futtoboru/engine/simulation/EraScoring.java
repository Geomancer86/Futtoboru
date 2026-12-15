package com.rndmodgames.futtoboru.engine.simulation;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * CAL65-FIX (D78), CAL-DATA (FUT-05), CAL-65d/e (D80): the scoring level of both engines (the instant result here, the
 * ECS engine through {@link #ecsTuning} in {@code EcsMatchEngineAdapter}) by date, home country and competition, read
 * from the dated rows of {@code era/scoring.json} (core + mods). Both engines are tuned on 1888-89 (CAL-00, E-20: 4.45
 * goals a game); the League after 1946 scored far less. A day before every row (or no day) plays the engine's own
 * numbers: the goal factor exactly 1, CAL-00's home edge and exponent, no draw pull, no ECS tuning, so every match of
 * 1888-1939 is draw for draw the same. The rows that hold on the day are laid one over the other: the general ones
 * (no country or competition) first, then the home club's country, then the match's competition, each in {@code from}
 * order and each setting only the knobs (and ECS paths) it names. Every club, the player's and the AI's, plays by the
 * same numbers. The numbers are placeholders (D30), measured by {@code Cal65AdvisoryTest} against the real bands (the
 * docs/data results files, read by that test only, D17). The checks of {@code tools/data/validate.py} are repeated in
 * {@link #parse}.
 */
public final class EraScoring {

    public static final String PATH = "gamedata/core/era/scoring.json";

    /** placeholder (D30) bound of the draw pull (validate.py SCORING_KNOBS). */
    private static final double MAX_PULL = 0.5;

    /**
     * One dated row: {@code country} and {@code competition} null are the default scope; a knob the row does not set
     * is NaN; {@code ecs} the PhysicsParams tuning paths it sets. A row from {@link Table#at} is the laid result of the
     * rows that hold (its id and day the most specific, latest row's).
     */
    public record Row(String id, LocalDate from, String country, String competition, double goals,
            double homeAdvantage, double strengthExponent, double drawPull, Map<String, Double> ecs) {
    }

    /** The rows of the loaded packs, ordered by {@code from}. */
    public static final class Table {
        private final List<Row> rows;

        Table(List<Row> rows) {
            this.rows = Collections.unmodifiableList(rows);
        }

        public List<Row> rows() {
            return rows;
        }

        /** The laid row on {@code date} at a club of {@code country} (no competition), or null. */
        public Row at(LocalDate date, String country) {
            return at(date, country, null);
        }

        /**
         * The laid row on {@code date} at a club of {@code country} in {@code competition}, or null (a null day, or
         * before every row that applies).
         */
        public Row at(LocalDate date, String country, String competition) {
            if (date == null) {
                return null;
            }
            double[] v = { Double.NaN, Double.NaN, Double.NaN, Double.NaN };
            Map<String, Double> ecs = new LinkedHashMap<>();
            Row last = null;
            for (int pass = 0; pass < 3; pass++) {
                for (Row r : rows) {
                    if (r.from().isAfter(date) || specificity(r) != pass
                            || pass == 1 && !r.country().equals(country)
                            || pass == 2 && !r.competition().equals(competition)) {
                        continue;
                    }
                    double[] knobs = { r.goals(), r.homeAdvantage(), r.strengthExponent(), r.drawPull() };
                    for (int i = 0; i < knobs.length; i++) {
                        if (!Double.isNaN(knobs[i])) {
                            v[i] = knobs[i];
                        }
                    }
                    ecs.putAll(r.ecs());
                    last = r;
                }
            }
            if (last == null) {
                return null;
            }
            return new Row(last.id(), last.from(), country, competition, v[0], v[1], v[2], v[3],
                    Collections.unmodifiableMap(ecs));
        }

        /** 0 general, 1 a country's, 2 a competition's (a row naming both counts as the competition's). */
        private static int specificity(Row r) {
            return r.competition() != null ? 2 : r.country() != null ? 1 : 0;
        }
    }

    /** No rows: every day plays the engine's own numbers. */
    public static final Table EMPTY = new Table(List.of());

    private static volatile Table shipped;

    private EraScoring() {
    }

    /** The table of the loaded game data, else the shipped core file (unit tests, tools: no database). */
    public static Table table() {
        GameData data = DatabaseLoader.getInstance().getGameData();
        if (data != null && data.scoring() != null) {
            return data.scoring();
        }
        Table t = shipped;
        if (t == null) {
            synchronized (EraScoring.class) {
                t = shipped;
                if (t == null) {
                    try (InputStream in = EraScoring.class.getClassLoader().getResourceAsStream(PATH)) {
                        if (in == null) {
                            throw new IllegalStateException(PATH + " is missing from the classpath");
                        }
                        t = parse(List.of(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
                    } catch (IOException | RuntimeException broken) {
                        com.rndmodgames.futtoboru.system.Log.error(com.rndmodgames.futtoboru.system.Log.ENGINE_MATCH,
                                "EraScoring", "cannot load " + PATH + ": " + broken.getMessage());
                        t = EMPTY;
                    }
                    shipped = t;
                }
            }
        }
        return t;
    }

    /**
     * Builds the table from the text of every {@code era/scoring.json} (core first, then mods). Rows merge by id (a
     * later row replaces an earlier one in place) and are ordered by {@code from} (a stable sort: one day keeps file
     * order).
     *
     * @throws IllegalArgumentException a row that fails the checks, or two rows of one scope on one day
     */
    public static Table parse(List<String> filesJson) {
        List<Row> rows = new ArrayList<>();
        for (String text : filesJson) {
            JsonValue list = new JsonReader().parse(text).get("rows");
            if (list == null) {
                throw new IllegalArgumentException("scoring file has no `rows`");
            }
            for (JsonValue j = list.child; j != null; j = j.next) {
                Row row = readRow(j);
                int at = -1;
                for (int i = 0; i < rows.size(); i++) {
                    if (rows.get(i).id().equals(row.id())) {
                        at = i;
                    }
                }
                if (at >= 0) {
                    rows.set(at, row);
                } else {
                    rows.add(row);
                }
            }
        }
        rows.sort((a, b) -> a.from().compareTo(b.from()));
        for (int a = 0; a < rows.size(); a++) {
            for (int b = a + 1; b < rows.size(); b++) {
                Row x = rows.get(a);
                Row y = rows.get(b);
                if (x.from().equals(y.from()) && Objects.equals(x.country(), y.country())
                        && Objects.equals(x.competition(), y.competition())) {
                    throw new IllegalArgumentException(
                            "rows `" + x.id() + "` and `" + y.id() + "` start on one day for one scope");
                }
            }
        }
        return new Table(rows);
    }

    private static Row readRow(JsonValue j) {
        String id = j.getString("id", "");
        if (id.isEmpty()) {
            throw new IllegalArgumentException("a row without an id");
        }
        LocalDate from;
        try {
            from = LocalDate.parse(j.getString("from", ""));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(id + ": `from` must be a date yyyy-mm-dd");
        }
        String country = j.getString("country", null);
        String competition = j.getString("competition", null);
        double goals = positive(id, j, "goals");
        double home = positive(id, j, "homeAdvantage");
        double exponent = positive(id, j, "strengthExponent");
        double pull = Double.NaN;
        JsonValue p = j.get("drawPull");
        if (p != null) {
            if (!p.isNumber() || Math.abs(p.asDouble()) > MAX_PULL) {
                throw new IllegalArgumentException(id + ": `drawPull` must be a number -0.5..0.5");
            }
            pull = p.asDouble();
        }
        Map<String, Double> ecs = new LinkedHashMap<>();
        JsonValue e = j.get("ecs");
        if (e != null) {
            for (JsonValue v = e.child; v != null; v = v.next) {
                if (!v.isNumber()) {
                    throw new IllegalArgumentException(id + ": ecs `" + v.name + "` must be a number");
                }
                ecs.put(v.name, v.asDouble());
            }
        }
        if (Double.isNaN(goals) && Double.isNaN(home) && Double.isNaN(exponent) && Double.isNaN(pull)
                && ecs.isEmpty()) {
            throw new IllegalArgumentException(id + ": sets no knob");
        }
        return new Row(id, from, country, competition, goals, home, exponent, pull,
                Collections.unmodifiableMap(ecs));
    }

    /** An optional knob above 0; NaN when the row does not set it. */
    private static double positive(String id, JsonValue j, String field) {
        JsonValue v = j.get(field);
        if (v == null) {
            return Double.NaN;
        }
        if (!v.isNumber() || !(v.asDouble() > 0)) {
            throw new IllegalArgumentException(id + ": `" + field + "` must be a number above 0");
        }
        return v.asDouble();
    }

    /**
     * The ECS engine's tuning for a match on {@code date} at a club of {@code homeCountry} in {@code competition}
     * (paths of {@code PhysicsParams#withTuning}); empty before every row (or with no date), so 1888-1939 play bit for
     * bit the same. The adapter lays it over the clock's calibration (engine/ticks.json sets its own keeper and noise
     * values), so these win after 1946.
     */
    public static Map<String, Double> ecsTuning(LocalDate date, String homeCountry, String competition) {
        Row r = table().at(date, homeCountry, competition);
        return r == null ? Map.of() : r.ecs();
    }

    /** As {@link #ecsTuning(LocalDate, String, String)} with no competition. */
    public static Map<String, Double> ecsTuning(LocalDate date, String homeCountry) {
        return ecsTuning(date, homeCountry, null);
    }

    private static LocalDate dayOf(MatchFixture fixture) {
        return fixture.kickOff() != null ? fixture.kickOff().toLocalDate() : null;
    }

    private static Row rowOf(MatchFixture fixture) {
        return table().at(dayOf(fixture), EraRules.countryOf(fixture.home()), fixture.competition());
    }

    private static double or(double v, double base) {
        return Double.isNaN(v) ? base : v;
    }

    /** The goal factor of the fixture's day, home country and competition (exactly 1 before every row). */
    public static double goals(MatchFixture fixture) {
        Row r = rowOf(fixture);
        return r == null ? 1.0 : or(r.goals(), 1.0);
    }

    /** The goal factor on {@code date} at a club of {@code homeCountry} in {@code competition} (1 before every row). */
    static double goals(LocalDate date, String homeCountry, String competition) {
        Row r = table().at(date, homeCountry, competition);
        return r == null ? 1.0 : or(r.goals(), 1.0);
    }

    /** As {@link #goals(LocalDate, String, String)} with no competition. */
    static double goals(LocalDate date, String homeCountry) {
        return goals(date, homeCountry, null);
    }

    /** The strength exponent: {@code base} before every row (or when no row sets one), the rows' after. */
    public static double strengthExponent(MatchFixture fixture, double base) {
        Row r = rowOf(fixture);
        return r == null ? base : or(r.strengthExponent(), base);
    }

    /** The home side's multiplier: {@code base} before every row (or when no row sets one), the rows' edge after. */
    public static double homeAdvantage(MatchFixture fixture, double base) {
        Row r = rowOf(fixture);
        return r == null ? base : or(r.homeAdvantage(), base);
    }

    /** CAL-ET: the home side's multiplier on {@code date} at a club of {@code homeCountry} in {@code competition}. */
    static double homeAdvantage(LocalDate date, String homeCountry, String competition, double base) {
        Row r = table().at(date, homeCountry, competition);
        return r == null ? base : or(r.homeAdvantage(), base);
    }

    /**
     * CAL-65d: the draw pull of the fixture's day (0 before every row): in a later part of the match the side ahead
     * scores at {@code 1 - pull} of its mean and the side behind at {@code 1 + pull} (more equalisers, more draws; a
     * negative pull the other way). No new draw is taken, so a pull of 0 leaves every match bit for bit the same.
     */
    public static double drawPull(MatchFixture fixture) {
        Row r = rowOf(fixture);
        return r == null ? 0.0 : or(r.drawPull(), 0.0);
    }
}
