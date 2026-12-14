package com.rndmodgames.futtoboru.match.ecs.action;

import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;

/**
 * Parameters of ball actions (E-14, docs/design/MATCH_ENGINE_ECS.md §4.1): reach, control, kick power, launch
 * planning, input noise, headers, lace strikes, keeper handling and carrying. Plain public fields with defaults (D14:
 * later {@code gamedata/core/engine/physics.json}), part of {@link com.rndmodgames.futtoboru.match.ecs.PhysicsParams#action}.
 *
 * Confidence as in BALL_AND_KIT_PHYSICS.md (BKP): H measured/primary, M one good secondary source, D design estimate
 * (tune in calibration E-20). Almost everything here is D; the laws are M (MATCH_ENGINE_V2.md §1).
 */
public final class ActionParams {

    /** Where a keeper may use his hands (V2 §1: own half 1882/1887-1912, penalty area from 1912). */
    public enum KeeperHandling {
        /** Anywhere in his own half (FA 1882, IFAB 1887; M). */
        OWN_HALF,
        /** Inside his own penalty area (IFAB 1912; M). */
        PENALTY_AREA
    }

    // ---- reach (who can play the ball) -------------------------------------------------------------------------

    /** Foot reach beyond the body circle to the ball's centre, m (D: a stride's lunge). */
    public double footReachM = 0.45;
    /** Highest ball (lowest point) a foot can play, m (D: a high volley). */
    public double footMaxZ = 0.9;
    /** Head reach beyond the body circle, m (D). */
    public double headReachM = 0.30;
    /** Ball height band (lowest point) a standing player heads, m (D: a 1.70 m man). */
    public double headMinZ = 1.30, headMaxZ = 1.80;
    /** Extra height of a jump, worst / best heading rating, m (D). */
    public double jumpMinM = 0.20, jumpMaxM = 0.50;
    /** Keeper hand reach beyond the body circle and highest ball he can handle standing, m (D). */
    public double handReachM = 0.75, handMaxZ = 2.10;
    /** Extra keeper reach in height from a jump, worst / best handling, m (D). */
    public double keeperJumpMinM = 0.20, keeperJumpMaxM = 0.50;
    /**
     * B-11 (FUT-03 "team and era", D, placeholder D30): a dropping ball between foot and head height is brought down
     * on the chest (a dribble touch) up to {@code chestMaxZ}, within {@code chestReachM} beyond the body circle; in an
     * aerial duel each metre a man's jump top clears the ball counts as {@code aerialReachWeight} metres nearer.
     */
    public double chestMaxZ = 1.35, chestReachM = 0.25, aerialReachWeight = 1.0;
    /**
     * ENG-FIX1 (B-11, placeholder under D30, CAL-D tunes): the aerial duel. A man of the other side armed for a header
     * within his header reach plus {@code duelReachM} (m, in reach and height) of a ball being headed contests it
     * (0 = off, the pre-ENG-FIX1 nearest-wins header); each scores {@code duelBase} + {@code duelJumpW} x jumping +
     * {@code duelHeadingW} x heading x the season's heading readiness + {@code duelStrengthW} x strength +
     * {@code duelCourageW} x courage + the reach term, and wins with his share of the two.
     */
    public double duelReachM = 1.0, duelBase = 0.5, duelJumpW = 1.0, duelHeadingW = 1.0, duelStrengthW = 0.6,
            duelCourageW = 0.6;
    /**
     * TAC66-27b (placeholder D30): each metre of a corner set-up man's edge ({@code ActionCommand#edgeM}) adds this
     * to his aerial duel score (the reach term counts it once more as metres nearer).
     */
    public double setUpDuelW = 1.0;
    /** Reach multiplier while stumbling (D). */
    public double stumbleReachFactor = 0.6;

    // ---- control (first touch, dribble touches) ----------------------------------------------------------------

