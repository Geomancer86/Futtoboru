package com.rndmodgames.futtoboru.system.newgame;

import java.util.Locale;

/**
 * SET-PRESET: the Realism preset dial of the New Career World step (SETTINGS_V2 section 3, ROADMAP D48: Historical is
 * the default). A preset sets the World options it governs; a hand change of one of them turns the dial to Custom. The
 * chosen preset is kept with the world ({@link WorldOptions#PRESET}).
 *
 * <p>Only options that exist are governed: today that is money and inflation ({@link Inflation}). TODO(post-1.0): the
 * Sandbox preset (fully random divergence, generated world) and the divergence, world source and institution backing
 * rows of each preset, once those options exist; add a field here and apply it in {@link #apply()}.
 */
public enum RealismPreset {

    /** the intended game: period money with historical inflation */
    HISTORICAL("historical", Inflation.HISTORICAL),
    /** a smoother pace: reduced inflation */
    BALANCED("balanced", Inflation.REDUCED),
    /** any mix of the rows, set by hand */
    CUSTOM("custom", null);

    /** the preset of a new career (D48) */
    public static final RealismPreset DEFAULT = HISTORICAL;

    private final String id;
    private final String inflation;

    RealismPreset(String id, String inflation) {
        this.id = id;
        this.inflation = inflation;
    }

    /** the stable id kept in the save */
    public String id() {
        return id;
    }

    /** the inflation mode this preset sets, or null (Custom keeps what is there) */
    public String inflation() {
        return inflation;
    }

    /** the language key naming the preset */
    public String labelKey() {
        return "newgame_preset_" + id;
    }

    /** the language key of its one-line "why" */
    public String whyKey() {
        return "newgame_preset_" + id + "_why";
    }

    /** sets the World options this preset governs (Custom changes nothing) */
    public void apply() {
        if (inflation != null) {
            Inflation.select(inflation);
        }
    }

    /** the dial after the player changes one governed option by hand: always Custom */
    public static RealismPreset afterHandChange() {
        return CUSTOM;
    }

    /** {@code value} as a preset; anything unknown (or nothing) is the default */
    public static RealismPreset parse(String value) {
        if (value != null) {
            String v = value.trim().toLowerCase(Locale.ROOT);
            for (RealismPreset preset : values()) {
                if (preset.id.equals(v)) {
                    return preset;
                }
            }
        }
        return DEFAULT;
    }

    public boolean nonDefault() {
        return this != DEFAULT;
    }
}
