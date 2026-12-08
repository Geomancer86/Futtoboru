package com.rndmodgames.futtoboru.match.ecs.view;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.time.LocalDate;
import java.util.Set;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * VIEW-STEAM: the grounds flagged as beside a railway, for the {@code train-steam} look ({@link TrainSteam}). Read like
 * {@link GroundLamps} from {@link #PATH}: each entry names a ground id of the core or a season pack, a {@code status} ({@code sourced}
 * or {@code placeholder}, D30) and a source note, and optional inclusive {@code from}/{@code to} years the line and ground allow. View only; never read by the match. An unknown ground id or a
 * listing twice fails the load (every ground is then unflagged, logged).
 */
public final class GroundRailways {

    public static final String PATH = "gfx/ground_railways.json";
    public static final int SCHEMA_VERSION = 1;

    private static volatile GroundRailways shared;

    /** One flagged ground; {@code from}/{@code to} are inclusive years of the line beside it (0 = open ended). */
    private record Entry(String status, int from, int to) {
        boolean covers(int year) {
            return (from == 0 || year >= from) && (to == 0 || year <= to);
        }
    }

    private final Map<String, Entry> grounds;

    private GroundRailways(Map<String, Entry> grounds) {
        this.grounds = grounds;
    }

    public static GroundRailways shared() {
        GroundRailways s = shared;
        if (s == null) {
            synchronized (GroundRailways.class) {
                s = shared;
                if (s == null) {
                    try {
                        s = parse(resource(PATH), packGroundIds());
                    } catch (RuntimeException broken) {
                        com.rndmodgames.futtoboru.system.Log.error(com.rndmodgames.futtoboru.system.Log.ENGINE_MATCH,
                                "GroundRailways", "cannot load " + PATH + ": " + broken.getMessage());
                        s = new GroundRailways(Map.of());
                    }
                    shared = s;
                }
            }
        }
        return s;
    }

    /** Is the ground beside a railway; false for no id or an unlisted ground. */
    public boolean beside(String groundId) {
        return groundId != null && grounds.containsKey(groundId);
    }

    /** Is the ground beside a railway on that day: flagged, and the year inside its {@code from}/{@code to}. No day = any. */
    public boolean beside(String groundId, LocalDate day) {
        Entry e = groundId == null ? null : grounds.get(groundId);
        return e != null && (day == null || e.covers(day.getYear()));
    }

    /** {@code sourced} or {@code placeholder}, or null when the ground is not flagged. */
    public String status(String groundId) {
        Entry e = groundId == null ? null : grounds.get(groundId);
        return e == null ? null : e.status();
    }

    public Set<String> groundIds() {
        return grounds.keySet();
    }

    public static GroundRailways parse(String json, Set<String> knownGrounds) {
        JsonValue root = new JsonReader().parse(json);
        if (root == null || !root.isObject() || root.getInt("schemaVersion", -1) != SCHEMA_VERSION) {
            throw new IllegalArgumentException(PATH + ": not an object of schemaVersion " + SCHEMA_VERSION);
        }
        Map<String, Entry> out = new HashMap<>();
        JsonValue list = root.get("grounds");
        for (JsonValue g = list == null ? null : list.child; g != null; g = g.next) {
            String id = g.getString("ground", "");
            String status = g.getString("status", "");
            if (!knownGrounds.contains(id)) {
                throw new IllegalArgumentException(PATH + ": unknown ground `" + id + "`");
            }
            if (!status.equals("sourced") && !status.equals("placeholder")) {
                throw new IllegalArgumentException(PATH + ": `" + id + "` status must be sourced or placeholder");
            }
            int from = g.getInt("from", 0);
            int to = g.getInt("to", 0);
            if (to != 0 && from > to) {
                throw new IllegalArgumentException(PATH + ": `" + id + "` from is after to");
            }
            if (out.put(id, new Entry(status, from, to)) != null) {
                throw new IllegalArgumentException(PATH + ": ground `" + id + "` listed twice");
            }
        }
        return new GroundRailways(out);
    }

    /** Ground ids of the core pack and every season pack listed in {@code gamedata/index.txt}. */
    static Set<String> packGroundIds() {
        Set<String> ids = new java.util.HashSet<>();
        for (String line : resource("gamedata/index.txt").split("\\R")) {
            String pack = line.trim();
            if (pack.isEmpty() || pack.startsWith("#")) {
                continue;
            }
            String path = "gamedata/" + pack + "/grounds.json";
            if (GroundRailways.class.getClassLoader().getResource(path) != null) {
                ids.addAll(GroundStands.groundIds(resource(path)));
            }
        }
        return ids;
    }

    private static String resource(String path) {
        try (InputStream in = GroundRailways.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException(path + " is missing from the classpath");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }
}