    /** Ball speed relative to the player that a touch fully cushions, worst / best control, m/s (D). */
    public double controlSpeedMin = 5.0, controlSpeedMax = 12.0;
    /** A saturated ball skids off the foot: controllable speed x (1 - this x saturation) (D). */
    public double wetControlPenalty = 0.25;
    /** Speed of a dribble touch ahead of the body at power 0 / 1, m/s added to the body's speed (D). */
    public double dribbleTouchMin = 0.8, dribbleTouchMax = 3.0;

    // ---- kicks (BKP §1.5 impulse model) -------------------------------------------------------------------------

    /**
     * Foot speed of a full swing, worst / best kicking rating, m/s (D: modern instep kicks 18-25 m/s; heavy toe-capped
     * 1888 boots, toe-punt; with the 1.2 kg foot a 400 g ball leaves at ~1.125 x foot speed).
     */
    public double footSpeedMin = 16.0, footSpeedMax = 23.0;
    /**
     * Ground passes are planned to arrive at this speed at power 0.5, m/s (D: a receivable pass). B-03 (D, placeholder
     * D30): the power sets the weight, {@link #passArrivalSoftMps} at 0, this at 0.5, {@link #passArrivalFirmMps} at 1
     * (linear between; {@link #groundArrival}).
     */
    public double passArrivalMps = 3.0;
    public double passArrivalSoftMps = 1.5, passArrivalFirmMps = 9.0;
    /**
     * Share of the true roll drag (beyond firm turf) a kicker allows for when he plans a ground ball (D: the period's
     * complaint that the ball "held up in the mud"; 0 = plans for firm turf, 1 = reads the ground perfectly).
     */
    public double groundReading = 0.5;
    /** Initial launch slope (vz / horizontal speed) of a lofted pass, cross and clearance (D). */
    public double lobLoft = 0.35, crossLoft = 0.55, clearLoft = 0.85;
    /** Shot launch speed at power 0 / 1, share of the kicker's full launch speed (D). */
    public double shotPowerMin = 0.55, shotPowerMax = 1.0;
    /**
     * B-02 (D, placeholder D30): a placed shot is truer than a struck one: a shot's input noise x lerp(this, 1, power),
     * so a full-power shot keeps the old noise and a side-foot at power 0.6 about 0.82 of it.
     */
    public double shotNoiseAtSoft = 0.55;
    /**
     * CAL-25 (placeholder D30): a penalty kick (1891+) is a dead ball struck in his own time, nobody near: its input noise
     * x this (era conversion about 70-75 %; before CAL-25 the kick went in about one time in three).
     */
    public double penaltyNoiseScale = 0.7;
    /** Iterations of the launch solver (shooting method on the real ball model) and its tolerance, m. */
    public int solverIterations = 8;
    public double solverToleranceM = 0.02;
    /** Longest flight the solver simulates, s. */
    public double solverMaxSeconds = 6.0;

    // ---- input noise (§4.1: noise on inputs only, never dice on results) ----------------------------------------

