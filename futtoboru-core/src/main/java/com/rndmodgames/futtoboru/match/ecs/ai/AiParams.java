package com.rndmodgames.futtoboru.match.ecs.ai;

/**
 * Parameters of the player AI (E-15, docs/design/MATCH_ENGINE_ECS.md §4.1): perception noise and delay, interception
 * guesses, utility weights by club style, keeper release. Plain public fields with defaults (D14:
 * later {@code gamedata/core/engine/match_engine.json}), part of
 * {@link com.rndmodgames.futtoboru.match.ecs.PhysicsParams#ai}. Everything here is D (design estimate, tuned by the
 * calibration E-20).
 */
public final class AiParams {

    // ---- perception ----------------------------------------------------------------------------------------------

    /** What a player acts on is this many ticks old (reaction time: 4 ticks = 133 ms at 30 Hz). */
    public int reactionTicks = 4;
    /** Position noise (1 sigma) on the ball: base and growth per metre of distance, m. */
    public double ballSigmaBaseM = 0.10, ballSigmaPerM = 0.015;
    /** Position noise (1 sigma) on other players: base and growth per metre of distance, m. */
    public double playerSigmaBaseM = 0.20, playerSigmaPerM = 0.03;
    /** Velocity noise (1 sigma), m/s: base and growth per metre of distance. */
    public double velSigmaBase = 0.20, velSigmaPerM = 0.01;
    /** Noise multiplier for what is behind him (outside the view cone). */
    public double behindFactor = 2.5;
    /** Cosine of the angle from his facing beyond which a thing is "behind" (-0.2 = about 100 degrees). */
    public double viewCosLimit = -0.2;

    // ---- interception ----------------------------------------------------------------------------------------------

    /** Deceleration a player expects of a rolling ball, m/s^2 (the real one depends on the ground). */
    public double rollDecelBelief = 1.2;
    /** Same for a ball in the air (drag only), m/s^2. */
    public double airDecelBelief = 0.4;
    /** Time to react and turn before running, s. */
    public double startDelayS = 0.15;
    /** A team-mate this much quicker to the ball takes it; ties are broken by creation order, s. */
    public double rankMarginS = 0.05;

    // ---- B-06H stage 1: role and phase state machines (MATCH_AI_HYBRID 3.1, 3.2; placeholder under D30) ----------
    /**
     * Minimum holds and exit hysteresis on (S1-05). Off: every hold 0 and no incumbent bias, which reproduces the
     * pre-B-06H cascade exactly (S1-04).
     */
    public boolean roleHolds = true;
    /** Minimum hold of each role, s, by {@code Role} ordinal (ON_BALL, SUPPORT, RECEIVE, FIRST_DEFENDER, COVER, MARK,
     * SHAPE, RECOVER, KEEPER). ON_BALL's hold ends at once when he plays the ball. */
    public double[] roleHoldS = {0.4, 1.0, 0.5, 0.6, 0.8, 1.5, 0.5, 1.0, 0};
    /** The man going for the ball keeps it until a mate is this much quicker (enter margin stays rankMarginS), s. */
    public double onBallLeaveS = 0.25, firstLeaveS = 0.30;
    /** A marker keeps his man until he is this far beyond the mark radius; switches only to one closer by this, m. */
    public double markLeaveM = 4, markSwitchM = 3;
    /** RECOVER: upfield of the ball by more than this after a loss, m; for at most recoverS. */
    public double recoverAheadM = 5, recoverS = 3;
    /** Team phase: possession confirm time, final-third hysteresis, holds (s), press end depth, set piece range (m). */
    public double possessionConfirmS = 0.4, finalThirdHystM = 4, thirdHoldS = 1.0, lostBallS = 2.5, pressHoldS = 2.0,
            pressGiveUpS = 8, pressDeepM = 5, setPieceRangeM = 35;
    /**
     * S1-06 sticky utility (MATCH_AI_HYBRID 3.3): bonus on the option equal to the current on-ball choice; a chosen
     * dribble is held this long (s) unless pressure rises by more than {@code dribbleBreakPressure}, a shot scores above
     * {@code shotBreakU} or the ball leaves his control. Defaults for a brain profile that leaves them out.
     */
    public double stick = 0.15, dribbleHoldS = 0.4, dribbleBreakPressure = 0.3, shotBreakU = 0.9;
    /**
     * S1-03 / S1-07: the phase parameter sets (shape knobs by team phase) and the brain profiles by slot line and club
     * style, from {@code gamedata/core/engine/brains.json}. A number they leave out is this class's field. Immutable,
     * shared by copies.
     */
    public com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainProfiles brains =
            com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainProfiles.loadDefault();
    /**
     * B-06H stage 2 (MATCH_AI_HYBRID 5): the behaviour trees of the fixed routines (restarts, the keeper holding the
     * ball), from {@code gamedata/core/engine/trees/}. {@code BtLibrary.NONE}: the built-in routines everywhere.
     */
    public com.rndmodgames.futtoboru.match.ecs.ai.bt.BtLibrary trees =
            com.rndmodgames.futtoboru.match.ecs.ai.bt.BtLibrary.loadDefault();
    /**
     * Stage 2 set pieces (B-13): a named position counts as reached within {@code spotReachedM}; a man there is free
     * with no opponent within {@code mateFreeM}; opponents stand {@code retreatMarginM} beyond the season's restart
     * distance from the ball. Placeholder (D30).
     */
    public double spotReachedM = 3, mateFreeM = 2.5, retreatMarginM = 0.5;
    /**
     * Stage 2 keeper (B-12): an opponent within {@code keeperChargeM} is closing on the keeper holding the ball; he has
     * space with no opponent within {@code keeperSpaceM}; at a penalty kick (1891+) he stands this far off his line
     * (the law allows six yards). Placeholder (D30).
     */
    public double keeperChargeM = 6, keeperSpaceM = 15, penaltyKeeperOutM = 1.0;
    /**
     * S2-08 (B-12): where the keeper may handle in his own half (until 1912) he comes for a long ball into his half
     * from this far out (lerp by {@code rushingOut}), instead of {@link #keeperRushM}. Placeholder (D30).
     */
    public double keeperLongRushMinM = 22, keeperLongRushMaxM = 32, keeperLongBallMps = 6;

