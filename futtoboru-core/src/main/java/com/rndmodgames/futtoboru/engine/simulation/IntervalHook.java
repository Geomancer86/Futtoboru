package com.rndmodgames.futtoboru.engine.simulation;

/**
 * MATCH-01: the seam at the change of ends of the instant result. {@link InstantMatchEngine} calls it once per match,
 * after the first half is played and before the second, with the {@link HalfTime} state; what it returns acts on the
 * second half. The same hook serves the player's side and AI sides (D31): an AI secretary decides without a stop.
 */
@FunctionalInterface
public interface IntervalHook {

    /** No decisions: the second half follows from the half-time state alone (the default). */
    IntervalHook NONE = state -> IntervalDecisions.NONE;

    /** @return the decisions for the second half, never null */
    IntervalDecisions atInterval(HalfTime state);
}
