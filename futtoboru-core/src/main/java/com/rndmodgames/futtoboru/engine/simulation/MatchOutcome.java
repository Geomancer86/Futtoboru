package com.rndmodgames.futtoboru.engine.simulation;

import java.util.List;

import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Substitution;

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
 *
 * MATCH-03: and each side's injuries as the second half left them ({@code homeInjuries} / {@code awayInjuries}: the
 * interval's choice on each hurt man and an injury that got worse), stored on the match in place of the kick-off
 * record; null when nothing was decided about a hurt man (the match keeps its record).
 *
 * MATCH-05: from the 1891 laws the instant result gives the penalty kicks ({@code penalties}: minute, side, taker,
 * result; a scored kick's goal is among the goals and its scorer among the scorers), empty before them.
 *
 * MATCH-04: the instant result gives the toss ({@code toss}: who won it, the ends he chose and the wind), stored on
 * the match for the report and the feed; null from an engine without one. ECS-WIND: the ECS adapter gives the same
 * draw, and the engine plays the ends and the wind it names.
 *
 * E-19d: the ECS engine names the clock it played at ({@code tickProfile}, {@code TickProfile.encode} form; null for
 * the instant result), saved on the match so "watch again" replays at that rate.
 *
 * SUB-03: the substitutions the instant result made ({@code substitutions}, both sides, minute order), recorded on the
 * match; empty when the era allows none or the bench is empty (ER66-09b: the ECS engine gives its own too).
 *
 * ENG-SIGHT-c: the ECS engine says how far each side adapted its game to fog, unlit patches and dusk ({@code sight},
 * {@code SightAdaptation.encode}), stored on the match for the report's why line; null when neither did (and from the
 * instant result).
 */
