package com.rndmodgames.futtoboru.match.ecs.view;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * E-02 (MATCH_ERA_ATMOSPHERE.md 1.5): the era gate table for every atmosphere effect. One question, asked once by
 * every viewer pass and flavour system: "may effect X appear for this match?". The answer depends on the match day,
 * the region of the ground and the event kinds of the fixture. <b>Default is deny</b>: an effect with no matching
 * active row never shows. Pure: no state, no {@code Random}, no libGDX application (D17: looks never touch the
 * state hash). Loaded from {@code era/atmosphere.json} of every pack (rows merged by id, a later pack replaces a core
 * row); a missing file is the empty table, which turns every look off (the safe failure).
 * <p>
 * The checks of {@code tools/data/validate.py} are repeated here (the DATA_MODEL "same rules in both" convention);
 * a table that fails them is refused with an {@link IllegalArgumentException}.
 */
public final class AtmosphereEra {

    /** The fixed effect catalogue (1.4). The last three are named with no active row on purpose (4.7). */
    public static final Set<String> EFFECTS = Set.of("goal-toss-hats", "goal-toss-sticks", "goal-toss-handkerchiefs",
            "crowd-favours", "crowd-rattles", "crowd-bugles", "pipe-haze", "cigarette-embers", "cigars-stand",
            "match-flares", "breath-vapour", "chimney-smoke", "train-steam", "fog", "town-lamps", "pitch-lamps",
            "lamp-moths", "whitewashed-ball", "fireworks-display", "fireworks-squibs", "umpires-with-flags",
            "referee-linesmen", "reporter-pigeon", "wall-watchers", "women-in-crowd", "band", "goal-handshake",
            "darkness-cue", "goal-toss-paper", "flares-smoke-bombs", "glowing-insects", "crowd-hats", "crowd-scarves",
            "crowd-rosettes", "bunting", "flags", "gala-track", "press-photographers", "adverts", "adverts-boards", "tv-gantry", "hawkers", "hawkers-cards", "hawkers-programmes", "hawkers-short-jackets", "press-bulb");

    /** The event kinds of a fixture (1.3). */
    public static final Set<String> EVENTS = Set.of("league", "cup", "friendly", "cup-tie-big", "exhibition",
            "ground-opening", "gala", "away-excursion");

    public enum Rarity {
        COMMON, SPARSE, RARE
    }

    /** One row of the table. {@code event} null = any fixture; {@code share} null = full strength. */
    public record Row(String id, String effect, LocalDate from, LocalDate to, List<String> region, String event,
            double[][] share, Rarity rarity, boolean active, String confidence) {

        boolean covers(LocalDate day) {
            return !day.isBefore(from) && (to == null || !day.isAfter(to));
        }

        boolean inRegion(String r) {
            return region.contains("*") || (r != null && region.contains(r));
        }
    }

    /** The answer: {@code allowed} false = deny (no share, rarity or row). */
    public record Verdict(boolean allowed, double share, Rarity rarity, String rowId) {
        public static final Verdict DENY = new Verdict(false, 0, null, null);
    }

    /** No rows: every look is off. */
    public static final AtmosphereEra EMPTY = new AtmosphereEra(Collections.emptyList(), null);

    private final List<Row> rows;
    /** DC-06w (D80): the file's {@code defaultRegion}: the region a country with no row of its own reads (null: none) */
    private final String defaultRegion;

    private AtmosphereEra(List<Row> rows, String defaultRegion) {
        this.rows = Collections.unmodifiableList(rows);
        this.defaultRegion = defaultRegion;
    }

    /**
     * DC-06w (D80: a new country is data only): the region a match in {@code country} (a data id) reads: the country
     * itself when a row names it, else the table's {@code defaultRegion} (a later pack's wins), else the country.
     */
    public String region(String country) {
        if (country != null) {
            for (Row r : rows) {
                if (r.region().contains(country)) {
                    return country;
                }
            }
        }
        return defaultRegion != null ? defaultRegion : country;
    }

