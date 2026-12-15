package com.rndmodgames.futtoboru.engine.simulation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HurtCall;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.HurtMen;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.injuries.MatchInjuries;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.team.TeamStrength;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.match.ecs.Surface;

/**
 * The instant result (v1.0 with G-01 team sheets; moved out of {@link MatchSimulator} by E-17a):
 * - strength comes from the eleven on each side's frozen sheet ({@link TeamStrength}: attack and defence by place,
 *   out of position and playing short cost, small shape / style / captain modifiers)
 * - home side x 1.18 (not at a neutral ground, P2-14)
 * - each side x a random 0.8..1.2, x its hurt factor (G-02: men hurt in the half), x its condition factor (G-09:
 *   {@link Training#sideFactor}, a few per cent either way), x its spirits factor (MOR-03: {@link Spirits#sideFactor},
 *   neutral at level, a few per cent either way)
 * - goals Poisson-distributed (CAL-00), the mean from each side's attack against the other's defence, cap 9
 * - each goal's scorer is one of the eleven, weighted by place and finishing ({@link TeamStrength#pickScorer})
 * - MATCH-01 (R-FUT-D24): played in two halves ({@link #playHalves}); the second half is computed from the state at
 *   the change of ends ({@link HalfTime}) after the {@link IntervalHook} gives its {@link IntervalDecisions}
 * - MATCH-02: each side's word at the interval multiplies its second-half goal expectation (placeholder sizes, D30)
 * - MATCH-03: each man hurt in the first half who can stand is kept on, sent to the wing or taken off at the interval
 *   ({@link HurtMen}); the second half counts him by that choice, and a worsening is drawn on {@code "hurt:<side>"}
 * - MATCH-04: the captains toss ({@link MatchToss}, its own {@code "toss"} fork) and the winner chooses ends; a wind
 *   down the ground lifts the goals of the side with it at its back in each half and lowers the other's; heavy mud
 *   lowers both sides' goals and widens the form on the day a little, frost widens it more (placeholders, D30)
 * - MATCH-05: from the 1891 laws ({@code rules.penaltyKick}) each half may bring each side a penalty kick, taken by
 *   its penalty man against the other keeper ({@link PenaltyKicks}, its own {@code "penalties"} fork)
 * - TAC-02: each side's tactic ({@link TeamSheet#getTactic}, compiled by {@link TacticCompiler}) multiplies its attack
 *   and defence in each half (the steps, their mud / frost / wind / second-half factors, the counters against the
 *   other side's tactic) and widens its form range by its variance; the default tactic is exactly neutral, so a match
 *   without chosen tactics is drawn bit for bit as before (no new draw in any case)
 * - TAC-08: each side's familiarity with its tactic and its men's cohesion (the fixture's readings) move its attack
 *   and defence (at most 6% down, 2% up) and widen or narrow its form range; at the neutral points (a new game's
 *   start) and without readings exactly as before
 * - SUB-03: where the era allows a substitute ({@link InstantSubstitutes}), a bench man takes the slot of a man hurt
 *   from the stoppage after; each half counts each eleven for its minutes and the replaced man costs nothing more; an
 *   empty bench (every era before 1965) draws nothing and changes nothing
 *
 * @author Geomancer86
 */
public final class InstantMatchEngine implements MatchEngine {

    // CAL-00 (D36-3): calibrated against the E-20 bands of the real 1888-89 season (4.45 goals a game, home / draw /
    // away 59 / 17 / 24) by MatchEngineCalibrationContractTest; change them only with that test's numbers.
    private static final double HOME_ADVANTAGE_MULTIPLIER = 1.18;
    private static final double RANDOMNESS_MIN = 0.8;
    private static final double RANDOMNESS_MAX = 1.2;
    /** Goals a side scores against a level opponent away from home. */
    private static final double BASE_MEAN_GOALS = 2.1;
    /** How hard the attack-against-defence share moves the mean (higher: the stronger side wins more). */
    private static final double STRENGTH_EXPONENT = 3.0;
    private static final int MAX_GOALS = 9;

    // MATCH-04 (D30 placeholders until CAL-01): hard frozen ground makes the day a lottery (a wider form range), heavy
    // mud brings more errors (a little wider) and fewer goals; the wind's edge is MatchWeather.Wind#edge
    static final double FROST_RANDOMNESS_MIN = 0.65;
    static final double FROST_RANDOMNESS_MAX = 1.35;
    static final double MUD_RANDOMNESS_MIN = 0.75;
    static final double MUD_RANDOMNESS_MAX = 1.25;
    /** placeholder (D30): both sides' goal expectation in heavy mud */
    static final double MUD_GOALS = 0.85;

    /** MATCH-01: the change of ends, the minute the first half ends. */
    static final int HALF = GoalMinutes.HALF;
    static final int FULL_TIME = GoalMinutes.FULL_TIME;

    private final IntervalHook interval;

    /** The instant result with nothing decided at the interval. */
    public InstantMatchEngine() {
        this(IntervalHook.NONE);
    }

    /** MATCH-01: the instant result whose second half follows the decisions {@code interval} gives at half time. */
    public InstantMatchEngine(IntervalHook interval) {
        this.interval = interval != null ? interval : IntervalHook.NONE;
        this.staged = false;
        this.stopsHome = false;
        this.stopOrders = Map.of();
    }

    private InstantMatchEngine(IntervalHook interval, boolean stopsHome, Map<Integer, InstantSubstitutes.Order> orders) {
        this.interval = interval;
        this.staged = true;
        this.stopsHome = stopsHome;
        this.stopOrders = orders != null ? Map.copyOf(orders) : Map.of();
    }

    /** SUB-INSTANT-STOP: true when the second half is played in stages (60', 75') for the secretary's stops. */
    private final boolean staged;
    private final boolean stopsHome;
    private final Map<Integer, InstantSubstitutes.Order> stopOrders;

