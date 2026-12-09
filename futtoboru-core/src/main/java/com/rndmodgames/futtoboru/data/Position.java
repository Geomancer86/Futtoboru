package com.rndmodgames.futtoboru.data;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;

/**
 * A player's position. The first eight are the 2-3-5 of 1888 (E-01): one goalkeeper, two full backs, three half backs
 * and five forwards. Half backs and full backs have no side in the data (the sources rarely give one); the five forward
 * slots do. TAC65-01 (Positions v2, START_1965.md §5) appends the later places: centre-half, sweeper, wing-half and
 * striker. The data value is {@link #getDataId()} (squads.json {@code positions}); saves store the enum name, and the
 * ECS snapshot stores the ordinal, so new values are only ever appended.
 *
 * It is a fact of a season (a squad entry), not of a person: players moved between lines over a career.
 * See docs/DATA_MODEL.md "Positions and dribbling".
 */
public enum Position {

    GOALKEEPER("goalkeeper", Line.GOAL, false),
    FULL_BACK("full-back", Line.BACK, false),
    HALF_BACK("half-back", Line.HALF, false),
    RIGHT_WING("right-wing", Line.FORWARD, false),
    INSIDE_RIGHT("inside-right", Line.FORWARD, false),
    CENTRE_FORWARD("centre-forward", Line.FORWARD, false),
    INSIDE_LEFT("inside-left", Line.FORWARD, false),
    LEFT_WING("left-wing", Line.FORWARD, false),
    // TAC65-01: Positions v2 (appended: ordinals of the eight above never move)
    CENTRE_HALF("centre-half", Line.BACK, true),
    SWEEPER("libero", Line.BACK, true),
    WING_HALF("wing-half", Line.HALF, true),
    STRIKER("striker", Line.FORWARD, true);

    /** The four lines of the era's shapes (2-3-5, 2-2-6, 1-2-7, 4-2-4...). */
    public enum Line {
        GOAL, BACK, HALF, FORWARD
    }

    /**
     * placeholder (D30, until RP-40): the day the modern position words take over: a wing-half reads "midfield" and the
     * staged words {@code midfielder} / {@code forward} name the v2 places (START_1965.md §5, §7).
     */
    /** DC-04b: from this day the modern words hold ({@code league.modernWordsFrom}, era baseline; placeholder). */
    public static LocalDate modernWordsFrom() {
        return com.rndmodgames.futtoboru.engine.era.EraRules.dateParam(null, null, "league.modernWordsFrom");
    }

    /**
     * Staged position words (docs/data/staging) and spelling variants, read as the place an old-era source means:
     * a defender is a full back, a midfielder a half back, an inside forward the inside right. {@code forward} is not
     * here: in the squads it names the line only (POS-91, GameData.squadPositions gives the slot).
     */
    static final Map<String, Position> ALIASES = Map.of(
            "defender", FULL_BACK,
            "fullback", FULL_BACK,
            "midfielder", HALF_BACK,
            "halfback", HALF_BACK,
            "inside-forward", INSIDE_RIGHT,
            "centre-back", CENTRE_HALF,
            "centre-half-back", CENTRE_HALF);

    /** From {@link #modernWordsFrom}: the staged words that name a v2 place in a modern source. */
    static final Map<String, Position> MODERN_ALIASES = Map.of(
            "midfielder", WING_HALF,
            "forward", STRIKER);

    /** Display order: line by line, back to front, right to left (ordinal order is storage order only). */
    private static final Position[] ORDER = { GOALKEEPER, FULL_BACK, SWEEPER, CENTRE_HALF, HALF_BACK, WING_HALF,
            RIGHT_WING, INSIDE_RIGHT, CENTRE_FORWARD, STRIKER, INSIDE_LEFT, LEFT_WING };

    private final String dataId;
    private final Line line;
    private final boolean v2;

    Position(String dataId, Line line, boolean v2) {
        this.dataId = dataId;
        this.line = line;
        this.v2 = v2;
    }

    /** @return the id used in the data ({@code centre-forward}) */
    public String getDataId() {
        return dataId;
    }

    public Line getLine() {
        return line;
    }

    /** @return true for the TAC65-01 places (not part of the 1888 2-3-5) */
    public boolean isV2() {
        return v2;
    }

    /**
     * TAC65-04 (START_1965.md §5, "the sheet across eras"): true when a man of this season position plays {@code slot}
     * as his own place: the same place, or its nearest v2 place (a half-back is a wing-half, a centre-forward a
     * striker, and back). Every other place is out of position (a full-back as centre-half: the same line, so the
     * TAC-07 / G-01 same-line penalty). The 1888 places alone keep plain equality, so old sheets fit as before.
     */
    public boolean fits(Position slot) {
        return this == slot || (slot != null && nearest() == slot.nearest());
    }

    /** The place's era-free kind: a wing-half reads as a half-back, a striker as a centre-forward. */
    private Position nearest() {
        return switch (this) {
        case WING_HALF -> HALF_BACK;
        case STRIKER -> CENTRE_FORWARD;
        default -> this;
        };
    }

    /** @return the place's rank in {@link #ORDER} (for sorting lists of men) */
    public int displayOrder() {
        for (int i = 0; i < ORDER.length; i++) {
            if (ORDER[i] == this) {
                return i;
            }
        }
        return ORDER.length;
    }

    /** @return the language bundle key of the position's name ({@code position_centre_forward}) */
    public String labelKey() {
        return "position_" + name().toLowerCase(Locale.ROOT);
    }

    /**
     * @param date the game day (null = the base word)
     * @return the era's word for the place: a wing-half is "midfield" from {@link #modernWordsFrom} (placeholder)
     */
    public String labelKey(LocalDate date) {
        if (this == WING_HALF && date != null && !date.isBefore(modernWordsFrom())) {
            return labelKey() + "_modern";
        }
        return labelKey();
    }

    /** @return the position with this data id or alias (old-era reading), or null when unknown */
    public static Position fromDataId(String id) {
        if (id == null) {
            return null;
        }
        for (Position p : values()) {
            if (p.dataId.equals(id)) {
                return p;
            }
        }
        return ALIASES.get(id);
    }

    /** @return every staged word {@link #fromDataId} reads besides the data ids (validators accept them) */
    public static java.util.Set<String> aliasWords() {
        java.util.Set<String> out = new java.util.TreeSet<>(ALIASES.keySet());
        out.addAll(MODERN_ALIASES.keySet());
        return out;
    }

    /**
     * @param id   a data id or staged word
     * @param date the season the word comes from (null = old-era reading)
     * @return the position, reading {@code midfielder} / {@code forward} as v2 places from {@link #modernWordsFrom}
     */
    public static Position fromDataId(String id, LocalDate date) {
        if (id != null && date != null && !date.isBefore(modernWordsFrom())) {
            Position modern = MODERN_ALIASES.get(id);
            if (modern != null) {
                return modern;
            }
        }
        return fromDataId(id);
    }
}