public record MatchOutcome(int homeGoals, int awayGoals, List<Long> homeScorerIds, List<Long> awayScorerIds,
        List<Integer> homeGoalMinutes, List<Integer> awayGoalMinutes, String eventLog, String orders,
        String engineSnapshot, String stats, HalfScore halfTime, IntervalDecisions interval,
        List<MatchInjury> homeInjuries, List<MatchInjury> awayInjuries, String tickProfile, MatchToss toss,
        List<PenaltyKicks.Kick> penalties, List<Substitution> substitutions, List<Long> subsRefused, String sight) {

    /** FIX-UI65: without the sides' adaptation to the murk (ENG-SIGHT-c). */
    public MatchOutcome(int homeGoals, int awayGoals, List<Long> homeScorerIds, List<Long> awayScorerIds,
            List<Integer> homeGoalMinutes, List<Integer> awayGoalMinutes, String eventLog, String orders,
            String engineSnapshot, String stats, HalfScore halfTime, IntervalDecisions interval,
            List<MatchInjury> homeInjuries, List<MatchInjury> awayInjuries, String tickProfile, MatchToss toss,
            List<PenaltyKicks.Kick> penalties, List<Substitution> substitutions, List<Long> subsRefused) {
        this(homeGoals, awayGoals, homeScorerIds, awayScorerIds, homeGoalMinutes, awayGoalMinutes, eventLog, orders,
                engineSnapshot, stats, halfTime, interval, homeInjuries, awayInjuries, tickProfile, toss, penalties,
                substitutions, subsRefused, null);
    }

    /** ENG-SIGHT-c: the same outcome with the sides' adaptation to the murk (null: none). */
    public MatchOutcome withSight(String s) {
        return new MatchOutcome(homeGoals, awayGoals, homeScorerIds, awayScorerIds, homeGoalMinutes, awayGoalMinutes,
                eventLog, orders, engineSnapshot, stats, halfTime, interval, homeInjuries, awayInjuries, tickProfile,
                toss, penalties, substitutions, subsRefused, s);
    }

    /**
     * SUB-03: with the substitutions, nobody's substitute refused. FIX-UI65: {@code subsRefused} names the men (both
     * sides) whose substitute at the interval the foreigners-per-sheet limit refused (FIX-QUOTA2), for the report.
     */
    public MatchOutcome(int homeGoals, int awayGoals, List<Long> homeScorerIds, List<Long> awayScorerIds,
            List<Integer> homeGoalMinutes, List<Integer> awayGoalMinutes, String eventLog, String orders,
            String engineSnapshot, String stats, HalfScore halfTime, IntervalDecisions interval,
            List<MatchInjury> homeInjuries, List<MatchInjury> awayInjuries, String tickProfile, MatchToss toss,
            List<PenaltyKicks.Kick> penalties, List<Substitution> substitutions) {
        this(homeGoals, awayGoals, homeScorerIds, awayScorerIds, homeGoalMinutes, awayGoalMinutes, eventLog, orders,
                engineSnapshot, stats, halfTime, interval, homeInjuries, awayInjuries, tickProfile, toss, penalties,
                substitutions, null);
    }

    /** MATCH-05: with penalty kicks, no substitutions. */
    public MatchOutcome(int homeGoals, int awayGoals, List<Long> homeScorerIds, List<Long> awayScorerIds,
            List<Integer> homeGoalMinutes, List<Integer> awayGoalMinutes, String eventLog, String orders,
            String engineSnapshot, String stats, HalfScore halfTime, IntervalDecisions interval,
            List<MatchInjury> homeInjuries, List<MatchInjury> awayInjuries, String tickProfile, MatchToss toss,
            List<PenaltyKicks.Kick> penalties) {
        this(homeGoals, awayGoals, homeScorerIds, awayScorerIds, homeGoalMinutes, awayGoalMinutes, eventLog, orders,
                engineSnapshot, stats, halfTime, interval, homeInjuries, awayInjuries, tickProfile, toss, penalties,
                null);
    }

    /** MATCH-04: with a toss, no penalty kicks. */
    public MatchOutcome(int homeGoals, int awayGoals, List<Long> homeScorerIds, List<Long> awayScorerIds,
            List<Integer> homeGoalMinutes, List<Integer> awayGoalMinutes, String eventLog, String orders,
            String engineSnapshot, String stats, HalfScore halfTime, IntervalDecisions interval,
            List<MatchInjury> homeInjuries, List<MatchInjury> awayInjuries, String tickProfile, MatchToss toss) {
        this(homeGoals, awayGoals, homeScorerIds, awayScorerIds, homeGoalMinutes, awayGoalMinutes, eventLog, orders,
                engineSnapshot, stats, halfTime, interval, homeInjuries, awayInjuries, tickProfile, toss, null);
    }

    /** E-19d: without a toss (the ECS engine). */
    public MatchOutcome(int homeGoals, int awayGoals, List<Long> homeScorerIds, List<Long> awayScorerIds,
            List<Integer> homeGoalMinutes, List<Integer> awayGoalMinutes, String eventLog, String orders,
            String engineSnapshot, String stats, HalfScore halfTime, IntervalDecisions interval,
            List<MatchInjury> homeInjuries, List<MatchInjury> awayInjuries, String tickProfile) {
        this(homeGoals, awayGoals, homeScorerIds, awayScorerIds, homeGoalMinutes, awayGoalMinutes, eventLog, orders,
                engineSnapshot, stats, halfTime, interval, homeInjuries, awayInjuries, tickProfile, null);
    }

    /** MATCH-03: without a tick profile (the instant result). */
    public MatchOutcome(int homeGoals, int awayGoals, List<Long> homeScorerIds, List<Long> awayScorerIds,
            List<Integer> homeGoalMinutes, List<Integer> awayGoalMinutes, String eventLog, String orders,
            String engineSnapshot, String stats, HalfScore halfTime, IntervalDecisions interval,
            List<MatchInjury> homeInjuries, List<MatchInjury> awayInjuries) {
        this(homeGoals, awayGoals, homeScorerIds, awayScorerIds, homeGoalMinutes, awayGoalMinutes, eventLog, orders,
                engineSnapshot, stats, halfTime, interval, homeInjuries, awayInjuries, null);
    }

    /** MATCH-02: with the interval's words, the injuries as kicked off. */
    public MatchOutcome(int homeGoals, int awayGoals, List<Long> homeScorerIds, List<Long> awayScorerIds,
            List<Integer> homeGoalMinutes, List<Integer> awayGoalMinutes, String eventLog, String orders,
            String engineSnapshot, String stats, HalfScore halfTime, IntervalDecisions interval) {
        this(homeGoals, awayGoals, homeScorerIds, awayScorerIds, homeGoalMinutes, awayGoalMinutes, eventLog, orders,
                engineSnapshot, stats, halfTime, interval, null, null);
    }

    /** MATCH-01: the score at the change of ends. */
    public record HalfScore(int homeGoals, int awayGoals) {
    }

    /** MATCH-01: with a half-time score and nothing decided at the interval. */
    public MatchOutcome(int homeGoals, int awayGoals, List<Long> homeScorerIds, List<Long> awayScorerIds,
            List<Integer> homeGoalMinutes, List<Integer> awayGoalMinutes, String eventLog, String orders,
            String engineSnapshot, String stats, HalfScore halfTime) {
        this(homeGoals, awayGoals, homeScorerIds, awayScorerIds, homeGoalMinutes, awayGoalMinutes, eventLog, orders,
                engineSnapshot, stats, halfTime, (IntervalDecisions) null);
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
        penalties = penalties == null ? List.of() : List.copyOf(penalties);
        substitutions = substitutions == null ? List.of() : List.copyOf(substitutions);
        subsRefused = subsRefused == null ? List.of() : List.copyOf(subsRefused);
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
