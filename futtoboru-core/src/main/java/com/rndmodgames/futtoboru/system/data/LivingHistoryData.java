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
            String memberClubs, int seats, double majority) {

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

    /** The design's numbers (WORLD_SETTINGS 4.4, D63 Q3), used when no file is loaded. */
    public static final Constants DEFAULTS = new Constants(0.60, 0.80, 3, 12, 10, 8, 3, 0.05, 0.25, 0.10, 0.05, 0.05);

    public static final String BODIES = "gamedata/core/era/bodies.json";
    public static final String CONSTANTS = "gamedata/core/era/livinghistory.json";

    private static volatile LivingHistoryData shipped;

    private final Map<String, Body> bodies;
    private final Constants constants;

    public LivingHistoryData(Map<String, Body> bodies, Constants constants) {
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
        return new LivingHistoryData(out, constantsJson == null ? null : constants(new JsonReader().parse(constantsJson)));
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
                b.getDouble("majority"));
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
