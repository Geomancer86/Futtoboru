package com.rndmodgames.futtoboru.engine.simulation;

import com.rndmodgames.futtoboru.data.IntervalWord;

/**
 * MATCH-01 / MATCH-02: what is decided at the change of ends and acts on the second half of the instant result: the
 * word each captain carries into it ({@link IntervalWord}, null: nothing said). MATCH-03 adds what becomes of the hurt
 * man. {@link #NONE} plays the second half on the half-time state alone, bit for bit as MATCH-01 did.
 *
 * @param homeWord the home side's word at the interval, or null
 * @param awayWord the away side's word at the interval, or null
 */
public record IntervalDecisions(IntervalWord homeWord, IntervalWord awayWord) {

    /** Nothing decided at the interval. */
    public static final IntervalDecisions NONE = new IntervalDecisions(null, null);

    /** The factor on the home side's second-half goal expectation: its own word, then the away side's. */
    public double homeGoalFactor() {
        return own(homeWord) * against(awayWord);
    }

    /** The factor on the away side's second-half goal expectation. */
    public double awayGoalFactor() {
        return own(awayWord) * against(homeWord);
    }

    private static double own(IntervalWord w) {
        return w != null ? w.ownFactor : 1.0;
    }

    private static double against(IntervalWord w) {
        return w != null ? w.againstFactor : 1.0;
    }
}
