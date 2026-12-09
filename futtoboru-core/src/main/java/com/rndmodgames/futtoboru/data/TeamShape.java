package com.rndmodgames.futtoboru.data;

import java.util.List;
import java.util.Locale;

/**
 * The era's team shapes (D19-6, G-01): eleven places, keeper first, then backs, half backs and forwards. 2-3-5 was
 * the usual shape of 1888 (Preston's); 2-2-6 and 1-2-7 are the older, forward-heavy ones.
 *
 * <p>Slot {@code i} here is slot {@code i} of the ECS engine's {@code match.ecs.body.Shape} with the same
 * {@link #label()} (same {@link Position} in the same order; {@code TeamShapeTests} checks it), so a
 * {@link TeamSheet} maps onto the engine's line-up one to one.
 */
public enum TeamShape {

    TWO_THREE_FIVE("2-3-5", Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK, Position.HALF_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING),

    TWO_TWO_SIX("2-2-6", Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK, Position.HALF_BACK,
            Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT, Position.CENTRE_FORWARD,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING),

    ONE_TWO_SEVEN("1-2-7", Position.GOALKEEPER, Position.FULL_BACK, Position.HALF_BACK, Position.HALF_BACK,
            Position.RIGHT_WING, Position.INSIDE_RIGHT, Position.CENTRE_FORWARD, Position.CENTRE_FORWARD,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING),

    /**
     * TAC-03: one back playing up for offside, three halves, six forwards (Shearman 1888 p.348: it "never took firm
     * root"). Rare and risky: offered to the secretary, never picked by an AI committee ({@link #usualPick()}).
     */
    ONE_THREE_SIX("1-3-6", Position.GOALKEEPER, Position.FULL_BACK, Position.HALF_BACK, Position.HALF_BACK,
            Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT, Position.CENTRE_FORWARD,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING),

    /**
     * ERA-25: the W-M (3-2-2-3) of Chapman's Arsenal after the 1925 offside law: the same eleven places as the 2-3-5
     * (the centre-half drops between the backs as a third back, the inside forwards fall back), so a 2-3-5 sheet
     * plays it man for man; only the engine's spots and duties differ. Era gate in {@code tactics/options.json}
     * (from 1926-27); never a committee's own pick ({@link #usualPick()}): a club plays it by its tactic.
     */
    W_M("3-2-2-3", Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK, Position.HALF_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING),

    /*
     * TAC65-02 (START_1965.md §5, Shapes v2): the shapes of the 1958-70 game, labels and slots only (no engine
     * behaviour yet). TAC65-03 gates them in tactics/options.json (offered by date and country); no committee picks them.
     * Appended after the old shapes so their ordinals (and the ECS hashes that mix them) stay as they were.
     */

    /** TAC65-02: Brazil 1958's 4-2-4: two centre-halves between the full-backs, two in midfield, four up. */
    FOUR_TWO_FOUR("4-2-4", Position.GOALKEEPER, Position.FULL_BACK, Position.CENTRE_HALF, Position.CENTRE_HALF,
            Position.FULL_BACK, Position.WING_HALF, Position.WING_HALF, Position.RIGHT_WING, Position.STRIKER,
            Position.STRIKER, Position.LEFT_WING),

    /** TAC65-02: the 4-3-3: a winger of the 4-2-4 drops into a midfield three. */
    FOUR_THREE_THREE("4-3-3", Position.GOALKEEPER, Position.FULL_BACK, Position.CENTRE_HALF, Position.CENTRE_HALF,
            Position.FULL_BACK, Position.WING_HALF, Position.WING_HALF, Position.WING_HALF, Position.RIGHT_WING,
            Position.STRIKER, Position.LEFT_WING),

    /** TAC65-02: the wingless 4-4-2 (England 1966): four across midfield, two strikers. */
    FOUR_FOUR_TWO("4-4-2", Position.GOALKEEPER, Position.FULL_BACK, Position.CENTRE_HALF, Position.CENTRE_HALF,
            Position.FULL_BACK, Position.WING_HALF, Position.WING_HALF, Position.WING_HALF, Position.WING_HALF,
            Position.STRIKER, Position.STRIKER),

