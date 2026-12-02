package com.rndmodgames.futtoboru.engine.simulation;

import java.util.List;

/**
 * Result of {@link MatchEngine#play}: the score and the scorers in goal order (person ids of each side's players;
 * fewer ids than goals when a goal has no known scorer).
 *
 * E-17: an engine that times its own goals gives each side's goal minutes (ascending, one per goal; empty lists
 * when it does not, and {@link MatchSimulator} draws them, G-03) and may give its whole event log in the compact
 * saved form ({@code MatchEventLog.encode()}, null when it has none). Both are stored on the match.
 *
 * MATCH-01: an engine that plays in two halves without timing its goals (the instant result) gives the score at the
 * change of ends ({@code halfTime}; null when it does not), so the drawn goal minutes fall in the half each goal was
 * scored in; its scorers are in goal order across the halves (first half first).
 *
 * MATCH-02: such an engine also gives what was decided at the change of ends ({@code interval}: each side's word;
 * null when it has nothing to say), stored on the match for the captain's full-time line.
 */
public record MatchOutcome(int homeGoals, int awayGoals, List<Long> homeScorerIds, List<Long> awayScorerIds,
        List<Integer> homeGoalMinutes, List<Integer> awayGoalMinutes, String eventLog, String orders,
        String engineSnapshot, String stats, HalfScore halfTime, IntervalDecisions interval) {

    /** MATCH-01: the score at the change of ends. */
    public record HalfScore(int homeGoals, int awayGoals) {
    }

    /** MATCH-01: with a half-time score and nothing decided at the interval. */
    public MatchOutcome(int homeGoals, int awayGoals, List<Long> homeScorerIds, List<Long> awayScorerIds,
            List<Integer> homeGoalMinutes, List<Integer> awayGoalMinutes, String eventLog, String orders,
            String engineSnapshot, String stats, HalfScore halfTime) {
        this(homeGoals, awayGoals, homeScorerIds, awayScorerIds, homeGoalMinutes, awayGoalMinutes, eventLog, orders,
                engineSnapshot, stats, halfTime, null);
    }

    /** Without a half-time score (an engine that times its own goals, or none). */
    public MatchOutcome(int homeGoals, int awayGoals, List<Long> homeScorerIds, List<Long> awayScorerIds,
            List<Integer> homeGoalMinutes, List<Integer> awayGoalMinutes, String eventLog, String orders,
            String engineSnapshot, String stats) {
        this(homeGoals, awayGoals, homeScorerIds, awayScorerIds, homeGoalMinutes, awayGoalMinutes, eventLog, orders,
                engineSnapshot, stats, null);
    }

    /** F-12b: without the stored team stats. */
    public MatchOutcome(int homeGoals, int awayGoals, List<Long> homeScorerIds, List<Long> awayScorerIds,
            List<Integer> homeGoalMinutes, List<Integer> awayGoalMinutes, String eventLog, String orders,
            String engineSnapshot) {
        this(homeGoals, awayGoals, homeScorerIds, awayScorerIds, homeGoalMinutes, awayGoalMinutes, eventLog, orders,
                engineSnapshot, null);
    }

    /** F-07b: without a snapshot of the engine inputs. */
    public MatchOutcome(int homeGoals, int awayGoals, List<Long> homeScorerIds, List<Long> awayScorerIds,
            List<Integer> homeGoalMinutes, List<Integer> awayGoalMinutes, String eventLog, String orders) {
        this(homeGoals, awayGoals, homeScorerIds, awayScorerIds, homeGoalMinutes, awayGoalMinutes, eventLog, orders,
                null);
    }

    /** A match with no manager orders (F-01: {@code orders} is the encoded {@code MatchCommand} list, replayable from the seed). */
    public MatchOutcome(int homeGoals, int awayGoals, List<Long> homeScorerIds, List<Long> awayScorerIds,
            List<Integer> homeGoalMinutes, List<Integer> awayGoalMinutes, String eventLog) {
        this(homeGoals, awayGoals, homeScorerIds, awayScorerIds, homeGoalMinutes, awayGoalMinutes, eventLog, null,
                null);
    }

    public MatchOutcome {
        if (homeGoals < 0 || awayGoals < 0) {
            throw new IllegalArgumentException("goals " + homeGoals + "-" + awayGoals);
        }
        homeScorerIds = List.copyOf(homeScorerIds);
        awayScorerIds = List.copyOf(awayScorerIds);
        if (homeScorerIds.size() > homeGoals || awayScorerIds.size() > awayGoals) {
            throw new IllegalArgumentException("more scorers than goals");
        }
        homeGoalMinutes = homeGoalMinutes == null ? List.of() : List.copyOf(homeGoalMinutes);
        awayGoalMinutes = awayGoalMinutes == null ? List.of() : List.copyOf(awayGoalMinutes);
        if ((!homeGoalMinutes.isEmpty() && homeGoalMinutes.size() != homeGoals)
                || (!awayGoalMinutes.isEmpty() && awayGoalMinutes.size() != awayGoals)) {
            throw new IllegalArgumentException("goal minutes must be one per goal or none");
        }
        if (halfTime != null && (halfTime.homeGoals() < 0 || halfTime.awayGoals() < 0
                || halfTime.homeGoals() > homeGoals || halfTime.awayGoals() > awayGoals)) {
            throw new IllegalArgumentException("half time " + halfTime + " after " + homeGoals + "-" + awayGoals);
        }
    }

    /** A result without minutes or events (the instant engine). */
    public MatchOutcome(int homeGoals, int awayGoals, List<Long> homeScorerIds, List<Long> awayScorerIds) {
        this(homeGoals, awayGoals, homeScorerIds, awayScorerIds, List.of(), List.of(), null);
    }

    /** True when the engine timed every goal (a goalless match needs no minutes). */
    public boolean hasGoalMinutes() {
        return homeGoalMinutes.size() == homeGoals && awayGoalMinutes.size() == awayGoals
                && (homeGoals + awayGoals > 0 || eventLog != null);
    }
}