    // ---- B-06H stage 3: GOAP short plans (MATCH_AI_HYBRID 6; placeholder under D30, CAL-C tunes) -----------------
    /** GOAP on: the 3-4 men nearest the ball plan short moves. Off: the stage 2 match (no plans, no planner calls). */
    public boolean plans = true;
    /** Men of a side who may plan: the man on the ball and his mates up to this time-to-ball rank (0 = only him). */
    public int planMaxRank = 2;
    /** The current plan step adds this to the matching on-ball option (utility still decides). */
    public double planBonus = 0.3;
    /** A step that has not come off in this long drops the plan, s. */
    public double planStepMaxS = 1.5;
    /** At a review, a plan whose bonused option scores below this (bonus excluded) is dropped. */
    public double planFloorU = 0.05;
    /** A plan partner's slot on the plan board expires after this long, s. */
    public double planBoardS = 4.0;
    /** Symbols: pressure (0..1) at or above this is UNDER_PRESSURE; SPACE_AHEAD with no opponent within this, m. */
    public double planPressure = 0.6, planSpaceAheadM = 7;
    /** A mate open for a short ball: within this, m, and no opponent within planOpenM of him. */
    public double planShortM = 22, planOpenM = 4;
    /**
     * IN_CHANNEL: this far from touch (m) or less (and wide where the cross option is on), within the crossing zone of
     * the goal line (ENG-FIX1); NEAR_BYLINE: within this of the goal line, m.
     */
    public double planChannelM = 18, planBylineM = 14;
    /**
     * CUTBACK_MATE: a mate behind the point the ball is cut back from (the byline zone) within this of the penalty
     * spot, m; CROSS_TARGET: a mate in the box.
     */
    public double planCutbackM = 14;
    /**
     * ENG-FIX1 (placeholder under D30, CAL-D tunes): a receive step may also take the ball's travel to him at its
     * believed speed (at least {@code planBallMps}, m/s), a carry step the distance still to go at {@code planCarryMps}
     * (m/s), on top of {@link #planStepMaxS}; the cross costs {@code planCrowdCost} more per opponent in the goalmouth
     * beyond our men there, and the cut-back costs {@code planCutbackCost} plus its technique share.
     */
    public double planBallMps = 3, planCarryMps = 4, planCrowdCost = 0.5, planCutbackCost = 0.6;
    /** A pass in flight toward a man is BALL_COMING for him within this, m. */
    public double planBallComingM = 25;
    /** The one-two runner sets off for this long after his pass (a run like a run in behind), s. */
    public double planRunS = 1.5;
    /**
     * ENG-FIX1 (placeholder under D30): the one-two giver runs at least this far beyond his partner (as he reads him),
     * m, short of the offside line.
     */
    public double planRunPastM = 6;

    // ---- B-06H Football sense (MATCH_AI_HYBRID 7, IQ-07 to IQ-11; placeholder under D30) ---------------------------
    /** Football sense on: effective sense scales noise, reactions, options seen, duty, reviews and plan depth. */
    public boolean sense = true;
    /** Concentration lost with fatigue in the effective sense ({@code concentrationLoss}). */
    public double senseConcentrationLoss = 0.5;
    /** Band edges of effective sense: low below senseLow, high from senseHigh. */
    public double senseLow = 0.35, senseHigh = 0.70;
    /** Extra reaction ticks (30 Hz reference) at most; the perception ring grows by this. */
    public int senseMaxExtraTicks = 5;
    /** Ball-watching: role targets pulled toward the ball by {@code (1 - adherence) * senseBallPull}. */
    public double senseBallPull = 0.3;
    /**
     * Era simplicity: utility added to the dribble, the clear and the long lofted kick by {@code (1 - sense) * this * eraSimplicity}.
     * CAL-C (placeholder D30): the data's clock (engine/ticks.json) plays 0.13 (at 0.25 passes fell to ~90 and goals to
     * ~3.8 a match).
     */
    public double senseSimplicity = 0.25;
    /** The season's era factor on simplicity (1.0 in 1888; the E-02 era table lowers it later). */
    public double eraSimplicity = 1.0;
    /** A plan partner needs at least this effective sense (mid). */
    public double partnerMinSense = 0.35;

    // ---- B-08 defending as a unit (FUT-03 "team and era", option A; placeholder under D30, the wave CAL tunes) ----
    /**
     * Unit defending on: the first defender jockeys or commits, the cover man holds the ball-goal line, markers take
     * their duty man ({@code brains.json} marking). Off: the pre-B-08 chasers and nearest-man marks.
     */
    public boolean unitDefending = true;
    /**
     * The first defender jockeys (holds {@code jockeyGoalSideM} goal-side of the carrier, matching his pace, no charge
     * and no tackle) unless his commit score reaches {@code commitAt}: {@code commitBase + commitTackling x tackling
     * + commitSupport} (a mate covering behind him: within {@code coverSupportM} of the ball and {@code coverLaneM} of
     * the ball-goal line). A jockey holds at least {@code jockeyHoldS}; a heavy touch (the ball nearer him than the
     * carrier by {@code jockeyPounceM}) or the ball within {@code dangerM} of his goal ends it at once.
     */
    public double jockeyGoalSideM = 2.0, jockeyHoldS = 0.6, jockeyPounceM = 0.9;
    public double commitBase = 0.35, commitTackling = 0.4, commitSupport = 0.3, commitAt = 0.6;
    public double coverSupportM = 12, coverLaneM = 5, dangerM = 30;
    /** The opposing dribbler: their man nearest the ball within this, the other side having played it last, m. */
    public double dribblerM = 3.5;
    /** The cover man (second defender) stands on the line from the ball to his goal, this far goal-side of it, m. */
    public double coverBehindM = 6;
    /**
     * CAL-E (team and era, placeholder D30): the cover man holds this much nearer the ball each season after 1889-90,
     * down to {@code coverBehindMinM}: the backs' covering game tightened as the passing game spread, and League goals
     * fell from 4.6 a game (1889-90) to 3.9 (1892-93) with no law to explain it. 1888-89 and 1889-90 play
     * {@code coverBehindM} as before. Tuned on the CAL-E season bands (about 0.7 goals a game per metre); research may
     * replace the curve with sourced tactics.
     */
    public double coverTightenPerSeasonM = 0.27, coverBehindMinM = 4.0;
    /**
     * FIX-FOULS65 (MATCHREV-02, placeholder D30): above 0 the cover man holds his point while a team-mate is nearer the
     * dribbler (the first defender still on him) instead of lunging or charging as a second man; 0 (the engine's
     * default, 1888-1945) keeps the B-08 cover man who goes in whenever the carrier comes within reach. The post-war
     * cover point ({@link #coverBehindMinM} 2.8 m, era/scoring.json) put him within reach of every carrier the first
     * defender held up: trips and charges from behind doubled (fouls ~25 to ~50 a match). Set by era/scoring.json.
     */
    public double coverHoldsBehindMate = 0;
    /**
     * FIX-CAL88 (placeholder D30): above 0 a closing-down side's extra chasers hold their places while the ball is in
     * its own third ({@code AiContext#closingHeldBack}, CAL-TAC66, the 1965 cost of closing:goToMan); 0 (the engine's
     * default, 1888-1945) lets them go in anywhere. CAL-TAC66 played it in every era and took 1888-89 from 4.44 to 4.93
     * goals a game (the 1880s sides' closing down was their defence in front of goal). Set by era/scoring.json.
     */
    public double closingHoldsBack = 0;

