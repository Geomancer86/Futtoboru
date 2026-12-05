package com.rndmodgames.futtoboru.system.newgame;

import java.util.Locale;

/**
 * SET-PRESET: the Realism preset dial of the New Career World step (SETTINGS_V2 section 3, ROADMAP D48: Historical is
 * the default). A preset sets the World options it governs; a hand change of one of them turns the dial to Custom. The
 * chosen preset is kept with the world ({@link WorldOptions#PRESET}).
 *
 * <p>Only options that exist are governed: today that is money and inflation ({@link Inflation}). The Sandbox
 * preset (W-11) sets the world setting and starts the player's rule book ({@link #sandboxRules()}); its fully random
 * divergence and generated world, and the divergence, world source and institution backing rows of each preset, wait
 * for those options to exist (TODO(post-1.0)): add a field here and apply it in {@link #apply()}.
 */
public enum RealismPreset {

    /** the intended game: period money with historical inflation */
    HISTORICAL("historical", Inflation.HISTORICAL, WorldMode.HISTORICAL),
    /** a smoother pace: reduced inflation */
    BALANCED("balanced", Inflation.REDUCED, WorldMode.HISTORICAL),
    /** W-01 (D63): Living History: the world votes its own rules in (rules arrive with W-03 and after) */
    LIVING("living", Inflation.HISTORICAL, WorldMode.LIVING_HISTORY),
    /** W-01 (D63): Sandbox: anachronism, you choose the rules (the rule book, W-11) */
    SANDBOX("sandbox", Inflation.HISTORICAL, WorldMode.SANDBOX),
    /** any mix of the rows, set by hand */
    CUSTOM("custom", null, null);

    /** the preset of a new career (D48) */
    public static final RealismPreset DEFAULT = HISTORICAL;

    private final String id;
    private final String inflation;
    private final WorldMode worldMode;

    RealismPreset(String id, String inflation, WorldMode worldMode) {
        this.id = id;
        this.inflation = inflation;
        this.worldMode = worldMode;
    }

    /** W-01: the world setting this preset sets, or null (Custom keeps what is there) */
    public WorldMode worldMode() {
        return worldMode;
    }

    /** W-11: the rule book the preset starts with (Sandbox: every rule on its default); null for the other presets */
    public com.rndmodgames.futtoboru.engine.era.SandboxRules.Picks sandboxRules() {
        return this == SANDBOX ? new com.rndmodgames.futtoboru.engine.era.SandboxRules.Picks() : null;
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