    /**
     * SUB-INSTANT-STOP: this engine with the second half drawn in three stages (to 60', to 75', to 90', each on its own
     * stream), so the score at a stop never depends on the order given at it. {@code orders} are the secretary's
     * tactical orders at 60 and 75 for his side ({@code home}); an order replaces the trainer's change of the day, a
     * {@link InstantSubstitutes.Order#KEEP} cancels it. The other side keeps its own §6.4 plan.
     */
    public InstantMatchEngine withStops(boolean home, Map<Integer, InstantSubstitutes.Order> orders) {
        return new InstantMatchEngine(interval, home, orders);
    }

    @Override
    public String id() {
        return INSTANT;
    }

    @Override
    public MatchOutcome play(MatchFixture fixture, RandomSource random) {
        return playHalves(fixture, random).outcome();
    }

    /** MATCH-01: a match played in two halves: the state at the change of ends and the full result. */
    public record Halves(HalfTime halfTime, MatchOutcome outcome) {
    }

    /**
     * MATCH-01: the match in two halves. The match's own draws (each side's form on the day, 0.8..1.2) come first from
     * {@code random}; each half then draws from its own fork ({@code "half:1"}, {@code "half:2"}): goals home, goals
     * away, then one scorer per goal. A half's mean is the full match's mean times its share of the goals
     * ({@link GoalMinutes#FIRST_HALF_SHARE}) and its hurt factor counts the men hurt inside it, so with nobody hurt
     * the two Poisson draws add up to the same distribution as one over the match (CAL-00 bands unchanged). The
     * {@link IntervalHook} is called once in between with the {@link HalfTime} state.
     */
    public Halves playHalves(MatchFixture fixture, RandomSource random) {
        Side home = new Side(fixture.homeSheet(), fixture.home(), fixture.homeInjuries(), fixture.kickOff(),
                fixture.anachronism(), fixture.homeUnderstanding());
        Side away = new Side(fixture.awaySheet(), fixture.away(), fixture.awayInjuries(), fixture.kickOff(),
                fixture.anachronism(), fixture.awayUnderstanding());
        // SUB-03: the substitutes the era allows for the men hurt (each side's own "subs:" fork, taken only when one
        // comes on; an empty bench reads nothing and the sides are the same objects)
        List<Substitution> homeSubs = InstantSubstitutes.of(fixture, true, random);
        List<Substitution> awaySubs = InstantSubstitutes.of(fixture, false, random);
        home = home.withSubstitutes(homeSubs);
        away = away.withSubstitutes(awaySubs);
        // CAL65-FIX: the post-war home edge (1888-1939 keep CAL-00's)
        double homeAdvantage = fixture.neutral() ? 1.0
                : EraScoring.homeAdvantage(fixture, HOME_ADVANTAGE_MULTIPLIER);

        // MATCH-04: frost and mud widen the form on the day (the same draw, a wider range); a still dry or wet day
        // keeps CAL-00's range bit for bit
        Surface surface = fixture.weather().surface();
        double formMin = surface == Surface.FROZEN ? FROST_RANDOMNESS_MIN
                : surface == Surface.MUDDY ? MUD_RANDOMNESS_MIN : RANDOMNESS_MIN;
        double formMax = surface == Surface.FROZEN ? FROST_RANDOMNESS_MAX
                : surface == Surface.MUDDY ? MUD_RANDOMNESS_MAX : RANDOMNESS_MAX;
        // TAC-02: a side's tactic variance widens its own range (the same draw; 0 keeps the range bit for bit)
        double homeMin = formMin - home.tactic.variance();
        double homeMax = formMax + home.tactic.variance();
        double awayMin = formMin - away.tactic.variance();
        double awayMax = formMax + away.tactic.variance();
        double homeRandom = homeMin + (random.nextDouble() * (homeMax - homeMin));
        double awayRandom = awayMin + (random.nextDouble() * (awayMax - awayMin));
        home.form = homeAdvantage * homeRandom;
        away.form = awayRandom;

        // MATCH-04: the toss, on its own fork (the other draws are untouched); mud lowers both sides' goals
        // TAC-03: each captain's toss order (captainDecides, the default, leaves the draw bit for bit)
        MatchToss toss = MatchToss.draw(fixture.weather(), random.fork("toss"), home.tactic.step("toss"),
                away.tactic.step("toss"));
        // RULE-EFF2: the laws of the day (added time 1898, the advantage 1903); exactly 1 before, bit for bit
        // CAL65-FIX: the post-war scoring level (exactly 1 before 1946)
        double ground = (surface == Surface.MUDDY ? MUD_GOALS : 1.0) * LawGoals.factor(fixture)
                * EraScoring.goals(fixture);

        // TAC-02: the tactics' multipliers per half (conditions of the day, counters against the other side)
        boolean mud = surface == Surface.MUDDY;
        boolean frost = surface == Surface.FROZEN;
        boolean windy = fixture.weather().wind().edge >= MatchWeather.Wind.STRONG.edge; // a high wind, any way
        TacticCatalogue.Factors homeCounter = home.tactic.against(away.tactic);
        TacticCatalogue.Factors awayCounter = away.tactic.against(home.tactic);
        TacticCatalogue.Factors[] homeTactic = {null, tactic(home.tactic, 1, mud, frost, windy, homeCounter),
                tactic(home.tactic, 2, mud, frost, windy, homeCounter)};
        TacticCatalogue.Factors[] awayTactic = {null, tactic(away.tactic, 1, mud, frost, windy, awayCounter),
                tactic(away.tactic, 2, mud, frost, windy, awayCounter)};

        double firstShare = GoalMinutes.FIRST_HALF_SHARE;
        Half first = half(fixture, home, away, 0, HALF, firstShare, 0, 0, ground * wind(toss, 1, true),
                ground * wind(toss, 1, false), homeTactic[1], awayTactic[1], random.fork("half:1"));
        // MATCH-05: from the 1891 laws each half may bring a penalty kick, drawn on its own fork (nothing is drawn
        // before the laws have it, so a match of 1888-89 is the same draw for draw)
        RandomSource penalties = PenaltyKicks.inForce(fixture) ? random.fork("penalties") : null;
        List<PenaltyKicks.Kick> kicks = new ArrayList<>();
        // RULE-EFF1: the chance of a kick in a half by the laws of the day (pushing a penalty offence from 1893)
        double award = penalties != null ? PenaltyKicks.awardPerHalf(fixture) : 0;
        if (penalties != null) {
            first = penalties(first, home, away, 0, HALF, 0, 0, 0, 0, kicks, penalties, award);
        }
        HalfTime state = new HalfTime(fixture, first.homeGoals, first.awayGoals, first.homeScorers, first.awayScorers,
                home.stillOn(hurtBy(fixture.homeInjuries(), HALF), HALF),
                away.stillOn(hurtBy(fixture.awayInjuries(), HALF), HALF), home.condition,
                away.condition, toss, random.fork("book")); // TAC-05: the captains read their books on their own fork
        IntervalDecisions decisions = interval.atInterval(state);
        if (decisions == null) {
            decisions = IntervalDecisions.NONE;
        }
        // SUB-04: the substitute called on at the interval where the rules allow one (nothing read without a bench);
        // the side's substitutions are worked out again with him (the first half's are the same)
        InstantSubstitutes.Settled homeSettled = InstantSubstitutes.settle(fixture, true, decisions.homeCalls(), random);
        InstantSubstitutes.Settled awaySettled = InstantSubstitutes.settle(fixture, false, decisions.awayCalls(), random);
        if (homeSettled.subs() != null) {
            homeSubs = homeSettled.subs();
        }
        if (awaySettled.subs() != null) {
            awaySubs = awaySettled.subs();
        }
        // SUB-07: under ANY, each side's tactical change: the secretary's order, else the trainer's plan from the
        // half-time score (nothing read without a bench or before the rule, so earlier matches are draw for draw)
        homeSubs = InstantSubstitutes.tactical(fixture, true, homeSubs, first.homeGoals - first.awayGoals,
                decisions.homeSub(), random);
        awaySubs = InstantSubstitutes.tactical(fixture, false, awaySubs, first.awayGoals - first.homeGoals,
                decisions.awaySub(), random);
        // SUB-INSTANT-STOP: the secretary's orders at 60' and 75' (his side only; the AI's plan already falls in the
        // second half), each replacing the trainer's change still to come and checked by the referee as at the interval
        if (staged) {
            for (int minute : InstantSubstitutes.STOPS) {
                InstantSubstitutes.Order order = stopOrders.get(minute);
                if (order == null) {
                    continue;
                }
                boolean mine = stopsHome;
                List<Substitution> side = mine ? homeSubs : awaySubs;
                List<Substitution> kept = new ArrayList<>();
                for (Substitution sub : side) {
                    // the trainer's change from this stop on is replaced by the order (earlier ones stand)
                    if (!(sub.getReason() == Substitution.Reason.TACTICAL && sub.getMinute() >= minute)) {
                        kept.add(sub);
                    }
                }
                int lead = mine ? first.homeGoals - first.awayGoals : first.awayGoals - first.homeGoals;
                kept = InstantSubstitutes.tactical(fixture, mine, kept, lead, order, random, minute);
                if (mine) {
                    homeSubs = kept;
                } else {
                    awaySubs = kept;
                }
            }
        }
        // MATCH-03: each side's hurt men as the interval left them (kept on, on the wing, off; an injury that gets
        // worse is drawn on the side's own stream); with nobody decided the sides are the same objects
        List<MatchInjury> homeAfter = HurtMen.secondHalf(fixture.homeInjuries(), homeSettled.calls(),
                rules(fixture), random.fork("hurt:home"));
        List<MatchInjury> awayAfter = HurtMen.secondHalf(fixture.awayInjuries(), awaySettled.calls(),
                rules(fixture), random.fork("hurt:away"));
        Side home2 = home.afterInterval(homeAfter, homeSettled.calls(), homeSubs);
        Side away2 = away.afterInterval(awayAfter, awaySettled.calls(), awaySubs);
        // TAC-05: a captain's book that put another tactic in force plays the second half by it (no new draw; with no
        // tactic changed the factors are the ones worked out at kick-off, bit for bit)
        TacticEffect homeLead = home.tactic;
        TacticEffect awayLead = away.tactic;
        if (decisions.homeTactic() != null || decisions.awayTactic() != null) {
            TacticContext ctx = TacticContext.of(fixture.kickOff()).withAnachronism(fixture.anachronism());
            // TAC65-04: each side's tactic under its own country's gates
            TacticEffect h2 = decisions.homeTactic() != null
                    ? TacticCompiler.compile(decisions.homeTactic(), ctx.withCountryOf(fixture.home()))
                    : home.tactic;
            TacticEffect a2 = decisions.awayTactic() != null
                    ? TacticCompiler.compile(decisions.awayTactic(), ctx.withCountryOf(fixture.away()))
                    : away.tactic;
            homeTactic[2] = tactic(h2, 2, mud, frost, windy, h2.against(a2));
            awayTactic[2] = tactic(a2, 2, mud, frost, windy, a2.against(h2));
            homeLead = h2;
            awayLead = a2;
        }
        // TAC66-04: the side that led at the interval plays its "when ahead" step (neutral without one: bit for bit)
        homeTactic[2] = ahead(homeTactic[2], homeLead, first.homeGoals > first.awayGoals);
        awayTactic[2] = ahead(awayTactic[2], awayLead, first.awayGoals > first.homeGoals);
        // MATCH-02: each side's word at the interval moves the second half's goal expectations (no new draw; with
        // nothing said both factors are exactly 1 and the half is MATCH-01's bit for bit)
        Half second;
        if (staged) {
            // SUB-INSTANT-STOP: three stages, each its own stream and its own minutes' share of the half
            int[] edges = {HALF, 60, 75, FULL_TIME};
            int homeSoFar = first.homeGoals;
            int awaySoFar = first.awayGoals;
            List<Long> homeSecond = new ArrayList<>();
            List<Long> awaySecond = new ArrayList<>();
            int[] at = new int[4];
            for (int k = 0; k < 3; k++) {
                Half part = half(fixture, home2, away2, edges[k], edges[k + 1],
                        (1 - firstShare) * (edges[k + 1] - edges[k]) / (double) (FULL_TIME - HALF), homeSoFar,
                        awaySoFar, decisions.homeGoalFactor() * ground * wind(toss, 2, true),
                        decisions.awayGoalFactor() * ground * wind(toss, 2, false), homeTactic[2], awayTactic[2],
                        random.fork("half:2:" + edges[k]));
                homeSoFar += part.homeGoals;
                awaySoFar += part.awayGoals;
                homeSecond.addAll(part.homeScorers);
                awaySecond.addAll(part.awayScorers);
                if (k == 0) {
                    at[0] = homeSoFar;
                    at[1] = awaySoFar;
                } else if (k == 1) {
                    at[2] = homeSoFar;
                    at[3] = awaySoFar;
                }
            }
            second = new Half(homeSoFar - first.homeGoals, awaySoFar - first.awayGoals, homeSecond, awaySecond);
            decisions = decisions.withCuts(new IntervalDecisions.Cuts(at[0], at[1], at[2], at[3]));
        } else {
            second = half(fixture, home2, away2, HALF, FULL_TIME, 1 - firstShare, first.homeGoals, first.awayGoals,
                    decisions.homeGoalFactor() * ground * wind(toss, 2, true),
                    decisions.awayGoalFactor() * ground * wind(toss, 2, false), homeTactic[2], awayTactic[2],
                    random.fork("half:2"));
        }
        if (penalties != null) {
            second = penalties(second, home2, away2, HALF, FULL_TIME, first.homeGoals, first.awayGoals,
                    first.homeScorers.size(), first.awayScorers.size(), kicks, penalties, award);
        }

        List<Long> homeScorers = new ArrayList<>(first.homeScorers);
        homeScorers.addAll(second.homeScorers);
        List<Long> awayScorers = new ArrayList<>(first.awayScorers);
        awayScorers.addAll(second.awayScorers);
        int homeGoals = first.homeGoals + second.homeGoals;
        int awayGoals = first.awayGoals + second.awayGoals;
        // INST-PAR: the same stats line the ECS engine saves (shots, corners, possession, substitutes used), on its own
        // "stats" fork so no other draw moves
        String stats = statsLine(homeGoals, awayGoals, home, away, homeAfter, awayAfter, homeSubs, awaySubs,
                random.fork("stats"));
        MatchOutcome outcome = new MatchOutcome(homeGoals, awayGoals,
                homeScorers, awayScorers, List.of(), List.of(), null, null, null, stats,
                new MatchOutcome.HalfScore(first.homeGoals, first.awayGoals), decisions,
                homeAfter != fixture.homeInjuries() ? homeAfter : null,
                awayAfter != fixture.awayInjuries() ? awayAfter : null, null, toss, kicks,
                subs(homeSubs, awaySubs), refused(homeSettled, awaySettled));
        return new Halves(state, outcome);
    }