    /** CAL-E: {@link #coverBehindM} in the season starting {@code seasonStartYear}. */
    public double coverBehindM(int seasonStartYear) {
        int seasons = seasonStartYear - 1889;
        if (seasons <= 0) {
            return coverBehindM;
        }
        return Math.max(Math.min(coverBehindM, coverBehindMinM), coverBehindM - coverTightenPerSeasonM * seasons);
    }
    /**
     * A marker follows his duty man while that man is within {@code dutyRadiusM} of the marker's anchor; the mark's
     * weight against the anchor is {@code dutyWeight x (1 + markingWeightGain x (marking - 0.5))}.
     */
    public double dutyRadiusM = 30, dutyWeight = 0.6;

    // ---- B-09 support spots and runs (FUT-03 "team and era", option A; placeholder under D30) -------------------
    /**
     * Support spots on: while a side has the ball it scores a coarse grid ahead of it ({@code spotCols} x
     * {@code spotRows}, columns {@code spotColStepM} apart from {@code spotBehindM} behind the ball, rows across the
     * width) every {@code spotEveryS}, and sends its nearest forwards to the best {@code spotsCombination} (one for a
     * dribbling side, whose backers-up stay) spots, at least {@code spotSepM} apart. A spot's value: pass safety (a
     * race, the ball at {@code spotPassMps}) x distance from the carrier, plus openness, progress, a shot from there and,
     * for a combination side, the wing triangle ({@code triangleBonus}: 4-14 m ahead, 6-14 m across). A man keeps his
     * spot when a new one lies within {@code spotKeepM} of it. Off: anchors, the short option and the run coin.
     */
    public boolean supportSpots = true;
    public double spotEveryS = 0.25;
    public int spotsCombination = 3, spotsDribbling = 1, spotCols = 7, spotRows = 7;
    public double spotColStepM = 6, spotBehindM = 4, spotSepM = 9, spotKeepM = 8, spotPassMps = 12;
    public double spotSafeW = 1.0, spotOpenW = 0.5, spotProgressW = 0.6, spotShotW = 0.8, triangleBonus = 0.3;
    /**
     * B-09 runs: a forward with no spot sets off in behind when the carrier faces upfield (facing x attack sign at
     * least {@code runFacingCos}) and has had the ball {@code runTriggerS x (1.5 - Football sense)}; at most
     * {@code maxRunners} of a side at once (no coin; the phase's run knob above 0 allows runs).
     */
    public double runFacingCos = 0.5, runTriggerS = 0.8;
    public int maxRunners = 1;

    // ---- B-10 crosses, the goalmouth and rushing the keeper (placeholder under D30) --------------------------------
    /**
     * Goalmouth on: when the side has the ball within {@code crossZoneM} of the goal line and more than
     * {@code crossWideM} from the middle, two forwards run for the near and far post ({@code postDepthM} out,
     * {@code nearPostM} / {@code farPostM} across) and one is sent to rush the keeper for {@code rushS} (charge him as
     * he gathers within {@code rushChargeM}; from 1892 only while he plays the ball). The crosser picks the near post,
     * the far post or a low ball across by who is and will be there ({@code crossLeadS} ahead), the defenders and the
     * keeper; the ball comes in at {@code crossHighZ} for men who head, lower ({@code crossLowZ}) for men who do not.
     */
    public boolean goalmouth = true;
    public double crossZoneM = 30, crossWideM = 12, postDepthM = 5, nearPostM = 3, farPostM = 4, rushS = 3.0,
            rushChargeM = 6, crossLeadS = 0.8, crossHighZ = 1.7, crossLowZ = 1.0;

    // ---- B-11 heading and the aerial duel, era-weighted (placeholder under D30) ------------------------------------
    /**
     * Aerial play on: the man going for a ball in the air looks along its arc ({@code aerialLookS} in steps of
     * {@code aerialStepS}) for the first point he can reach in time where he can play it: with the head if he is
     * willing (the season's heading readiness x {@code headingReadinessScale} x heading x courage, less with a wet
     * ball by {@code wetHeadingLoss}, plus {@code headBoxBonus} in either box, at least {@code headWillAt}), else on the
     * chest as it drops, else at his feet. CAL-C (placeholder D30): the data's clock (engine/ticks.json) plays
     * {@code headingReadinessScale} 1.3, so an average man of 1888 heads (1.5 headers a match at 1.0, ~9 at 1.3).
     */
    public boolean aerial = true;
    /**
     * ENG-FIX1 (B-11, placeholder under D30): a marker whose man going for a high ball is this near, m, jumps with him
     * when he can meet it with his head (0 = off); the cover man contests a header he can meet in time.
     */
    public double aerialContestM = 3;
    public double aerialLookS = 2.4, aerialStepS = 0.1, headingReadinessScale = 1.0, wetHeadingLoss = 0.4,
            headBoxBonus = 0.15, headWillAt = 0.5;

