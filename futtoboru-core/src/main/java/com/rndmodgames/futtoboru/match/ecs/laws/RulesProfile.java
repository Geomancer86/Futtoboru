package com.rndmodgames.futtoboru.match.ecs.laws;

import com.rndmodgames.futtoboru.match.ecs.action.ActionParams.KeeperHandling;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartLaws;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;

/**
 * The Laws of one season that the match engine plays by (E-16; MATCH_ENGINE_V2.md §1, ERA_TIMELINE.md). Part of
 * {@link com.rndmodgames.futtoboru.match.ecs.PhysicsParams#rules}; every season-dependent law lives here, so a later
 * season is a parameter, never a code path.
 *
 * @param seasonStartYear       the season (1888 = 1888-89)
 * @param offsideOpponents      opponents (keeper included) that must be level or nearer their goal line: 3 from 1866,
 *                              2 from 1925 (IFAB 1925; H)
 * @param offsideOwnHalfExempt  no offside in a player's own half (IFAB 1907; H). False in 1888-89: both halves
 * @param refereeOnField        the referee on the field with full power and the umpires turned linesmen (IFAB June
 *                              1891; H). False in 1888-89: two club umpires decide on appeal, the referee off the field
 *                              settles their disagreements
 * @param penalties             penalty kick for a foul or handball by the defenders near their goal (IFAB June 1891; H)
 * @param keeperChargeProtected the keeper may be charged only when playing the ball or obstructing (1892 IFAB / 1894
 *                              FA, sources disagree; L: 1892 used). False in 1888-89: charging the keeper is fair
 * @param keeperHandling        where the keeper may use his hands (own half 1887-1912, penalty area from 1912; H)
 * @param restartLaws           the restart rules of the season: goal direct from corner / goal kick / free kick (direct
 *                              free kicks 1903), offside from throw-ins (until 1920), corners and goal kicks (never)
 * @param refereeFullControl    ERA-94: the referee stops play for an infringement nobody appealed, and no shout need
 *                              reach him (IFAB June 1895: the appeal struck from Laws 12 and 14; H). False until 1895-96
 */
public record RulesProfile(int seasonStartYear, int offsideOpponents, boolean offsideOwnHalfExempt,
        boolean refereeOnField, boolean penalties, boolean keeperChargeProtected, KeeperHandling keeperHandling,
        RestartLaws restartLaws, boolean refereeFullControl) {

    public RulesProfile {
        if (offsideOpponents < 1 || offsideOpponents > 3) {
            throw new IllegalArgumentException("offside opponents must be 1..3: " + offsideOpponents);
        }
        if (keeperHandling == null || restartLaws == null) {
            throw new IllegalArgumentException("keeper handling and restart laws are required");
        }
    }

    /** The Laws of the season starting in {@code seasonStartYear} (only 1888 onward is meaningful). */
    public static RulesProfile forSeason(int seasonStartYear) {
        int y = seasonStartYear;
        return new RulesProfile(y, y >= 1925 ? 2 : 3, y >= 1907, y >= 1891, y >= 1891, y >= 1892,
                y >= 1912 ? KeeperHandling.PENALTY_AREA : KeeperHandling.OWN_HALF, RestartLaws.forSeason(y), y >= 1895);
    }

    /**
     * The Laws from an era profile (G-11: {@code EraProfile.at(date)}). Only parameters whose meaning matches are
     * read; the restart laws still come from the season. TODO (era names not yet mapped): rules.offsideFromThrowIn
     * and goalFromCorner/goalFromGoalKick/directFreeKicks (RestartLaws), keeperHandlingPurpose, keeperSteps,
     * refereeActsWithoutAppeal (refereeFullControl is read), refereeFreeKickWithoutAppeal, refereeDecisionFinal, advantage, maxSubstitutes,
     * minutes, addedTime, and all of ball.* / kit.* (grams vs kg in PhysicsParams).
     */
    public static RulesProfile fromEra(com.rndmodgames.futtoboru.system.data.EraProfile.Resolved era,
            int seasonStartYear) {
        return new RulesProfile(seasonStartYear, era.getInt("rules.offsideOpponents"),
                !era.getBoolean("rules.offsideOwnHalf"), !"UMPIRES_AND_REFEREE".equals(era.getString("rules.officials")),
                era.getBoolean("rules.penaltyKick"), era.getBoolean("rules.keeperChargeProtected"),
                "PENALTY_AREA".equals(era.getString("rules.keeperHandling")) ? KeeperHandling.PENALTY_AREA
                        : KeeperHandling.OWN_HALF,
                RestartLaws.forSeason(seasonStartYear), era.getBoolean("rules.refereeFullControl"));
    }

    /** 1888-89, the starting season. */
    public static RulesProfile season1888() {
        return forSeason(1888);
    }

    /** The two club umpires decide (on appeal), the referee only settles a disagreement (until 1891). */
    public boolean umpiresDecide() {
        return !refereeOnField;
    }

    /** Free kicks for fouls and handball are direct (1903); every free kick was indirect before. */
    public boolean directFreeKicks() {
        return restartLaws.goalDirectFromFreeKick();
    }

    public boolean goalDirectFromCorner() {
        return restartLaws.goalDirectFromCorner();
    }

    public boolean goalDirectFromGoalKick() {
        return restartLaws.goalDirectFromGoalKick();
    }

    /**
     * B-13: how near the ball the other side may stand at a free kick or corner, yards: six until 1913, ten after
     * (IFAB 1913; M).
     */
    public double restartDistanceYd() {
        return seasonStartYear >= 1913 ? 10 : 6;
    }

    /**
     * B-11 heading readiness (FUT-03 "team and era"): how ready the men of the season are to head a dropping ball
     * rather than bring it down with foot or chest, 0..1. Heading was a minority skill in 1888 and grew through the
     * 1890s: 0.45 in 1888-89 rising 0.03 a season to 0.85 (E, placeholder D30: lane T researches how common heading was
     * by 1888 and by 1900).
     */
    public double headingReadiness() {
        double r = 0.45 + 0.03 * (seasonStartYear - 1888);
        return r < 0.45 ? 0.45 : r > 0.85 ? 0.85 : r;
    }

    /** B-12: the keeper may handle anywhere in his own half (until 1912). */
    public boolean keeperHandsOwnHalf() {
        return keeperHandling == KeeperHandling.OWN_HALF;
    }

    /** Whether a player can be offside from {@code type} (throw-in until 1920; never from a corner or goal kick). */
    public boolean offsideFrom(RestartType type) {
        return restartLaws.offsideFrom(type);
    }
}