    /** Global multiplier on all noise (1 = default; 0 for exact-physics tests). */
    public double noiseScale = 1.0;
    /** Direction error (1 sigma) of the best / worst skill, rad (D). */
    public double dirSigmaBest = 0.015, dirSigmaWorst = 0.080;
    /** Elevation error (1 sigma), best / worst, rad (D). */
    public double elevSigmaBest = 0.015, elevSigmaWorst = 0.070;
    /** Relative speed error (1 sigma), best / worst (D). */
    public double speedSigmaBest = 0.03, speedSigmaWorst = 0.12;
    /** Spin error (1 sigma), best / worst, rad/s (D). */
    public double spinSigmaBest = 1.0, spinSigmaWorst = 5.0;
    /**
     * Noise x (1 + gain x factor): fatigue 0..1, pressure 0..1, ball saturation 0..1, awkward angle 0..1 (D).
     * CAL-C (placeholder D30): the data's clock (engine/ticks.json) plays wetBallGain 0.3.
     */
    public double fatigueGain = 1.0, pressureGain = 0.8, wetBallGain = 0.6, awkwardGain = 1.0;
    /**
     * FATIGUE-BITE (D45/D31, placeholder D30): a tired man ({@code AthleteComponent#tired}, 0..1 as his match reserve
     * runs low) plays passes and crosses with noise x (1 + biteNoise x tired) on top of the fatigue gain (shots keep
     * theirs: tired finishing took late goals away, 0.85 to 0.45 a match from the 70th), and
     * his tackling foot reaches (1 - biteTackleReach x tired) of its skill's extra length. 0 plays as before; the
     * clock's tuning (engine/ticks.json) sets the values.
     */
    public double biteNoise = 0, biteTackleReach = 0;
    /** Noise x (1 + this) while stumbling (D). */
    public double stumbleGain = 1.0;
    /** An opponent this close (body centres) gives full pressure; none at all beyond, m (D). */
    public double pressureRadiusM = 2.5;
    /**
     * Home advantage (E-20): the away side's noise x (1 + this) on the home club's ground, none at a neutral one. One
     * knob for what made 1888-89 away days hard: a train journey on the morning of the match, a strange ground (sizes,
     * slopes and turf varied club to club) and a hostile crowd at every ball. Partisan umpires are separate
     * ({@code LawsParams.umpirePartisanship}). D: tuned by the E-20 harness to 1888-89's split (home 2.67 / away 1.77
     * goals, H/D/A 59/17/24 %); without it the ECS played no home advantage (H/D/A 45/16/39, away 2.58 goals).
     * CAL-01b: 0.3 to 0.45 on the RAT-01 squads (better men make less noise, so the same gain was worth less; H/D/A
     * 54/19/27 at 0.3, 58/19/24 at 0.45 over 528 matches). CAL-MEN1 (placeholder D30): the data's clock
     * (engine/ticks.json) plays 0.55 after the "between men" wave (contract 53 % home wins at 0.45, 61 % at 0.55);
     * CAL-C: 0.45 again after "team and era" (with wetBallGain 0.3: wet days gave the home side 75 % of their matches).
     */
    public double awayNoiseGain = 0.45;
    /**
     * CAL-25 (placeholder D30): a side {@code heartFromGoals} or more goals behind loses heart ("the visitors fairly gave
     * it up"): its men's input noise x (1 + {@code heartGain} x (deficit - heartFromGoals + 1)), the steps capped at
     * {@code heartMaxSteps}. Wins by five or more ran at 6-10 % of matches against 11.5 % in 1888-93. 0: off.
     */
    public double heartGain = 0.4, heartFromGoals = 3, heartMaxSteps = 3;
    /**
     * TAC-08 (placeholder D30): a pass or cross between two men under the cohesion neutral point: the input noise x
     * (1 + gain x deficit), combination play feeling all of it, any other passing game {@code understandingOtherShare}.
     */
    public double understandingPassGain = 0.6;
    /** TAC-08: a pass between men over the neutral point: the noise x (1 - lift x surplus). */
    public double understandingPassLift = 0.1;
    /** TAC-08: share of the pass gain a dribbling side feels. */
    public double understandingOtherShare = 0.5;

    // ---- headers (BKP §1.5) -------------------------------------------------------------------------------------

    /** Share of the incoming relative speed a header returns, and the neck drive of worst / best heading, m/s (D). */
    public double headRestitution = 0.45;
    public double headDriveMin = 4.0, headDriveMax = 9.0;
    /** The ball has a lace (until the laceless ball, BKP §1.1; M). */
    public boolean laced = true;
    /** Chance a header meets the lace (BKP §3 ball.laceStrikeShare: ~1 of 8 surface sectors; D). */
    public double laceStrikeShare = 0.125;
    /** Chance a lace strike cuts or grazes, dry ball (D: anecdotal only, LFCH; keep rare). */
    public double laceCutChance = 0.02;
    /** Multiplier on the cut chance for a saturated ball (BKP §1.5 "x2 when wet"; D). */
    public double laceCutWetFactor = 2.0;

    // ---- keeper -------------------------------------------------------------------------------------------------

