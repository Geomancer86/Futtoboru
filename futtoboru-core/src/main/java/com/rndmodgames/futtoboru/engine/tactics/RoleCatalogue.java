package com.rndmodgames.futtoboru.engine.tactics;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.positions.Place;
import com.rndmodgames.futtoboru.engine.positions.Places;

/**
 * TAC66-09 (D84 Q-2): the dated roles of {@code gamedata/core/tactics/roles.json}: a role per kind of place, set on a
 * slot of a tactic's shape ({@link com.rndmodgames.futtoboru.data.Tactic#getRole}). Read by {@link TacticCompiler}
 * (per slot, no engine knob consumed yet). Gates are those of the catalogue's steps, through {@link TacticEra}.
 * A slot with no role plays its shape's own duty.
 */
public final class RoleCatalogue {

    /** The file, relative to the class path root. */
    public static final String FILE = "gamedata/core/tactics/roles.json";

    /**
     * One role. {@code duty} is a {@code match.ecs.body.Shape.Duty} name (null: the shape's own); {@code knobs} are
     * per-man deltas for the engine (TAC66-10: {@code width} and the duty are read per slot by the ECS anchors);
     * {@code instantAttack}/{@code instantDefence} the instant result's multipliers for one man in the role (1: none).
     */
    public record Role(String id, List<String> places, String labelKey, String doesKey, String whyKey, String duty,
            Map<String, Double> knobs, Integer fromSeason, Integer untilSeason, Map<String, Integer> countryFrom,
            String eraFrom, String eraUntil, double instantAttack, double instantDefence) {

        public Role {
            places = List.copyOf(places);
            knobs = Collections.unmodifiableMap(new TreeMap<>(knobs));
            countryFrom = Collections.unmodifiableMap(new TreeMap<>(countryFrom));
        }

        /** True when the laws of the season starting in {@code season} allow it in {@code country} (null: unknown). */
        public boolean allowedIn(int season, String country) {
            return TacticEra.allowedIn(eraFrom, eraUntil, fromSeason, untilSeason, countryFrom, season, country);
        }

        /** True when a slot holding {@code position} may take it (one of its places reads that stored position). */
        public boolean fits(Position position) {
            for (Place p : Places.allPlaces()) {
                if (places.contains(p.id()) && p.from().contains(position)) {
                    return true;
                }
            }
            return false;
        }
    }

    private static volatile RoleCatalogue core;

    private final Map<String, Role> roles;
    /** REV65-11: how far a disc may move off its spot on the tactics board (shares of half the length / width). */
    private final double offsetDepth;
    private final double offsetLateral;
    /** TAC66-29: the instant factors of a named man-marker (null: the file has none). */
    private NamedMarker namedMarker;

    /** TAC66-29: a named man-marker's instant factors for his side from {@code fromSeason} (placeholder, D30). */
    public record NamedMarker(int fromSeason, double attack, double defence) {
    }

    /** @return the named man-marker's instant factors, or null when the file has none */
    public NamedMarker namedMarker() {
        return namedMarker;
    }

    /** REV65-11: the bounds when the file names none (placeholder, D30). */
    static final double OFFSET_DEPTH_DEFAULT = 0.10, OFFSET_LATERAL_DEFAULT = 0.20;

    private RoleCatalogue(Map<String, Role> roles) {
        this(roles, OFFSET_DEPTH_DEFAULT, OFFSET_LATERAL_DEFAULT);
    }

    private RoleCatalogue(Map<String, Role> roles, double offsetDepth, double offsetLateral) {
        this.roles = roles;
        this.offsetDepth = offsetDepth;
        this.offsetLateral = offsetLateral;
    }

    /**
     * REV65-11: the furthest a disc may stand off its spot toward either goal on the tactics board, a share of half the
     * length ({@code discOffset.depth} of the file).
     */
    public double offsetDepthBound() {
        return offsetDepth;
    }

    /** REV65-11: likewise across, a share of half the width ({@code discOffset.lateral}). */
    public double offsetLateralBound() {
        return offsetLateral;
    }