    /** INST-PAR: possession bounds of the instant estimate, percent (placeholder, D30). */
    static final int POSSESSION_MIN = 30;
    static final int POSSESSION_MAX = 70;
    /** INST-PAR: shots besides the goals for a side with half the play (placeholder, D30). */
    static final int SHOTS_BASE = 8;

    /**
     * INST-PAR: the instant result's {@code T4:} stats line ({@code MatchStats.summary}): possession from each side's
     * attack times its form on the day, shots its goals plus more drawn by that share, on target its goals plus some of
     * the rest, corners by its shots; men hurt and substitutes used as the match records them. Draws only on
     * {@code stats} (placeholder numbers, D30).
     */
    static String statsLine(int homeGoals, int awayGoals, Side home, Side away, List<MatchInjury> homeHurt,
            List<MatchInjury> awayHurt, List<Substitution> homeSubs, List<Substitution> awaySubs,
            RandomSource stats) {
        double h = Math.max(0.01, home.strength.attack() * home.form);
        double a = Math.max(0.01, away.strength.attack() * away.form);
        int possession = (int) Math.max(POSSESSION_MIN, Math.min(POSSESSION_MAX, Math.round(100 * h / (h + a))));
        int[] goals = { homeGoals, awayGoals };
        int[] shots = new int[2];
        int[] onTarget = new int[2];
        int[] corners = new int[2];
        for (int t = 0; t < 2; t++) {
            double share = (t == 0 ? possession : 100 - possession) / 100.0;
            int more = (int) Math.round(SHOTS_BASE * 2 * share);
            shots[t] = goals[t] + more / 2 + stats.nextInt(more / 2 + 1);
            onTarget[t] = goals[t] + stats.nextInt((shots[t] - goals[t]) / 2 + 1);
            corners[t] = stats.nextInt(shots[t] / 2 + 3);
        }
        int[] hurt = { homeHurt != null ? homeHurt.size() : 0, awayHurt != null ? awayHurt.size() : 0 };
        int[] subs = { homeSubs != null ? homeSubs.size() : 0, awaySubs != null ? awaySubs.size() : 0 };
        return com.rndmodgames.futtoboru.engine.report.MatchStats.summary(goals, shots, onTarget, corners, possession,
                hurt, subs).encode();
    }