    // ---- shape -----------------------------------------------------------------------------------------------------

    /** How far the block follows the ball along the pitch, share of the ball's position (attacking / defending). */
    public double shiftAttack = 0.55, shiftDefendBacks = 0.45, shiftDefendHalves = 0.50, shiftDefendForwards = 0.40;
    /** Extra push upfield when attacking and drop when defending, m. */
    public double pushAttackM = 8, dropDefendM = 5;
    /** Lateral spread of the shape when attacking (combination / dribbling) and defending, share of half the width. */
    public double spreadCombination = 0.95, spreadDribbling = 0.80, spreadDefend = 0.70;
    /** Lateral pull toward the ball, share of its y. */
    public double lateralPull = 0.25;
    /** Defenders blend their slot with goal-side marking of the nearest opponent within this radius, m. */
    public double markRadiusM = 18, markWeight = 0.45, markGoalSideM = 2.0;

    // ---- chasing and support ---------------------------------------------------------------------------------------

    /** Players who go for the ball when the other side has it (dribbling sides press in pairs). */
    public int chasersDribbling = 2, chasersCombination = 2;
    /** Backers-up behind a dribbler of a dribbling side: how many, how far behind and to the side, m. */
    public int backersUp = 3;
    public double backUpBehindM = 5, backUpSideM = 6;
    /** Combination: the nearest team-mate offers a short pass this far from the carrier, m. */
    public double shortOptionM = 11;
    /** Forwards stay this far behind the offside line (third-last opponent) as they believe it, m. */
    public double onsideMarginM = 0.5;
    /** Attacking forwards play up: their slot is at least this close behind the offside line they believe in, m. */
    public double forwardsUpBehindM = 2.5;
    /** Score multiplier for a pass to a man believed offside. */
    public double offsidePassFactor = 0.1;
    /** The man on the ball still sees a team-mate this far beyond the line he believes in as onside, m. */
    public double passOffsideToleranceM = 1.0;
    /**
     * A player in the offside snapshot judges himself with this error (1 sigma, plus {@link #playerSigmaPerM} per metre
     * to the line) and this optimism (he gives himself the benefit), m (E-16b). He leaves the ball only when he
     * believes he was offside.
     */
    public double offsideJudgeSigmaM = 1.5, offsideJudgeLeanM = 3.0;
    /**
     * Forward runs in behind (E-16b): chance per think to set off when his side has the ball behind him within
     * {@link #runCarrierRangeM} and he is onside, no more than {@link #runFromBehindM} behind the line; he runs for
     * {@link #runSeconds} to {@link #runBeyondM} beyond the line he believes in.
     */
    public double runStartChance = 0.15, runCarrierRangeM = 40, runFromBehindM = 8, runSeconds = 2.0, runBeyondM = 12;
    /** Through ball: to a team-mate running upfield faster than this (m/s), aimed this far ahead of him (s). */
    public double throughMinSpeedMps = 3.5, throughLeadS = 1.3;
    /** Utility weight of a through ball (before style). */
    public double wThrough = 1.1;
    /** Distance at which a chaser shoulder-charges the man on the ball, m. */
    public double chargeRangeM = 2.0;
    /** No charge when he comes from behind the man: cosine of the angle off his back beyond which he holds off. */
    public double chargeBehindCos = 0.2;

    // ---- on the ball -----------------------------------------------------------------------------------------------

