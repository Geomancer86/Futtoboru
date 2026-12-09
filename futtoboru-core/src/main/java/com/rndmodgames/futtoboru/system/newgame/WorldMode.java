package com.rndmodgames.futtoboru.system.newgame;

import java.util.Locale;

/**
 * W-01 (WORLD_SETTINGS section 1, D63): who decides when a rule or an invention arrives. Chosen at New Career and fixed
 * for the save (D63 Q4). Historical is the default and leaves no mark in the save. Living History and Sandbox are
 * recorded but their rules arrive later (W-03 and after): until then they play as Historical.
 */
public enum WorldMode {

    /** the calendar decides: every rule arrives on its sourced date */
    HISTORICAL("historical"),
    /** the world decides: simulated meetings vote the rules in */
    LIVING_HISTORY("living"),
    /** the player decides: anachronism, labelled */
    SANDBOX("sandbox");

    /** the default world mode */
    public static final WorldMode DEFAULT = HISTORICAL;

    private final String id;

    WorldMode(String id) {
        this.id = id;
    }

    /** the stable id kept in the save ({@link WorldOptions#WORLD_MODE}) */
    public String id() {
        return id;
    }

    /** language key of the name */
    public String labelKey() {
        return "world_mode_" + id;
    }

    /** language key of the subtitle ("The game's own history", "Anachronism"), or null for Historical */
    public String subtitleKey() {
        return this == HISTORICAL ? null : "world_mode_" + id + "_sub";
    }

    /** language key of the one-line "why" */
    public String whyKey() {
        return "world_mode_" + id + "_why";
    }

    public boolean nonDefault() {
        return this != DEFAULT;
    }

    /** {@code value} as a mode; anything unknown (or nothing) is Historical */
    public static WorldMode parse(String value) {
        if (value != null) {
            String v = value.trim().toLowerCase(Locale.ROOT);
            for (WorldMode mode : values()) {
                if (mode.id.equals(v)) {
                    return mode;
                }
            }
        }
        return DEFAULT;
    }
}
