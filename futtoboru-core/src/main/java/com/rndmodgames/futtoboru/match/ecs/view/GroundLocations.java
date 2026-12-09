package com.rndmodgames.futtoboru.match.ecs.view;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Stadium;

/**
 * STANDS-ALL: where each ground is, for the sun and the dusk of the match viewer: a town and a latitude/longitude per
 * ground id from {@link #PATH} (view-side data; {@code gamedata/core} has no coordinates, D42). Town-level and
 * placeholder (D30). A ground with no entry gives NaN, which the caller replaces by the home club's town
 * ({@link GroundPlaces}) and in the end by {@link LightGrade#DEFAULT_LATITUDE}. View only: never read by the match.
 */
public final class GroundLocations {

    public static final String PATH = "gfx/ground_locations.json";
    public static final int SCHEMA_VERSION = 1;

    /** One ground's place: degrees north and east. */
    public record Place(String town, double lat, double lon) {
    }

    private static volatile GroundLocations shared;

    private final Map<String, Place> places;

    private GroundLocations(Map<String, Place> places) {
        this.places = places;
    }

    /** The shipped file, loaded once; empty when it cannot be read (logged). */
    public static GroundLocations shared() {
        GroundLocations s = shared;
        if (s == null) {
            synchronized (GroundLocations.class) {
                s = shared;
                if (s == null) {
                    try {
                        s = parse(resource(PATH), GroundStands.groundIds(resource(GroundStands.GROUNDS_PATH)));
                    } catch (RuntimeException broken) {
                        com.rndmodgames.futtoboru.system.Log.error(com.rndmodgames.futtoboru.system.Log.ENGINE_MATCH,
                                "GroundLocations", "cannot load " + PATH + ": " + broken.getMessage());
                        s = new GroundLocations(Map.of());
                    }
                    shared = s;
                }
            }
        }
        return s;
    }

    public static GroundLocations parse(String json, Set<String> knownGrounds) {
        JsonValue root = new JsonReader().parse(json);
        if (root == null || !root.isObject() || root.getInt("schemaVersion", -1) != SCHEMA_VERSION) {
            throw new IllegalArgumentException(PATH + ": schemaVersion must be " + SCHEMA_VERSION);
        }
        JsonValue grounds = root.get("grounds");
        if (grounds == null || !grounds.isObject()) {
            throw new IllegalArgumentException(PATH + ": grounds must be an object");
        }
        Map<String, Place> out = new LinkedHashMap<>();
        for (JsonValue g = grounds.child; g != null; g = g.next) {
            if (!knownGrounds.contains(g.name)) {
                throw new IllegalArgumentException(PATH + ": unknown ground id " + g.name);
            }
            double lat = g.getDouble("lat", Double.NaN);
            double lon = g.getDouble("lon", Double.NaN);
            if (!(lat >= -90 && lat <= 90) || !(lon >= -180 && lon <= 180)) {
                throw new IllegalArgumentException(PATH + ": " + g.name + " needs lat -90..90 and lon -180..180");
            }
            out.put(g.name, new Place(g.getString("town", ""), lat, lon));
        }
        return new GroundLocations(Collections.unmodifiableMap(out));
    }

    private static String resource(String path) {
        try (InputStream in = GroundLocations.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException(path + " is missing from the classpath");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }

    /** The place of a ground, or null. */
    public Place place(String groundId) {
        return groundId == null ? null : places.get(groundId);
    }

    /** Ground ids with an entry. */
    public Set<String> groundIds() {
        return places.keySet();
    }

    /** Degrees north of a ground, NaN when unknown. */
    public double latitude(String groundId) {
        Place p = place(groundId);
        return p == null ? Double.NaN : p.lat();
    }

    /** Degrees east of a ground, NaN when unknown. */
    public double longitude(String groundId) {
        Place p = place(groundId);
        return p == null ? Double.NaN : p.lon();
    }

    /**
     * The place of the ground a match is played at, picked as {@link GroundStands#forMatch} does (the venue on a
     * neutral ground, else the home club's); null when unknown.
     */
    public Place forMatch(boolean neutral, String venue, Function<String, Stadium> grounds, Stadium homeGround) {
        Stadium ground = neutral && venue != null ? grounds.apply(venue) : null;
        if (ground == null) {
            ground = homeGround;
        }
        return ground == null ? null : place(ground.getDataId());
    }
}
