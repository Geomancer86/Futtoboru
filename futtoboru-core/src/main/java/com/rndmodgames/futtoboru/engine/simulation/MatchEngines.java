package com.rndmodgames.futtoboru.engine.simulation;

import java.util.Locale;

import com.rndmodgames.futtoboru.system.Log;

/**
 * Which {@link MatchEngine} plays the game's matches (E-17a, D33-1): {@code -Dfuttoboru.match.engine=instant|ecs},
 * read once when this class loads (at the first match); default {@code instant}. The ECS engine becomes the default
 * only when the producer flips it after calibration and the nightly soaks (D33-8). {@link #select(String)} is the
 * settings hook (and what soak runs and tests use); {@link #reset()} goes back to the startup choice.
 */
public final class MatchEngines {

    /** System property naming the engine. */
    public static final String PROPERTY = "futtoboru.match.engine";

    private static final String STARTUP = parse(System.getProperty(PROPERTY));
    private static volatile String selected = STARTUP;

    private MatchEngines() {
    }

    /** {@link MatchEngine#INSTANT} or {@link MatchEngine#ECS}; anything else (or nothing) is instant. */
    static String parse(String value) {
        if (value == null || value.isBlank()) {
            return MatchEngine.INSTANT;
        }
        String v = value.trim().toLowerCase(Locale.ROOT);
        if (MatchEngine.ECS.equals(v)) {
            return MatchEngine.ECS;
        }
        if (!MatchEngine.INSTANT.equals(v)) {
            Log.warn(Log.ENGINE_MATCH, "MatchEngines", "Unknown " + PROPERTY + "=" + value + ", using instant");
        }
        return MatchEngine.INSTANT;
    }

    /** Id of the engine new {@link MatchSimulator}s use. */
    public static String selectedId() {
        return selected;
    }

    /** A new engine of the selected kind. */
    public static MatchEngine selected() {
        return create(selected);
    }

    /**
     * MATCH-02: a new engine of the selected kind for the game: the instant result's interval words follow the
     * secretary's orders for his club ({@code playerClubId}, null: none) and the AI rule for every other side
     * ({@link IntervalWords#hook}).
     */
    public static MatchEngine forGame(Long playerClubId) {
        return MatchEngine.ECS.equals(selected) ? new EcsMatchEngineAdapter()
                : new InstantMatchEngine(IntervalWords.hook(playerClubId, null));
    }

    /** A new engine for {@code id} ({@link #parse} rules). */
    public static MatchEngine create(String id) {
        return MatchEngine.ECS.equals(parse(id)) ? new EcsMatchEngineAdapter() : new InstantMatchEngine();
    }

    /**
     * PT-C03: the engine that plays a match the player chose to watch: the ECS engine (the instant engine has nothing
     * to show). BUG-04: only offered while it is the selected engine ({@link #watchAvailable()}), so a watched match
     * never plays on another engine than the one Settings names.
     */
    public static MatchEngine watchEngine() {
        return create(MatchEngine.ECS);
    }

    /** BUG-04: a match can be watched only while the selected engine is the ECS one ("New (beta)" in Settings). */
    public static boolean watchAvailable() {
        return watchAvailable(selected);
    }

    /** BUG-04: {@link #watchAvailable()} for an engine id. */
    static boolean watchAvailable(String selectedId) {
        return MatchEngine.ECS.equals(parse(selectedId));
    }

    /** Settings hook: use {@code id} for the matches played from now on. */
    public static void select(String id) {
        selected = parse(id);
    }

    /**
     * U-13: the engine the player picked in Settings ({@code instant}/{@code ecs}). The command-line flag still wins
     * when it was given; otherwise the preference applies at once.
     */
    public static void applyPreference(String id) {
        selected = choose(System.getProperty(PROPERTY), id);
    }

    /** The flag when given, else the preference, else instant. */
    static String choose(String property, String preference) {
        return property != null && !property.isBlank() ? parse(property) : parse(preference);
    }

    /** True when the command-line flag fixes the engine (the Settings option then has no effect). */
    public static boolean flagGiven() {
        String v = System.getProperty(PROPERTY);
        return v != null && !v.isBlank();
    }

    /** Back to the engine chosen at startup. */
    public static void reset() {
        selected = STARTUP;
    }
}