    /** TAC65-02: catenaccio (1-4-3-2): a sweeper behind a back four, three in midfield, two strikers. */
    CATENACCIO("1-4-3-2", Position.GOALKEEPER, Position.SWEEPER, Position.FULL_BACK, Position.CENTRE_HALF,
            Position.CENTRE_HALF, Position.FULL_BACK, Position.WING_HALF, Position.WING_HALF, Position.WING_HALF,
            Position.STRIKER, Position.STRIKER),

    /**
     * TAC66-22: the libero line (1-3-3-3): a sweeper behind three markers, three in midfield, a winger, a striker
     * and a winger. Italy's catenaccio of the early 1960s as the design table writes it (TACTICS_MODERN.md 10.1).
     */
    ONE_THREE_THREE_THREE("1-3-3-3", Position.GOALKEEPER, Position.SWEEPER, Position.FULL_BACK,
            Position.CENTRE_HALF, Position.FULL_BACK, Position.WING_HALF, Position.WING_HALF, Position.WING_HALF,
            Position.RIGHT_WING, Position.STRIKER, Position.LEFT_WING);

    /** Places on a team sheet. */
    public static final int SLOTS = 11;

    private final String label;
    private final List<Position> slots;

    TeamShape(String label, Position... slots) {
        if (slots.length != SLOTS || slots[0] != Position.GOALKEEPER) {
            throw new IllegalArgumentException(label + ": 11 slots, keeper first");
        }
        this.label = label;
        this.slots = List.of(slots);
    }

    /**
     * TAC-03: true for the shapes an old-era committee picks by itself (2-3-5, 2-2-6, 1-2-7; not the one-back 1-3-6).
     * TAC65-04: the 1958-70 shapes are not in it; once the era gates offer them, a committee picks among those
     * instead ({@code TacticEra.committeeShapes}).
     */
    public boolean usualPick() {
        // ERA-25: the W-M comes with a tactic, never by itself
        return this != ONE_THREE_SIX && this != W_M && !modern();
    }

    /**
     * TAC65-02: true for the Shapes v2 of the 1958-70 game (4-2-4 and after). The sheet picker offers them by
     * the era gates of {@code tactics/options.json} (TAC65-03); still no committee pick (TAC65-04/07) and no in-match
     * order (TAC65-05).
     */
    public boolean modern() {
        return ordinal() >= FOUR_TWO_FOUR.ordinal();
    }

    /**
     * TAC66-07: true for a flat back four: four places in the back line, two of them centre halves, no sweeper behind
     * (4-2-4, 4-3-3, 4-4-2; not catenaccio, whose libero plays everyone on). The shapes the offside trap's step-up
     * serves (D84 Q-4).
     */
    public boolean backFour() {
        int centre = 0;
        for (Position p : slots) {
            if (p == Position.SWEEPER) {
                return false;
            }
            if (p == Position.CENTRE_HALF) {
                centre++;
            }
        }
        return centre == 2 && count(Position.Line.BACK) == 4;
    }

    /** "2-3-5" (also the label of the ECS engine's shape). */
    public String label() {
        return label;
    }

    /** The position of each place, slot 0 = keeper. */
    public List<Position> slots() {
        return slots;
    }

    public Position slot(int i) {
        return slots.get(i);
    }

    /** @return places of this shape in {@code line} (2-3-5: 1 / 2 / 3 / 5) */
    public int count(Position.Line line) {
        int n = 0;
        for (Position p : slots) {
            if (p.getLine() == line) {
                n++;
            }
        }
        return n;
    }

    /** @return the language bundle key of the tooltip that describes the shape ({@code tip_shape_two_three_five}) */
    public String tipKey() {
        return "tip_shape_" + name().toLowerCase(Locale.ROOT);
    }

    /** @return the shape with this label ("2-3-5"), or null */
    public static TeamShape fromLabel(String label) {
        for (TeamShape s : values()) {
            if (s.label.equals(label)) {
                return s;
            }
        }
        return null;
    }
}