    /** Penalty area for {@link KeeperHandling#PENALTY_AREA} (where the keeper may handle: {@code RulesProfile}): depth and half width, m (1902 area, 18 x 44 yd; H). */
    public double penaltyAreaDepthM = 18 * PitchParams.YARD, penaltyAreaHalfWidthM = 22 * PitchParams.YARD;
    /** Relative speed the keeper holds, worst / best handling, m/s; faster balls are parried (D). */
    public double catchSpeedMin = 12.0, catchSpeedMax = 22.0;
    /** A saturated ball slips: catchable speed x (1 - this x saturation) (D). */
    public double wetCatchPenalty = 0.3;
    /** Share of the relative speed a parried ball keeps, reflected (D). */
    public double parryRestitution = 0.35;
    /**
     * Share of the glancing relative speed a parried ball keeps (FIX-CORNERS; D, placeholder D30): the hands meet the
     * ball where it is, so one met to his side goes on wide of him instead of straight back.
     */
    public double parryTangentKeep = 0.5;
    /** Fist drive of worst / best handling, m/s, plus this share of the incoming relative speed (D). */
    public double punchDriveMin = 7.0, punchDriveMax = 13.0, punchRestitution = 0.3;
    /**
     * B-01 keeper dive (D, placeholder D30): extra hand reach in the air, worst / best handling, m; a ball met in a
     * dive is held up to this share of the standing catchable speed (more go off the hands: parries).
     * CAL-SHOT / CAL-MEN2 (placeholder D30): the data's clock (engine/ticks.json) plays reach 0.22-0.45 m (CAL-MEN2 raised
     * the worst from 0.10: with the B-14 keeper traits the rating gap ran mismatches into 10+ goal games).
     */
    public double diveReachMinM = 0.25, diveReachMaxM = 0.55;
    public double diveCatchFactor = 0.75;
    /** Height of the ball in the keeper's hands, m (D). */
    public double holdZ = 1.0;
    /** Steps the keeper may carry the ball (1883 law, V2 §1; M) and the length of a step, m (D). */
    public double maxCarrySteps = 2, stepLengthM = 0.8;
    /** Downward speed of a keeper's bounce (releases the ball and restarts the step count), m/s (D). */
    public double bounceSpeedMps = 3.0;

    // ---- throws -------------------------------------------------------------------------------------------------

    /** Release height of a two-handed throw from above the head (1883 law; M), m (D). */
    public double throwReleaseZ = 2.0;
    /** Throw speed of worst / best technique, m/s (D). */
    public double throwSpeedMin = 10.0, throwSpeedMax = 16.0;

    // ---- blocks (FIX-CORNERS) -----------------------------------------------------------------------------------

    /**
     * A ball nobody plays turns off the body of an opponent in its path (D, placeholder D30): slower balls than this
     * relative to him he would play himself, m/s; the highest ball (lowest point) a body stops, m; the share of the
     * incoming normal speed that comes back off him, of the glancing speed kept, and of the vertical speed kept.
     */
    public double blockMinSpeedMps = 8.0, blockMaxZ = 1.6;
    /** A low ball (up to {@link #footMaxZ}) also meets the leg he puts out: reach beyond the body circle, m (D). */
    public double blockLegM = 0.35;
    public double blockRestitution = 0.4, blockTangentKeep = 0.85, blockVerticalKeep = 0.5;

    // ---- B-04 the tackle, B-16 outfield handball (FUT-03 "between men", D, placeholder D30) ------------------------

    /**
     * A lunging tackler's foot reaches this much further, worst / best {@code tackling}, m; he pokes the ball away at
     * worst / best m/s; the lunge (and the armed tackle) lasts {@code tackleLungeTicks} (at 30 Hz); a miss leaves him
     * wrong-footed (stumbling) for {@code tackleMissTicks}.
     */
    public double tackleReachMinM = 0.25, tackleReachMaxM = 0.6;
    public double tacklePokeMin = 3.0, tacklePokeMax = 7.0;
    public int tackleLungeTicks = 9, tackleMissTicks = 15;
    /**
     * An outfielder going for a ball that comes at him between foot and head height, within hand reach, handles it by
     * instinct with this chance, worst / best {@code concentration} (once per armed action; rare).
     */
    public double handballChanceMax = 0.08, handballChanceMin = 0.01;

