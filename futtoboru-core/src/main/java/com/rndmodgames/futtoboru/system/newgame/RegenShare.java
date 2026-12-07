package com.rndmodgames.futtoboru.system.newgame;

import java.util.Locale;

/**
 * RG-7 (REGENS section 7): how many of the generated newcomers are regens, as the New Game "Regen share" dial.
 * Some is the default and leaves no mark in the save. The shares are placeholders (D30); Some is the 35% of RG-5.
 */
public enum RegenShare {

    FEW("few", 0.15), // placeholder (D30)
    SOME("some", 0.35), // placeholder (D30)
    MOST("most", 0.70); // placeholder (D30)

    public static final RegenShare DEFAULT = SOME;

    private final String id;
    private final double share;

    RegenShare(String id, double share) {
        this.id = id;
        this.share = share;
    }

    /** the stable id kept in the save ({@link WorldOptions#REGEN_SHARE}) */
    public String id() {
        return id;
    }

    /** the chance a generated newcomer of the right age is a regen */
    public double share() {
        return share;
    }

    /** language key of the word */
    public String labelKey() {
        return "regen_share_" + id;
    }

    public boolean nonDefault() {
        return this != DEFAULT;
    }

    /** {@code value} as a share; anything unknown (or nothing) is Some */
    public static RegenShare parse(String value) {
        if (value != null) {
            String v = value.trim().toLowerCase(Locale.ROOT);
            for (RegenShare s : values()) {
                if (s.id.equals(v)) {
                    return s;
                }
            }
        }
        return DEFAULT;
    }
}
