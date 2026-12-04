package com.rndmodgames.futtoboru.system.data;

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

/**
 * W-05 (WORLD_SETTINGS 4.2 and 4.4): the bodies that vote V-class era events in Living History ({@code
 * era/bodies.json}, every pack, a later pack replaces a body by id) and the meeting constants ({@code
 * era/livinghistory.json}, the last pack's wins). Pure data; {@code engine.era.Meetings} reads it. Schema checked by
 * {@code tools/data/validate.py}.
 */
public final class LivingHistoryData {

    /** One listed seat of a body and its weight. */
    public record Member(String id, double weight) {
    }

    /**
     * One body. {@code memberClubs}: its members are the clubs of the competitions whose data id starts with it ({@code *}
     * every club); {@code seats}: equal anonymous votes when neither members nor clubs can be found.
     */
    public record Body(String id, String name, int month, int day, LocalDate from, List<Member> members,
            String memberClubs, int seats, double majority, String country) {

        /** A body with no country scope (every club of the world for {@code *}). */
        public Body(String id, String name, int month, int day, LocalDate from, List<Member> members,
                String memberClubs, int seats, double majority) {
            this(id, name, month, day, from, members, memberClubs, seats, majority, null);
        }

        /** This body's meeting day in {@code year}. */
        public LocalDate meeting(int year) {
            return LocalDate.of(year, month, day);
        }
    }

    /** The meeting constants (all placeholder, D30). Levels 0..1, 0.5 = the era baseline. */
    public record Constants(double formation, double urgent, int streakMonths, int streakWindow,
            int streakWindowMonths, int boundSeasons, int lawsPerBodyYear, double returnBonus, double voteBand,
            double ownState, double conservatism, double narrowly) {
    }

    /**
     * W-07 stance and adaptation numbers (placeholder, D30): {@code outlook}: association seat id to pressure word to the
     * seat's lean (+ favours a law on that pressure, - resists it); {@code purchaseLagMonths}: the longest a poorest
     * club waits to buy a T invention; {@code roughPlayEase}: how much rougher play eases once a keeper-charge law holds.
     */
    public record Tuning(Map<String, Map<String, Double>> outlook, int purchaseLagMonths, double roughPlayEase) {

        public double outlook(String seat, String word) {
            Map<String, Double> m = outlook.get(seat);
            Double v = m == null ? null : m.get(word);
            return v == null ? 0 : v;
        }
    }

    public static final Tuning NO_TUNING = new Tuning(Map.of(), 24, 0.5);

    /** The design's numbers (WORLD_SETTINGS 4.4, D63 Q3), used when no file is loaded. */
    public static final Constants DEFAULTS = new Constants(0.60, 0.80, 3, 12, 10, 8, 3, 0.05, 0.25, 0.10, 0.05, 0.05);

    public static final String BODIES = "gamedata/core/era/bodies.json";
    public static final String CONSTANTS = "gamedata/core/era/livinghistory.json";

    private static volatile LivingHistoryData shipped;

    private final Map<String, Body> bodies;
    private final Constants constants;
    private final Tuning tuning;

    public LivingHistoryData(Map<String, Body> bodies, Constants constants) {
        this(bodies, constants, null);
    }

    public LivingHistoryData(Map<String, Body> bodies, Constants constants, Tuning tuning) {
        this.tuning = tuning == null ? NO_TUNING : tuning;
        this.bodies = Collections.unmodifiableMap(new LinkedHashMap<>(bodies));
        this.constants = constants == null ? DEFAULTS : constants;
    }

    /** The body that decides events of {@code authority}, or null (that authority decides on its dates). */
    public Body body(String authority) {
        return authority == null ? null : bodies.get(authority);
    }

    /** Every body, in file order. */
    public List<Body> bodies() {
        return new ArrayList<>(bodies.values());
    }

    public Constants constants() {
        return constants;
    }

    public Tuning tuning() {
        return tuning;
    }

    /** The shipped core files from the classpath (once). */
    public static LivingHistoryData loadDefault() {
        LivingHistoryData d = shipped;
        if (d == null) {
            String b = read(BODIES);
            String c = read(CONSTANTS);
            d = parse(b == null ? List.of() : List.of(b), c);
            shipped = d;
        }
        return d;
    }

    /**
     * @param bodiesJson    every {@code era/bodies.json}, in pack order
     * @param constantsJson the last {@code era/livinghistory.json}, or null for {@link #DEFAULTS}
     */
    public static LivingHistoryData parse(List<String> bodiesJson, String constantsJson) {
        Map<String, Body> out = new LinkedHashMap<>();
        for (String text : bodiesJson) {
            JsonValue root = new JsonReader().parse(text);
            for (JsonValue b = root.get("bodies").child; b != null; b = b.next) {
                Body body = body(b);
                out.put(body.id(), body);
            }
        }
        JsonValue c = constantsJson == null ? null : new JsonReader().parse(constantsJson);
        return new LivingHistoryData(out, c == null ? null : constants(c), c == null ? null : tuning(c));
    }

    private static Body body(JsonValue b) {
        String meets = b.getString("meets");
        List<Member> members = new ArrayList<>();
        if (b.has("members")) {
            for (JsonValue m = b.get("members").child; m != null; m = m.next) {
                members.add(new Member(m.getString("id"), m.getDouble("weight", 1)));
            }
        }
        return new Body(b.getString("id"), b.getString("name"), Integer.parseInt(meets.substring(0, 2)),
                Integer.parseInt(meets.substring(3, 5)), LocalDate.parse(b.getString("from")),
                Collections.unmodifiableList(members), b.getString("memberClubs", null), b.getInt("seats", 1),
                b.getDouble("majority"), b.getString("country", null));
    }

    private static Tuning tuning(JsonValue c) {
        Map<String, Map<String, Double>> outlook = new LinkedHashMap<>();
        if (c.has("outlook")) {
            for (JsonValue a = c.get("outlook").child; a != null; a = a.next) {
                Map<String, Double> words = new LinkedHashMap<>();
                for (JsonValue w = a.child; w != null; w = w.next) {
                    words.put(w.name(), w.asDouble());
                }
                outlook.put(a.name(), words);
            }
        }
        return new Tuning(outlook, c.getInt("purchaseLagMonths", NO_TUNING.purchaseLagMonths()),
                c.getDouble("roughPlayEase", NO_TUNING.roughPlayEase()));
    }

    private static Constants constants(JsonValue c) {
        Constants d = DEFAULTS;
        return new Constants(c.getDouble("formation", d.formation()), c.getDouble("urgent", d.urgent()),
                c.getInt("streakMonths", d.streakMonths()), c.getInt("streakWindow", d.streakWindow()),
                c.getInt("streakWindowMonths", d.streakWindowMonths()), c.getInt("boundSeasons", d.boundSeasons()),
                c.getInt("lawsPerBodyYear", d.lawsPerBodyYear()), c.getDouble("returnBonus", d.returnBonus()),
                c.getDouble("voteBand", d.voteBand()), c.getDouble("ownState", d.ownState()),
                c.getDouble("conservatism", d.conservatism()), c.getDouble("narrowly", d.narrowly()));
    }

    private static String read(String path) {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = LivingHistoryData.class.getClassLoader();
        }
        try (InputStream in = cl.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
}