    /**
     * B-14 (ENG-MEN2, placeholder D30): the share of a specialist rating in the skill a kick, header or punch is played
     * with (the rest is the action's own skill): a restart's taker by {@code freeKicks}, {@code cornerKicks},
     * {@code penaltyKicks} or {@code throwIns}; a shot from beyond {@code longShotFromM} by {@code longShots}; a shot at
     * a ball above {@code trickShotMinZ} by {@code trickShots}; the jump of a header by {@code jumping}; a keeper's
     * punch by {@code punching}.
     */
    public double setPieceShare = 0.5, longShotShare = 0.5, trickShotShare = 0.5, jumpingShare = 0.5,
            punchingShare = 0.5;
    public double longShotFromM = 20, trickShotMinZ = 0.3;

    /** B-03: the arrival speed of a ground pass struck at {@code power} 0..1, m/s. */
    public double groundArrival(double power) {
        if (power <= 0.5) {
            return passArrivalSoftMps + (passArrivalMps - passArrivalSoftMps) * (power / 0.5);
        }
        return passArrivalMps + (passArrivalFirmMps - passArrivalMps) * ((power - 0.5) / 0.5);
    }

    /** B-03: the power 0..1 that gives a ground pass this arrival speed (inverse of {@link #groundArrival}). */
    public double groundPower(double arrival) {
        double u;
        if (arrival <= passArrivalMps) {
            double span = passArrivalMps - passArrivalSoftMps;
            u = span > 0 ? 0.5 * (arrival - passArrivalSoftMps) / span : 0.5;
        } else {
            double span = passArrivalFirmMps - passArrivalMps;
            u = span > 0 ? 0.5 + 0.5 * (arrival - passArrivalMps) / span : 0.5;
        }
        return u < 0 ? 0 : (u > 1 ? 1 : u);
    }

    // ---- commands -----------------------------------------------------------------------------------------------

    /** Ticks an action stays armed waiting for the ball to come into reach (D: half a second at 30 Hz). */
    public int armTicks = 15;