    /** Extra distance beyond foot reach at which the man on the ball decides what to do with it, m. */
    public double decideExtraM = 1.4;
    /** Shots from inside this distance to the goal centre, m (CAL-01b: 27 to 26 m once CALM keeps its range; FIX-CORNERS: 26.5 m, shots now meet blocking bodies). */
    public double shotRangeM = 26.5;
    /**
     * B-02 shot aims (D, placeholder D30): candidates this far inside a post; low and high aim heights at the goal line,
     * m; the power of a placed shot; the reaction time the shooter allows the keeper before he moves, s.
     */
    public double shotPostInsideM = 0.5, shotLowZ = 0.3, shotHighZ = 1.8;
    public double shotPlacedPower = 0.6;
    public double shotKeeperReactS = 0.15;
    /**
     * FIX-DEADBALL (D, placeholder D30): a clearance is aimed to land at least this far inside the goal line it is
     * kicked toward (it bounces and rolls on ~20-30 m), m; a throw-in never goes to a man within this distance of his
     * own goal line, nor further back than this from where it is taken in his own half, m.
     */
    public double clearLandMarginM = 25, throwOwnLineMarginM = 20, throwBackM = 3;
    /**
     * Utility weights (before style). E-19d: wShot 1.4 -> 1.45 (placeholder D30): the 30 Hz clock back in the draw band.
     * FIX-CAL-DRAWS: 1.45 -> 1.5 (placeholder D30): E-21-PUSH (men on the ground block runners) cost the 30 Hz clock
     * ~0.1 goals a game and pushed draws to 21.2 % (band 13-21); 1.5 gives 4.48 goals, 18.9 % draws.
     * CAL-WATCHED: 1.5 stays the 10 Hz reference value; the clocks the game plays (engine/ticks.json) think at 7.5 Hz
     * and set their own weight there.
     */
    public double wShot = 1.5, wPass = 1.0, wLoft = 0.65, wDribble = 1.0, wCross = 0.9, wClear = 1.1;
    /** Style multipliers on dribbling and on passing (dribbling side / combination side). */
    public double dribbleStyleDribbling = 1.35, dribbleStyleCombination = 0.95;
    public double passStyleDribbling = 0.80, passStyleCombination = 1.30;
    /** Share of the dribble score lost with an opponent on top of him (pressure 1). */
    public double dribblePressurePenalty = 0.4;
    /** Longest ground pass a combination / dribbling side tries without penalty, m. */
    public double shortPassCombinationM = 22, shortPassDribblingM = 30;
    /**
     * B-03 pass safety as a race (FUT-03 "between men", D, placeholder D30): an opponent believed this fast, reaching
     * this far beyond his centre, after {@link #startDelayS}, races the ball (rolling at {@link #rollDecelBelief}) to
     * the point of its path nearest him; the pass's safety is {@code 0.5 + margin / passRaceSpanS} (margin: his time
     * minus the ball's, the worst opponent), clamped 0..1.
     */
    public double passRaceOppSpeedMps = 6.5, passRaceReachM = 0.9, passRaceSpanS = 0.6;
    /**
     * B-03 pass weight (D, placeholder D30): a ground pass arrives at {@code ActionParams#passArrivalMps} plus this
     * much per metre beyond {@code passArrivalFromM}, up to {@code passArrivalMaxMps}; when its race margin is below
     * {@code passFirmBelowS} s he also tries it firm ({@code ActionParams#passArrivalFirmMps}) and keeps the safer.
     */
    public double passArrivalPerM = 0.12, passArrivalFromM = 10, passArrivalMaxMps = 7.0, passFirmBelowS = 0.15;
    /**
     * B-05 close control (D, placeholder D30): within {@code closeControlM} of an opponent his touches shorten, from
     * power {@code touchPowerOpen} in space to {@code touchPowerTightWorst}..{@code touchPowerTightBest} (worst to
     * best dribbling) with a man on him; each of the nine touch directions over the half circle toward goal (and one
     * back) is scored by the space {@code dribbleLookM} along it (full at {@code dribbleSpaceM}) and its progress; a
     * shield (the ball rolled away from the nearest man, the body between) scores {@code shieldValue} x closeness.
     * CAL-MEN1 (placeholder D30): the data's clock (engine/ticks.json) plays dribbleSpaceM 4.7 (the strongest goals
     * knob of the wave: 5.0 / 6.0 / 7.0 gave 4.71 / 4.11 / 3.80 goals a game in the E-20 harness).
     */
    public double closeControlM = 3.0, touchPowerOpen = 0.7, touchPowerTightWorst = 0.3, touchPowerTightBest = 0.05;
    public double dribbleLookM = 3.0, dribbleSpaceM = 6.0, shieldValue = 0.55;
    /**
     * FIX-BYLINE (ENG-TEAM1, D, placeholder D30): with less than this many metres to a line along his touch, a dribbler
     * plays it at the tight power, slows in proportion and the dribble's score falls by up to half, m.
     */
    public double lineRoomM = 8;
    /**
     * B-04 the tackle (D, placeholder D30): a defender within {@code tackleRangeM} of a ball at the opposing carrier's
     * feet lunges for it instead of charging when {@code tackling x (tackleBase + exposed)} beats
     * {@code strength x tackleChargeBias} (exposed: how far the ball is from the carrier, m, up to 1).
     */
    public double tackleRangeM = 2.2, tackleBase = 0.6, tackleChargeBias = 0.9;
    /** B-04: he lunges only when the carrier (as he believes him) is at least this far off his path to the ball, m. */
    public double tackleClearM = 0.6;
    /** Random whim added to every option score (uniform 0..whim), so equal options do not lock step. */
    public double whim = 0.12;

    // ---- keeper ---------------------------------------------------------------------------------------------------

    /** Ticks a keeper holds the ball before he releases it (well inside the 2 steps: he stands still). */
    public int keeperHoldTicks = 24;
    /** He releases at once when he has carried this many steps (the law allows 2, 1883). */
    public double keeperReleaseSteps = 1.2;
    /** He comes off his line for a loose ball within this distance of the goal line, m. */
    public double keeperRushM = 18;
    /**
     * B-01 (D, placeholder D30): he dives when a shot will cross his line within this many seconds and he cannot stand
     * and reach it; with a shorter flight he would land before the ball, with a longer one go too soon.
     */
    public double keeperDiveLeadS = 0.5;
    /**
     * CAL-25 (placeholder D30): facing a penalty kick (1891+) the keeper cannot read a dead ball struck from twelve yards:
     * he holds his ground until the shot is this many seconds from him, then dives (instead of {@link #keeperDiveLeadS}
     * and running across with the shot). Before CAL-25 a penalty went in about 40 % of the time; 1891-93 about 70-75 %.
     */
    public double penaltyKeeperDiveLeadS = 0.25;

    /**
     * E-19e (placeholder D30): perception and decision rates by distance to the ball, for a clock nobody watches
     * ({@code aiBands} of {@code engine/ticks.json}). A man within {@code bandWithinM[k]} of the ball (the first band
     * that holds him) re-reads the field and decides on one think in {@code bandEvery[k]}; beyond the last range, one
     * in {@code bandEvery[last]}. Empty (the default, and the watched clock): every think.
     */
    public double[] bandWithinM = {};
    public int[] bandEvery = {};

    // ---- B-14 the ratings (ENG-MEN2, placeholder D30) ----------------------------------------------------------------
    // Each gain is the change at the top of the scale against an average man (share 0.5): factor 1 + gain x (u - 0.5),
    // so an average man plays as before ENG-MEN2.

