package com.rndmodgames.futtoboru.match.ecs.body;

import java.util.List;

import com.rndmodgames.futtoboru.data.Position;

/**
 * The era's team shapes (D19-6; MATCH_ENGINE_V2.md §1): 2-3-5 (the 1880s standard, Preston's), 2-2-6 and 1-2-7
 * (older, forward-heavy). Each slot is a position and a kick-off spot in the team's own frame: {@code depth} from
 * the own goal line toward halfway as a share of half the length (1 = front line, placed by the kick-off law), and
 * {@code lateral} as a share of half the width, positive to the left when attacking. Slot 0 is the keeper.
 * Spots are D (period line-up diagrams show the lines, not distances); E-15 shifts them in play.
 */
public enum Shape {

    TWO_THREE_FIVE("2-3-5", 8, List.of(
            new Slot(Position.GOALKEEPER, 0.02, 0),
            new Slot(Position.FULL_BACK, 0.30, -0.25), new Slot(Position.FULL_BACK, 0.30, 0.25),
            new Slot(Position.HALF_BACK, 0.55, -0.55), new Slot(Position.HALF_BACK, 0.55, 0), new Slot(Position.HALF_BACK, 0.55, 0.55),
            new Slot(Position.RIGHT_WING, 1, -0.80), new Slot(Position.INSIDE_RIGHT, 1, -0.30), new Slot(Position.CENTRE_FORWARD, 1, 0),
            new Slot(Position.INSIDE_LEFT, 1, 0.30), new Slot(Position.LEFT_WING, 1, 0.80))),

    TWO_TWO_SIX("2-2-6", 7, List.of(
            new Slot(Position.GOALKEEPER, 0.02, 0),
            new Slot(Position.FULL_BACK, 0.30, -0.25), new Slot(Position.FULL_BACK, 0.30, 0.25),
            new Slot(Position.HALF_BACK, 0.55, -0.35), new Slot(Position.HALF_BACK, 0.55, 0.35),
            new Slot(Position.RIGHT_WING, 1, -0.80), new Slot(Position.INSIDE_RIGHT, 1, -0.40), new Slot(Position.CENTRE_FORWARD, 1, -0.12),
            new Slot(Position.CENTRE_FORWARD, 1, 0.12), new Slot(Position.INSIDE_LEFT, 1, 0.40), new Slot(Position.LEFT_WING, 1, 0.80))),

    ONE_TWO_SEVEN("1-2-7", 7, List.of(
            new Slot(Position.GOALKEEPER, 0.02, 0),
            new Slot(Position.FULL_BACK, 0.35, 0),
            new Slot(Position.HALF_BACK, 0.60, -0.35), new Slot(Position.HALF_BACK, 0.60, 0.35),
            new Slot(Position.RIGHT_WING, 1, -0.85), new Slot(Position.INSIDE_RIGHT, 1, -0.50), new Slot(Position.CENTRE_FORWARD, 1, -0.20),
            new Slot(Position.CENTRE_FORWARD, 1, 0), new Slot(Position.CENTRE_FORWARD, 1, 0.20), new Slot(Position.INSIDE_LEFT, 1, 0.50),
            new Slot(Position.LEFT_WING, 1, 0.85))),

    /**
     * TAC-03: one back, three halves and six forwards, the back playing up to catch the forwards offside: tried, but it
     * "never took firm root" (Shearman 1888, p.348). Rare and risky; never an AI committee's pick.
     */
    ONE_THREE_SIX("1-3-6", 7, List.of(
            new Slot(Position.GOALKEEPER, 0.02, 0),
            new Slot(Position.FULL_BACK, 0.38, 0),
            new Slot(Position.HALF_BACK, 0.58, -0.50), new Slot(Position.HALF_BACK, 0.58, 0), new Slot(Position.HALF_BACK, 0.58, 0.50),
            new Slot(Position.RIGHT_WING, 1, -0.80), new Slot(Position.INSIDE_RIGHT, 1, -0.40), new Slot(Position.CENTRE_FORWARD, 1, -0.12),
            new Slot(Position.CENTRE_FORWARD, 1, 0.12), new Slot(Position.INSIDE_LEFT, 1, 0.40), new Slot(Position.LEFT_WING, 1, 0.80))),

    /**
     * ERA-25: the W-M (3-2-2-3), Chapman's Arsenal after the 1925 offside law (Formation (association football); Herbert
     * Chapman, Wikipedia; M): the 2-3-5's men in the same slots, the centre-half dropped between the backs (the third
     * back; his tactic's {@code thirdBack} knob makes him a back in play), the wing halves pulled in to make the square
     * with the inside forwards, who play behind the three in front. Spots D, placeholder (D30). Not an in-match order
     * ({@link #inMatchOrder()}): a side starts in it from its tactic.
     */
    W_M("3-2-2-3", 8, List.of(
            new Slot(Position.GOALKEEPER, 0.02, 0),
            new Slot(Position.FULL_BACK, 0.30, -0.25), new Slot(Position.FULL_BACK, 0.30, 0.25),
            new Slot(Position.HALF_BACK, 0.50, -0.35), new Slot(Position.HALF_BACK, 0.30, 0), new Slot(Position.HALF_BACK, 0.50, 0.35),
            new Slot(Position.RIGHT_WING, 1, -0.80), new Slot(Position.INSIDE_RIGHT, 0.75, -0.30), new Slot(Position.CENTRE_FORWARD, 1, 0),
            new Slot(Position.INSIDE_LEFT, 0.75, 0.30), new Slot(Position.LEFT_WING, 1, 0.80))),