    /** FIX-UI65: the men of both sides whose substitute the foreigners-per-sheet limit refused (home first). */
    static List<Long> refused(InstantSubstitutes.Settled home, InstantSubstitutes.Settled away) {
        List<Long> out = new ArrayList<>();
        if (home.refused() != null) {
            out.addAll(home.refused());
        }
        if (away.refused() != null) {
            out.addAll(away.refused());
        }
        return out;
    }

    /**
     * MATCH-04: a side's goal factor from the wind in a half: 1 + edge with the wind at its back, 1 - edge against it,
     * exactly 1 when the wind favours no end.
     */
    static double wind(MatchToss toss, int half, boolean home) {
        int with = toss.windWith(half);
        if (with == 0) {
            return 1.0;
        }
        return (with > 0) == home ? 1.0 + toss.edge() : 1.0 - toss.edge();
    }

    /** TAC66-04: {@code f} times the "ahead" factors of {@code effect} when its side led at the interval. */
    static TacticCatalogue.Factors ahead(TacticCatalogue.Factors f, TacticEffect effect, boolean led) {
        return effect.withAhead(f, led);
    }

    /** TAC-02: a side's tactic multipliers in a half, the counters included (exactly 1 for the default tactic). */
    static TacticCatalogue.Factors tactic(TacticEffect effect, int half, boolean mud, boolean frost, boolean wind,
            TacticCatalogue.Factors counter) {
        TacticCatalogue.Factors f = effect.instant(half, mud, frost, wind);
        return new TacticCatalogue.Factors(f.attack() * counter.attack(), f.defence() * counter.defence());
    }