    public List<Row> rows() {
        return rows;
    }

    /**
     * May {@code effect} appear on {@code day} in {@code region} for a fixture of these {@code eventKinds}? Rows
     * with a named event beat rows for any event; among equals the later row in file order wins. Default deny.
     */
    public Verdict allow(String effect, LocalDate day, String region, Set<String> eventKinds) {
        Row best = null;
        String reg = regionFor(effect, region);
        for (Row r : rows) {
            if (!r.active() || !r.effect().equals(effect) || !r.covers(day) || !r.inRegion(reg)) {
                continue;
            }
            if (r.event() != null && (eventKinds == null || !eventKinds.contains(r.event()))) {
                continue;
            }
            if (best == null || r.event() != null || best.event() == null) {
                best = r;
            }
        }
        if (best == null) {
            return Verdict.DENY;
        }
        return new Verdict(true, curve(best.share(), day), best.rarity(), best.id());
    }

    /**
     * The region an effect is read in: {@code region} when any row of that effect covers it (by name or {@code *}),
     * else the table's {@code defaultRegion} (per effect: a country with a row of its own for one effect still gets
     * the default's rows of every other effect).
     */
    private String regionFor(String effect, String region) {
        if (defaultRegion == null || defaultRegion.equals(region)) {
            return region;
        }
        boolean named = false;
        for (Row r : rows) {
            if (r.effect().equals(effect) && r.inRegion(region)) {
                return region;
            }
            named |= r.region().contains(region);
        }
        // a region no row names at all is left as it is (region() maps such a country to the default itself)
        return named ? defaultRegion : region;
    }

    /** The share of the matching row (its curve value on that day, or 1.0); 0 when denied. */
    public double share(String effect, LocalDate day, String region, Set<String> eventKinds) {
        return allow(effect, day, region, eventKinds).share();
    }

    /** Linear by fractional year (1 Jan = whole year), clamped to the ends of the curve; null curve = 1.0. */
    static double curve(double[][] pts, LocalDate day) {
        if (pts == null) {
            return 1.0;
        }
        double y = day.getYear() + (day.getDayOfYear() - 1) / (double) day.lengthOfYear();
        if (y <= pts[0][0]) {
            return pts[0][1];
        }
        for (int i = 1; i < pts.length; i++) {
            if (y <= pts[i][0]) {
                double t = (y - pts[i - 1][0]) / (pts[i][0] - pts[i - 1][0]);
                return pts[i - 1][1] + t * (pts[i][1] - pts[i - 1][1]);
            }
        }
        return pts[pts.length - 1][1];
    }

    /**
     * Builds the table from the text of every {@code era/atmosphere.json} (core first, then mods). Rows merge by id:
     * a later row with the same id replaces the earlier one in place.
     *
     * @throws IllegalArgumentException a row that fails the checks
     */
    public static AtmosphereEra parse(List<String> filesJson) {
        Map<String, Row> byId = new LinkedHashMap<>();
        String defaultRegion = null;
        for (String text : filesJson) {
            JsonValue root = new JsonReader().parse(text);
            defaultRegion = root.getString("defaultRegion", defaultRegion);
            JsonValue list = root.get("rows");
            if (list == null) {
                throw new IllegalArgumentException("atmosphere file has no `rows`");
            }
            for (JsonValue j = list.child; j != null; j = j.next) {
                Row row = readRow(j);
                byId.put(row.id(), row);
            }
        }
        List<Row> rows = new ArrayList<>(byId.values());
        checkOverlap(rows);
        return new AtmosphereEra(rows, defaultRegion);
    }

