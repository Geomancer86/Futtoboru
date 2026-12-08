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

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * CAL65-FIX (D78), CAL-DATA (FUT-05): the scoring level of both engines (the instant result here, the ECS engine
 * through {@link #ecsTuning} in {@code EcsMatchEngineAdapter}) by date and home country, read from the dated rows of
 * {@code era/scoring.json} (core + mods). Both engines are tuned on 1888-89 (CAL-00, E-20: 4.45 goals a game); the
 * League after 1946 scored far less. A day before every row (or no day) plays the engine's own numbers: the goal factor
 * exactly 1, CAL-00's home edge and exponent, no ECS tuning, so every match of 1888-1939 is draw for draw the same.
 * A row with a {@code country} replaces the default rows (no country) at that country's clubs; the latest
 * {@code from} of the chosen set wins. Every club, the player's and the AI's, plays by the same numbers. The numbers
 * are placeholders (D30), measured by {@code Cal65AdvisoryTest} against the real 1965-66 bands (the
 * docs/data/results_1965-66 files, read by that test only, D17). The checks of {@code tools/data/validate.py} are
 * repeated in {@link #parse}.
 */
public final class EraScoring {

    public static final String PATH = "gamedata/core/era/scoring.json";

    /** One dated row: {@code country} null is the default; {@code ecs} the PhysicsParams tuning paths. */
    public record Row(String id, LocalDate from, String country, double goals, double homeAdvantage,
            double strengthExponent, Map<String, Double> ecs) {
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

        /** The row on {@code date} at a club of {@code country}, or null (a null day, or before every row). */
        public Row at(LocalDate date, String country) {
            if (date == null) {
                return null;
            }
            Row own = null;
            Row fallback = null;
            for (Row r : rows) {
                if (r.from().isAfter(date)) {
                    continue;
                }
                if (r.country() == null) {
                    fallback = r; // rows are ordered by from: the latest wins
                } else if (r.country().equals(country)) {
                    own = r;
                }
            }
            return own != null ? own : fallback;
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
     * later row replaces an earlier one in place) and are ordered by {@code from}.
     *
     * @throws IllegalArgumentException a row that fails the checks, or two rows of one country on one day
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
                if (x.from().equals(y.from()) && java.util.Objects.equals(x.country(), y.country())) {
                    throw new IllegalArgumentException(
                            "rows `" + x.id() + "` and `" + y.id() + "` start on one day for one country");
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
        double goals = positive(id, j, "goals");
        double home = positive(id, j, "homeAdvantage");
        double exponent = positive(id, j, "strengthExponent");
        Map<String, Double> ecs = new LinkedHashMap<>();
        JsonValue e = j.get("ecs");
        if (e != null) {
            for (JsonValue p = e.child; p != null; p = p.next) {
                if (!p.isNumber()) {
                    throw new IllegalArgumentException(id + ": ecs `" + p.name + "` must be a number");
                }
                ecs.put(p.name, p.asDouble());
            }
        }
        return new Row(id, from, country, goals, home, exponent, Collections.unmodifiableMap(ecs));
    }

    private static double positive(String id, JsonValue j, String field) {
        JsonValue v = j.get(field);
        if (v == null || !v.isNumber() || !(v.asDouble() > 0)) {
            throw new IllegalArgumentException(id + ": `" + field + "` must be a number above 0");
        }
        return v.asDouble();
    }

    /**
     * The ECS engine's tuning for a match on {@code date} at a club of {@code homeCountry} (paths of
     * {@code PhysicsParams#withTuning}); empty before every row (or with no date), so 1888-1939 play bit for bit the
     * same. The adapter lays it over the clock's calibration (engine/ticks.json sets its own keeper and noise values),
     * so these win after 1946.
     */
    public static Map<String, Double> ecsTuning(LocalDate date, String homeCountry) {
        Row r = table().at(date, homeCountry);
        return r == null ? Map.of() : r.ecs();
    }

    private static LocalDate dayOf(MatchFixture fixture) {
        return fixture.kickOff() != null ? fixture.kickOff().toLocalDate() : null;
    }

    /** The goal factor of the fixture's day and home country (exactly 1 before every row). */
    public static double goals(MatchFixture fixture) {
        return goals(dayOf(fixture), EraRules.countryOf(fixture.home()));
    }

    /** The goal factor on {@code date} at a club of {@code homeCountry} (exactly 1 before every row). */
    static double goals(LocalDate date, String homeCountry) {
        Row r = table().at(date, homeCountry);
        return r == null ? 1.0 : r.goals();
    }

    /** The strength exponent: {@code base} before every row, the row's after. */
    public static double strengthExponent(MatchFixture fixture, double base) {
        Row r = table().at(dayOf(fixture), EraRules.countryOf(fixture.home()));
        return r == null ? base : r.strengthExponent();
    }

    /** The home side's multiplier: {@code base} before every row, the row's edge after. */
    public static double homeAdvantage(MatchFixture fixture, double base) {
        Row r = table().at(dayOf(fixture), EraRules.countryOf(fixture.home()));
        return r == null ? base : r.homeAdvantage();
    }
}