    private static InjuryRules rules(MatchFixture fixture) {
        return fixture.injuryRules() != null ? fixture.injuryRules() : InjuryRules.DEFAULTS;
    }

    /** One side's inputs, the same for both halves. */
    private static final class Side {
        final TeamSheet sheet;
        final Club club;
        final List<MatchInjury> injuries;
        final TeamStrength strength;
        final int men;
        final double condition;
        final double spirits;
        /** TAC66-12 (INST-PAR): the named dead-ball men's attack factor (exactly 1 with none named). */
        final double setPieces;
        /** TAC66-29: a named man-marker's (attack, defence) factors (exactly 1, 1 with none named). */
        final double[] marker;
        /** TAC-02: the side's compiled tactic (TAC-08: with its familiarity and cohesion readings). */
        final TacticEffect tactic;
        /** SUB-03: the side's substitutions in minute order (empty: none), and the sheet and strength after each. */
        final List<Substitution> subs;
        final List<TeamSheet> subSheets;
        final List<TeamStrength> subStrengths;
        double form = 1.0;

        Side(TeamSheet sheet, Club club, List<MatchInjury> injuries, java.time.LocalDateTime kickOff,
                boolean anachronism, com.rndmodgames.futtoboru.engine.tactics.SideUnderstanding understanding) {
            this.sheet = sheet;
            this.club = club;
            this.injuries = injuries;
            this.strength = TeamStrength.of(sheet, TeamSheets.squadById(club));
            List<Player> onField = onField(sheet, club);
            this.men = onField.size();
            // G-09: the eleven's condition (training, matches) moves the side a little; no draw
            // TR-3a: ... and so do his fatigue and his rust (a tired side, or one short of work)
            this.condition = Training.sideFactor(onField, TrainingRules.of(DatabaseLoader.getInstance()))
                    * com.rndmodgames.futtoboru.engine.training.Fatigue.sideFactor(onField,
                            kickOff != null ? kickOff.toLocalDate() : null)
                    // VH-4b: a drinker's off Saturday, a man just up from illness (no draw; 1 for a sober, well side)
                    * com.rndmodgames.futtoboru.engine.vices.VicesForm.sideFactor(onField,
                            kickOff != null ? kickOff.toLocalDate() : null);
            // MOR-03: the eleven's mean spirits move it a little too (exactly 1 at level); no draw
            this.spirits = Spirits.sideFactor(onField);
            this.setPieces = SetPieceSkill.factor(sheet, TeamSheets.squadById(club));
            TacticContext context = TacticContext.of(kickOff).withAnachronism(anachronism).withCountryOf(club); // TAC65-04
            this.marker = MarkerSkill.factors(sheet, context.season(), anachronism);
            // TAC-08: the side's familiarity and cohesion move its multipliers and form range (none: as before)
            this.tactic = TacticCompiler.compile(sheet.getTactic(),
                    understanding != null ? understanding.context(context) : context);
            this.subs = List.of();
            this.subSheets = List.of();
            this.subStrengths = List.of();
        }

        private Side(Side first, TeamSheet sheet, List<MatchInjury> injuries, List<Substitution> subs) {
            this.sheet = sheet;
            this.club = first.club;
            this.injuries = injuries;
            this.strength = sheet == first.sheet ? first.strength : TeamStrength.of(sheet, TeamSheets.squadById(club));
            this.men = first.men;
            this.condition = first.condition;
            this.spirits = first.spirits;
            this.setPieces = first.setPieces;
            this.marker = first.marker;
            this.tactic = first.tactic;
            this.form = first.form;
            this.subs = subs;
            if (subs.isEmpty()) {
                this.subSheets = List.of();
                this.subStrengths = List.of();
            } else if (sheet == first.sheet && subs == first.subs) {
                this.subSheets = first.subSheets;
                this.subStrengths = first.subStrengths;
            } else {
                this.subSheets = InstantSubstitutes.sheetsAfter(sheet, subs);
                List<TeamStrength> strengths = new ArrayList<>();
                for (TeamSheet s : subSheets) {
                    strengths.add(TeamStrength.of(s, TeamSheets.squadById(club)));
                }
                this.subStrengths = strengths;
            }
        }

        /** SUB-03: this side with its substitutions; this side itself when there are none. */
        Side withSubstitutes(List<Substitution> made) {
            return made == null || made.isEmpty() ? this : new Side(this, sheet, injuries, List.copyOf(made));
        }

