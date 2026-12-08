package com.rndmodgames.futtoboru.engine.simulation;

import java.time.LocalDate;
import java.util.Map;

import com.rndmodgames.futtoboru.engine.era.EraRules;

/**
 * CAL65-FIX (D78): the post-war scoring level of both engines (the instant result here, the ECS engine through
 * {@link #ecsTuning} in {@code EcsMatchEngineAdapter}). Both engines are tuned on 1888-89 (CAL-00, E-20:
 * 4.45 goals a game); the League after 1946 scored far less, and the 1965-66 squads played 4.7-5.1 goals a game on the
 * 1888 numbers (instant; ECS 3.7-4.1 in England) against the real 2.95-3.15 (England, four divisions) and 3.7 (Scotland). From the first post-war season
 * a match's goal expectation and the home side's edge are scaled here; before it the factors are exactly 1, so every
 * match of 1888-1939 is draw for draw the same. Every club, the player's and the AI's, plays by the same numbers.
 * Numbers are placeholders (D30), measured by {@code Cal65AdvisoryTest} against the real 1965-66 bands (the
 * docs/data/results_1965-66 files, read by that test only, D17).
 */
public final class EraScoring {

    /** DC-04b: the first post-war League season starts on {@code league.postwarFrom} (era baseline, 1946-07-01). */
    static LocalDate postwarFrom() {
        return com.rndmodgames.futtoboru.engine.era.EraRules.dateParam(null, null, "league.postwarFrom");
    }
    /**
     * placeholder (D30): post-war goal expectation, both sides. Real 1965-66 England: 2.95-3.15 goals a game, draws
     * 22-28%, home wins 52-55%, home goal share 0.60-0.63 (Cal65AdvisoryTest).
     */
    static final double POSTWAR_GOALS = 0.62;
    /**
     * placeholder (D30): Scotland's post-war goal expectation. Real 1965-66 Scotland: 3.7 goals a game, draws 16-22%,
     * home wins 51%, home goal share 0.57-0.59 (Cal65AdvisoryTest).
     */
    static final double POSTWAR_GOALS_SCOTLAND = 0.75;
    /** placeholder (D30): the home side's edge after 1946 (1888-89: 1.18, CAL-00); real 1965-66 home wins 51-55%. */
    static final double POSTWAR_HOME_ADVANTAGE = 1.21;

    /**
     * placeholder (D30): how hard the attack-against-defence share moves the mean after 1946 (1888-89: 3.0, CAL-00).
     * Lower: the sides closer, more draws (real 1965-66 England 22-28%).
     */
    static final double POSTWAR_STRENGTH_EXPONENT = 2.5;

    /**
     * placeholder (D30): the ECS engine's cover man (second defender) after 1946, metres goal-side of the ball (CAL-E's
     * floor {@code ai.coverBehindMinM} is 4.0 from 1897): the post-war back line covers tighter. Real 1965-66 England:
     * 2.95-3.15 goals a game, draws 22-28% (Cal65AdvisoryTest).
     */
    static final double POSTWAR_ECS_COVER_M = 2.8;
    /** placeholder (D30): as {@link #POSTWAR_ECS_COVER_M} in Scotland (real 1965-66: 3.7 goals a game). */
    static final double POSTWAR_ECS_COVER_M_SCOTLAND = 3.5;
    /**
     * CAL65-FIXb placeholder (D30): the worst keeper's dive reach after 1946, metres (engine/ticks.json: 0.22). The cover
     * floor stops taking goals off below 2.8 m and the dry roll drag barely moves them (1.4 against the clock's 2.1: under
     * 0.05 goals), so the post-war keeper, gloved and trained, reaches further: England's four divisions 3.33-3.66 to
     * 2.9-3.2 goals a game with {@link #POSTWAR_ECS_DIVE_REACH_MAX_M} (real 1965-66: 2.95-3.15, Cal65AdvisoryTest).
     */
    static final double POSTWAR_ECS_DIVE_REACH_MIN_M = 0.40;
    /** CAL65-FIXb placeholder (D30): the best keeper's dive reach after 1946, metres (engine/ticks.json: 0.45). */
    static final double POSTWAR_ECS_DIVE_REACH_MAX_M = 0.62;
    /**
     * CAL65-FIXb placeholder (D30): the away side's noise gain after 1946 (engine/ticks.json: 0.45; higher, the away side
     * plays the ball worse). The better keepers took the home edge down with the goals (Division 4 home wins 49.5 %);
     * at 0.6 England's home wins sit at 48-55 % and the home goal share at 0.60-0.64 (real 1965-66: 52-55 %, 0.60-0.63).
     */
    static final double POSTWAR_ECS_AWAY_NOISE = 0.6;
    /**
     * CAL65-FIXb placeholder (D30): Scotland's away noise gain after 1946: its home goal share ran about +0.04 over the real
     * 0.57-0.59 at the clock's 0.45. Scotland keeps the clock's keeper (its goals sit at the real 3.7 already).
     */
    static final double POSTWAR_ECS_AWAY_NOISE_SCOTLAND = 0.4;

    private EraScoring() {
    }

    /**
     * The ECS engine's post-war tuning for a match on {@code date} at a club of {@code homeCountry} (paths of
     * {@code PhysicsParams#withTuning}); empty before 1946 (or with no date), so 1888-1939 play bit for bit the same.
     * The adapter lays it over the clock's calibration (engine/ticks.json sets its own keeper and noise values), so these
     * win after 1946.
     */
    public static Map<String, Double> ecsTuning(LocalDate date, String homeCountry) {
        if (!postwar(date)) {
            return Map.of();
        }
        if ("scotland".equals(homeCountry)) {
            return Map.of("ai.coverBehindMinM", POSTWAR_ECS_COVER_M_SCOTLAND,
                    "action.awayNoiseGain", POSTWAR_ECS_AWAY_NOISE_SCOTLAND);
        }
        return Map.of("ai.coverBehindMinM", POSTWAR_ECS_COVER_M,
                "action.diveReachMinM", POSTWAR_ECS_DIVE_REACH_MIN_M,
                "action.diveReachMaxM", POSTWAR_ECS_DIVE_REACH_MAX_M,
                "action.awayNoiseGain", POSTWAR_ECS_AWAY_NOISE);
    }

    /** The day is after the war (a null day is 1888-89). */
    static boolean postwar(LocalDate date) {
        return date != null && !date.isBefore(postwarFrom());
    }

    private static LocalDate dayOf(MatchFixture fixture) {
        return fixture.kickOff() != null ? fixture.kickOff().toLocalDate() : null;
    }

    /** The goal factor of the fixture's day and home country (exactly 1 before 1946). */
    public static double goals(MatchFixture fixture) {
        return goals(dayOf(fixture), EraRules.countryOf(fixture.home()));
    }

    /** The goal factor on {@code date} at a club of {@code homeCountry} (exactly 1 before 1946). */
    static double goals(LocalDate date, String homeCountry) {
        if (!postwar(date)) {
            return 1.0;
        }
        return "scotland".equals(homeCountry) ? POSTWAR_GOALS_SCOTLAND : POSTWAR_GOALS;
    }

    /** The strength exponent: {@code base} before 1946, the post-war one after. */
    public static double strengthExponent(MatchFixture fixture, double base) {
        return postwar(dayOf(fixture)) ? POSTWAR_STRENGTH_EXPONENT : base;
    }

    /** The home side's multiplier: {@code base} before 1946, the post-war edge after. */
    public static double homeAdvantage(MatchFixture fixture, double base) {
        return postwar(dayOf(fixture)) ? POSTWAR_HOME_ADVANTAGE : base;
    }
}
