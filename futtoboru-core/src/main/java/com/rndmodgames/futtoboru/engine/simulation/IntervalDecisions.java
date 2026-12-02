package com.rndmodgames.futtoboru.engine.simulation;

/**
 * MATCH-01: what is decided at the change of ends and acts on the second half of the instant result. Empty for now:
 * MATCH-02 adds the word to the captain, MATCH-03 what becomes of the hurt man. {@link #NONE} plays the second half on
 * the half-time state alone.
 */
public record IntervalDecisions() {

    /** Nothing decided at the interval. */
    public static final IntervalDecisions NONE = new IntervalDecisions();
}
