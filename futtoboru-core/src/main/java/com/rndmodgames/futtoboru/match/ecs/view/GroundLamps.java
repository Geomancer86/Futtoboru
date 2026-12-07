package com.rndmodgames.futtoboru.match.ecs.view;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * VIEW-LAMPS-ERA: the street lamps of one ground, optional. {@link #PATH} may list, for a ground id of the core pack, the
 * lamp points of its street as seen in the skyline strip: a place along the strip (0..1 of its width) and the height of
 * the lamp head (rows above street level). A ground with no entry keeps the generated layout of {@link SkylineLamps}.
 * View only; never read by the match. Read like {@link GroundStands}: a ground id the game does not know, a lamp out
 * of range or an empty list fails the load.
 */
public final class GroundLamps {

    public static final String PATH = "gfx/ground_lamps.json";
    public static final int SCHEMA_VERSION = 1;
    /** Lamp head heights allowed (rows above the strip's foot). */
    static final int HEIGHT_MIN = 2;
    static final int HEIGHT_MAX = 16;

    /** The lamp points of one ground: place along the strip 0..1 and head height, lamp by lamp. */
    public record Points(String groundId, double[] along, int[] height) {
        public int size() {
            return along.length;
        }

        /** Strip column of lamp {@code i} on a strip {@code width} wide. */
        public int column(int i, int width) {
            return Math.floorMod((int) Math.round(along[i] * width), width);
        }
    }

    private static volatile GroundLamps shared;

    private final Map<String, Points> grounds;

    private GroundLamps(Map<String, Points> grounds) {
        this.grounds = grounds;
    }

    /** The shipped descriptor, loaded once; empty (logged) when it cannot be read: every ground keeps the generated lamps. */
    public static GroundLamps shared() {
        GroundLamps s = shared;
        if (s == null) {
            synchronized (GroundLamps.class) {
                s = shared;
                if (s == null) {
                    try {
                        s = parse(resource(PATH), GroundStands.groundIds(resource(GroundStands.GROUNDS_PATH)));
                    } catch (RuntimeException broken) {
                        com.rndmodgames.futtoboru.system.Log.error(com.rndmodgames.futtoboru.system.Log.ENGINE_MATCH,
                                "GroundLamps", "cannot load " + PATH + ": " + broken.getMessage());
                        s = new GroundLamps(Map.of());
                    }
                    shared = s;
                }
            }
        }
        return s;
    }

    /** The lamp points of a ground, or null (no entry, or no id): the generated lamps. */
    public Points points(String groundId) {
        return groundId == null ? null : grounds.get(groundId);
    }

    public Set<String> groundIds() {
        return grounds.keySet();
    }

    public static GroundLamps parse(String json, Set<String> knownGrounds) {
        JsonValue root = new JsonReader().parse(json);
        if (root == null || !root.isObject() || root.getInt("schemaVersion", -1) != SCHEMA_VERSION) {
            throw new IllegalArgumentException(PATH + ": not an object of schemaVersion " + SCHEMA_VERSION);
        }
        Map<String, Points> out = new HashMap<>();
        Set<String> seen = new HashSet<>();
        JsonValue list = root.get("grounds");
        for (JsonValue g = list == null ? null : list.child; g != null; g = g.next) {
            String id = g.getString("ground", "");
            if (!knownGrounds.contains(id)) {
                throw new IllegalArgumentException(PATH + ": unknown ground `" + id + "`");
            }
            if (!seen.add(id)) {
                throw new IllegalArgumentException(PATH + ": ground `" + id + "` listed twice");
            }
            JsonValue lamps = g.get("lamps");
            int n = lamps == null ? 0 : lamps.size;
            if (n < 1 || n > SkylineLamps.MAX_LAMPS) {
                throw new IllegalArgumentException(PATH + ": `" + id + "` needs 1.." + SkylineLamps.MAX_LAMPS + " lamps");
            }
            double[] along = new double[n];
            int[] height = new int[n];
            int k = 0;
            for (JsonValue p = lamps.child; p != null; p = p.next, k++) {
                double a = p.get(0).asDouble();
                int h = p.get(1).asInt();
                if (!(a >= 0 && a < 1) || h < HEIGHT_MIN || h > HEIGHT_MAX) {
                    throw new IllegalArgumentException(PATH + ": `" + id + "` lamp " + k + " out of range");
                }
                along[k] = a;
                height[k] = h;
            }
            out.put(id, new Points(id, along, height));
        }
        return new GroundLamps(out);
    }

    private static String resource(String path) {
        try (InputStream in = GroundLamps.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException(path + " is missing from the classpath");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }
}
