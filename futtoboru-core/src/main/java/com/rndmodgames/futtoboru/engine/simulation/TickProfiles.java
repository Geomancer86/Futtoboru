package com.rndmodgames.futtoboru.engine.simulation;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.TickProfile;

/**
 * E-19d (D14): which {@link TickProfile} a match runs, from {@code gamedata/core/engine/ticks.json}. A watched match
 * runs the {@code watched} profile; a match nobody watches runs its competition's {@code unwatched} profile, or the
 * default {@code unwatched} one (no {@code competition}) when its competition has none, a friendly included.
 * ENG-30HZ (FUT-03 A-12 option C): with no default {@code unwatched} record, a match nobody watches runs the
 * {@code watched} clock and its tuning, so one clock plays every match (the core pack today).
 * Without the file (or any record) the engine's full clock ({@link TickProfile#FULL}) is used.
 *
 * A profile may carry its own calibration ({@code tuning}: parameter path to value, e.g. {@code "ai.shotRangeM": 25}),
 * applied on top of the engine's parameters whenever a match runs at that clock, a replay included (§6: a coarser
 * profile is calibrated separately).
 *
 * E-19e: a profile may also give {@code aiBands}, perception and decision rates by distance to the ball
 * ({@code [{"withinM": 20, "every": 1}, ..., {"every": 3}]}: ascending ranges, the last one without a range), set on
 * {@code AiParams.bandWithinM} / {@code bandEvery} for that clock.
 */
public final class TickProfiles {

    public static final String RESOURCE = "gamedata/core/engine/ticks.json";

    /** Keys of the {@code aiBands} in a profile's tuning map (range and rate of band k). */
    static final String BAND_WITHIN = "aiBands.withinM.";
    static final String BAND_EVERY = "aiBands.every.";

    private final TickProfile watched;
    private final TickProfile unwatchedDefault;
    private final Map<String, TickProfile> unwatchedByCompetition;
    private final Map<TickProfile, Map<String, Double>> tuning;

    TickProfiles(TickProfile watched, TickProfile unwatchedDefault, Map<String, TickProfile> unwatchedByCompetition) {
        this(watched, unwatchedDefault, unwatchedByCompetition, Map.of());
    }

    TickProfiles(TickProfile watched, TickProfile unwatchedDefault, Map<String, TickProfile> unwatchedByCompetition,
            Map<TickProfile, Map<String, Double>> tuning) {
        this.watched = watched;
        this.unwatchedDefault = unwatchedDefault;
        this.unwatchedByCompetition = unwatchedByCompetition;
        this.tuning = tuning;
    }

    private static TickProfiles defaults;

    /** The profiles of the core pack (read once). */
    public static synchronized TickProfiles loadDefault() {
        if (defaults == null) {
            defaults = parse(readResource(RESOURCE));
        }
        return defaults;
    }

    /** The full clock for every match (tests, calibration of the watched profile). */
    public static TickProfiles full() {
        return new TickProfiles(TickProfile.FULL, TickProfile.FULL, Map.of());
    }

    /**
     * CAL-WATCHED: these profiles with every match on the watched clock and its tuning, as if someone watched each one
     * (calibration of the watched profile).
     */
    public TickProfiles watchedEverywhere() {
        return new TickProfiles(watched, watched, Map.of(), tuning);
    }

    /** Profiles from the text of a {@code ticks.json} (null or empty: the full clock everywhere). */
    public static TickProfiles parse(String json) {
        TickProfile watched = TickProfile.FULL;
        TickProfile unwatched = null;
        Map<String, TickProfile> byCompetition = new LinkedHashMap<>();
        Map<TickProfile, Map<String, Double>> tuning = new LinkedHashMap<>();
        if (json != null && !json.isBlank()) {
            for (JsonValue r = new JsonReader().parse(json).child; r != null; r = r.next) {
                TickProfile p = new TickProfile(r.getInt("tickHz"), r.getInt("ballSubsteps"),
                        r.getInt("thinkEveryTicks"), r.getInt("thinksPerCycle", 1));
                String use = r.getString("use");
                String competition = r.getString("competition", null);
                if ("watched".equals(use)) {
                    watched = p;
                } else if ("unwatched".equals(use)) {
                    if (competition == null) {
                        unwatched = p;
                    } else {
                        byCompetition.put(competition, p);
                    }
                } else {
                    throw new IllegalArgumentException("ticks.json: unknown use `" + use + "`");
                }
                JsonValue t = r.get("tuning");
                JsonValue bands = r.get("aiBands");
                if ((t != null && t.child != null) || (bands != null && bands.child != null)) {
                    Map<String, Double> values = new LinkedHashMap<>();
                    for (JsonValue v = t == null ? null : t.child; v != null; v = v.next) {
                        values.put(v.name, v.asDouble());
                    }
                    int k = 0;
                    for (JsonValue v = bands == null ? null : bands.child; v != null; v = v.next, k++) {
                        if (v.has("withinM")) {
                            values.put(BAND_WITHIN + k, v.getDouble("withinM"));
                        }
                        values.put(BAND_EVERY + k, (double) v.getInt("every"));
                    }
                    Map<String, Double> before = tuning.putIfAbsent(p, Collections.unmodifiableMap(values));
                    if (before != null && !before.equals(values)) {
                        throw new IllegalArgumentException("ticks.json: two tunings for the clock " + p.encode());
                    }
                }
            }
        }
        // ENG-30HZ: no default unwatched record, the one clock (the watched one) for every match
        return new TickProfiles(watched, unwatched != null ? unwatched : watched, byCompetition, tuning);
    }

    /** The clock of a match someone watches. */
    public TickProfile watched() {
        return watched;
    }

    /** The clock of a match nobody watches, by its competition's data id (null: a friendly or unknown). */
    public TickProfile unwatched(String competition) {
        TickProfile p = competition != null ? unwatchedByCompetition.get(competition) : null;
        return p != null ? p : unwatchedDefault;
    }

    /** The calibration of a clock (empty: none). */
    public Map<String, Double> tuning(TickProfile profile) {
        return tuning.getOrDefault(profile, Map.of());
    }

    /** {@code base} on the clock {@code profile} with that clock's calibration; {@code base} itself when nothing moves. */
    public PhysicsParams apply(PhysicsParams base, TickProfile profile) {
        Map<String, Double> t = tuning(profile);
        if (t.isEmpty() && profile.equals(TickProfile.of(base))) {
            return base;
        }
        Map<String, Double> plain = new LinkedHashMap<>();
        java.util.List<Double> within = new java.util.ArrayList<>();
        java.util.List<Integer> every = new java.util.ArrayList<>();
        for (Map.Entry<String, Double> e : t.entrySet()) {
            if (e.getKey().startsWith(BAND_WITHIN)) {
                within.add(e.getValue());
            } else if (e.getKey().startsWith(BAND_EVERY)) {
                every.add((int) Math.round(e.getValue()));
            } else {
                plain.put(e.getKey(), e.getValue());
            }
        }
        PhysicsParams p = base.withTicks(profile).withTuning(plain);
        if (!every.isEmpty()) {
            p = p.withAiBands(within.stream().mapToDouble(Double::doubleValue).toArray(),
                    every.stream().mapToInt(Integer::intValue).toArray());
        }
        return p;
    }

    private static String readResource(String path) {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = TickProfiles.class.getClassLoader();
        }
        try (InputStream in = cl.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
}