    /** Perception noise: x (1 + gain x (0.5 - perception)) x (1 + gain x (0.5 - sharp concentration)). */
    public double perceptionNoiseGain = 0.8, concentrationNoiseGain = 0.6;
    /**
     * B-15 (FUT-03 "team and era" part 2, option B: noise now, the full knowledge model later): what is behind his back
     * is {@code behindFactor x (1 + behindPerceptionGain x (0.5 - perception))} noisier, never below what is in front;
     * a perceptive man glances over his shoulder. Placeholder (D30).
     */
    public double behindPerceptionGain = 0.8;
    /** Concentration falls with fatigue: sharp = concentration x (1 - loss x (1 - match reserve)). */
    public double concentrationFatigueLoss = 0.5;
    /** Courage: the tackle score against a shoulder charge. */
    public double courageTackleGain = 0.6;
    /** Determination: how much of the cruising pace lost to an empty reserve he keeps (0.5: half at the top). */
    public double determinationPaceGain = 1.0;
    /** Leadership: the half-time talk's reserve effect, by the best leadership on the field. */
    public double leadershipTalkGain = 0.8;
    /** Positioning: he sprints back to his place from {@code positioningRecoverM x (1.5 - positioning)} away, m. */
    public double positioningRecoverM = 10;
    /** Teamwork: the utility of every pass. */
    public double teamworkPassGain = 0.5;
    /** One-twos: the return pass to the man who passed to him, within {@code oneTwoWindowS}; by both men's rating. */
    public double oneTwoGain = 0.8, oneTwoWindowS = 3.0;
    /** Marking: the weight of the goal-side mark against the shape anchor. */
    public double markingWeightGain = 0.6;
    /** B-17: metres the outfield lines move up (stance "go at them") or back ("hold what we have"), placeholder D30. */
    public double stanceLineM = 4;
    /**
     * CAL-65f (D78): from this minute (an average captain, on 90; {@link Captain#actsFrom} by leadership) a captain
     * whose side is level calls "go at them" as when a goal behind, so fewer games stay level. Placeholder (D30) set
     * only through the era scoring rows' {@code ecs} block; the default 999 never acts (1888 and every golden as
     * before).
     */
    public double levelAttackMinute = 999;
    /** Area control: the keeper punches a high ball when an opponent is within {@code 2.5 m x (1.5 - areaControl)}. */
    public double areaControlCrowdM = 2.5;
    /** Rushing out: the margin (s) by which he must beat the quickest opponent to a loose ball, worst to best. */
    public double rushMarginWorstS = 0.4, rushMarginBestS = 0.0;
    /** Area positioning: how far out on the ball's line he stands, x (1 + gain x (u - 0.5)). */
    public double areaPositioningGain = 0.5;

    // ---- TAC-08 familiarity and cohesion (TeamUnderstanding; placeholder D30, a CAL pass follows TAC-11) ----------
    /** Seconds per confusion window: at each window's start a side under the familiarity neutral point may lose its places. */
    public double understandingWindowS = 90;
    /** Seconds a confusion spell lasts ("the men lost their places for a spell"). */
    public double understandingSpellS = 30;
    /** Chance of a spell per window at familiarity 0 (times the deficit under the neutral point). */
    public double understandingSpellRate = 0.5;
    /** How much the best leader on the field protects: the chance x (1 - protect x leadership). */
    public double understandingLeadProtect = 0.6;
    /** Metres a man's place drifts in a spell (each way, fixed per man and spell). */
    public double understandingDriftM = 8;
    /** Combined marking: the duty radius shrinks by this x the backs' and half-backs' cohesion deficit (a man let go). */
    public double understandingDutyLoss = 0.5;
    /** Independent marking feels this share of the duty loss. */
    public double understandingIndependentShare = 0.4;
    /** The backs' offside line steps up in fits and starts: knob-equivalent noise x the backs' cohesion deficit. */
    public double understandingLineNoise = 0.15;

    // TAC66-07 (D84 Q-4, placeholders D30): the back four's coordinated offside trap
    /** Metres the back four steps up together when the trap is sprung (times the {@code trapStep} knob). */
    public double trapStepM = 12;
    /** Seconds the four hold the stepped-up line after the leader's last call. */
    public double trapHoldS = 2.5;
    /** The ball must move at least this fast (m/s) for the leader to call it (a pass or a carry turned back). */
    public double trapTriggerSpeed = 3;
    /** A square ball counts: its speed toward our goal may be up to this share of its speed. */
    public double trapSquareShare = 0.25;
    /** The ball must be at least this far ahead of the line (m) for the step to pay. */
    public double trapBallAheadM = 8;
    /** Chance per call that one man misses the step, with the backs as one (cohesion and familiarity at neutral). */
    public double trapMisstepBase = 0.08;
    /** Extra misstep chance per unit of the backs' cohesion or the side's familiarity deficit (the larger). */
    public double trapMisstepGain = 0.5;

    /** B-15: the noise factor behind his back for a man of this perception share (see {@link #behindPerceptionGain}). */
    public double behindScale(double perception) {
        double f = behindFactor * (1 + behindPerceptionGain * (0.5 - perception));
        return f < 1 ? 1 : f;
    }

    /**
     * B-14: the perception noise factor of a man with these perception and concentration shares and this match
     * reserve (1 for an average fresh man): his concentration falls as he tires (producer, FUT-03 B-06H).
     */
    public double perceptionScale(double perception, double concentration, double reserve) {
        double sharp = concentration * (1 - concentrationFatigueLoss * (1 - reserve));
        double f = (1 + perceptionNoiseGain * (0.5 - perception)) * (1 + concentrationNoiseGain * (0.5 - sharp));
        return f < 0.2 ? 0.2 : f;
    }

    // ---- A-07 one ball ranking per side (ENG-MEN2, producer option B, placeholder D30) --------------------------------

    /**
     * Each man misjudges his own time to the ball against the side's shared ranking by this much (1 sigma, s), times
     * his {@link #perceptionScale}: two men may go for one ball, or none.
     */
    public double rankSelfSigmaS = 0.12;

    // ---- B-07 steering (ENG-MEN2, placeholder D30) ----------------------------------------------------------------

    /**
     * Separation from team-mates closer than {@code separationM} (the push grows as they close, up to
     * {@code separationWeight} of his pace) and a step round any standing man on his straight path within
     * {@code avoidLookM}, cleared by {@code avoidClearM}. The main target keeps priority: the sum is renormalised to
     * his pace.
     */
    public double separationM = 2.0, separationWeight = 0.5, avoidLookM = 4.0, avoidClearM = 1.0, avoidWeight = 0.6;
    /** Steering only off the ball: a target nearer the ball than this runs straight (the contest), m. */
    public double steerFromBallM = 6.0;

