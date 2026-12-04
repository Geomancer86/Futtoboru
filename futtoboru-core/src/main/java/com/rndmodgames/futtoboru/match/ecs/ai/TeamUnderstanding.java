package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.match.ecs.StateHash;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;

/**
 * TAC-08 (Tactics Core §5.3, producer C5/C8): how well one side knows its tactic and its men know each other, as the
 * ECS engine plays it. {@code match.ecs} never reads the save: the adapter builds this from the game's familiarity
 * (TAC-06) and cohesion (TAC-07) readings, quantised before kick-off so a replay reads the same numbers. Immutable.
 * <ul>
 *   <li><b>Familiarity</b> (0..1): of the tactic picked ({@link #kickOff}) and of every tactic the bench can order
 *       ({@link #key}: shape, style, instruction), so a tactic changed mid-match plays at its OWN familiarity (C8).
 *       Under the neutral point the side has short "confusion" spells (the men lose their places for a spell).</li>
 *   <li><b>Cohesion</b>: each pair of sheet slots (0..1) for pass execution (a pass between men new to each other goes
 *       astray more often; "failed to take several passes intended for him", Preston 1889), and the backs' and
 *       half-backs' lines for combined marking and the offside line ("when players are new to one another").</li>
 * </ul>
 * At or above the neutral points (the start of a new game) nothing changes except a small gain in pass execution for
 * pairs above it. {@link #NEUTRAL} changes nothing at all and draws nothing (drills, scenes, old fixtures).
 */
public final class TeamUnderstanding {

    /** Sheet slots (eleven a side). */
    public static final int SLOTS = 11;
    private static final int STYLES = TeamStyle.values().length;
    private static final int ORDERS = TeamInstruction.values().length;
    /** Entries of the familiarity table ({@link #key}). */
    public static final int KEYS = Shape.values().length * STYLES * ORDERS;

    /** No effect: every reading at its neutral point. */
    public static final TeamUnderstanding NEUTRAL = new TeamUnderstanding(true, 0.6, 0.6, 0.6, null, null, 0.6, 0.6,
            0.6, 0.6);

    private final boolean neutral;
    private final double neutralFamiliarity;
    private final double neutralCohesion;
    private final double kickOff;
    private final double[] byChange;
    private final double[] pairs;
    private final double side;
    private final double backs;
    private final double halfBacks;
    private final double forwards;

    private TeamUnderstanding(boolean neutral, double neutralFamiliarity, double neutralCohesion, double kickOff,
            double[] byChange, double[] pairs, double side, double backs, double halfBacks, double forwards) {
        this.neutral = neutral;
        this.neutralFamiliarity = neutralFamiliarity;
        this.neutralCohesion = neutralCohesion;
        this.kickOff = kickOff;
        this.byChange = byChange;
        this.pairs = pairs;
        this.side = side;
        this.backs = backs;
        this.halfBacks = halfBacks;
        this.forwards = forwards;
    }

    /**
     * One side's understanding.
     *
     * @param neutralFamiliarity the familiarity that plays as before TAC-08 (0..1)
     * @param neutralCohesion    the cohesion that plays as before TAC-08 (0..1)
     * @param kickOff            familiarity with the tactic picked
     * @param byChange           familiarity by {@link #key} ({@link #KEYS} entries; null: every one {@code kickOff})
     * @param pairs              cohesion of slots i and j at {@code [i * SLOTS + j]} (null: every pair {@code side})
     * @param side               the side's cohesion
     * @param backs              the backs' line (the keeper and backs with a single back)
     * @param halfBacks          the half-backs' line
     * @param forwards           the forwards' line
     */
    public static TeamUnderstanding of(double neutralFamiliarity, double neutralCohesion, double kickOff,
            double[] byChange, double[] pairs, double side, double backs, double halfBacks, double forwards) {
        if (byChange != null && byChange.length != KEYS || pairs != null && pairs.length != SLOTS * SLOTS) {
            throw new IllegalArgumentException("familiarity table or pair matrix of the wrong size");
        }
        return new TeamUnderstanding(false, neutralFamiliarity, neutralCohesion, kickOff,
                byChange == null ? null : byChange.clone(), pairs == null ? null : pairs.clone(), side, backs,
                halfBacks, forwards);
    }

    /** The index of a tactic the bench can order: its shape, style and instruction. */
    public static int key(Shape shape, TeamStyle style, TeamInstruction order) {
        return (shape.ordinal() * STYLES + style.ordinal()) * ORDERS + order.ordinal();
    }

    /** True when nothing changes (no readings). */
    public boolean neutral() {
        return neutral;
    }

    /** Familiarity with the tactic picked, 0..1. */
    public double kickOff() {
        return kickOff;
    }

    /**
     * Familiarity with the tactic in force: the one picked while nothing was changed, else the ordered one's own.
     *
     * @param changed true once the shape, style or instruction differs from the kick-off's
     */
    public double familiarity(Shape shape, TeamStyle style, TeamInstruction order, boolean changed) {
        if (!changed || byChange == null) {
            return kickOff;
        }
        return byChange[key(shape, style, order)];
    }

    /** Cohesion of sheet slots {@code a} and {@code b}, 0..1 (the side's when no matrix or out of range). */
    public double pair(int a, int b) {
        if (pairs == null || a < 0 || b < 0 || a >= SLOTS || b >= SLOTS) {
            return side;
        }
        return pairs[a * SLOTS + b];
    }

    public double side() {
        return side;
    }

    public double backs() {
        return backs;
    }

    public double halfBacks() {
        return halfBacks;
    }

    public double forwards() {
        return forwards;
    }

    /** How far a familiarity is under the neutral point: 0 at or above it, 1 at nothing. */
    public double familiarityDeficit(double f) {
        return neutral || f >= neutralFamiliarity || neutralFamiliarity <= 0 ? 0
                : (neutralFamiliarity - f) / neutralFamiliarity;
    }

    /** How far a cohesion is under the neutral point: 0 at or above it, 1 at nothing. */
    public double cohesionDeficit(double c) {
        return neutral || c >= neutralCohesion || neutralCohesion <= 0 ? 0 : (neutralCohesion - c) / neutralCohesion;
    }

    /** How far a cohesion is over the neutral point: 0 at or under it, 1 at full. */
    public double cohesionSurplus(double c) {
        return neutral || c <= neutralCohesion || neutralCohesion >= 1 ? 0
                : (c - neutralCohesion) / (1 - neutralCohesion);
    }

    /** Mixes the readings that change play (call only when not {@link #neutral()}). */
    public void hashInto(StateHash h) {
        h.mix("und.kickOff", kickOff);
        h.mix("und.side", side);
        h.mix("und.backs", backs);
        h.mix("und.halves", halfBacks);
        h.mix("und.forwards", forwards);
    }
}