        /** SUB-03: the eleven in place at {@code minute} (a substitution counts from its minute). */
        TeamSheet sheetAt(int minute) {
            TeamSheet at = sheet;
            for (int k = 0; k < subs.size() && subs.get(k).getMinute() <= minute; k++) {
                at = subSheets.get(k);
            }
            return at;
        }

        /** SUB-03: attack over the minutes {@code (from, to]}, each eleven for its minutes (the kick-off one without substitutions). */
        double attack(int from, int to) {
            if (subs.isEmpty()) {
                return strength.attack();
            }
            double sum = 0;
            for (int k = 0; k <= subs.size(); k++) {
                sum += (k == 0 ? strength : subStrengths.get(k - 1)).attack() * spellShare(k, from, to);
            }
            return sum;
        }

        /** SUB-03: defence over the minutes {@code (from, to]}, as {@link #attack}. */
        double defence(int from, int to) {
            if (subs.isEmpty()) {
                return strength.defence();
            }
            double sum = 0;
            for (int k = 0; k <= subs.size(); k++) {
                sum += (k == 0 ? strength : subStrengths.get(k - 1)).defence() * spellShare(k, from, to);
            }
            return sum;
        }

        /** The share of {@code (from, to]} the eleven after the k-th substitution (0: kick-off's) was on. */
        private double spellShare(int k, int from, int to) {
            int a = k == 0 ? 0 : subs.get(k - 1).getMinute();
            int b = k == subs.size() ? FULL_TIME : subs.get(k).getMinute();
            return Math.max(0, Math.min(b, to) - Math.max(a, from)) / (double) (to - from);
        }

        /**
         * G-02 with SUB-03: what the side is worth over {@code (from, to]} next to the same men unhurt; a hurt man who
         * was replaced costs nothing from the minute his substitute came on.
         */
        double hurtFactor(InjuryRules rules, int from, int to) {
            double base = InstantMatchEngine.hurtFactor(men, injuries, rules, from, to);
            if (subs.isEmpty() || men == 0 || injuries == null || injuries.isEmpty()) {
                return base;
            }
            InjuryRules r = rules != null ? rules : InjuryRules.DEFAULTS;
            Map<Long, Player> squad = TeamSheets.squadById(club);
            double effective = base * men;
            for (Substitution s : subs) {
                MatchInjury i = injuryOf(squad.get(s.getOffId()));
                int a = Math.max(from, s.getMinute());
                if (i == null || a >= to) {
                    continue;
                }
                double lost = men - MatchInjuries.effectiveMen(men, List.of(i), r, a, to);
                effective += lost * (to - a) / (to - from);
            }
            return Math.min(men, effective) / men;
        }

        /** SUB-03: the hurt men of {@code hurt} not yet replaced by {@code minute} (the interval asks about no other). */
        List<MatchInjury> stillOn(List<MatchInjury> hurt, int minute) {
            if (subs.isEmpty()) {
                return hurt;
            }
            Map<Long, Player> squad = TeamSheets.squadById(club);
            List<MatchInjury> out = new ArrayList<>();
            for (MatchInjury i : hurt) {
                boolean replaced = false;
                for (Substitution s : subs) {
                    Player p = squad.get(s.getOffId());
                    replaced |= s.getMinute() <= minute && p != null && p.getPerson() != null
                            && p.getPerson().getId().equals(i.getPersonId());
                }
                if (!replaced) {
                    out.add(i);
                }
            }
            return out;
        }

        private MatchInjury injuryOf(Player p) {
            if (p == null || p.getPerson() == null) {
                return null;
            }
            for (MatchInjury i : injuries) {
                if (p.getPerson().getId().equals(i.getPersonId())) {
                    return i;
                }
            }
            return null;
        }

        /**
         * MATCH-03: the side for the second half: its injuries as the interval left them and, for a man sent to the
         * wing, the sheet with him at outside-forward and the fit winger in his place. This side itself when nothing
         * was decided.
         */
        Side afterInterval(List<MatchInjury> after, Map<Long, HurtCall> calls, List<Substitution> made) {
            if (after == injuries && made == subs) {
                return this;
            }
            TeamSheet second = sheet;
            for (Map.Entry<Long, HurtCall> e : new TreeMap<>(calls).entrySet()) {
                if (e.getValue() == HurtCall.WING) {
                    second = toWing(second, club, e.getKey(), calls.keySet());
                }
            }
            return new Side(this, second, after, made == subs ? subs : List.copyOf(made));
        }
    }

    /** SUB-03: both sides' substitutions in minute order, home first on a tie (empty without any). */
    private static List<Substitution> subs(List<Substitution> home, List<Substitution> away) {
        if (home.isEmpty() && away.isEmpty()) {
            return List.of();
        }
        List<Substitution> all = new ArrayList<>(home);
        all.addAll(away);
        all.sort(java.util.Comparator.comparingInt(Substitution::getMinute));
        return all;
    }

