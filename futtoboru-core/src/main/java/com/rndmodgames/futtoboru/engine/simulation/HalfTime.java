package com.rndmodgames.futtoboru.engine.simulation;

import java.util.List;

import com.rndmodgames.futtoboru.data.MatchInjury;

/**
 * MATCH-01: the state of an instant-result match at the change of ends, what the second half is computed from and
 * what the {@link IntervalHook} reads.
 *
 * @param fixture       the match
 * @param homeGoals     the home side's goals in the first half
 * @param awayGoals     the away side's goals in the first half
 * @param homeScorerIds their scorers, in goal order
 * @param awayScorerIds their scorers, in goal order
 * @param homeHurt      the home men hurt by the change of ends (minute 45 or before)
 * @param awayHurt      the away men hurt by the change of ends
 * @param homeCondition the home eleven's condition factor ({@code Training.sideFactor})
 * @param awayCondition the away eleven's condition factor
 * @param toss          TAC-05: the toss of the day (who has the wind in the second half), null when not known
 * @param book          TAC-05: the stream the captains read their books on ({@code "book"} fork of the match), null
 *                      when not known (then one is made from the match key)
 */
public record HalfTime(MatchFixture fixture, int homeGoals, int awayGoals, List<Long> homeScorerIds,
        List<Long> awayScorerIds, List<MatchInjury> homeHurt, List<MatchInjury> awayHurt, double homeCondition,
        double awayCondition, MatchToss toss, com.rndmodgames.futtoboru.engine.random.RandomSource book) {

    public HalfTime {
        homeScorerIds = List.copyOf(homeScorerIds);
        awayScorerIds = List.copyOf(awayScorerIds);
        homeHurt = List.copyOf(homeHurt);
        awayHurt = List.copyOf(awayHurt);
    }

    /** MATCH-01: the state without the toss and the book stream. */
    public HalfTime(MatchFixture fixture, int homeGoals, int awayGoals, List<Long> homeScorerIds,
            List<Long> awayScorerIds, List<MatchInjury> homeHurt, List<MatchInjury> awayHurt, double homeCondition,
            double awayCondition) {
        this(fixture, homeGoals, awayGoals, homeScorerIds, awayScorerIds, homeHurt, awayHurt, homeCondition,
                awayCondition, null, null);
    }
}