    /** Throws on values the engine cannot run with. Returns this. */
    public ActionParams validate() {
        req(setPieceShare >= 0 && setPieceShare <= 1 && longShotShare >= 0 && longShotShare <= 1 && trickShotShare >= 0
                && trickShotShare <= 1 && jumpingShare >= 0 && jumpingShare <= 1 && punchingShare >= 0
                && punchingShare <= 1 && longShotFromM >= 0 && trickShotMinZ >= 0, "specialist shares (B-14)");
        req(footReachM > 0 && footMaxZ > 0 && headReachM > 0 && headMaxZ > headMinZ && headMinZ > 0, "reach");
        req(jumpMaxM >= jumpMinM && jumpMinM >= 0 && handReachM > 0 && handMaxZ > 0, "jump/hands");
        req(chestMaxZ >= footMaxZ && chestMaxZ <= headMaxZ && chestReachM >= 0 && aerialReachWeight >= 0, "chest/duel");
        req(duelReachM >= 0 && duelBase > 0 && duelJumpW >= 0 && duelHeadingW >= 0 && duelStrengthW >= 0
                && duelCourageW >= 0 && setUpDuelW >= 0, "aerial duel");
        req(keeperJumpMaxM >= keeperJumpMinM && keeperJumpMinM >= 0, "keeper jump");
        req(stumbleReachFactor > 0 && stumbleReachFactor <= 1, "stumble reach");
        req(controlSpeedMax >= controlSpeedMin && controlSpeedMin > 0, "control");
        req(wetControlPenalty >= 0 && wetControlPenalty < 1 && wetCatchPenalty >= 0 && wetCatchPenalty < 1, "wet");
        req(dribbleTouchMax >= dribbleTouchMin && dribbleTouchMin >= 0, "dribble");
        req(footSpeedMax >= footSpeedMin && footSpeedMin > 0 && passArrivalMps >= 0, "kick");
        req(groundReading >= 0 && groundReading <= 1, "ground reading");
        req(lobLoft > 0 && crossLoft > 0 && clearLoft > 0, "loft");
        req(shotPowerMax >= shotPowerMin && shotPowerMin > 0, "shot power");
        req(solverIterations > 0 && solverToleranceM > 0 && solverMaxSeconds > 0, "solver");
        req(noiseScale >= 0 && dirSigmaBest >= 0 && dirSigmaWorst >= 0 && elevSigmaBest >= 0
                && elevSigmaWorst >= 0 && speedSigmaBest >= 0 && speedSigmaWorst >= 0 && spinSigmaBest >= 0
                && spinSigmaWorst >= 0, "noise");
        req(biteNoise >= 0 && biteTackleReach >= 0 && biteTackleReach <= 1, "fatigue bite");
        req(fatigueGain >= 0 && pressureGain >= 0 && wetBallGain >= 0 && awkwardGain >= 0 && stumbleGain >= 0
                && pressureRadiusM > 0 && awayNoiseGain >= 0, "noise gains");
        req(heartGain >= 0 && heartFromGoals >= 1 && heartMaxSteps >= 1, "heart");
        req(understandingPassGain >= 0 && understandingPassLift >= 0 && understandingPassLift < 1
                && understandingOtherShare >= 0, "understanding (TAC-08)");
        req(headRestitution >= 0 && headDriveMax >= headDriveMin && headDriveMin >= 0, "header");
        req(laceStrikeShare >= 0 && laceStrikeShare <= 1 && laceCutChance >= 0 && laceCutChance <= 1
                && laceCutWetFactor >= 0, "lace");
        req(penaltyAreaDepthM > 0 && penaltyAreaHalfWidthM > 0, "keeper law");
        req(catchSpeedMax >= catchSpeedMin && catchSpeedMin > 0 && parryRestitution >= 0 && parryRestitution <= 1
                && parryTangentKeep >= 0 && parryTangentKeep <= 1,
                "catch");
        req(diveReachMaxM >= diveReachMinM && diveReachMinM >= 0 && diveCatchFactor > 0 && diveCatchFactor <= 1
                && shotNoiseAtSoft > 0 && penaltyNoiseScale > 0, "dive/placed shot");
        req(punchDriveMax >= punchDriveMin && punchDriveMin >= 0 && punchRestitution >= 0, "punch");
        req(holdZ > 0 && maxCarrySteps >= 0 && stepLengthM > 0 && bounceSpeedMps > 0, "carry");
        req(throwReleaseZ > 0 && throwSpeedMax >= throwSpeedMin && throwSpeedMin > 0, "throw");
        req(blockMinSpeedMps > 0 && blockMaxZ > 0 && blockLegM >= 0 && blockRestitution >= 0 && blockRestitution <= 1
                && blockTangentKeep >= 0 && blockTangentKeep <= 1 && blockVerticalKeep >= 0 && blockVerticalKeep <= 1,
                "block");
        req(passArrivalSoftMps >= 0 && passArrivalSoftMps <= passArrivalMps && passArrivalFirmMps >= passArrivalMps,
                "pass weight");
        req(tackleReachMaxM >= tackleReachMinM && tackleReachMinM >= 0 && tacklePokeMax >= tacklePokeMin
                && tacklePokeMin >= 0 && tackleLungeTicks > 0 && tackleMissTicks >= 0, "tackle");
        req(handballChanceMax >= handballChanceMin && handballChanceMin >= 0 && handballChanceMax <= 1, "handball");
        req(armTicks > 0, "arm ticks");
        return this;
    }

    private static void req(boolean ok, String what) {
        if (!ok) {
            throw new IllegalArgumentException("invalid action params: " + what);
        }
    }
}
