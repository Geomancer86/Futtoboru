package com.rndmodgames.futtoboru.engine.grounds;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;

/**
 * PITCH-01a: each ground's own pitch: size (yards, within the 1888 Laws), slope and surface from {@link #PATH}
 * ({@code gamedata/core/grounds.json} is not edited, D42). Most entries are placeholders (D30); the file says which
 * fields are sourced. PITCH-01b: moved here (engine side, next to {@link Turf}) from
 * {@code match.ecs.view} so the engine reads it without depending on the viewer: the ECS engine plays on this pitch ({@code EcsMatchEngineAdapter.pitchOf}: size, slope and turf) and the
 * viewer draws the same one ({@code view.PitchStyles} gives its look), so the drawn and simulated pitches agree.
 */
public final class GroundPitches {

    public static final String PATH = "gfx/ground_pitches.json";
    public static final int SCHEMA_VERSION = 1;

    /** Which end the pitch falls to. The viewer draws the town end on the right (+x) and the country end on the left. */
    public enum Toward {
        NONE, TOWN, COUNTRY
    }

    /** The kind of turf. */
    public enum Surface {
        LAWN(0.3), CRICKET(0.5), GRASS(0.6), ROUGH(1.1), SANDY(0.8);

        private final double wear;

        Surface(double wear) {
            this.wear = wear;
        }

        /** How fast this turf wears (grass 0.6; PITCH-01b: a rough pitch goes bare sooner), placeholder. */
        public double wear() {
            return wear;
        }
    }

    /**
     * One ground's pitch.
     *
     * @param lengthYd goal line to goal line, yards
     * @param widthYd  touchline to touchline, yards
     * @param toward   the end it falls to (NONE: flat)
     * @param fallM    metres from end to end (0 when flat)
     */
    public record Pitch(double lengthYd, double widthYd, Toward toward, double fallM, Surface surface,
            boolean placeholder) {

        /** The pitch every match had before PITCH-01a: 110 x 70 yd, flat, worn grass. */
        public static final Pitch DEFAULT = new Pitch(PitchParams.DEFAULT_LENGTH_YD, PitchParams.DEFAULT_WIDTH_YD,
                Toward.NONE, 0, Surface.GRASS, true);

        public boolean sloped() {
            return toward != Toward.NONE && fallM > 0;
        }

        /** The drawn geometry (1888 Laws; throws outside their limits). */
        public PitchGeometry geometry() {
            return new PitchGeometry(PitchParams.laws1888(lengthYd, widthYd));
        }

        /** The signed fall, metres: positive falls to the right (town, EAST) end, as the viewer's art reads it. */
        public double signedFallM() {
            return !sloped() ? 0 : toward == Toward.TOWN ? fallM : -fallM;
        }
    }

    private static volatile GroundPitches shared;

    private final Map<String, Pitch> pitches;

    private GroundPitches(Map<String, Pitch> pitches) {
        this.pitches = pitches;
    }

    /** The shipped file, loaded once; empty when it cannot be read (logged). */
    public static GroundPitches shared() {
        GroundPitches s = shared;
        if (s == null) {
            synchronized (GroundPitches.class) {
                s = shared;
                if (s == null) {
                    try {
                        s = parse(resource(PATH), groundIds(resource(GROUNDS_PATH)));
                    } catch (RuntimeException broken) {
                        com.rndmodgames.futtoboru.system.Log.error(com.rndmodgames.futtoboru.system.Log.ENGINE_MATCH,
                                "GroundPitches", "cannot load " + PATH + ": " + broken.getMessage());
                        s = new GroundPitches(Map.of());
                    }
                    shared = s;
                }
            }
        }
        return s;
    }

    /** The core pack's grounds, which every entry must name. */
    public static final String GROUNDS_PATH = "gamedata/core/grounds.json";

