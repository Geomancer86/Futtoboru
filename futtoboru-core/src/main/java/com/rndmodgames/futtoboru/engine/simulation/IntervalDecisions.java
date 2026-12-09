package com.rndmodgames.futtoboru.engine.simulation;

import java.util.Map;

import com.rndmodgames.futtoboru.data.HurtCall;
import com.rndmodgames.futtoboru.data.IntervalWord;

/**
 * MATCH-01 / MATCH-02 / MATCH-03: what is decided at the change of ends and acts on the second half of the instant
 * result: the word each captain carries into it ({@link IntervalWord}, null: nothing said) and what becomes of each
 * man hurt in the first half who can still stand ({@link HurtCall} by person id; a man not named plays on as before,
 * with no risk drawn). {@link #NONE} plays the second half on the half-time state alone, bit for bit as MATCH-01 did.
 *
 * @param homeWord  the home side's word at the interval, or null
 * @param awayWord  the away side's word at the interval, or null
 * @param homeCalls the home side's hurt men and what is done with each (never null)
 * @param awayCalls the away side's
 * @param homeTactic TAC-05: the tactic the home captain's book puts in force for the second half, null: unchanged
 * @param awayTactic TAC-05: the away side's
 * @param homeSub    SUB-07: the secretary's tactical substitution for the home side (null: the trainer's plan,
 *                   {@code Order.KEEP}: no change); acts only where the rule of the day is {@code ANY}
 * @param awaySub    SUB-07: the away side's
 * @param cuts       SUB-INSTANT-STOP: the score at 60' and 75' when the second half was drawn in stages for the
 *                   secretary's stops (null: one second half, as ever)
 */
public record IntervalDecisions(IntervalWord homeWord, IntervalWord awayWord, Map<Long, HurtCall> homeCalls,
        Map<Long, HurtCall> awayCalls, com.rndmodgames.futtoboru.data.Tactic homeTactic,
        com.rndmodgames.futtoboru.data.Tactic awayTactic, InstantSubstitutes.Order homeSub,
        InstantSubstitutes.Order awaySub, Cuts cuts) {

    /**
     * SUB-INSTANT-STOP: the match's goals at 60' and 75' (cumulative, first half included, penalty kicks apart) when
     * the second half was played in stages; the goal minutes of each stage then fall inside it.
     */
    public record Cuts(int home60, int away60, int home75, int away75) {
    }

    /** SUB-07: the full decisions, the second half in one piece. */
    public IntervalDecisions(IntervalWord homeWord, IntervalWord awayWord, Map<Long, HurtCall> homeCalls,
            Map<Long, HurtCall> awayCalls, com.rndmodgames.futtoboru.data.Tactic homeTactic,
            com.rndmodgames.futtoboru.data.Tactic awayTactic, InstantSubstitutes.Order homeSub,
            InstantSubstitutes.Order awaySub) {
        this(homeWord, awayWord, homeCalls, awayCalls, homeTactic, awayTactic, homeSub, awaySub, null);
    }

    /** SUB-INSTANT-STOP: these decisions with the staged second half's score at the stops. */
    public IntervalDecisions withCuts(Cuts staged) {
        return new IntervalDecisions(homeWord, awayWord, homeCalls, awayCalls, homeTactic, awayTactic, homeSub,
                awaySub, staged);
    }

    /** Nothing decided at the interval. */
    public static final IntervalDecisions NONE = new IntervalDecisions(null, null);

    public IntervalDecisions {
        homeCalls = homeCalls == null ? Map.of() : Map.copyOf(homeCalls);
        awayCalls = awayCalls == null ? Map.of() : Map.copyOf(awayCalls);
    }

    /** TAC-05: the words, calls and tactics, no tactical substitution ordered. */
    public IntervalDecisions(IntervalWord homeWord, IntervalWord awayWord, Map<Long, HurtCall> homeCalls,
            Map<Long, HurtCall> awayCalls, com.rndmodgames.futtoboru.data.Tactic homeTactic,
            com.rndmodgames.futtoboru.data.Tactic awayTactic) {
        this(homeWord, awayWord, homeCalls, awayCalls, homeTactic, awayTactic, null, null);
    }

    /** MATCH-03: the words and the hurt men's calls, no tactic changed. */
    public IntervalDecisions(IntervalWord homeWord, IntervalWord awayWord, Map<Long, HurtCall> homeCalls,
            Map<Long, HurtCall> awayCalls) {
        this(homeWord, awayWord, homeCalls, awayCalls, null, null);
    }

    /** MATCH-02: the words alone, nobody's hurt man decided. */
    public IntervalDecisions(IntervalWord homeWord, IntervalWord awayWord) {
        this(homeWord, awayWord, Map.of(), Map.of());
    }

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