    /** E-19e: true when the ranges are set (a far man may skip thinks). */
    public boolean banded() {
        return bandEvery.length > 0;
    }

    /** E-19e: one think in how many for a man {@code d2} square metres from the ball. */
    public int bandEvery(double d2) {
        for (int k = 0; k < bandWithinM.length; k++) {
            if (d2 <= bandWithinM[k] * bandWithinM[k]) {
                return bandEvery[k];
            }
        }
        return bandEvery[bandEvery.length - 1];
    }

    /**
     * E-19e: whether man {@code i}, at a think occasion of tick {@code tick} (think period {@code every} ticks), uses
     * it: a man in a band of one think in {@code m} uses the occasions of every m-th think cycle, counted from his
     * own stagger (the men sharing a think tick have consecutive cycle numbers), so the far men's thinks stay spread
     * evenly over the ticks. A pure function of the tick, the man and his band: perception and decision agree without
     * sharing state.
     */
    public static boolean bandThinks(long tick, int i, int every, int m) {
        return m <= 1 || ((tick + i) / every) % m == 0;
    }

    // ---- ENG-SIGHT-c: the sides adapt to fog, unlit patches and dusk (SightAdaptation; placeholder under D30) --------
    /**
     * The murk of the day, 0..1: fog counts from {@code sightFogStartM} of visibility (a rainy day's thinner mist
     * does not) to full at {@code sightFogFullM}; unlit patches by the share of the ground they cover, full at
     * {@code sightDarkFullShare}; dusk by its gloom (0 until the sun is past the darkness stop's start elevation).
     */
    public double sightFogStartM = 160, sightFogFullM = 80, sightDarkFullShare = 0.5;
    /**
     * The shift at full murk of a side with no long-ball game: the lofted pass's weight, the ground pass's, metres off
     * the distance a pass counts as short, metres the back line drops, the share of his ground the keeper gives up,
     * and the wingers' width (factor 1 + v).
     */
    public double sightLoftShift = -0.35, sightPassShift = 0.10, sightShortPassShiftM = -4, sightBackLineShiftM = -3,
            sightKeeperHomeShift = 0.35, sightWingerWidthShift = -0.2;
    /**
     * A long-ball side changes more (its game is the one the murk spoils): the shift is times 1 + gain x its long
     * game (0..1: the tactic's lofted-pass weight over {@code sightLongLoftRef}, plus {@code sightDribblingLong} for
     * the dribbling game's long kicks forward).
     */
    public double sightLongGain = 0.8, sightLongLoftRef = 0.5, sightDribblingLong = 0.25;
    /** The share of the shift an order against it holds back (an in-match order, a man's place note). */
    public double sightOrderHold = 0.6;
    /**
     * ORD-FOG: the share of the shift a side ordered to "play our usual game" holds back (every part of it; "keep it
     * on the ground" holds nothing back, not even for an order or a place note).
     */
    public double sightUsualHold = 0.6;
    /** The shift changes in steps of 1 / {@code sightSteps} (a side rethinks its game in steps, not every tick). */
    public int sightSteps = 20;