    /** The core catalogue (an empty one when the file is missing). */
    public static RoleCatalogue loadDefault() {
        RoleCatalogue c = core;
        if (c == null) {
            String text = readResource(FILE);
            c = text == null ? new RoleCatalogue(Map.of()) : parse(text, TacticTimeline.loadDefault());
            core = c;
        }
        return c;
    }

    /** @return the role with this id, or null */
    public Role role(String id) {
        return id == null ? null : roles.get(id);
    }

    /** The roles in file order. */
    public List<Role> roles() {
        return new ArrayList<>(roles.values());
    }

    /** The roles a slot holding {@code position} may be given in {@code season} in {@code country}, file order. */
    public List<Role> offered(Position position, int season, String country) {
        List<Role> out = new ArrayList<>();
        for (Role r : roles.values()) {
            if (r.fits(position) && r.allowedIn(season, country)) {
                out.add(r);
            }
        }
        return out;
    }

    /** A catalogue from the text of a {@code roles.json}. Throws on a row the compiler cannot run with. */
    public static RoleCatalogue parse(String json) {
        return parse(json, TacticTimeline.EMPTY);
    }

    /** TAC66-20: {@link #parse(String)} with the role rows of a {@link TacticTimeline} laid over each role's {@code countryFrom}. */
    static RoleCatalogue parse(String json, TacticTimeline timeline) {
        JsonValue root = new JsonReader().parse(json);
        if (root == null || !root.isObject() || root.getInt("version", 0) != 1) {
            throw new IllegalArgumentException("tactics/roles.json: version must be 1");
        }
        Map<String, Role> out = new LinkedHashMap<>();
        JsonValue list = root.get("roles");
        for (JsonValue r = list == null ? null : list.child; r != null; r = r.next) {
            String id = r.getString("id");
            List<String> places = new ArrayList<>();
            JsonValue pl = r.get("places");
            for (JsonValue p = pl == null ? null : pl.child; p != null; p = p.next) {
                places.add(p.asString());
            }
            Map<String, Double> knobs = new TreeMap<>();
            JsonValue k = r.get("knobs");
            for (JsonValue e = k == null ? null : k.child; e != null; e = e.next) {
                knobs.put(e.name, e.asDouble());
            }
            Map<String, Integer> countryFrom = new TreeMap<>();
            JsonValue cf = r.get("countryFrom");
            for (JsonValue e = cf == null ? null : cf.child; e != null; e = e.next) {
                countryFrom.put(e.name, e.asInt());
            }
            countryFrom = new TreeMap<>(timeline.overlay("role", id, countryFrom));
            if (out.put(id, new Role(id, places, r.getString("labelKey", null), r.getString("doesKey", null),
                    r.getString("whyKey", null), r.getString("duty", null), knobs,
                    r.has("fromSeason") ? r.getInt("fromSeason") : null,
                    r.has("untilSeason") ? r.getInt("untilSeason") : null, countryFrom, r.getString("eraFrom", null),
                    r.getString("eraUntil", null), instant(r, "attack"), instant(r, "defence"))) != null) {
                throw new IllegalArgumentException("tactics/roles.json: role " + id + " twice");
            }
        }
        JsonValue off = root.get("discOffset");
        RoleCatalogue c = new RoleCatalogue(out,
                off == null ? OFFSET_DEPTH_DEFAULT : off.getDouble("depth", OFFSET_DEPTH_DEFAULT),
                off == null ? OFFSET_LATERAL_DEFAULT : off.getDouble("lateral", OFFSET_LATERAL_DEFAULT));
        JsonValue nm = root.get("namedMarker");
        if (nm != null) {
            c.namedMarker = new NamedMarker(nm.getInt("fromSeason", 0), nm.getDouble("attack", 1.0),
                    nm.getDouble("defence", 1.0));
        }
        return c;
    }

    /** TAC66-10: a role's instant multiplier ({@code instant.attack} / {@code instant.defence}); 1 when absent. */
    private static double instant(JsonValue role, String key) {
        JsonValue in = role.get("instant");
        return in == null ? 1.0 : in.getDouble(key, 1.0);
    }

    private static String readResource(String path) {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = RoleCatalogue.class.getClassLoader();
        }
        try (InputStream in = cl.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
}