    /** The ground ids of a {@code grounds.json}. */
    public static Set<String> groundIds(String groundsJson) {
        JsonValue root = new JsonReader().parse(groundsJson);
        Set<String> ids = new HashSet<>();
        for (JsonValue g = root.child; g != null; g = g.next) {
            String id = g.getString("id", null);
            if (id != null) {
                ids.add(id);
            }
        }
        return ids;
    }

    public static GroundPitches parse(String json, Set<String> knownGrounds) {
        JsonValue root = new JsonReader().parse(json);
        if (root == null || !root.isObject() || root.getInt("schemaVersion", -1) != SCHEMA_VERSION) {
            throw new IllegalArgumentException(PATH + ": schemaVersion must be " + SCHEMA_VERSION);
        }
        JsonValue grounds = root.get("grounds");
        if (grounds == null || !grounds.isObject()) {
            throw new IllegalArgumentException(PATH + ": grounds must be an object");
        }
        Map<String, Pitch> out = new LinkedHashMap<>();
        for (JsonValue g = grounds.child; g != null; g = g.next) {
            if (!knownGrounds.contains(g.name)) {
                throw new IllegalArgumentException(PATH + ": unknown ground id " + g.name);
            }
            double length = g.getDouble("lengthYd", Double.NaN);
            double width = g.getDouble("widthYd", Double.NaN);
            if (!(length >= PitchParams.MIN_LENGTH_YD && length <= PitchParams.MAX_LENGTH_YD)
                    || !(width >= PitchParams.MIN_WIDTH_YD && width <= PitchParams.MAX_WIDTH_YD)) {
                throw new IllegalArgumentException(PATH + ": " + g.name + " is " + length + " x " + width
                        + " yd, outside the Laws' 100-200 x 50-100");
            }
            Toward toward = Toward.NONE;
            double fall = 0;
            JsonValue slope = g.get("slope");
            if (slope != null) {
                toward = switch (slope.getString("toward", "")) {
                case "town" -> Toward.TOWN;
                case "country" -> Toward.COUNTRY;
                default -> throw new IllegalArgumentException(PATH + ": " + g.name + " slope.toward is town or country");
                };
                fall = slope.getDouble("fallM", -1);
                if (!(fall > 0 && fall <= 5)) {
                    throw new IllegalArgumentException(PATH + ": " + g.name + " slope.fallM must be above 0 and at most 5");
                }
            }
            Surface surface;
            try {
                surface = Surface.valueOf(g.getString("surface", "grass").toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException unknown) {
                throw new IllegalArgumentException(PATH + ": " + g.name + " has an unknown surface");
            }
            out.put(g.name, new Pitch(length, width, toward, fall, surface, g.getBoolean("placeholder", true)));
        }
        return new GroundPitches(Collections.unmodifiableMap(out));
    }

    private static String resource(String path) {
        try (InputStream in = GroundPitches.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException(path + " is missing from the classpath");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }

    /** The pitch of a ground, or null. */
    public Pitch pitch(String groundId) {
        return groundId == null ? null : pitches.get(groundId);
    }

    /** Ground ids with an entry. */
    public Set<String> groundIds() {
        return pitches.keySet();
    }

    /**
     * The pitch of the ground a match is played at, picked as {@code view.GroundSeed#of} does (the venue on a neutral
     * ground, else the home club's); {@link Pitch#DEFAULT} when the ground is unknown or has no entry.
     */
    public Pitch forMatch(boolean neutral, String venue, Function<String, Stadium> grounds, Stadium homeGround) {
        Stadium ground = neutral && venue != null ? grounds.apply(venue) : null;
        if (ground == null) {
            ground = homeGround;
        }
        Pitch p = ground == null ? null : pitch(ground.getDataId());
        return p == null ? Pitch.DEFAULT : p;
    }

    /** The pitch of a stadium, or null when it has no entry (for the cards). */
    public Pitch forGround(Stadium ground) {
        return ground == null ? null : pitch(ground.getDataId());
    }
}