    /*
     * TAC65-02 (START_1965.md §5, Shapes v2): the 1958-70 shapes, labels and slots matching data.TeamShape one to
     * one. Spots D, placeholder (D30); no engine behaviour of their own yet. Appended after the old shapes so their
     * ordinals (mixed into the state hash as "tac.shape") stay as they were. Not in-match orders ({@link #modern()}).
     */

    /** TAC65-02: 4-2-4. */
    FOUR_TWO_FOUR("4-2-4", 8, List.of(
            new Slot(Position.GOALKEEPER, 0.02, 0),
            new Slot(Position.FULL_BACK, 0.28, -0.60), new Slot(Position.CENTRE_HALF, 0.22, -0.18),
            new Slot(Position.CENTRE_HALF, 0.22, 0.18), new Slot(Position.FULL_BACK, 0.28, 0.60),
            new Slot(Position.WING_HALF, 0.55, -0.25), new Slot(Position.WING_HALF, 0.55, 0.25),
            new Slot(Position.RIGHT_WING, 1, -0.80), new Slot(Position.STRIKER, 1, -0.15),
            new Slot(Position.STRIKER, 1, 0.15), new Slot(Position.LEFT_WING, 1, 0.80))),

    /** TAC65-02: 4-3-3. */
    FOUR_THREE_THREE("4-3-3", 9, List.of(
            new Slot(Position.GOALKEEPER, 0.02, 0),
            new Slot(Position.FULL_BACK, 0.28, -0.60), new Slot(Position.CENTRE_HALF, 0.22, -0.18),
            new Slot(Position.CENTRE_HALF, 0.22, 0.18), new Slot(Position.FULL_BACK, 0.28, 0.60),
            new Slot(Position.WING_HALF, 0.55, -0.40), new Slot(Position.WING_HALF, 0.50, 0),
            new Slot(Position.WING_HALF, 0.55, 0.40),
            new Slot(Position.RIGHT_WING, 1, -0.70), new Slot(Position.STRIKER, 1, 0),
            new Slot(Position.LEFT_WING, 1, 0.70))),

    /** TAC65-02: 4-4-2. */
    FOUR_FOUR_TWO("4-4-2", 9, List.of(
            new Slot(Position.GOALKEEPER, 0.02, 0),
            new Slot(Position.FULL_BACK, 0.28, -0.60), new Slot(Position.CENTRE_HALF, 0.22, -0.18),
            new Slot(Position.CENTRE_HALF, 0.22, 0.18), new Slot(Position.FULL_BACK, 0.28, 0.60),
            new Slot(Position.WING_HALF, 0.55, -0.65), new Slot(Position.WING_HALF, 0.52, -0.20),
            new Slot(Position.WING_HALF, 0.52, 0.20), new Slot(Position.WING_HALF, 0.55, 0.65),
            new Slot(Position.STRIKER, 1, -0.15), new Slot(Position.STRIKER, 1, 0.15))),

    /** TAC65-02: catenaccio, labelled 1-4-3-2: the sweeper (libero) behind the back four. */
    CATENACCIO("1-4-3-2", 9, List.of(
            new Slot(Position.GOALKEEPER, 0.02, 0),
            new Slot(Position.SWEEPER, 0.12, 0),
            new Slot(Position.FULL_BACK, 0.25, -0.60), new Slot(Position.CENTRE_HALF, 0.22, -0.18),
            new Slot(Position.CENTRE_HALF, 0.22, 0.18), new Slot(Position.FULL_BACK, 0.25, 0.60),
            new Slot(Position.WING_HALF, 0.50, -0.40), new Slot(Position.WING_HALF, 0.48, 0),
            new Slot(Position.WING_HALF, 0.50, 0.40),
            new Slot(Position.STRIKER, 1, -0.15), new Slot(Position.STRIKER, 1, 0.15)));

    /** One place in a shape. */
    public record Slot(Position position, double depth, double lateral) {
    }

    private final String label;
    private final int kicker;
    private final List<Slot> slots;

    Shape(String label, int kicker, List<Slot> slots) {
        if (slots.size() != 11 || slots.get(0).position() != Position.GOALKEEPER) {
            throw new IllegalArgumentException(label + ": 11 slots, keeper first");
        }
        this.label = label;
        this.kicker = kicker;
        this.slots = slots;
    }

    /**
     * ERA-25: whether the shape is offered as an order during a match (the period shapes); the W-M is a side's shape
     * from its tactic, not a reshuffle the captain makes at a dead ball.
     */
    public boolean inMatchOrder() {
        return this != W_M && !modern(); // TAC65-02: the modern shapes wait for their ECS anchors (TAC65-05)
    }

    /** TAC65-02: true for the Shapes v2 of the 1958-70 game (4-2-4 and after); see {@code TeamShape.modern()}. */
    public boolean modern() {
        return ordinal() >= FOUR_TWO_FOUR.ordinal();
    }

    /** "2-3-5". */
    public String label() {
        return label;
    }

    /** Slot of the forward who takes the kick-off (stands at the ball). */
    public int kickerSlot() {
        return kicker;
    }

    public List<Slot> slots() {
        return slots;
    }

    public Slot slot(int i) {
        return slots.get(i);
    }
}