    private static Row readRow(JsonValue j) {
        String id = j.getString("id", "");
        if (id.isEmpty()) {
            throw new IllegalArgumentException("a row without an id");
        }
        String effect = j.getString("effect", "");
        if (!EFFECTS.contains(effect)) {
            throw new IllegalArgumentException(id + ": unknown effect `" + effect + "`");
        }
        String event = j.has("event") && !j.get("event").isNull() ? j.getString("event") : null;
        if (event != null && !EVENTS.contains(event)) {
            throw new IllegalArgumentException(id + ": unknown event kind `" + event + "`");
        }
        LocalDate from = bound(id, j.get("from"), false);
        if (from == null) {
            throw new IllegalArgumentException(id + ": missing `from`");
        }
        LocalDate to = bound(id, j.get("to"), true);
        if (to != null && to.isBefore(from)) {
            throw new IllegalArgumentException(id + ": `to` is before `from`");
        }
        List<String> region = new ArrayList<>();
        JsonValue reg = j.get("region");
        for (JsonValue r = reg == null ? null : reg.child; r != null; r = r.next) {
            region.add(r.asString());
        }
        if (region.isEmpty()) {
            throw new IllegalArgumentException(id + ": empty region (use \"*\")");
        }
        Rarity rarity;
        try {
            rarity = Rarity.valueOf(j.getString("rarity", "").toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(id + ": unknown rarity `" + j.getString("rarity", "") + "`");
        }
        String status = j.getString("status", "");
        if (!status.equals("active") && !status.equals("later")) {
            throw new IllegalArgumentException(id + ": unknown status `" + status + "`");
        }
        return new Row(id, effect, from, to, Collections.unmodifiableList(region), event, readShare(id, j.get("share")),
                rarity, status.equals("active"), j.getString("confidence", ""));
    }

    private static double[][] readShare(String id, JsonValue s) {
        if (s == null || s.isNull()) {
            return null;
        }
        List<double[]> pts = new ArrayList<>();
        for (JsonValue p = s.child; p != null; p = p.next) {
            double year = p.get(0).asDouble();
            double v = p.get(1).asDouble();
            if (v < 0 || v > 1) {
                throw new IllegalArgumentException(id + ": share " + v + " outside 0..1");
            }
            if (!pts.isEmpty() && year <= pts.get(pts.size() - 1)[0]) {
                throw new IllegalArgumentException(id + ": share years must ascend");
            }
            pts.add(new double[] { year, v });
        }
        if (pts.isEmpty()) {
            throw new IllegalArgumentException(id + ": empty share curve");
        }
        return pts.toArray(new double[0][]);
    }

    /** A year int, or yyyy / yyyy-mm / yyyy-mm-dd; {@code last}: the last day of the span (a `to`). Null when absent. */
    static LocalDate bound(String id, JsonValue v, boolean last) {
        if (v == null || v.isNull()) {
            return null;
        }
        String[] p = v.asString().split("-");
        try {
            int y = Integer.parseInt(p[0]);
            if (p.length == 1) {
                return last ? LocalDate.of(y, 12, 31) : LocalDate.of(y, 1, 1);
            }
            int m = Integer.parseInt(p[1]);
            if (p.length == 2) {
                return last ? YearMonth.of(y, m).atEndOfMonth() : LocalDate.of(y, m, 1);
            }
            return LocalDate.of(y, m, Integer.parseInt(p[2]));
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(id + ": bad date `" + v.asString() + "`");
        }
    }

    private static void checkOverlap(List<Row> rows) {
        for (int a = 0; a < rows.size(); a++) {
            Row x = rows.get(a);
            for (int b = a + 1; b < rows.size(); b++) {
                Row y = rows.get(b);
                if (!x.active() || !y.active() || !x.effect().equals(y.effect())
                        || !java.util.Objects.equals(x.event(), y.event())) {
                    continue;
                }
                boolean regions = x.region().contains("*") || y.region().contains("*")
                        || x.region().stream().anyMatch(y.region()::contains);
                boolean dates = (x.to() == null || !x.to().isBefore(y.from()))
                        && (y.to() == null || !y.to().isBefore(x.from()));
                if (regions && dates) {
                    throw new IllegalArgumentException(
                            "active rows `" + x.id() + "` and `" + y.id() + "` of `" + x.effect() + "` overlap");
                }
            }
        }
    }
}
