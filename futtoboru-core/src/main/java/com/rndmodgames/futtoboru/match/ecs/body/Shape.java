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
     * one. Spots D, placeholder (D30). Appended after the old shapes so their ordinals (mixed into the state hash as
     * "tac.shape") stay as they were. TAC65-05: 4-2-4, 4-3-3 and 4-4-2 carry their {@link Anchors} (a spot per phase
     * and a duty per slot) and are in-match orders; TAC65-06: catenaccio too (the libero and the stoppers).
     */

    /**
     * TAC65-02: 4-2-4. TAC65-05: the full backs stay home on the wingers (Brazil 1958 as told in England: a back
     * four, two linking halves, four up); the wingers drop to help in defence.
     */
    FOUR_TWO_FOUR("4-2-4", 8, List.of(
            new Slot(Position.GOALKEEPER, 0.02, 0),
            new Slot(Position.FULL_BACK, 0.28, -0.60), new Slot(Position.CENTRE_HALF, 0.22, -0.18),
            new Slot(Position.CENTRE_HALF, 0.22, 0.18), new Slot(Position.FULL_BACK, 0.28, 0.60),
            new Slot(Position.WING_HALF, 0.55, -0.25), new Slot(Position.WING_HALF, 0.55, 0.25),
            new Slot(Position.RIGHT_WING, 1, -0.80), new Slot(Position.STRIKER, 1, -0.15),
            new Slot(Position.STRIKER, 1, 0.15), new Slot(Position.LEFT_WING, 1, 0.80)),
            Anchors.of(Duty.STAY, Duty.HOLD, Duty.HOLD, Duty.STAY, Duty.LINK, Duty.LINK,
                    Duty.WIDE, Duty.LEAD, Duty.LEAD, Duty.WIDE)),

    /** TAC65-02: 4-3-3. TAC65-05: the full backs push up a little; three linking halves, one man leads the line. */
    FOUR_THREE_THREE("4-3-3", 9, List.of(
            new Slot(Position.GOALKEEPER, 0.02, 0),
            new Slot(Position.FULL_BACK, 0.28, -0.60), new Slot(Position.CENTRE_HALF, 0.22, -0.18),
            new Slot(Position.CENTRE_HALF, 0.22, 0.18), new Slot(Position.FULL_BACK, 0.28, 0.60),
            new Slot(Position.WING_HALF, 0.55, -0.40), new Slot(Position.WING_HALF, 0.50, 0),
            new Slot(Position.WING_HALF, 0.55, 0.40),
            new Slot(Position.RIGHT_WING, 1, -0.70), new Slot(Position.STRIKER, 1, 0),
            new Slot(Position.LEFT_WING, 1, 0.70)),
            Anchors.of(Duty.PUSH, Duty.HOLD, Duty.HOLD, Duty.PUSH, Duty.LINK, Duty.LINK, Duty.LINK,
                    Duty.WIDE, Duty.LEAD, Duty.WIDE)),

    /**
     * TAC65-02: 4-4-2. TAC65-05: no wingers, so the full backs overlap (England 1966, Cohen and Wilson); four linking
     * halves, two strikers lead the line.
     */
    FOUR_FOUR_TWO("4-4-2", 9, List.of(
            new Slot(Position.GOALKEEPER, 0.02, 0),
            new Slot(Position.FULL_BACK, 0.28, -0.60), new Slot(Position.CENTRE_HALF, 0.22, -0.18),
            new Slot(Position.CENTRE_HALF, 0.22, 0.18), new Slot(Position.FULL_BACK, 0.28, 0.60),
            new Slot(Position.WING_HALF, 0.55, -0.65), new Slot(Position.WING_HALF, 0.52, -0.20),
            new Slot(Position.WING_HALF, 0.52, 0.20), new Slot(Position.WING_HALF, 0.55, 0.65),
            new Slot(Position.STRIKER, 1, -0.15), new Slot(Position.STRIKER, 1, 0.15)),
            Anchors.of(Duty.OVERLAP, Duty.HOLD, Duty.HOLD, Duty.OVERLAP, Duty.LINK, Duty.LINK, Duty.LINK, Duty.LINK,
                    Duty.LEAD, Duty.LEAD)),

    /**
     * TAC65-02: catenaccio, labelled 1-4-3-2: the sweeper (libero) behind the back four. TAC65-06: the libero sweeps
     * behind the line, free of any man, and reads the runs; the four in front of him mark man for man (the stoppers on
     * the strikers, the full backs on the wide men), three halves screen them, two strikers lead the line for the
     * counter, and the side sits deep (Rocco's Padova and Milan, Herrera's Inter, early 1960s; Catenaccio, Wikipedia;
     * M). Brains.json {@code markingSweeper}; spots and duties placeholder (D30).
     */
    CATENACCIO("1-4-3-2", 9, List.of(
            new Slot(Position.GOALKEEPER, 0.02, 0),
            new Slot(Position.SWEEPER, 0.12, 0),
            new Slot(Position.FULL_BACK, 0.25, -0.60), new Slot(Position.CENTRE_HALF, 0.22, -0.18),
            new Slot(Position.CENTRE_HALF, 0.22, 0.18), new Slot(Position.FULL_BACK, 0.25, 0.60),
            new Slot(Position.WING_HALF, 0.50, -0.40), new Slot(Position.WING_HALF, 0.48, 0),
            new Slot(Position.WING_HALF, 0.50, 0.40),
            new Slot(Position.STRIKER, 1, -0.15), new Slot(Position.STRIKER, 1, 0.15)),
            Anchors.of(Duty.SWEEP, Duty.MARK, Duty.MARK, Duty.MARK, Duty.MARK, Duty.SCREEN, Duty.SCREEN, Duty.SCREEN,
                    Duty.LEAD, Duty.LEAD)),

    /**
     * TAC66-22: the libero line, labelled 1-3-3-3: the libero sweeps behind a back three (the two outer backs stay
     * home, the centre half marks tight), three halves screen them, two wingers and a striker go forward. Spots and
     * duties placeholder (D30); the markers are those of {@code markingSweeper}.
     */
    ONE_THREE_THREE_THREE("1-3-3-3", 9, List.of(
            new Slot(Position.GOALKEEPER, 0.02, 0),
            new Slot(Position.SWEEPER, 0.12, 0),
            new Slot(Position.FULL_BACK, 0.25, -0.45), new Slot(Position.CENTRE_HALF, 0.22, 0),
            new Slot(Position.FULL_BACK, 0.25, 0.45),
            new Slot(Position.WING_HALF, 0.50, -0.40), new Slot(Position.WING_HALF, 0.48, 0),
            new Slot(Position.WING_HALF, 0.50, 0.40),
            new Slot(Position.RIGHT_WING, 1, -0.70), new Slot(Position.STRIKER, 1, 0),
            new Slot(Position.LEFT_WING, 1, 0.70)),
            Anchors.of(Duty.SWEEP, Duty.MARK, Duty.MARK, Duty.MARK, Duty.SCREEN, Duty.SCREEN, Duty.SCREEN,
                    Duty.WIDE, Duty.LEAD, Duty.WIDE));

    /** One place in a shape. */
    public record Slot(Position position, double depth, double lateral) {
    }

    /** TAC65-05: the phases a shape with {@link Anchors} has its own spots for. */
    public enum Phase {
        /** His side has the ball (build-up, final third, its set pieces). */
        ATTACK,
        /** The other side has it (shape, press, their set pieces). */
        DEFEND,
        /** The ball just lost (team phase LOST_BALL): the run back. */
        TRANSITION
    }

    /**
     * TAC65-05: what a slot of a 1958-70 shape does in play, as the shift of its spot from the kick-off spot per
     * {@link Phase}: depth (share of half the length, added) and width (a factor on its lateral). All placeholder
     * (D30). {@link #overlaps()}: in attack he may go up as far as a half (an overlapping full back).
     */
    public enum Duty {
        /** The centre half holds: barely up in attack, the first back home in defence and in transition. */
        HOLD(0.04, 1.0, -0.03, 0.90, -0.06, 0.90),
        /** A full back who stays home on his winger (4-2-4, 1958). */
        STAY(0.08, 1.0, -0.02, 0.95, -0.04, 0.95),
        /** A full back who pushes up a little (4-3-3). */
        PUSH(0.18, 1.05, -0.02, 0.95, -0.05, 0.95),
        /** A full back who overlaps (the wingless 4-4-2, 1966-67). */
        OVERLAP(0.32, 1.15, -0.02, 0.95, -0.08, 0.95),
        /** A wing half (midfield) links: up behind the forwards in attack, back in front of the backs in defence. */
        LINK(0.10, 1.0, -0.10, 0.85, -0.06, 0.90),
        /** A winger: wide in attack, tracks back in defence. */
        WIDE(0, 1.10, -0.22, 0.90, -0.10, 1.0),
        /** A striker leads the line: up in defence and in transition, the outlet; narrower when defending. */
        LEAD(0, 1.0, -0.06, 0.80, 0, 1.0),
        /**
         * TAC65-06: the libero (catenaccio): behind the back line in every phase, central, free of any man; he
         * sweeps up what comes through ({@link #sweeps()}).
         */
        SWEEP(0.03, 1.0, -0.04, 1.0, -0.06, 1.0),
        /**
         * TAC65-06: a stopper (catenaccio's centre half): stays home in attack and marks his man tight wherever he
         * goes in defence ({@link #marksTight()}).
         */
        MARK(0.02, 1.0, -0.02, 0.90, -0.05, 0.90),
        /**
         * TAC65-06: a catenaccio half: screens the back line, barely up in attack, deep in front of the markers in
         * defence; the counter is left to the two strikers.
         */
        SCREEN(0.02, 1.0, -0.12, 0.85, -0.10, 0.90);

        private final double[] depth;
        private final double[] width;

        Duty(double attackDepth, double attackWidth, double defendDepth, double defendWidth, double transitionDepth,
                double transitionWidth) {
            this.depth = new double[] {attackDepth, defendDepth, transitionDepth};
            this.width = new double[] {attackWidth, defendWidth, transitionWidth};
        }

        /** The depth shift (share of half the length) in phase {@code p}. */
        public double depth(Phase p) {
            return depth[p.ordinal()];
        }

        /** The width factor on the slot's lateral in phase {@code p}. */
        public double width(Phase p) {
            return width[p.ordinal()];
        }

        /**
         * TAC66-01: the full backs' duty for a {@code fullBackDuty} knob code (1 stay, 2 push, 3 overlap); null for 0
         * (the shape's own) and any other code.
         */
        public static Duty fullBack(int code) {
            return switch (code) {
                case 1 -> STAY;
                case 2 -> PUSH;
                case 3 -> OVERLAP;
                default -> null;
            };
        }

        /**
         * TAC66-10: the duty for a role's {@code roleDuty} knob code ({@link #code()}); null for 0 (the shape's own)
         * and any code out of range.
         */
        public static Duty ofCode(int code) {
            Duty[] all = values();
            return code >= 1 && code <= all.length ? all[code - 1] : null;
        }

        /** TAC66-10: the {@code roleDuty} knob code of this duty (ordinal + 1; 0 means the shape's own). */
        public int code() {
            return ordinal() + 1;
        }

        /** True when he may go up as far as a half in attack. */
        public boolean overlaps() {
            return this == OVERLAP;
        }

        /** TAC65-06: true for the libero, who covers behind the line instead of taking a man. */
        public boolean sweeps() {
            return this == SWEEP;
        }

        /** TAC65-06: true for a stopper, who follows his man further and tighter than a centre half. */
        public boolean marksTight() {
            return this == MARK;
        }
    }

    /**
     * TAC65-05: the anchors of a 1958-70 shape: a duty for each outfield slot (the keeper has none) and from it the
     * slot's spot in each phase. Immutable.
     */
    public static final class Anchors {
        /** TAC66-10: the widest a role's width factor puts a slot in attack (share of half the width). */
        static final double ROLE_LATERAL_MAX = 0.95;

        private final Duty[] duties;
        /** TAC66-10: the attack width factor per slot a role sets; null when no slot has one (every factor 1). */
        private final double[] attackWidths;

        private Anchors(Duty[] duties) {
            this(duties, null);
        }

        private Anchors(Duty[] duties, double[] attackWidths) {
            this.duties = duties;
            this.attackWidths = attackWidths;
        }

        /**
         * TAC66-10: these anchors with the roles of a tactic's slots: {@code duties[s]} (null: keep this slot's duty)
         * and {@code attackWidths[s]}, a factor on the slot's lateral in attack (1: none; null array: none at all).
         * The keeper (slot 0) keeps no duty. These anchors themselves when nothing changes.
         */
        public Anchors withRoles(Duty[] roleDuties, double[] roleWidths) {
            Duty[] d = duties.clone();
            boolean changed = false;
            for (int s = 1; s < d.length && roleDuties != null && s < roleDuties.length; s++) {
                if (roleDuties[s] != null && roleDuties[s] != d[s]) {
                    d[s] = roleDuties[s];
                    changed = true;
                }
            }
            double[] w = null;
            for (int s = 1; s < d.length && roleWidths != null && s < roleWidths.length; s++) {
                if (roleWidths[s] != 1.0) {
                    if (w == null) {
                        w = new double[d.length];
                        java.util.Arrays.fill(w, 1.0);
                    }
                    w[s] = roleWidths[s];
                    changed = true;
                }
            }
            return changed ? new Anchors(d, w) : this;
        }

        /** The duties of slots 1..10, in slot order. */
        static Anchors of(Duty... outfield) {
            if (outfield.length != 10) {
                throw new IllegalArgumentException("10 outfield duties");
            }
            Duty[] d = new Duty[11];
            System.arraycopy(outfield, 0, d, 1, 10);
            return new Anchors(d);
        }

        /** TAC66-01: these anchors with every slot of {@code slots} at {@code FULL_BACK} given {@code duty}. */
        Anchors withFullBacks(List<Slot> slots, Duty duty) {
            Duty[] d = duties.clone();
            for (int s = 1; s < d.length; s++) {
                if (slots.get(s).position() == Position.FULL_BACK) {
                    d[s] = duty;
                }
            }
            return new Anchors(d);
        }

        /** The duty of slot {@code s}; null for the keeper (slot 0). */
        public Duty duty(int s) {
            return duties[s];
        }

        /** The depth of {@code slot} (slot {@code s} of the shape) in phase {@code p}. */
        public double depth(int s, Slot slot, Phase p) {
            Duty d = duties[s];
            return d == null ? slot.depth() : Math.min(1, Math.max(0.02, slot.depth() + d.depth(p)));
        }

        /** The lateral of {@code slot} (slot {@code s} of the shape) in phase {@code p}. */
        public double lateral(int s, Slot slot, Phase p) {
            Duty d = duties[s];
            double lateral = d == null ? slot.lateral() : slot.lateral() * d.width(p);
            if (attackWidths != null && p == Phase.ATTACK && attackWidths[s] != 1.0) {
                // TAC66-10: a role's width (hug the line / come inside), short of the touchline
                lateral = Math.max(-ROLE_LATERAL_MAX, Math.min(ROLE_LATERAL_MAX, lateral * attackWidths[s]));
            }
            return lateral;
        }

        /** TAC65-06: true when a slot of this shape sweeps (a libero behind the line). */
        public boolean hasSweeper() {
            for (Duty d : duties) {
                if (d != null && d.sweeps()) {
                    return true;
                }
            }
            return false;
        }
    }

    private final String label;
    private final int kicker;
    private final List<Slot> slots;
    /** TAC65-05: null for the shapes without anchors (they play their kick-off spots shifted by the phase knobs). */
    private final Anchors anchors;
    /** TAC66-01: the anchors with the full backs' duty overridden, by {@link Duty} ordinal (null: no anchors). */
    private final Anchors[] fullBackAnchors;

    Shape(String label, int kicker, List<Slot> slots) {
        this(label, kicker, slots, null);
    }

    Shape(String label, int kicker, List<Slot> slots, Anchors anchors) {
        if (slots.size() != 11 || slots.get(0).position() != Position.GOALKEEPER) {
            throw new IllegalArgumentException(label + ": 11 slots, keeper first");
        }
        this.label = label;
        this.kicker = kicker;
        this.slots = slots;
        this.anchors = anchors;
        if (anchors == null) {
            this.fullBackAnchors = null;
        } else {
            this.fullBackAnchors = new Anchors[Duty.values().length];
            for (Duty d : new Duty[] {Duty.STAY, Duty.PUSH, Duty.OVERLAP}) {
                fullBackAnchors[d.ordinal()] = anchors.withFullBacks(slots, d);
            }
        }
    }

    /** REV65-11: the widest a disc moved on the tactics board puts a man (share of half the width), short of the line. */
    public static final double OFFSET_LATERAL_MAX = 0.95;

    /**
     * REV65-11: a spot's depth with the offset of a disc moved on the tactics board ({@code dd}, a share of half the
     * length toward the goal attacked), kept on the pitch; the depth itself, untouched, for no offset.
     */
    public static double offsetDepth(double depth, double dd) {
        return dd == 0 ? depth : Math.min(1, Math.max(0.02, depth + dd));
    }

    /**
     * REV65-11: a spot's lateral with the offset of a disc moved on the tactics board ({@code dl}, a share of half the
     * width, to the left attacking), short of the touchline; the lateral itself, untouched, for no offset.
     */
    public static double offsetLateral(double lateral, double dl) {
        return dl == 0 ? lateral : Math.max(-OFFSET_LATERAL_MAX, Math.min(OFFSET_LATERAL_MAX, lateral + dl));
    }

    /** TAC65-05: the shape's spots per phase and duties per slot; null when it has none (the 1888-1957 shapes). */
    public Anchors anchors() {
        return anchors;
    }

    /**
     * TAC66-01: the anchors with the full backs given {@code fullBacks} (stay, push or overlap; the {@code fullBacks}
     * team setting); null {@code fullBacks}: the shape's own ({@link #anchors()}). Null when the shape has none.
     */
    public Anchors anchors(Duty fullBacks) {
        if (anchors == null || fullBacks == null) {
            return anchors;
        }
        Anchors a = fullBackAnchors[fullBacks.ordinal()];
        return a != null ? a : anchors;
    }

    /**
     * ERA-25: whether the shape is offered as an order during a match (the period shapes); the W-M is a side's shape
     * from its tactic, not a reshuffle the captain makes at a dead ball. TAC65-05/06: a 1958-70 shape once it has its
     * anchors (catenaccio included); the season (and country) gate is {@code OrderMenu.shapeOffered}.
     */
    public boolean inMatchOrder() {
        return this != W_M && (!modern() || anchors != null); // TAC65-05: a modern shape once it has its anchors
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