    /**
     * MATCH-03: the sheet with the man ({@code personId}) at outside-forward: he swaps places with the fit man on the
     * right wing, else the left; the same sheet when he is already on a wing, is not on it, or no fit winger is there.
     */
    static TeamSheet toWing(TeamSheet sheet, Club club, Long personId, Set<Long> hurt) {
        Map<Long, Player> squad = TeamSheets.squadById(club);
        int from = -1;
        int wing = -1;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Player p = sheet.getPlayerId(s) != null ? squad.get(sheet.getPlayerId(s)) : null;
            Long person = p != null && p.getPerson() != null ? p.getPerson().getId() : null;
            Position at = sheet.getShape().slot(s);
            if (person != null && person.equals(personId)) {
                from = s;
            }
            boolean fitWinger = (at == Position.RIGHT_WING || at == Position.LEFT_WING) && p != null
                    && (person == null || !hurt.contains(person));
            if (fitWinger && (wing < 0 || at == Position.RIGHT_WING)) {
                wing = wing >= 0 && sheet.getShape().slot(wing) == Position.RIGHT_WING ? wing : s;
            }
        }
        if (from < 0 || wing < 0) {
            return sheet;
        }
        Position own = sheet.getShape().slot(from);
        if (own == Position.RIGHT_WING || own == Position.LEFT_WING) {
            return sheet;
        }
        TeamSheet out = sheet.copy();
        out.setPlayerId(wing, sheet.getPlayerId(from)); // the sheet swaps the two men (the captaincy stays)
        return out;
    }

    /** One half's goals and scorers. */
    private record Half(int homeGoals, int awayGoals, List<Long> homeScorers, List<Long> awayScorers) {
    }

    /**
     * One half, minutes {@code (from, to]}. G-02 (D19-3): a passenger is worth less from his minute on, a man carried
     * off nothing while off, counted inside the half only. A side's goals over the match stay capped at
     * {@link #MAX_GOALS}. MATCH-02: {@code homeWord} / {@code awayWord} multiply each side's goal expectation (the
     * words at the interval; 1 in the first half). TAC-02: {@code homeTactic} / {@code awayTactic} multiply each
     * side's attack and defence (exactly 1 for the default tactic).
     */
    private static Half half(MatchFixture fixture, Side home, Side away, int from, int to, double share,
            int homeBefore, int awayBefore, double homeWord, double awayWord, TacticCatalogue.Factors homeTactic,
            TacticCatalogue.Factors awayTactic, RandomSource random) {
        double homeFactor = home.form * home.hurtFactor(fixture.injuryRules(), from, to)
                * home.condition * home.spirits;
        double awayFactor = away.form * away.hurtFactor(fixture.injuryRules(), from, to)
                * away.condition * away.spirits;
        // TAC66-12: the named takers' skill (times exactly 1 with none named)
        double homeAttack = home.attack(from, to) * homeFactor * homeTactic.attack() * home.setPieces * home.marker[0];
        double homeDefence = home.defence(from, to) * homeFactor * homeTactic.defence() * home.marker[1];
        double awayAttack = away.attack(from, to) * awayFactor * awayTactic.attack() * away.setPieces * away.marker[0];
        double awayDefence = away.defence(from, to) * awayFactor * awayTactic.defence() * away.marker[1];

        // CAL65-FIX: the post-war strength exponent (CAL-00's before 1946)
        double exponent = EraScoring.strengthExponent(fixture, STRENGTH_EXPONENT);
        // CAL-65d: the era's draw pull on the score so far (0 before 1946 and at kick-off: the half bit for bit)
        double pull = homeBefore == awayBefore ? 0.0 : EraScoring.drawPull(fixture);
        double homePull = pull == 0.0 ? 1.0 : homeBefore > awayBefore ? 1.0 - pull : 1.0 + pull;
        double awayPull = pull == 0.0 ? 1.0 : awayBefore > homeBefore ? 1.0 - pull : 1.0 + pull;
        int homeGoals = generateScore(homeAttack, awayDefence, share * homeWord * homePull, MAX_GOALS - homeBefore,
                exponent, random);
        int awayGoals = generateScore(awayAttack, homeDefence, share * awayWord * awayPull, MAX_GOALS - awayBefore,
                exponent, random);
        // SUB-03: the eleven at the end of the half (a substitute who came on in it may score; the man he replaced not)
        List<Long> homeScorers = scorers(home.sheetAt(to), home.club, home.injuries, to, homeGoals, random);
        List<Long> awayScorers = scorers(away.sheetAt(to), away.club, away.injuries, to, awayGoals, random);
        return new Half(homeGoals, awayGoals, homeScorers, awayScorers);
    }

    /**
     * MATCH-05: a half with its penalty kicks: one chance each side (home first), a scored kick is one more goal for
     * the side with its taker as the scorer, unless the side is at {@link #MAX_GOALS} (then no kick is given).
     *
     * @param homeBase the home side's goals before this half's scorers (the index of its first goal in the match)
     */
    private static Half penalties(Half half, Side home, Side away, int from, int to, int homeBefore, int awayBefore,
            int homeBase, int awayBase, List<PenaltyKicks.Kick> kicks, RandomSource stream, double award) {
        List<Long> homeScorers = new ArrayList<>(half.homeScorers);
        List<Long> awayScorers = new ArrayList<>(half.awayScorers);
        int homeGoals = half.homeGoals + kick(true, home, away, to, from, homeBefore + half.homeGoals,
                half.homeGoals, homeScorers, homeBase, kicks, stream, award);
        int awayGoals = half.awayGoals + kick(false, away, home, to, from, awayBefore + half.awayGoals,
                half.awayGoals, awayScorers, awayBase, kicks, stream, award);
        return new Half(homeGoals, awayGoals, homeScorers, awayScorers);
    }

    /** One side's chance of a penalty kick in a half; the goals it adds (0 or 1). */
    private static int kick(boolean home, Side side, Side other, int to, int from, int goalsSoFar, int halfGoals,
            List<Long> scorers, int base, List<PenaltyKicks.Kick> kicks, RandomSource stream, double award) {
        PenaltyKicks.Kick k = PenaltyKicks.draw(home, side.sheetAt(to), canScore(side.club, side.injuries, to),
                other.sheetAt(to), TeamSheets.squadById(other.club), from, to, stream, award);
        if (k == null || goalsSoFar >= MAX_GOALS || scorers.size() != halfGoals) {
            return 0;
        }
        if (k.result() != PenaltyKicks.Result.SCORED) {
            kicks.add(k);
            return 0;
        }
        scorers.add(k.takerId());
        kicks.add(new PenaltyKicks.Kick(k.minute(), home, k.takerId(), k.result(), base + scorers.size() - 1));
        return 1;
    }

    /** The side's men who can still score by the end of a half (not carried off for good, not taken off). */
    private static Map<Long, Player> canScore(Club club, List<MatchInjury> injuries, int halfEnd) {
        Map<Long, Player> squad = TeamSheets.squadById(club);
        if (injuries != null && !injuries.isEmpty()) {
            squad.values().removeIf(p -> p.getPerson() != null && injuries.stream().anyMatch(
                    in -> HurtMen.offBy(in, halfEnd) && p.getPerson().getId().equals(in.getPersonId())));
        }
        return squad;
    }

    /** The men hurt by the minute {@code minute} (the state at the change of ends). */
    private static List<MatchInjury> hurtBy(List<MatchInjury> injuries, int minute) {
        List<MatchInjury> out = new ArrayList<>();
        if (injuries != null) {
            for (MatchInjury i : injuries) {
                if (i.getMinute() <= minute) {
                    out.add(i);
                }
            }
        }
        return out;
    }

    /**
     * One draw per goal: a man of the sheet ({@link TeamStrength#pickScorer}); G-02: a man carried off for good by the
     * end of the half scores no more in it (kept simple: not at all in that half).
     */
    private static List<Long> scorers(TeamSheet sheet, Club club, List<MatchInjury> injuries, int halfEnd, int goals,
            RandomSource random) {
        List<Long> ids = new ArrayList<>();
        if (goals > 0 && club.getPlayers() != null && !club.getPlayers().isEmpty()) {
            for (int i = 0; i < goals; i++) {
                Map<Long, Player> squad = TeamSheets.squadById(club);
                if (injuries != null && !injuries.isEmpty()) {
                    // MATCH-03: nor a man taken off at the interval or whose injury got worse in the half
                    squad.values().removeIf(p -> p.getPerson() != null && injuries.stream().anyMatch(
                            in -> HurtMen.offBy(in, halfEnd)
                                    && p.getPerson().getId().equals(in.getPersonId())));
                }
                Player scorer = TeamStrength.pickScorer(sheet, squad, random);
                if (scorer != null && scorer.getPerson() != null) {
                    ids.add(scorer.getPerson().getId());
                }
            }
        }
        return ids;
    }

    /** G-02: the men on the sheet's places, in slot order (empty places: the side plays short). */
    static List<Player> onField(TeamSheet sheet, Club club) {
        List<Player> out = new ArrayList<>();
        if (sheet == null) {
            return out;
        }
        Map<Long, Player> squad = TeamSheets.squadById(club);
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Player p = sheet.getPlayerId(s) != null ? squad.get(sheet.getPlayerId(s)) : null;
            if (p != null) {
                out.add(p);
            }
        }
        return out;
    }

    /**
     * G-02: what the side is worth over the minutes {@code (from, to]} next to the same men unhurt (1 when nobody is
     * hurt; playing short from kick-off is already in {@link TeamStrength}).
     */
    static double hurtFactor(int menOnField, List<MatchInjury> injuries, InjuryRules rules, int from, int to) {
        if (menOnField == 0 || injuries == null || injuries.isEmpty()) {
            return 1.0;
        }
        return MatchInjuries.effectiveMen(menOnField, injuries, rules, from, to) / menOnField;
    }

    /**
     * Goals for one side in one half (CAL-00, MATCH-01): a Poisson draw (one dice roll, inversion) whose mean is the
     * calibrated base mean times the side's attack share of the two strengths (1 when level) to the strength
     * exponent, times the half's share of the match's goals; at most {@code cap}.
     */
    /**
     * CAL-ET: the goals two level sides are expected to score in {@code minutes} more of a match on {@code date} at a
     * club of {@code homeCountry} in {@code competition}, {home, away}: the instant result's own rate of the day (the
     * era rows of {@code era/scoring.json} and the laws of the day), scaled from ninety minutes. Both engines are
     * calibrated to the same dated bands, so this is the match's scoring rate whichever engine played the ninety. On a
     * neutral ground neither side has the home edge.
     */
    public static double[] levelMeans(java.time.LocalDate date, String homeCountry, String competition, int minutes,
            boolean neutral) {
        double perSide = BASE_MEAN_GOALS * EraScoring.goals(date, homeCountry, competition)
                * LawGoals.factor(date, competition, homeCountry) * minutes / FULL_TIME;
        double edge = neutral ? 1.0 : EraScoring.homeAdvantage(date, homeCountry, competition, HOME_ADVANTAGE_MULTIPLIER);
        return new double[] { perSide * edge, perSide };
    }

    /** CAL-ET: a Poisson draw of mean {@code mean}, at most {@link #MAX_GOALS} (one uniform, as generateScore). */
    public static int poisson(double mean, RandomSource random) {
        double r = random.nextDouble();
        double p = Math.exp(-mean);
        double cumulative = p;
        int goals = 0;
        while (r > cumulative && goals < MAX_GOALS) {
            goals++;
            p *= mean / goals;
            cumulative += p;
        }
        return goals;
    }

    static int generateScore(double teamStrength, double opponentStrength, double halfShare, int cap,
            RandomSource random) {
        return generateScore(teamStrength, opponentStrength, halfShare, cap, STRENGTH_EXPONENT, random);
    }

    /** As {@link #generateScore(double, double, double, int, RandomSource)} with its strength exponent (CAL65-FIX). */
    static int generateScore(double teamStrength, double opponentStrength, double halfShare, int cap, double exponent,
            RandomSource random) {
        double totalStrength = teamStrength + opponentStrength;
        double share = totalStrength > 0 ? teamStrength / totalStrength : 0.5;
        double mean = BASE_MEAN_GOALS * Math.pow(2 * share, exponent) * halfShare;
        double r = random.nextDouble();
        double p = Math.exp(-mean);
        double cumulative = p;
        int goals = 0;
        while (r > cumulative && goals < cap) {
            goals++;
            p *= mean / goals;
            cumulative += p;
        }
        return goals;
    }
}