    /** Throws on values the AI cannot run with. Returns this. */
    public AiParams validate() {
        req(reactionTicks >= 0 && reactionTicks <= 30, "reaction ticks");
        req(coverTightenPerSeasonM >= 0 && coverBehindMinM >= 0, "cover tightening"); // CAL-E
        req(bandEvery.length == 0 || bandEvery.length == bandWithinM.length + 1, "bands: one more rate than ranges");
        for (int k = 0; k < bandEvery.length; k++) {
            req(bandEvery[k] >= 1 && bandEvery[k] <= 10, "band rate");
        }
        for (int k = 0; k < bandWithinM.length; k++) {
            req(bandWithinM[k] > 0 && (k == 0 || bandWithinM[k] > bandWithinM[k - 1]), "band ranges ascending");
        }
        req(ballSigmaBaseM >= 0 && ballSigmaPerM >= 0 && playerSigmaBaseM >= 0 && playerSigmaPerM >= 0
                && velSigmaBase >= 0 && velSigmaPerM >= 0 && behindFactor >= 1, "perception noise");
        req(rollDecelBelief > 0 && airDecelBelief > 0 && startDelayS >= 0 && rankMarginS >= 0, "interception");
        req(roleHoldS.length == 9 && onBallLeaveS >= 0 && firstLeaveS >= 0 && markLeaveM >= 0 && markSwitchM >= 0
                && possessionConfirmS >= 0 && finalThirdHystM >= 0 && lostBallS >= 0 && pressHoldS >= 0
                && pressGiveUpS >= 0 && setPieceRangeM >= 0, "role and phase machines");
        for (double h : roleHoldS) {
            req(h >= 0, "role hold");
        }
        req(stick >= 0 && dribbleHoldS >= 0 && dribbleBreakPressure >= 0 && brains != null, "sticky utility, brains");
        req(chasersDribbling >= 1 && chasersCombination >= 1 && backersUp >= 0, "chasers");
        req(shotRangeM > 0 && wShot >= 0 && wPass >= 0 && wLoft >= 0 && wDribble >= 0 && wCross >= 0 && wClear >= 0
                && whim >= 0, "weights");
        req(onsideMarginM >= 0 && forwardsUpBehindM >= 0 && passOffsideToleranceM >= 0 && offsidePassFactor >= 0
                && offsideJudgeSigmaM >= 0 && offsideJudgeLeanM >= 0,
                "offside");
        req(runStartChance >= 0 && runStartChance <= 1 && runCarrierRangeM >= 0 && runFromBehindM >= 0
                && runSeconds >= 0 && runBeyondM >= 0 && throughMinSpeedMps >= 0 && throughLeadS >= 0
                && wThrough >= 0, "forward runs");
        req(shotPostInsideM >= 0 && shotLowZ >= 0 && shotHighZ >= shotLowZ && shotPlacedPower >= 0
                && shotPlacedPower <= 1 && shotKeeperReactS >= 0, "shot aims");
        req(passRaceOppSpeedMps > 0 && passRaceReachM >= 0 && passRaceSpanS > 0 && passArrivalPerM >= 0
                && passArrivalMaxMps > 0 && closeControlM > 0 && touchPowerOpen >= 0 && touchPowerOpen <= 1
                && touchPowerTightWorst >= 0 && touchPowerTightBest >= 0 && dribbleLookM > 0 && dribbleSpaceM > 0
                && shieldValue >= 0 && lineRoomM > 0 && tackleRangeM >= 0 && tackleBase >= 0 && tackleChargeBias >= 0
                && tackleClearM >= 0, "between men");
        req(keeperHoldTicks >= 0 && keeperReleaseSteps > 0 && keeperDiveLeadS > 0 && penaltyKeeperDiveLeadS > 0,
                "keeper");
        req(trees != null && spotReachedM > 0 && mateFreeM >= 0 && retreatMarginM >= 0 && keeperChargeM >= 0
                && keeperSpaceM >= 0 && penaltyKeeperOutM >= 0 && penaltyKeeperOutM <= 6 * 0.9144
                && keeperLongRushMinM >= 0 && keeperLongRushMaxM >= keeperLongRushMinM && keeperLongBallMps >= 0, "stage 2 trees");
        req(planMaxRank >= 0 && planMaxRank <= 10 && planBonus >= 0 && planStepMaxS > 0 && planBoardS > 0
                && planPressure >= 0 && planSpaceAheadM >= 0 && planShortM > 0 && planOpenM >= 0 && planChannelM >= 0
                && planBylineM >= 0 && planCutbackM >= 0 && planBallComingM >= 0 && planRunS >= 0 && planRunPastM >= 0 && planBallMps > 0
                && planCarryMps > 0 && planCrowdCost >= 0 && planCutbackCost > 0, "stage 3 plans");
        req(senseConcentrationLoss >= 0 && senseConcentrationLoss <= 1 && senseLow >= 0 && senseHigh >= senseLow
                && senseHigh <= 1 && senseMaxExtraTicks >= 0 && senseMaxExtraTicks <= 15 && senseBallPull >= 0
                && senseBallPull <= 1 && senseSimplicity >= 0 && eraSimplicity >= 0 && partnerMinSense >= 0,
                "football sense");
        req(perceptionNoiseGain >= 0 && behindPerceptionGain >= 0 && stanceLineM >= 0 && levelAttackMinute >= 0 && concentrationNoiseGain >= 0
                && concentrationFatigueLoss >= 0
                && concentrationFatigueLoss <= 1 && courageTackleGain >= 0 && determinationPaceGain >= 0
                && determinationPaceGain <= 2 && leadershipTalkGain >= 0 && positioningRecoverM >= 0
                && teamworkPassGain >= 0 && teamworkPassGain < 2 && oneTwoGain >= 0 && oneTwoWindowS >= 0
                && markingWeightGain >= 0 && areaControlCrowdM >= 0 && areaPositioningGain >= 0
                && areaPositioningGain < 2, "ratings (B-14)");
        req(understandingWindowS > 0 && understandingSpellS >= 0 && understandingSpellRate >= 0
                && understandingSpellRate <= 1 && understandingLeadProtect >= 0 && understandingLeadProtect <= 1
                && understandingDriftM >= 0 && understandingDutyLoss >= 0 && understandingDutyLoss <= 1
                && understandingIndependentShare >= 0 && understandingLineNoise >= 0, "understanding (TAC-08)");
        req(trapStepM >= 0 && trapHoldS >= 0 && trapTriggerSpeed >= 0 && trapSquareShare >= 0 && trapSquareShare <= 1
                && trapBallAheadM >= 0 && trapMisstepBase >= 0 && trapMisstepBase <= 1 && trapMisstepGain >= 0,
                "offside trap (TAC66-07)");
        req(rankSelfSigmaS >= 0, "shared ranking (A-07)");
        req(spotEveryS > 0 && spotsCombination >= 0 && spotsCombination <= 3 && spotsDribbling >= 0
                && spotsDribbling <= 3 && spotCols >= 1 && spotRows >= 2 && spotColStepM > 0 && spotPassMps > 0
                && spotSepM >= 0 && spotKeepM >= 0 && maxRunners >= 0, "support spots (B-09)");
        req(crossZoneM >= 0 && crossWideM >= 0 && rushS >= 0 && rushChargeM >= 0 && crossLeadS >= 0
                && crossHighZ >= crossLowZ && crossLowZ >= 0, "goalmouth (B-10)");
        req(aerialLookS > 0 && aerialStepS > 0 && headingReadinessScale >= 0 && wetHeadingLoss >= 0
                && wetHeadingLoss <= 1 && headWillAt >= 0 && aerialContestM >= 0, "aerial (B-11)");
        req(jockeyGoalSideM >= 0 && jockeyHoldS >= 0 && jockeyPounceM >= 0 && commitAt >= 0 && coverSupportM >= 0
                && coverLaneM >= 0 && dangerM >= 0 && dribblerM >= 0 && coverBehindM >= 0 && dutyRadiusM >= 0 && dutyWeight >= 0
                && dutyWeight <= 1, "unit defending (B-08)");
        req(sightFogStartM > sightFogFullM && sightFogFullM > 0 && sightDarkFullShare > 0 && sightLongGain >= 0
                && sightLongLoftRef > 0 && sightDribblingLong >= 0 && sightOrderHold >= 0 && sightOrderHold <= 1 && sightUsualHold >= 0 && sightUsualHold <= 1
                && sightSteps >= 1 && sightKeeperHomeShift >= 0 && sightKeeperHomeShift * (1 + sightLongGain) < 1
                && sightWingerWidthShift * (1 + sightLongGain) > -1, "sight adaptation (ENG-SIGHT-c)");
        req(separationM >= 0 && separationWeight >= 0 && steerFromBallM >= 0 && avoidLookM >= 0 && avoidClearM >= 0 && avoidWeight >= 0,
                "steering (B-07)");
        return this;
    }

    private static void req(boolean ok, String what) {
        if (!ok) {
            throw new IllegalArgumentException("invalid ai params: " + what);
        }
    }
}
