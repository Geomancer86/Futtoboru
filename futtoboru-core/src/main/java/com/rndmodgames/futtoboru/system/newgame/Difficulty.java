package com.rndmodgames.futtoboru.system.newgame;

import java.util.Locale;

/**
 * DIFF-01 (docs/design/DIFFICULTY.md section 1, D67): how forgiving the game is to the player's own man and his
 * committee. Normal is the vision and carries no label and no mark in the save. Easy and Hard are named sets of visible
 * modifiers ({@link DifficultyMods}); Custom is any row by hand (DIFF-03). Nothing reads the level yet (DIFF-02,
 * CAREER-04), and the AI is never affected (D31).
 */
public enum Difficulty {

    /** "A kindly committee": game aids */
    EASY("easy", 0),
    /** the vision: no aid, no burden, no label */
    NORMAL("normal", 2),
    /** "A hard club": game burdens */
    HARD("hard", 3),
    /** any row by hand: the badge of a career with any aid or burden set singly */
    CUSTOM("custom", 1);

    /** the default level */
    public static final Difficulty DEFAULT = NORMAL;

    private final String id;
    private final int easeRank;

    Difficulty(String id, int easeRank) {
        this.id = id;
        this.easeRank = easeRank;
    }

    /** the stable id kept in the save ({@link DifficultyOptions#DIFFICULTY}) */
    public String id() {
        return id;
    }

    /** language key of the name */
    public String labelKey() {
        return "difficulty_" + id;
    }

    /** language key of the subtitle ("A kindly committee", "A hard club"), or null for Normal and Custom */
    public String subtitleKey() {
        return this == EASY || this == HARD ? "difficulty_" + id + "_sub" : null;
    }

    /** language key of the one-line "why" */
    public String whyKey() {
        return "difficulty_" + id + "_why";
    }

    public boolean nonDefault() {
        return this != DEFAULT;
    }

    /** lower is easier: Easy 0, Custom 1, Normal 2, Hard 3 (the order "Make it easier" and the floor follow) */
    public int easeRank() {
        return easeRank;
    }

    /** true when this level is easier than {@code other} */
    public boolean easierThan(Difficulty other) {
        return other != null && easeRank < other.easeRank;
    }

    /** the next easier level a player may step to (Hard to Normal, Normal and Custom to Easy), or null at Easy */
    public Difficulty oneEasier() {
        return switch (this) {
        case HARD -> NORMAL;
        case NORMAL, CUSTOM -> EASY;
        case EASY -> null;
        };
    }

    /** {@code value} as a level; anything unknown (or nothing) is Normal */
    public static Difficulty parse(String value) {
        if (value != null) {
            String v = value.trim().toLowerCase(Locale.ROOT);
            for (Difficulty level : values()) {
                if (level.id.equals(v)) {
                    return level;
                }
            }
        }
        return DEFAULT;
    }
}
