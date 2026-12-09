package com.rndmodgames.futtoboru.match.ecs.ai;

import java.util.List;

import com.rndmodgames.futtoboru.match.ecs.body.Shape;

/**
 * TAC-05 (Tactics Core §6): the captain's book as the engine plays it, an input fixed before kick-off. The game's
 * {@code data.CaptainsBook} is copied here by the adapter ({@code match.ecs} never reads game data): the rules in the
 * order written, the armband captain's original slot, the chasing and holding plans as the engine plays them, and the
 * day's ground. At each dead ball the match ({@code EcsMatchEngine.Live}) reads the rules for a side with a book and
 * orders what its captain decides through the log ({@link MatchCommand}), so a replay plays the same orders.
 *
 * <p><b>Adherence</b> ({@link #delayMinutes}, {@link #actChance}, {@link #misreadChance}): the captain is the armband
 * man while he is on the field, else the best leader left. When a situation comes he first reads it (a captain short of
 * football sense may misread it and let it pass), then acts after a delay that shrinks with his leadership, at a dead
 * ball, with a chance per dead ball that grows with it. A half-time situation is carried out at the break, surely: the
 * score at the change is plain to read and the break is long enough to tell every man.
 * The era decides when it takes hold: in 1888 a new plan (shape, passing game) only at the break, an order at any dead
 * ball ({@code DecisionSystem.bench}). Placeholder numbers (D30). Pure, no draws: the match draws on its own book
 * stream.
 *
 * @param captainSlot  the armband man's original slot (0..10), -1 none
 * @param rules        the triggers in the order written
 * @param chasing      the chasing plan, null when none is chosen
 * @param holding      the holding plan, null when none is chosen
 * @param heavyGround  the day's ground is heavy (mud)
 * @param frozenGround the day's ground is frozen
 */
public record CaptainBook(int captainSlot, List<Rule> rules, Plan chasing, Plan holding, boolean heavyGround,
        boolean frozenGround) {

    /** No book: the captain's own B-17 reading ({@link Captain}). */
    public static final CaptainBook NONE = new CaptainBook(-1, List.of(), null, null, false, false);

    /** Book slot ordinals of the {@link MatchCommand.Kind#TACTIC} order: the plan, chasing, holding. */
    public static final int PLAN = 0, CHASING = 1, HOLDING = 2, SLOTS = 3;

    /** placeholder (D30): the longest delay, in minutes, of the weakest leader; the best acts at once. */
    public static final double DELAY_MAX = 12;
    /** placeholder (D30): the chance per dead ball of acting once due, at the bottom and the top of leadership. */
    public static final double ACT_MIN = 0.35, ACT_MAX = 0.95;
    /** placeholder (D30): the chance of misreading a situation at the bottom of football sense; none at the top. */
    public static final double MISREAD_MAX = 0.3;
    /** placeholder (D30): a wind of at least this, m/s along the ground, is one to play against. */
    public static final double WIND_AGAINST_MS = 4.0;

    /** TAC-14: shots by one man that make him the danger man (a goal does too). */
    public static final int DANGER_SHOTS = 2;

    /** The situation (the game's {@code BookTrigger.When}, by name). */
    public enum When {
        BEHIND_AFTER, BEHIND_BY_TWO_AFTER, AHEAD_AFTER, AHEAD_BY_TWO_AFTER, LEVEL_AT_HALF, AHEAD_AT_HALF,
        BEHIND_AT_HALF, AGAINST_WIND, HEAVY_GROUND, FROZEN_GROUND, MAN_HURT, DANGER_MAN_UNMARKED;

        /** True for a situation read at the break (no delay to act on it). */
        public boolean atHalf() {
            return this == LEVEL_AT_HALF || this == AHEAD_AT_HALF || this == BEHIND_AT_HALF || this == AGAINST_WIND;
        }
    }

    /** What he does: a plan, or one order ({@link TeamInstruction}). */
    public enum Then {
        CHASING, HOLDING, ORDER
    }

    /**
     * One trigger.
     *
     * @param minute from this minute (on 90), for the "after N'" situations
     * @param order  the order of an {@link Then#ORDER} rule
     * @param step   TAC66-17: the catalogue step code of an {@link Then#ORDER} rule on the modern sheet ({@code -1}:
     *               none); ordered as a {@link MatchCommand.Kind#STEP} when the side can be ordered it, else the
     *               {@code order} is the old way
     */
    public record Rule(When when, int minute, Then then, TeamInstruction order, int step) {
        public Rule(When when, int minute, Then then, TeamInstruction order) {
            this(when, minute, then, order, -1);
        }

        public Rule {
            if (when == null || then == null) {
                throw new IllegalArgumentException("a rule needs a situation and an action");
            }
            order = order != null ? order : TeamInstruction.NONE;
        }
    }

    /**
     * A plan of the book as the engine plays it.
     *
     * @param knobs by {@link TeamInstruction} ordinal, as {@code TeamTacticsComponent#setTactics}
     */
    public record Plan(Shape shape, TeamStyle style, List<TacticKnobs> knobs) {
        public Plan {
            if (shape == null || style == null) {
                throw new IllegalArgumentException("a plan needs a shape and a style");
            }
            knobs = knobs == null ? List.of() : List.copyOf(knobs);
        }
    }

    public CaptainBook {
        rules = rules == null ? List.of() : List.copyOf(rules);
    }

    /** True with no rules: the captain's own reading (B-17). */
    public boolean isEmpty() {
        return rules.isEmpty();
    }

    /** The plan of a book slot ({@link #CHASING}, {@link #HOLDING}), null when none. */
    public Plan plan(int slot) {
        return slot == CHASING ? chasing : slot == HOLDING ? holding : null;
    }

    /** Minutes a captain of this leadership (share 0..1) waits before acting on a situation in play. */
    public static double delayMinutes(double leadership) {
        return DELAY_MAX * (1 - clamp(leadership));
    }

    /** His chance at each dead ball of acting once the delay is over. */
    public static double actChance(double leadership) {
        return ACT_MIN + (ACT_MAX - ACT_MIN) * clamp(leadership);
    }

    /** His chance of misreading a situation (he lets it pass), by football sense (share 0..1). */
    public static double misreadChance(double footballSense) {
        return MISREAD_MAX * (1 - clamp(footballSense));
    }

    /**
     * One score for how faithfully he carries the book out, 0..1: the share of situations he acts on, weighted by how
     * soon (what the game shows in words and stars).
     */
    public static double adherence(double leadership, double footballSense) {
        double soon = 1 - delayMinutes(leadership) / (DELAY_MAX * 2);
        return clamp((1 - misreadChance(footballSense)) * (0.5 * actChance(leadership) / ACT_MAX + 0.5 * soon));
    }

    private static double clamp(double v) {
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }
}
