package com.rndmodgames.futtoboru.match.ecs.laws;

import com.rndmodgames.futtoboru.engine.era.PostwarRules;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteWindow;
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
 * @param restartDistanceYd     B-13 / ERA-25: how near the ball the other side may stand at a free kick or corner, yards:
 *                              six from 1873, ten from 1913 (IFAB 1913; Free kick history, M)
 * @param refereeFreeKickWithoutAppeal RULE-EFF1: the referee may give a free kick for dangerous play without waiting
 *                              for an appeal (IFAB June 1889; H). False in 1888-89
 * @param refereeActsWithoutAppeal RULE-EFF1: the referee on the field decides disputed points of play (fouls,
 *                              handball) without waiting for an appeal (IFAB June 1891; H); offside, carrying and an
 *                              unheard shout still wait for the full control of 1895
 * @param penaltyKickerSecondTouch RULE-EFF1: the penalty taker may play the ball again before another player has
 *                              (true until IFAB June 1892, Law 14; H)
 * @param dangerousPlay         RULE-EFF1: play likely to cause injury is a foul, so a dangerous fair charge is
 *                              punished (IFAB June 1892, Law 12; H). False before
 * @param penaltyForPushing     RULE-EFF1: pushing in the penalty zone is a penalty offence (IFAB June 1893; H); the 1891
 *                              law named only tripping, holding and handling
 * @param addedTime             RULE-EFF2: the referee adds to each half the time lost (IFAB June 1898; H): the half
 *                              runs on past its 45 minutes by a share of its dead-ball time. False before
 * @param advantage             RULE-EFF2: the referee need not stop play for a foul when stopping it would favour the
 *                              offender (IFAB June 1903; H). False before
 * @param handballIntentOnly    PACK-98: only intentional handling is an offence (IFAB June 1898; H): an outfielder's
 *                              instinctive handball is judged on weaker evidence. False before
 * @param maxSubstitutes        SUB-05a (D73): men who may come on in one match ({@code rules.maxSubstitutes}); 0 for
 *                              every season before 1965-66 in England
 * @param substitutesNamed      SUB-05a: men named on the bench before kick-off ({@code rules.substitutesNamed}); the
 *                              bench entities of {@code TeamSheet#bench}
 * @param substituteReason      SUB-05a: who may be replaced ({@code rules.substituteReason}): NONE, the injured keeper,
 *                              an injured man (England 1965) or any man (England 1967). Read by SUB-05b
 * @param substituteWindow      ERA-SUBWIN: when a substitute may come on ({@code rules.substituteBefore}): ANY minute, or
 *                              INTERVAL (first half and half-time, none in the second)
 */
public record RulesProfile(int seasonStartYear, int offsideOpponents, boolean offsideOwnHalfExempt,
        boolean refereeOnField, boolean penalties, boolean keeperChargeProtected, KeeperHandling keeperHandling,
        RestartLaws restartLaws, boolean refereeFullControl, double restartDistanceYd,
        boolean refereeFreeKickWithoutAppeal, boolean refereeActsWithoutAppeal, boolean penaltyKickerSecondTouch,
        boolean dangerousPlay, boolean penaltyForPushing, boolean addedTime, boolean advantage,
        boolean handballIntentOnly, int maxSubstitutes, int substitutesNamed, SubstituteReason substituteReason,
        SubstituteWindow substituteWindow) {

    /** As before ERA-SUBWIN: a substitute may come on in any minute. */
    public RulesProfile(int seasonStartYear, int offsideOpponents, boolean offsideOwnHalfExempt,
            boolean refereeOnField, boolean penalties, boolean keeperChargeProtected, KeeperHandling keeperHandling,
            RestartLaws restartLaws, boolean refereeFullControl, double restartDistanceYd,
            boolean refereeFreeKickWithoutAppeal, boolean refereeActsWithoutAppeal, boolean penaltyKickerSecondTouch,
            boolean dangerousPlay, boolean penaltyForPushing, boolean addedTime, boolean advantage,
            boolean handballIntentOnly, int maxSubstitutes, int substitutesNamed, SubstituteReason substituteReason) {
        this(seasonStartYear, offsideOpponents, offsideOwnHalfExempt, refereeOnField, penalties, keeperChargeProtected,
                keeperHandling, restartLaws, refereeFullControl, restartDistanceYd, refereeFreeKickWithoutAppeal,
                refereeActsWithoutAppeal, penaltyKickerSecondTouch, dangerousPlay, penaltyForPushing, addedTime,
                advantage, handballIntentOnly, maxSubstitutes, substitutesNamed, substituteReason,
                SubstituteWindow.ANY);
    }

    public RulesProfile {
        if (substituteWindow == null) {
            throw new IllegalArgumentException("substitute window is required");
        }
        if (maxSubstitutes < 0 || substitutesNamed < 0 || substituteReason == null) {
            throw new IllegalArgumentException("substitutes " + maxSubstitutes + "/" + substitutesNamed + " "
                    + substituteReason);
        }
        if (offsideOpponents < 1 || offsideOpponents > 3) {
            throw new IllegalArgumentException("offside opponents must be 1..3: " + offsideOpponents);
        }
        if (!(restartDistanceYd > 0)) {
            throw new IllegalArgumentException("restart distance must be positive: " + restartDistanceYd);
        }
        if (keeperHandling == null || restartLaws == null) {
            throw new IllegalArgumentException("keeper handling and restart laws are required");
        }
    }

    /** The Laws of the season starting in {@code seasonStartYear} (only 1888 onward is meaningful). */
    public static RulesProfile forSeason(int seasonStartYear) {
        int y = seasonStartYear;
        return new RulesProfile(y, y >= 1925 ? 2 : 3, y >= 1907, y >= 1891, y >= 1891, y >= 1892,
                y >= 1912 ? KeeperHandling.PENALTY_AREA : KeeperHandling.OWN_HALF, RestartLaws.forSeason(y), y >= 1895,
                y >= 1913 ? 10 : 6, y >= 1889, y >= 1891,
                y < 1892, y >= 1892, y >= 1893, y >= 1898, y >= 1903, y >= 1898, 0, 0, SubstituteReason.NONE);
    }

    /**
     * The Laws from an era profile (G-11: {@code EraProfile.at(date)}). Only parameters whose meaning matches are
     * read. ERA-25: the restart laws come from the day too ({@link RestartLaws#fromEra}: goal direct from a free kick
     * 1903, no offside from a throw-in 1920, goal direct from a corner 1924), and the ten yards of 1913
     * (rules.restartDistanceYd; a pack without it keeps the season's). RULE-EFF1: the referee's free kick without
     * appeal (1889), his acting without appeal (1891), the kicker's second touch (1892), dangerous play (1892) and the
     * penalty for pushing (1893); a pack without one keeps the season's. The ball (ball.*, grams to kg, the 1889 weight
     * limits) is mapped in {@code PhysicsParams.withEra}, the kit in {@code KitParams.fromEra}. RULE-EFF2: added time
     * (1898) and the advantage (1903). SUB-05a: the substitutes (men allowed on, men named, the reason) through the
     * {@link PostwarRules} reads, so a profile without them (every read before 1965) has none. TODO (era names not yet
     * mapped): keeperHandlingPurpose, keeperSteps, minutes. Not mapped on
     * purpose: refereeDecisionFinal (1893: no protest on points of fact after the match; the game has no result
     * protest, and on the pitch the referee already has the last word from 1891).
     */
    public static RulesProfile fromEra(com.rndmodgames.futtoboru.system.data.EraProfile.Resolved era,
            int seasonStartYear) {
        return new RulesProfile(seasonStartYear, era.getInt("rules.offsideOpponents"),
                !era.getBoolean("rules.offsideOwnHalf"), !"UMPIRES_AND_REFEREE".equals(era.getString("rules.officials")),
                era.getBoolean("rules.penaltyKick"), era.getBoolean("rules.keeperChargeProtected"),
                "PENALTY_AREA".equals(era.getString("rules.keeperHandling")) ? KeeperHandling.PENALTY_AREA
                        : KeeperHandling.OWN_HALF,
                RestartLaws.fromEra(era, seasonStartYear), era.getBoolean("rules.refereeFullControl"),
                era.has("rules.restartDistanceYd") ? era.getDouble("rules.restartDistanceYd")
                        : seasonStartYear >= 1913 ? 10 : 6,
                flag(era, "rules.refereeFreeKickWithoutAppeal", seasonStartYear >= 1889),
                flag(era, "rules.refereeActsWithoutAppeal", seasonStartYear >= 1891),
                flag(era, "rules.penaltyKickerSecondTouch", seasonStartYear < 1892),
                flag(era, "rules.dangerousPlay", seasonStartYear >= 1892),
                flag(era, "rules.penaltyForPushing", seasonStartYear >= 1893),
                flag(era, "rules.addedTime", seasonStartYear >= 1898),
                flag(era, "rules.advantage", seasonStartYear >= 1903),
                flag(era, "rules.handballIntentOnly", seasonStartYear >= 1898),
                PostwarRules.maxSubstitutes(era), PostwarRules.substitutesNamed(era),
                PostwarRules.substituteReason(era), PostwarRules.substituteWindow(era));
    }

    private static boolean flag(com.rndmodgames.futtoboru.system.data.EraProfile.Resolved era, String param,
            boolean otherwise) {
        return era.has(param) ? era.getBoolean(param) : otherwise;
    }
    /** 1888-89, the starting season. */
    public static RulesProfile season1888() {
        return forSeason(1888);
    }

    /** SUB-05a: a substitute may come on in this match (SUB-05b plays him). */
    /** ERA-SUBWIN: false from the restart of the second half when the window is INTERVAL; {@code secondHalf} says which. */
    public boolean substituteWindowOpen(boolean secondHalfUnderway) {
        return substituteWindow != SubstituteWindow.INTERVAL || !secondHalfUnderway;
    }

    public boolean substitutesAllowed() {
        return maxSubstitutes > 0 && substituteReason != SubstituteReason.NONE;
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
