package com.rndmodgames.futtoboru.match.ecs.view;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * VIEW-LAMPS-ERA: the look of the town's street lamps on a given day, read from {@code era/street_lamps.json}: gas (a
 * soft warm yellow, dim) in the early years, electric (whiter) later, low-pressure sodium (orange) from the 1960s.
 * Pure and view only (D17): no state, no random source, never read by the match. A day before the first row, or no
 * day at all, is gas; a day after the last row keeps the last. The changeover years are {@code placeholder} (D30).
 * The checks of {@code tools/data/validate.py} are repeated here (the DATA_MODEL "same rules in both" convention).
 */
public final class StreetLamps {

    public static final String PATH = "gamedata/core/era/street_lamps.json";

    /** What the lamp burns. */
    public enum Kind {
        GAS, ELECTRIC, SODIUM
    }

    /** One lamp look: the colour (RGB), and how bright it burns at full dusk, 0..1. */
    public record Look(Kind kind, int rgb, double brightness) {
    }

    /** One row of the file. {@code to} null = open ended. */
    public record Row(String id, Kind kind, LocalDate from, LocalDate to, int rgb, double brightness) {
        boolean covers(LocalDate day) {
            return !day.isBefore(from) && (to == null || !day.isAfter(to));
        }
    }

    /** The gas look: also the look of an undated match and the fallback of a missing file. placeholder (D30) */
    public static final Look GAS = new Look(Kind.GAS, 0xFFD070, 0.7);

    /** No rows: every day is gas. */
    public static final StreetLamps GAS_ONLY = new StreetLamps(Collections.emptyList());

    private static volatile StreetLamps shared;

    private final List<Row> rows;

    private StreetLamps(List<Row> rows) {
        this.rows = Collections.unmodifiableList(rows);
    }

    public List<Row> rows() {
        return rows;
    }

    /** The look on {@code day} (null: gas). */
    public Look at(LocalDate day) {
        if (day == null || rows.isEmpty()) {
            return GAS;
        }
        Row last = null;
        for (Row r : rows) {
            if (r.covers(day)) {
                return new Look(r.kind(), r.rgb(), r.brightness());
            }
            if (!day.isBefore(r.from())) {
                last = r; // past this row's end (a gap, or the table's end): the latest row that began holds
            }
        }
        return last == null ? GAS : new Look(last.kind(), last.rgb(), last.brightness());
    }

    /** The shipped table, loaded once; gas only (logged) when it cannot be read. */
    public static StreetLamps shared() {
        StreetLamps s = shared;
        if (s == null) {
            synchronized (StreetLamps.class) {
                s = shared;
                if (s == null) {
                    try (InputStream in = StreetLamps.class.getClassLoader().getResourceAsStream(PATH)) {
                        if (in == null) {
                            throw new IllegalStateException(PATH + " is missing from the classpath");
                        }
                        s = parse(List.of(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
                    } catch (IOException | RuntimeException broken) {
                        com.rndmodgames.futtoboru.system.Log.error(com.rndmodgames.futtoboru.system.Log.ENGINE_MATCH,
                                "StreetLamps", "cannot load " + PATH + ": " + broken.getMessage());
                        s = GAS_ONLY;
                    }
                    shared = s;
                }
            }
        }
        return s;
    }

    /**
     * Builds the table from the text of every {@code era/street_lamps.json} (core first, then mods). Rows merge by
     * id (a later row replaces an earlier one in place) and are ordered by {@code from}.
     *
     * @throws IllegalArgumentException a row that fails the checks, or rows that overlap
     */
    public static StreetLamps parse(List<String> filesJson) {
        List<Row> rows = new ArrayList<>();
        for (String text : filesJson) {
            JsonValue list = new JsonReader().parse(text).get("rows");
            if (list == null) {
                throw new IllegalArgumentException("street lamps file has no `rows`");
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
        for (int i = 1; i < rows.size(); i++) {
            LocalDate end = rows.get(i - 1).to();
            if (end == null || !end.isBefore(rows.get(i).from())) {
                throw new IllegalArgumentException(
                        "rows `" + rows.get(i - 1).id() + "` and `" + rows.get(i).id() + "` overlap");
            }
        }
        return new StreetLamps(rows);
    }

    private static Row readRow(JsonValue j) {
        String id = j.getString("id", "");
        if (id.isEmpty()) {
            throw new IllegalArgumentException("a row without an id");
        }
        Kind kind;
        try {
            kind = Kind.valueOf(j.getString("kind", "").toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(id + ": unknown lamp kind `" + j.getString("kind", "") + "`");
        }
        LocalDate from = AtmosphereEra.bound(id, j.get("from"), false);
        if (from == null) {
            throw new IllegalArgumentException(id + ": missing `from`");
        }
        LocalDate to = AtmosphereEra.bound(id, j.get("to"), true);
        if (to != null && to.isBefore(from)) {
            throw new IllegalArgumentException(id + ": `to` is before `from`");
        }
        int rgb;
        try {
            String hex = j.getString("rgb", "");
            if (hex.length() != 6) {
                throw new NumberFormatException(hex);
            }
            rgb = Integer.parseInt(hex, 16);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(id + ": `rgb` must be six hex digits");
        }
        double brightness = j.getDouble("brightness", 0);
        if (!(brightness > 0 && brightness <= 1)) {
            throw new IllegalArgumentException(id + ": brightness " + brightness + " outside (0, 1]");
        }
        return new Row(id, kind, from, to, rgb, brightness);
    }
}
