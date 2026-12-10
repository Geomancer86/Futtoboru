package com.rndmodgames.futtoboru.match.ecs.ai;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.utils.ImmutableArray;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainProfiles;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.Role;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhase;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent;
import com.rndmodgames.futtoboru.match.ecs.MatchRoster;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.action.ActionCommand;
import com.rndmodgames.futtoboru.match.ecs.action.ActionParams;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.action.SkillComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyParams;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.body.MoveCommand;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;

/**
 * The state the player AI's roles share (B-06 split of {@link DecisionSystem}): the parameters at this match's tick
 * rate, the per-player component arrays (rebuilt by {@link #cache} when players or teams change), this tick's ball and
 * laws, the scratch results one think passes between its steps, and the small helpers every role uses (moving, pace,
 * on-field tests, pitch clamps). Housekeeping that is not a role (injuries, who keeps goal) lives here too.
 * Package-private and mutable on purpose: the roles read and write it directly, without allocation per tick.
 */
final class AiContext {

    private final ComponentMapper<TeamTacticsComponent> tacticsMap = ComponentMapper.getFor(TeamTacticsComponent.class);
    private final ComponentMapper<TeamPhaseComponent> phaseMap = ComponentMapper.getFor(TeamPhaseComponent.class);

    final MatchWorld world;
    final AiParams p;
    final ActionParams ap;
    final BodyParams bp;
    final PitchGeometry pitch;
    /** E-19d: the tick counts and per-think chance at this match's tick rate (tuned at 30 Hz, 10 Hz AI). */
    final int armTicks, keeperHoldTicks;
    final double hl, hw, postY;
    /** B-02: underside of the crossbar, m. */
    final double barZ;
    final double cruiseShare;
    /** B-06H stage 1: phase thresholds, confirm and recover time. */
    final TeamPhase.Limits phaseLimits;
    final long confirmTicks, recoverTicks;
    /** B-14: the one-two window in ticks. */
    final long oneTwoWindowTicks;
    /** B-07: the steering combiner is on (a weight above 0). */
    final boolean steering;
    /** B-07: the largest body radius (a far-body reject that never drops a man steering would see). */
    private final double maxRadius;
    /**
     * B-06H S1-07: the brain profiles of {@link AiParams#brains} resolved at this tick rate (holds, hysteresis, stick,
     * dribble hold, utility), by profile index, and the engine defaults for a man no profile serves.
     */
    private final BrainTuning[] tunings;
    private final BrainTuning baseTuning;
    /** B-06H S1-03: each team phase's shape knobs ({@code BrainProfiles.KNOBS} order), by phase ordinal. */
    final double[][] knobs = new double[TeamPhase.values().length][BrainProfiles.KNOBS.size()];
    /** The phase's extra chasers and per-think run start chance, by phase ordinal. */
    final int[] extraChasers = new int[TeamPhase.values().length];
    final double[] runStartByPhase = new double[TeamPhase.values().length];
    /**
     * TAC-03: each side's phase knobs with its tactic's deltas ({@link TacticKnobs#phaseDelta}), by team ordinal then
     * phase ordinal; for a neutral tactic the rows are {@link #knobs}' own arrays (bit for bit as before).
     */
    final double[][][] teamKnobs = new double[2][][];
    /** TAC-03: each side's extra chasers by phase (the phase's own plus the tactic's). */
    final int[][] teamChasers = new int[2][];
    /** TAC-03: the tactic each side's {@link #teamKnobs} were built from (rebuilt when it changes). */
    private final TacticKnobs[] builtFor = new TacticKnobs[2];
    private final double[][][] ownKnobs = new double[2][TeamPhase.values().length][BrainProfiles.KNOBS.size()];
    private final int[][] ownChasers = new int[2][TeamPhase.values().length];

    /** TAC-03 (placeholder D30): share of cruising pace per unit of reserve spend ordered. */
    static final double EFFORT_PACE = 0.3;

    int cached = -1;
    int cachedTeams = -1;
    BodyComponent[] body = new BodyComponent[0];
    AthleteComponent[] athlete = new AthleteComponent[0];
    InjuryComponent[] injury = new InjuryComponent[0];
    MoveCommand[] move = new MoveCommand[0];
    ActionCommand[] act = new ActionCommand[0];
    SkillComponent[] skill = new SkillComponent[0];
    PerceptionComponent[] perception = new PerceptionComponent[0];
    /** B-06H: each player's behaviour record (detached, unhashed, if the world has none). */
    BrainComponent[] brain = new BrainComponent[0];
    RandomSource[] whims = new RandomSource[0];
    /** B-06H stage 2: each player's {@code ai:bt:<index>} fork, the draws of his trees' {@code chance} nodes. */
    RandomSource[] btRng = new RandomSource[0];
    /** A-07: the seed of each player's {@code ai:rank:<index>} fork, the key of his counter-based self-misjudgement. */
    long[] rankSeed = new long[0];
    /** The offside snapshot tick each player last judged himself on, and what he concluded (E-16b). */
    long[] judgedSnapshot = new long[0];
    boolean[] believesOffside = new boolean[0];
    /** A forward's run beyond the line lasts until this tick. */
    long[] runUntil = new long[0];
    /**
     * TAC66-26: the last shape anchor built for each man (world frame; NaN before the first), the place he plays as the
     * interchange reads it. Written by {@link OffBallRole#anchor}; read only for a side with interchange.
     */
    double[] placeX = new double[0], placeY = new double[0];
    /** B-08: each man's marking duty (AI player order of the opponent he takes), -1 none ({@link UnitDefence}). */
    int[] duty = new int[0];
    int[] index = new int[0];
    /** E-21-PUSH: the men on the ground this tick ({@link #gatherLying}). */
    private int[] lying = new int[0];
    private int lyingCount;
    int[] side = new int[0];
    /** [team][original slot] -> AI player order, -1 none. */
    final int[][] member = new int[2][11];
    final TeamTacticsComponent[] tactics = new TeamTacticsComponent[2];
    /** B-06H: each side's phase of play, by team ordinal. */
    final TeamPhaseComponent[] phases = new TeamPhaseComponent[2];

    BallComponent ball;
    PossessionComponent poss;
    PlayStateComponent play;
    /** B-19: the voices' state on the ball entity, null with the layer off (every read then plays as before). */
    com.rndmodgames.futtoboru.match.ecs.voice.VoiceComponent voice;

    // scratch results of one think (no allocation)
    /** Where player i meets the believed ball ({@link AiReading#intercept}). */
    double ix, iy;
    /** The shape anchor ({@link OffBallRole#anchor}). */
    double ax, ay;
    double tOppBest, tMateBest;
    /** Team frame x of the offside line as player i believes it (third-last opponent, or the ball if further). */
    double onside;
    /** Team-mates quicker to the ball than player i ({@link AiReading#ranking}). */
    int rank;
    /**
     * B-06H Football sense of player i this think ({@link #sense}): effective sense (0..1) and band (0 low, 1 mid,
     * 2 high). With sense off: his rating and the high band (every option seen, depth 3).
     */
    double senseEff = 0.5;
    int senseBand = 2;
    /** B-06H stage 3: the GOAP plans (set by the decision system). */
    PlanRole plans;
    /** TAC-08: each side's confusion draws (one per window while it has readings), by side. */
    final RandomSource[] understandingRng = new RandomSource[2];
    /** TAC-08: the confusion window and spell, ticks. */
    final long understandingWindowTicks;
    final long understandingSpellTicks;

    AiContext(MatchWorld world, PitchGeometry pitch) {
        this.world = world;
        this.p = world.params().ai;
        this.ap = world.params().action;
        this.bp = world.params().body;
        this.pitch = pitch;
        this.armTicks = world.params().ticks(ap.armTicks);
        this.keeperHoldTicks = world.params().ticks(p.keeperHoldTicks);
        this.hl = pitch.halfLength();
        this.hw = pitch.halfWidth();
        this.postY = pitch.postCentreY();
        this.barZ = pitch.crossbarUndersideZ();
        this.cruiseShare = Math.sqrt(bp.aerobicPowerShare) * 0.95;
        BrainProfiles brains = p.brains;
        this.tunings = new BrainTuning[brains.profiles().size()];
        for (int k = 0; k < tunings.length; k++) {
            tunings[k] = new BrainTuning(brains.profiles().get(k), p, world.params().tickHz);
        }
        this.baseTuning = new BrainTuning(null, p, world.params().tickHz);
        double[] base = {p.shiftAttack, p.shiftDefendBacks, p.shiftDefendHalves, p.shiftDefendForwards, p.pushAttackM,
                p.dropDefendM, p.spreadCombination, p.spreadDribbling, p.spreadDefend, p.lateralPull, p.markWeight, 0,
                p.runStartChance};
        for (TeamPhase ph : TeamPhase.values()) {
            for (int k = 0; k < base.length; k++) {
                knobs[ph.ordinal()][k] = brains.knob(ph, k, base[k]);
            }
            extraChasers[ph.ordinal()] = (int) Math.round(knobs[ph.ordinal()][BrainProfiles.K_EXTRA_CHASERS]);
            runStartByPhase[ph.ordinal()] = world.params().perThink(knobs[ph.ordinal()][BrainProfiles.K_RUN_START]);
        }
        for (int t = 0; t < 2; t++) {
            teamKnobs[t] = knobs;
            teamChasers[t] = extraChasers;
        }
        this.phaseLimits = new TeamPhase.Limits(secondsToTicks(p.thirdHoldS), secondsToTicks(p.lostBallS),
                secondsToTicks(p.pressHoldS), secondsToTicks(p.pressGiveUpS), hl / 3, p.finalThirdHystM, p.pressDeepM);
        this.confirmTicks = secondsToTicks(p.possessionConfirmS);
        this.understandingWindowTicks = Math.max(1, secondsToTicks(p.understandingWindowS));
        this.understandingSpellTicks = secondsToTicks(p.understandingSpellS);
        this.understandingRng[0] = world.random().fork("ai:understanding:home");
        this.understandingRng[1] = world.random().fork("ai:understanding:away");
        this.recoverTicks = secondsToTicks(p.recoverS);
        this.oneTwoWindowTicks = secondsToTicks(p.oneTwoWindowS);
        this.steering = p.separationWeight > 0 || p.avoidWeight > 0;
        double rMax = 0;
        for (double r : bp.radiusByPosition) {
            rMax = Math.max(rMax, r);
        }
        this.maxRadius = rMax;
    }

    /** B-14 / B-17: the best leadership share among side {@code team}'s men on the field (0 with nobody). */
    double bestLeadership(int team) {
        double lead = 0;
        for (int i = 0; i < cached; i++) {
            if (side[i] == team && onField(i) && skill[i].leadership > lead) {
                lead = skill[i].leadership;
            }
        }
        return lead;
    }

    /** The shape knobs of side {@code team}'s current phase (S1-03). */
    double[] knobs(int team) {
        return teamKnobs[team][phases[team].phase];
    }

    /**
     * B-19 V8: the phase player i acts on (TeamPhase ordinal): the side's phase as the captain's relay brought it to
     * him; the side's own with the voice layer off.
     */
    int phaseOf(int i) {
        int sidePhase = phases[side[i]].phase;
        return voice == null ? sidePhase : voice.phaseOf(i, sidePhase);
    }

    /** B-19 V8: the shape knobs of the phase player i acts on. */
    double[] knobsOf(int i) {
        return teamKnobs[side[i]][phaseOf(i)];
    }

    /** TAC-03: the extra chasers of the phase player i acts on, with his side's tactic. */
    int chasersOf(int i) {
        return teamChasers[side[i]][phaseOf(i)];
    }

    /**
     * TAC66-05: side {@code team} is in its counter-attack window: its tactic orders the counter ({@code counterS},
     * the window {@link #COUNTER_WINDOW_S} x the knob), it won the ball in open play less than that ago and still has
     * it (an attacking phase). Always false for a side without the order.
     */
    boolean counterWindow(int team) {
        TacticKnobs tk = tactics[team].knobs();
        if (tk.neutral()) {
            return false;
        }
        double counter = tk.value(TacticKnobs.Knob.COUNTER_S);
        TeamPhaseComponent ph = phases[team];
        if (counter <= 0 || ph.wonSince < 0) {
            return false;
        }
        int phase = ph.phase;
        return (phase == TeamPhase.BUILD_UP.ordinal() || phase == TeamPhase.FINAL_THIRD.ordinal())
                && world.tickCount() - ph.wonSince < secondsToTicks(COUNTER_WINDOW_S * counter);
    }

    /** TAC66-05 (placeholder D30): seconds after winning the ball a counter-attacking side goes for goal, per unit. */
    static final double COUNTER_WINDOW_S = 8;

    /**
     * TAC66-06: the press zone's change to player i's chasers (0 for a side without a zone, so every other tactic
     * plays as before): with the ball (as he reads it) in the zone, {@link TacticKnobs#PRESS_ZONE_CHASERS} more;
     * short of it the tactic's own extra chasers of his phase hold back (the side waits until the ball comes up).
     */
    int pressZoneOf(int i) {
        TacticKnobs tk = tactics[side[i]].knobs();
        if (tk.pressFromM() <= 0) {
            return 0;
        }
        if (inPressZone(i)) {
            return TacticKnobs.PRESS_ZONE_CHASERS;
        }
        int ph = phaseOf(i);
        return extraChasers[ph] - teamChasers[side[i]][ph];
    }

    /** TAC66-06: the ball, as player i reads it, is in his side's press zone (false without a zone). */
    boolean inPressZone(int i) {
        TeamTacticsComponent tc = tactics[side[i]];
        return tc.knobs().inPressZone(tc.attackSign * perception[i].ballX, hl);
    }

    /** TAC-03: side {@code team}'s tactic in force (its orders' step included). */
    TacticKnobs tacticOf(int team) {
        return tactics[team].knobs();
    }

    /**
     * ERA-25: the line slot {@code slot} of side {@code team} plays in: its position's line, but the centre-half of a
     * side with the third back ({@link TacticKnobs#thirdBack()}) plays as a back. Exact for every other tactic.
     */
    com.rndmodgames.futtoboru.data.Position.Line lineOf(int team, int slot) {
        com.rndmodgames.futtoboru.match.ecs.body.Shape.Slot sl = tactics[team].slot(slot);
        com.rndmodgames.futtoboru.data.Position.Line line = sl.position().getLine();
        if (line == com.rndmodgames.futtoboru.data.Position.Line.HALF
                && Math.abs(sl.lateral()) < OffBallRole.CENTRE_LATERAL && tactics[team].knobs().thirdBack()) {
            return com.rndmodgames.futtoboru.data.Position.Line.BACK;
        }
        return line;
    }

    /**
     * TAC-03: rebuilds a side's phase knobs when its tactic in force changed (an order at a dead ball): the
     * {@code brains.json} knobs plus the tactic's phase deltas. A neutral tactic uses the shared arrays themselves.
     * No allocation (the side's own arrays are made once).
     */
    void syncTactics() {
        for (int t = 0; t < 2; t++) {
            TacticKnobs tk = tactics[t].knobs();
            if (tk == builtFor[t]) {
                continue;
            }
            builtFor[t] = tk;
            double drain = tk.neutral() ? 1 : Math.max(0.1, 1 + tk.value(TacticKnobs.Knob.FATIGUE_RATE));
            if (tk.interchange()) {
                drain *= 1 + p.brains.interchange().drainGain() * interchangeStrength(); // TAC66-26: more running
            }
            for (int i = 0; i < cached; i++) {
                if (side[i] == t) {
                    athlete[i].drainScale = drain; // TAC-03: effort, hustle and closing down tire the men
                }
            }
            if (tk.neutral()) {
                teamKnobs[t] = knobs;
                teamChasers[t] = extraChasers;
                continue;
            }
            for (int ph = 0; ph < knobs.length; ph++) {
                for (int k = 0; k < knobs[ph].length; k++) {
                    ownKnobs[t][ph][k] = knobs[ph][k] + tk.phaseDelta(ph, k);
                }
                ownChasers[t][ph] = (int) Math.round(ownKnobs[t][ph][BrainProfiles.K_EXTRA_CHASERS]);
            }
            teamKnobs[t] = ownKnobs[t];
            teamChasers[t] = ownChasers[t];
        }
    }

    /** Player j's resolved brain profile (S1-07): from {@link BrainComponent#profile}, set by {@link #profiles}. */
    BrainTuning tuning(int j) {
        int k = brain[j].profile;
        return k < 0 ? baseTuning : tunings[k];
    }

    /**
     * S1-07: each man's brain profile from the line of the shape slot he plays now and his club's style (again when he
     * changes slot); -1 (the engine defaults) off the field or when no profile serves him. Once per tick, no draws.
     */
    void profiles() {
        syncTactics();
        BrainProfiles brains = p.brains;
        for (int t = 0; t < 2; t++) {
            styleKey[t] = brains.styleIndex(tactics[t].brainStyle(), tactics[t].style.ordinal());
        }
        for (int i = 0; i < cached; i++) {
            TeamTacticsComponent tc = tactics[side[i]];
            int k = body[i].slot;
            int slot = k >= 0 && k < tc.slotOf.length ? tc.slotOf[k] : TeamTacticsComponent.NO_SLOT;
            brain[i].profile = slot == TeamTacticsComponent.NO_SLOT ? -1
                    : brains.indexOf(tc.slot(slot).position().getLine().ordinal(), styleKey[side[i]],
                            tc.style.ordinal());
        }
    }

    /** TAC-03: each side's brain style index this tick ({@link BrainProfiles#styleIndex}). */
    private final int[] styleKey = new int[2];

    /** B-06H IQ-07: player i's effective Football sense and band for this think, into {@link #senseEff}. */
    void sense(int i) {
        SkillComponent sk = skill[i];
        if (!p.sense) {
            senseEff = sk.sense;
            senseBand = 2;
            return;
        }
        senseEff = com.rndmodgames.futtoboru.match.ecs.ai.brain.Sense.effective(sk.sense, athlete[i].reserve,
                sk.condition, sk.concentration, p.senseConcentrationLoss);
        senseBand = com.rndmodgames.futtoboru.match.ecs.ai.brain.Sense.band(senseEff, p.senseLow, p.senseHigh);
    }

    /**
     * B-11 heading readiness: whether player j heads a dropping ball at (x, y) rather than bring it down: the season's
     * readiness ({@code RulesProfile#headingReadiness}) x {@link AiParams#headingReadinessScale} x his heading and his
     * courage, lower with a wet heavy ball, a little higher in either box; willing at {@link AiParams#headWillAt}.
     * Character, not a dice roll: the same man in the same spot always chooses the same.
     */
    boolean willHead(int j, double x, double y) {
        SkillComponent sk = skill[j];
        double u = world.params().rules.headingReadiness() * p.headingReadinessScale * (0.6 + 0.8 * sk.heading)
                * (0.7 + 0.6 * sk.courage) * (1 - p.wetHeadingLoss * ball.saturation);
        if (Math.abs(x) > hl - ap.penaltyAreaDepthM && Math.abs(y) < ap.penaltyAreaHalfWidthM) {
            u += p.headBoxBonus;
        }
        return u >= p.headWillAt;
    }

    /**
     * B-11: the height a cross or corner from a set piece comes in at, aimed at (tx, ty) by side {@code team}: header
     * height when a man of the side who heads ({@link #willHead}) is within 6 m of it, lower when none is.
     */
    double crossZ(int team, double tx, double ty) {
        if (!p.aerial) {
            return 1.7;
        }
        for (int j = 0; j < cached; j++) {
            if (side[j] == team && onField(j) && !athlete[j].isKeeper()
                    && AiGeometry.dist(body[j].x, body[j].y, tx, ty) < 6 && willHead(j, tx, ty)) {
                return p.crossHighZ;
            }
        }
        return p.crossLowZ;
    }

    long secondsToTicks(double s) {
        return Math.round(s * world.params().tickHz);
    }

    /**
     * B-06H exit hysteresis: the head start, in seconds of time-to-ball, that player j has in the ranking because he
     * is already going for the ball (ON_BALL until he plays it, or FIRST_DEFENDER). 0 with holds off.
     */
    double incumbentLead(int j) {
        int r = brain[j].role;
        if (r == Role.ON_BALL.ordinal()) {
            return kicked(j) ? 0 : tuning(j).onBallLead;
        }
        return r == Role.FIRST_DEFENDER.ordinal() ? tuning(j).firstLead : 0;
    }

    /** TAC66-23: per side, the tick the claim below was last judged on and its answer (derived, not hashed). */
    private final long[] claimTick = {-1, -1};
    private final boolean[] claimOn = new boolean[2];

    /** TAC66-23: true when player j plays his slot as the libero ({@code Shape.Duty#sweeps}). */
    boolean sweeper(int j) {
        TeamTacticsComponent tc = tactics[side[j]];
        com.rndmodgames.futtoboru.match.ecs.body.Shape.Anchors an = tc.anchors();
        if (an == null) {
            return false;
        }
        int s = tc.slotOf[body[j].slot];
        return s != TeamTacticsComponent.NO_SLOT && s > 0 && an.duty(s) != null && an.duty(s).sweeps();
    }

    /** TAC66-25: the season's overlap strength (brains.json {@code overlap} rows), read once. */
    private double overlapStrength = Double.NaN;
    /** TAC66-25: per side, the tick the overlap below was worked out for, and its overlapper, cover and carrier. */
    private final long[] overlapTick = {-1, -1};
    private final int[] overlapRunner = {-1, -1};
    private final int[] overlapCover = {-1, -1};
    private final int[] overlapCarrier = {-1, -1};

    /** TAC66-25: how fully a side plays the overlapping full back this season (0: before the first row, no pattern). */
    double overlapStrength() {
        if (Double.isNaN(overlapStrength)) {
            overlapStrength = p.brains.overlap().strength(world.params().rules.seasonStartYear());
        }
        return overlapStrength;
    }

    /** TAC66-25: side t's overlapping full back this tick (AI order), -1 when none is on. No draws. */
    int overlapRunner(int t) {
        overlap(t);
        return overlapRunner[t];
    }

    /** TAC66-25: the holding man who drops into side t's overlapper's space this tick, -1 when none. */
    int overlapCover(int t) {
        overlap(t);
        return overlapCover[t];
    }

    /** TAC66-25: the man on the ball the overlapper runs past this tick, -1 when none. */
    int overlapCarrier(int t) {
        overlap(t);
        return overlapCarrier[t];
    }

    /**
     * TAC66-25: works out side t's overlap once a tick. On when the season has a strength, the side plays a shape
     * with anchors, the ball is in play at the feet ({@link #MAN_ON_BALL_M}) of one of its halves or forwards in the
     * other half at least {@code wideM} from the middle, and a full back with the OVERLAP duty plays on that flank
     * (the nearest such). The cover is the holding centre half nearest the full back's spot, who slides across (a half
     * in midfield would leave a 4-2-4 with one), else the linking or screening half on that flank (not the carrier).
     * A side without the duty never has one, so it plays bit for bit as before.
     */
    private void overlap(int t) {
        long now = world.tickCount();
        if (overlapTick[t] == now) {
            return;
        }
        overlapTick[t] = now;
        overlapRunner[t] = -1;
        overlapCover[t] = -1;
        overlapCarrier[t] = -1;
        TeamTacticsComponent tc = tactics[t];
        com.rndmodgames.futtoboru.match.ecs.body.Shape.Anchors an = tc.anchors();
        if (an == null || overlapStrength() <= 0 || poss == null || poss.held || poss.lastTouchTeam != t
                || !play.inPlay()) {
            return;
        }
        int carrier = byIndex(poss.lastTouchIndex);
        if (carrier < 0 || side[carrier] != t || !onField(carrier) || athlete[carrier].isKeeper()
                || AiGeometry.dist(body[carrier].x, body[carrier].y, ball.x, ball.y) >= MAN_ON_BALL_M) {
            return;
        }
        int s = tc.attackSign;
        double cx = s * body[carrier].x;
        double cy = s * body[carrier].y;
        int cs = tc.slotOf[body[carrier].slot];
        com.rndmodgames.futtoboru.match.ecs.ai.brain.OverlapKnobs k = p.brains.overlap();
        if (cx <= 0 || Math.abs(cy) < k.wideM() || cs == TeamTacticsComponent.NO_SLOT
                || lineOf(t, cs) == com.rndmodgames.futtoboru.data.Position.Line.BACK
                || lineOf(t, cs) == com.rndmodgames.futtoboru.data.Position.Line.GOAL) {
            return;
        }
        int runner = -1;
        double best = Double.MAX_VALUE;
        for (int q = 0; q < cached; q++) {
            if (q == carrier || side[q] != t || !onField(q)) {
                continue;
            }
            int sq = tc.slotOf[body[q].slot];
            if (sq == TeamTacticsComponent.NO_SLOT || sq == 0 || an.duty(sq) == null || !an.duty(sq).overlaps()
                    || tc.slot(sq).lateral() * cy <= 0) {
                continue;
            }
            double d = AiGeometry.dist(body[q].x, body[q].y, body[carrier].x, body[carrier].y);
            if (d < best) {
                best = d;
                runner = q;
            }
        }
        if (runner < 0) {
            return;
        }
        com.rndmodgames.futtoboru.match.ecs.body.Shape.Slot rs = tc.slot(tc.slotOf[body[runner].slot]);
        int cover = -1;
        double bestCover = Double.MAX_VALUE;
        for (int q = 0; q < cached; q++) {
            if (q == carrier || q == runner || side[q] != t || !onField(q)) {
                continue;
            }
            int sq = tc.slotOf[body[q].slot];
            com.rndmodgames.futtoboru.match.ecs.body.Shape.Duty d = sq == TeamTacticsComponent.NO_SLOT || sq == 0
                    ? null : an.duty(sq);
            if (d == null) {
                continue;
            }
            com.rndmodgames.futtoboru.match.ecs.body.Shape.Slot sl = tc.slot(sq);
            double score;
            if (d == com.rndmodgames.futtoboru.match.ecs.body.Shape.Duty.LINK
                    || d == com.rndmodgames.futtoboru.match.ecs.body.Shape.Duty.SCREEN) {
                if (sl.lateral() * rs.lateral() < 0) {
                    continue; // a half on the other flank stays
                }
                score = COVER_HALF_PENALTY;
            } else if (d == com.rndmodgames.futtoboru.match.ecs.body.Shape.Duty.HOLD) {
                score = 0;
            } else {
                continue;
            }
            score += AiGeometry.dist(sl.depth() * hl, sl.lateral() * hw, rs.depth() * hl, rs.lateral() * hw);
            if (score < bestCover) {
                bestCover = score;
                cover = q;
            }
        }
        overlapRunner[t] = runner;
        overlapCover[t] = cover;
        overlapCarrier[t] = carrier;
    }

    /** TAC66-25 (placeholder D30): a half covers the overlapper only when no holding centre half can. */
    static final double COVER_HALF_PENALTY = 100;

    /** TAC66-26: places on a sheet. */
    private static final int INTER_SLOTS = 11;
    /** TAC66-26: the season's interchange strength (brains.json {@code interchange} rows), read once. */
    private double interchangeStrength = Double.NaN;
    /** TAC66-26: per side, the tick the places below were worked out for. */
    private final long[] interTick = {-1, -1};
    /** TAC66-26: per side, the shape the places are for (a change of shape starts them afresh). */
    private final com.rndmodgames.futtoboru.match.ecs.body.Shape[] interShape = new com.rndmodgames.futtoboru.match.ecs.body.Shape[2];
    /** TAC66-26: [side][own shape slot] the shape slot its man plays now (swaps for good permute it). */
    private final int[][] interPlays = new int[2][INTER_SLOTS];
    /** TAC66-26: [side][shape slot] the AI player covering that empty place, -1 none, and since when. */
    private final int[][] interCover = new int[2][INTER_SLOTS];
    private final long[][] interCoverSince = new long[2][INTER_SLOTS];
    /** TAC66-26: [side][shape slot] while it is covered, the coverer's place the man who left plays meanwhile. */
    private final int[][] interAwayTo = new int[2][INTER_SLOTS];
    /** TAC66-26: per side, whether the places are in use (to put everything back once the order goes). */
    private final boolean[] interOn = new boolean[2];
    /** TAC66-26: places a man has taken over (covers begun) and swaps for good, both sides, for the report and tests. */
    long interCovers, interSwaps;

    /** TAC66-26: how fully a side can play fluid interchange this season (0: before the first row, nothing). */
    double interchangeStrength() {
        if (Double.isNaN(interchangeStrength)) {
            interchangeStrength = p.brains.interchange().strength(world.params().rules.seasonStartYear());
        }
        return interchangeStrength;
    }

    /**
     * TAC66-26: the shape slot player i (own shape slot {@code own}) plays now: the empty place he covers, else the
     * place he swapped into for good, else his own. {@code own} itself for every side without the interchange setting
     * (or before the season's first row), so they play bit for bit as before. No draws.
     */
    int interchangeSlot(int i, int own) {
        int t = side[i];
        interchange(t);
        if (!interOn[t] || own < 0 || own >= INTER_SLOTS) {
            return own;
        }
        return interchangeSlotNow(t, i, own);
    }

    /**
     * TAC66-26: works out side t's places once a tick. A man further than {@code leaveM} from the spot of the place he
     * plays has left it; the nearest team-mate of the same line or the line in front (so a back's place is never left
     * to a back's further gap), not himself away nor covering, within {@code zoneM} x strength of that spot, covers it.
     * The cover ends when the man comes back within {@code returnM}, or the coverer is gone; after {@code swapS} of
     * cover the two swap places for good. A man in another's place passes less truly
     * ({@link AthleteComponent#interchangeNoise}). Off for a side without the setting: nothing is touched.
     */
    private void interchange(int t) {
        long now = world.tickCount();
        if (interTick[t] == now) {
            return;
        }
        interTick[t] = now;
        TeamTacticsComponent tc = tactics[t];
        boolean on = tc.knobs().interchange() && interchangeStrength() > 0;
        if (!on) {
            if (interOn[t]) {
                interOn[t] = false; // the order went: every man back to his own place
                for (int q = 0; q < cached; q++) {
                    if (side[q] == t) {
                        athlete[q].interchangeNoise = 0;
                    }
                }
            }
            return;
        }
        int n = Math.min(tc.size, INTER_SLOTS);
        if (!interOn[t] || interShape[t] != tc.shape) {
            interOn[t] = true;
            interShape[t] = tc.shape;
            for (int s = 0; s < INTER_SLOTS; s++) {
                interPlays[t][s] = s;
                interCover[t][s] = -1;
                interAwayTo[t][s] = -1;
            }
        }
        com.rndmodgames.futtoboru.match.ecs.ai.brain.InterchangeKnobs k = p.brains.interchange();
        double strength = interchangeStrength();
        // who plays each place now (the AI player whose own place maps to it), -1 nobody on the field
        int[] holder = interHolder;
        java.util.Arrays.fill(holder, -1);
        for (int q = 0; q < cached; q++) {
            if (side[q] != t || !onField(q) || athlete[q].isKeeper()) {
                continue;
            }
            int own = tc.slotOf[body[q].slot];
            if (own == TeamTacticsComponent.NO_SLOT || own >= n || tc.keeperSlot(own)) {
                continue;
            }
            holder[interPlays[t][own]] = q;
        }
        for (int s = 1; s < n; s++) {
            if (tc.keeperSlot(s)) {
                continue;
            }
            int away = holder[s];
            int cover = interCover[t][s];
            if (cover >= 0 && (cover >= cached || side[cover] != t || !onField(cover) || away < 0)) {
                interCover[t][s] = cover = -1; // the coverer or the man gone: the place is no one's cover
            }
            if (away < 0 || cover < 0 && covering(t, away)) {
                continue; // nobody, or a coverer's own place: no chain of covers
            }
            // the spot of place s: its coverer's anchor while covered (he plays it), else the man's own
            double d = placeDist(away, cover >= 0 ? cover : away);
            if (cover >= 0) {
                if (d <= k.returnM()) {
                    interCover[t][s] = -1; // he is back: the coverer goes home
                } else if (now - interCoverSince[t][s] >= secondsToTicks(k.swapS())
                        && placeDist(away, away) <= k.returnM()) {
                    // a swap for good once the man who left has settled in the coverer's place: the coverer plays
                    // this place, the man who left the coverer's (a man still off chasing or carrying keeps the cover)
                    int coverOwn = tc.slotOf[body[cover].slot];
                    int awayOwn = tc.slotOf[body[away].slot];
                    if (coverOwn != TeamTacticsComponent.NO_SLOT && awayOwn != TeamTacticsComponent.NO_SLOT) {
                        int was = interPlays[t][coverOwn];
                        interPlays[t][coverOwn] = s;
                        interPlays[t][awayOwn] = was;
                        holder[s] = cover;
                        holder[was] = away;
                        interSwaps++;
                    }
                    interCover[t][s] = -1;
                }
                continue;
            }
            if (d <= k.leaveM() || onBall(away)) {
                continue; // at his place, or carrying it: the cover starts once he lets the ball go
            }
            // the team-mate whose place he has run into (inside the zone) steps across into his: a rotation
            int best = -1;
            int bestPlays = -1;
            double bestD = k.zoneM() * strength;
            for (int q = 0; q < cached; q++) {
                if (q == away || side[q] != t || !onField(q) || athlete[q].isKeeper()) {
                    continue;
                }
                int own = tc.slotOf[body[q].slot];
                if (own == TeamTacticsComponent.NO_SLOT || own >= n || tc.keeperSlot(own)) {
                    continue;
                }
                int plays = interPlays[t][own];
                if (plays == s || covering(t, q) || interCover[t][plays] >= 0 || awayTaken(t, plays)) {
                    continue; // a man already covering, or a man whose own place is covered (away himself)
                }
                int gapLine = lineOf(t, s).ordinal();
                int hisLine = lineOf(t, plays).ordinal();
                if (hisLine != gapLine && hisLine != gapLine + 1) {
                    continue; // only his own line or the line in front drops into a place: no back up to the front
                }
                double dq = placeDist(away, q);
                if (dq < bestD && placeDist(q, q) <= k.leaveM()) {
                    bestD = dq; // the roamer is in his zone and he is at his place, so free to step across
                    best = q;
                    bestPlays = plays;
                }
            }
            if (best >= 0) {
                interCover[t][s] = best;
                interAwayTo[t][s] = bestPlays;
                interCoverSince[t][s] = now;
                interCovers++;
            }
        }
        // the cost in understanding: a man in another's place passes less truly
        TeamUnderstanding u = tc.understanding();
        for (int q = 0; q < cached; q++) {
            if (side[q] != t) {
                continue;
            }
            int own = q < cached && onField(q) && !athlete[q].isKeeper() ? tc.slotOf[body[q].slot] : -1;
            int plays = own < 0 || own >= n ? own : interchangeSlotNow(t, q, own);
            if (own < 0 || plays == own) {
                athlete[q].interchangeNoise = 0;
                continue;
            }
            int mate = sheetSlotOf(tc, plays);
            double know = 0.5 * (u.pair(body[q].slot, mate < 0 ? body[q].slot : mate) + u.kickOff());
            athlete[q].interchangeNoise = k.cohesionCost() * Math.max(0, 1 - know);
        }
    }

    /** TAC66-26: scratch, who plays each place this tick. */
    private final int[] interHolder = new int[INTER_SLOTS];

    /**
     * TAC66-26: the own shape slot of the man who plays shape slot s of side t for good (after the swaps), so marking
     * duties follow the place, not the man who left it; s itself for a side without the interchange. Covers are left
     * out (they are short spells; the duties would churn). No draws.
     */
    int interchangeOwnOf(int t, int s) {
        if (!interOn[t] || s < 0 || s >= INTER_SLOTS) {
            return s;
        }
        for (int o = 0; o < INTER_SLOTS; o++) {
            if (interPlays[t][o] == s) {
                return o;
            }
        }
        return s;
    }

    /** TAC66-26: a hash of side t's swaps for good (0 without the interchange), for the marking duties' key. */
    long interchangeKey(int t) {
        if (!interOn[t]) {
            return 0;
        }
        long k = 1;
        for (int o = 0; o < INTER_SLOTS; o++) {
            k = k * 31 + interPlays[t][o];
        }
        return k;
    }

    /** TAC66-26: whether AI player q covers an empty place of side t. */
    private boolean covering(int t, int q) {
        for (int s = 0; s < INTER_SLOTS; s++) {
            if (interCover[t][s] == q) {
                return true;
            }
        }
        return false;
    }

    /** TAC66-26: {@link #interchangeSlot} without working the side out again. */
    private int interchangeSlotNow(int t, int q, int own) {
        for (int s = 0; s < INTER_SLOTS; s++) {
            if (interCover[t][s] == q) {
                return s;
            }
        }
        int plays = interPlays[t][own];
        return interCover[t][plays] >= 0 ? interAwayTo[t][plays] : plays; // he left: the coverer's place meanwhile
    }

    /** TAC66-26: whether place p of side t is taken meanwhile by a man who left his own (another cover's). */
    private boolean awayTaken(int t, int p) {
        for (int s = 0; s < INTER_SLOTS; s++) {
            if (interCover[t][s] >= 0 && interAwayTo[t][s] == p) {
                return true;
            }
        }
        return false;
    }

    /** TAC66-26: the sheet slot whose man's own shape place is {@code s}, -1 none. */
    private static int sheetSlotOf(TeamTacticsComponent tc, int s) {
        for (int k = 0; k < tc.slotOf.length; k++) {
            if (tc.slotOf[k] == s) {
                return k;
            }
        }
        return -1;
    }

    /** TAC66-26: whether AI player q has the ball at his feet (he touched it last, within {@link #MAN_ON_BALL_M}). */
    private boolean onBall(int q) {
        return poss != null && poss.lastTouchIndex == index[q]
                && AiGeometry.dist(body[q].x, body[q].y, ball.x, ball.y) < MAN_ON_BALL_M;
    }

    /**
     * TAC66-26: how far man q stands from the place man r plays, read as r's last shape anchor ({@link #placeX},
     * {@link #placeY}, written by {@link OffBallRole#anchor} with r's own knobs, duty, line and the ball); 0 before r's
     * first anchor (he is taken as at his place).
     */
    private double placeDist(int q, int r) {
        double x = placeX[r];
        return Double.isNaN(x) ? 0 : AiGeometry.dist(body[q].x, body[q].y, x, placeY[r]);
    }

    /** TAC66-24: the season's man-marking strength (brains.json {@code manMarking} rows), read once. */
    private double markStrength = Double.NaN;

    /** TAC66-24: how wholly a MARK slot plays man for man this season (0: the TAC65-06 stopper). */
    double markStrength() {
        if (Double.isNaN(markStrength)) {
            markStrength = p.brains.sweeper().markStrength(world.params().rules.seasonStartYear());
        }
        return markStrength;
    }

    /** TAC66-24: true when player j plays a MARK slot ({@code Shape.Duty#marksTight}: stopper, the bolt's markers). */
    boolean markSlot(int j) {
        TeamTacticsComponent tc = tactics[side[j]];
        com.rndmodgames.futtoboru.match.ecs.body.Shape.Anchors an = tc.anchors();
        if (an == null) {
            return false;
        }
        int s = tc.slotOf[body[j].slot];
        return s != TeamTacticsComponent.NO_SLOT && s > 0 && an.duty(s) != null && an.duty(s).marksTight();
    }

    /**
     * TAC66-24: the strength with which player j marks his man this tick: the season's {@link #markStrength()} when he
     * plays a MARK slot and has a duty man on the field, else 0 (he plays his zone as before). No draws.
     */
    double manMarking(int j) {
        double s = markStrength();
        if (s <= 0 || j >= duty.length || duty[j] < 0 || !onField(duty[j]) || !markSlot(j)) {
            return 0;
        }
        return s;
    }

    /**
     * TAC66-24: true when the man player j marks has the ball at his feet (he touched it last and it is within
     * {@link #MAN_ON_BALL_M} of him): the marker closes him down. No draws.
     */
    boolean manOnBall(int j) {
        int m = j < duty.length ? duty[j] : -1;
        return m >= 0 && poss.lastTouchIndex == index[m]
                && AiGeometry.dist(body[m].x, body[m].y, ball.x, ball.y) < MAN_ON_BALL_M;
    }

    /** TAC66-24 (placeholder D30): the ball is at a man's feet within this many metres of him. */
    static final double MAN_ON_BALL_M = 3.0;

    /** TAC66-24: true when the ball is within {@link #MAN_NEAR_BALL_M} of the man player j marks (he may help). */
    boolean manNearBall(int j) {
        int m = j < duty.length ? duty[j] : -1;
        return m >= 0 && AiGeometry.dist(body[m].x, body[m].y, ball.x, ball.y) < MAN_NEAR_BALL_M;
    }

    /** TAC66-24 (placeholder D30): a man-marker is a second man to the ball only this near his own man. */
    static final double MAN_NEAR_BALL_M = 12.0;

    /**
     * TAC66-23: the libero's head start, in seconds of time-to-ball, in his side's ranking: {@code sweeperClaimS}
     * (brains.json) while the ball is the other side's or loose from it, not in a keeper's hands, in his half and
     * behind his side's back line now or within {@code sweeperClaimLeadS} at its speed (a through ball into the space
     * behind); else 0, and 0 for every man who is not a libero. Judged once per side and tick on the true ball (the
     * same answer for every team-mate's ranking). No draws.
     */
    double sweeperClaim(int j) {
        com.rndmodgames.futtoboru.match.ecs.ai.brain.SweeperKnobs k = p.brains.sweeper();
        if (k.claimS() <= 0 || !sweeper(j)) {
            return 0;
        }
        int t = side[j];
        long now = world.tickCount();
        if (claimTick[t] != now) {
            claimTick[t] = now;
            claimOn[t] = claimNow(t, j, k);
        }
        return claimOn[t] ? k.claimS() : 0;
    }

    private boolean claimNow(int t, int libero, com.rndmodgames.futtoboru.match.ecs.ai.brain.SweeperKnobs k) {
        if (poss.held || poss.lastTouchTeam == t || !play.inPlay()) {
            return false;
        }
        TeamTacticsComponent tc = tactics[t];
        int s = tc.attackSign;
        double bx = s * ball.x;
        double lead = s * (ball.x + ball.vx * k.claimLeadS());
        if (Math.min(bx, lead) >= 0) {
            return false; // not in his half
        }
        double line = Double.POSITIVE_INFINITY;
        for (int q = 0; q < cached; q++) {
            if (q == libero || side[q] != t || !onField(q) || athlete[q].isKeeper()) {
                continue;
            }
            int sq = tc.slotOf[body[q].slot];
            if (sq != TeamTacticsComponent.NO_SLOT && lineOf(t, sq) == com.rndmodgames.futtoboru.data.Position.Line.BACK) {
                line = Math.min(line, s * body[q].x);
            }
        }
        return line != Double.POSITIVE_INFINITY && Math.min(bx, lead) < line;
    }

    /** Player j has played the ball since his current role began. */
    boolean kicked(int j) {
        return poss.lastTouchIndex == index[j] && poss.lastTouchTick >= brain[j].roleSince;
    }

    // ---- housekeeping ------------------------------------------------------------------------------------------------

    /** New injuries: off -> leaves the shape; passenger -> to the wing. */
    void injuries() {
        for (int i = 0; i < cached; i++) {
            InjuryComponent inj = injury[i];
            if (inj == null || inj.state < InjuryComponent.PASSENGER) {
                continue;
            }
            TeamTacticsComponent tc = tactics[side[i]];
            int k = body[i].slot;
            if (inj.isOff()) {
                if ((tc.offMask & (1 << k)) == 0) {
                    tc.goneOff(k, tc.keeperSlot(tc.slotOf[k]) ? bestHandler(side[i], i) : -1);
                    move[i].stop();
                    act[i].cancel();
                    syncKeepers(side[i]);
                }
            } else if ((tc.passengerMask & (1 << k)) == 0) {
                tc.passenger(k);
            }
        }
    }

    /**
     * The holder of the keeper slot is the goalkeeper and may handle (within the season's law); nobody else is. An
     * outfielder who takes over from a keeper gone off thus keeps goal with his hands (E-16b).
     */
    void syncKeepers(int team) {
        TeamTacticsComponent tc = tactics[team];
        if (tc == null) {
            return;
        }
        for (int k = 0; k < 11; k++) {
            int j = member[team][k];
            if (j >= 0) {
                athlete[j].setKeeper(tc.keeperSlot(tc.slotOf[k]));
            }
        }
    }

    private int bestHandler(int team, int except) {
        int best = -1;
        double h = -1;
        for (int k = 0; k < 11; k++) {
            int j = member[team][k];
            if (j < 0 || j == except || injury[j] != null && injury[j].isOff()) {
                continue;
            }
            if (skill[j].handling > h) {
                h = skill[j].handling;
                best = k;
            }
        }
        return best;
    }

    // ---- moving ------------------------------------------------------------------------------------------------------

    /**
     * Move toward (x, y) at up to {@code speed}, slowing on arrival; round a man lying in the way (E-21-PUSH); B-07:
     * steered off team-mates close by and round a man standing on his path ({@link #steer}).
     */
    void go(int i, double x, double y, double speed) {
        BodyComponent b = body[i];
        double d = AiGeometry.dist(b.x, b.y, x, y);
        if (d < 0.3) {
            move[i].set(0, 0);
            return;
        }
        double s = Math.min(speed, 0.4 + 1.5 * d);
        if (lyingCount > 0 && steerRound(i, x, y, d, s)) {
            return;
        }
        if (steering && steer(i, x, y, d, s)) {
            return;
        }
        move[i].toward(b.x, b.y, x, y, s);
    }

    /**
     * B-07 (FUT-03, option A): a small steering combiner before the move command. The wanted heading (unit, toward
     * the target) plus separation from each team-mate closer than {@link AiParams#separationM} (away from him,
     * stronger as they close, {@link AiParams#separationWeight}) plus a sidestep from the nearest man standing on the
     * straight path within {@link AiParams#avoidLookM} and short of the target (team-mate or opponent; the man at the
     * target itself is never avoided), {@link AiParams#avoidWeight}. Only off the ball: a target within
     * {@link AiParams#steerFromBallM} of the ball (going for it, pressing, the man on it) runs straight. The sum is renormalised
     * and played at the same pace: the main target keeps priority. True bodies (a reflex, as {@link #steerRound}); no
     * draws, no allocation. True if it changed his heading.
     */
    private boolean steer(int i, double x, double y, double d, double speed) {
        BodyComponent b = body[i];
        double ux = (x - b.x) / d;
        double uy = (y - b.y) / d;
        double sx = 0;
        double sy = 0;
        double sepM = p.separationM;
        double sep2 = sepM * sepM;
        double look = Math.min(d, p.avoidLookM);
        double bestT = AiGeometry.INF;
        double bestCross = 0;
        double bestClear = 0;
        int team = side[i];
        // only off the ball: going for the ball or the man on it, the contest is the point (the 1888 scrimmage)
        double bdx = x - ball.x;
        double bdy = y - ball.y;
        if (bdx * bdx + bdy * bdy <= p.steerFromBallM * p.steerFromBallM) {
            return false;
        }
        // beyond this nobody can be separated from or stepped round (|t| <= look and |cross| < clear)
        double reach = Math.max(sepM, look + b.radius + maxRadius + p.avoidClearM);
        double reach2 = reach * reach;
        for (int j = 0; j < cached; j++) {
            BodyComponent o = body[j];
            double rx = o.x - b.x;
            double ry = o.y - b.y;
            double r2 = rx * rx + ry * ry;
            if (r2 > reach2 || j == i || o.onGround() || injury[j] != null && injury[j].isOff()) {
                continue; // far, himself, lying down (steerRound's) or gone off
            }
            if (side[j] == team && r2 < sep2 && r2 > 1e-12) {
                double r = Math.sqrt(r2);
                double w = (1 - r / sepM) / r; // unit away from him, times the closeness
                sx -= rx * w;
                sy -= ry * w;
            }
            double t = rx * ux + ry * uy;
            if (t <= 0 || t > look || t >= bestT) {
                continue;
            }
            double clear = b.radius + o.radius + p.avoidClearM;
            if (t > d - clear) {
                continue; // he stands at the target: the man he goes for
            }
            double cross = ux * ry - uy * rx; // > 0: he stands to the left of the line
            if (cross >= clear || cross <= -clear) {
                continue;
            }
            bestT = t;
            bestCross = cross;
            bestClear = clear;
        }
        double vx = ux + p.separationWeight * sx;
        double vy = uy + p.separationWeight * sy;
        if (bestT < AiGeometry.INF) {
            double side = bestCross > 0 ? -1 : 1; // step to the side away from him: left normal is (-uy, ux)
            double w = p.avoidWeight * (1 - bestT / (look + 1e-9)) * (1 - Math.abs(bestCross) / bestClear);
            vx += -side * uy * w;
            vy += side * ux * w;
        } else if (sx == 0 && sy == 0) {
            return false;
        }
        double n = Math.sqrt(vx * vx + vy * vy);
        if (n < 1e-6 || vx * ux + vy * uy <= 0) {
            return false; // never steered backwards off his target: keep the straight line
        }
        move[i].toward(b.x, b.y, b.x + vx / n * d, b.y + vy / n * d, speed);
        return true;
    }

    /** The men on the ground this tick (knocked down, or injured off and not yet helped off). */
    void gatherLying() {
        lyingCount = 0;
        for (int j = 0; j < cached; j++) {
            if (body[j].onGround() || injury[j] != null && injury[j].liesOnField()) {
                lying[lyingCount++] = j;
            }
        }
    }

    /**
     * E-21-PUSH: if a man lies on the ground on i's straight line to (x, y), within the look-ahead and closer than the
     * target, i runs for a point beside him instead (the side he is already on; right when dead ahead). True if steered.
     */
    private boolean steerRound(int i, double x, double y, double d, double speed) {
        BodyComponent b = body[i];
        double ux = (x - b.x) / d;
        double uy = (y - b.y) / d;
        double reach = Math.min(d, bp.avoidLyingLookaheadM);
        int best = -1;
        double bestT = AiGeometry.INF;
        double bestCross = 0;
        double bestClear = 0;
        for (int k = 0; k < lyingCount; k++) {
            int j = lying[k];
            if (j == i) {
                continue;
            }
            BodyComponent o = body[j];
            double rx = o.x - b.x;
            double ry = o.y - b.y;
            double t = rx * ux + ry * uy;
            if (t <= 0 || t > reach || t >= bestT) {
                continue;
            }
            double cross = ux * ry - uy * rx; // > 0: he lies to the left of the line
            double clear = b.radius + o.radius + bp.avoidLyingMarginM;
            if (cross >= clear || cross <= -clear) {
                continue;
            }
            best = j;
            bestT = t;
            bestCross = cross;
            bestClear = clear;
        }
        if (best < 0) {
            return false;
        }
        double side = bestCross > 0 ? -1 : 1; // pass on the side away from him: left normal is (-uy, ux)
        BodyComponent o = body[best];
        move[i].toward(b.x, b.y, o.x - side * uy * bestClear, o.y + side * ux * bestClear, speed);
        return true;
    }

    double sprint(int i) {
        AthleteComponent a = athlete[i];
        return a.stamina < 0.2 ? 0.8 * a.topSpeed : a.topSpeed;
    }

    /** Cruising pace: falls as the match reserve empties; B-14: a determined man keeps more of it. */
    double cruise(int i) {
        AthleteComponent a = athlete[i];
        double loss = 0.25 * (1 - a.reserve) * (1 - p.determinationPaceGain * (skill[i].determination - 0.5));
        TacticKnobs tk = tactics[side[i]].knobs();
        if (!tk.neutral()) {
            // TAC-03 effort: "all out" runs nearer the top pace off the ball, "easy" saves the legs
            double spend = tk.value(TacticKnobs.Knob.RESERVE_SPEND);
            return Math.min(a.topSpeed, a.topSpeed * cruiseShare * (1 - loss) * (1 + EFFORT_PACE * spend));
        }
        return a.topSpeed * cruiseShare * (1 - loss);
    }

    // ---- small helpers -----------------------------------------------------------------------------------------------

    boolean onField(int j) {
        return injury[j] == null || !injury[j].isOff();
    }

    int byIndex(int creationIndex) {
        for (int j = 0; j < cached; j++) {
            if (index[j] == creationIndex) {
                return j;
            }
        }
        return -1;
    }

    double clampX(double x) {
        return AiGeometry.clamp(x, -hl + 1, hl - 1);
    }

    double clampY(double y) {
        return AiGeometry.clamp(y, -hw + 1, hw - 1);
    }

    /** Where a clearance may land: in play, {@code clearLandMarginM} short of the goal line it is kicked toward. */
    double clearX(double x, int s) {
        double far = hl - p.clearLandMarginM;
        return s > 0 ? AiGeometry.clamp(x, -hl + 1, far) : AiGeometry.clamp(x, -far, hl - 1);
    }

    // ---- cache -------------------------------------------------------------------------------------------------------

    /** A-09: the components come from the perceivers' shared roster slice; only the AI's own state is built here. */
    void cache(MatchRoster.Slice players, ImmutableArray<Entity> teams) {
        int n = players.refresh();
        body = players.body;
        athlete = players.athlete;
        injury = players.injury;
        move = players.move;
        act = players.action;
        skill = players.skill;
        perception = players.perception;
        brain = new BrainComponent[n];
        whims = new RandomSource[n];
        btRng = new RandomSource[n];
        rankSeed = new long[n];
        judgedSnapshot = new long[n];
        java.util.Arrays.fill(judgedSnapshot, -1);
        believesOffside = new boolean[n];
        runUntil = new long[n];
        placeX = new double[n];
        placeY = new double[n];
        java.util.Arrays.fill(placeX, Double.NaN);
        for (int t = 0; t < 2; t++) { // TAC66-26: covers name AI players, whose order may change; swaps stay
            java.util.Arrays.fill(interCover[t], -1);
        }
        index = new int[n];
        lying = new int[n];
        lyingCount = 0;
        side = new int[n];
        for (int t = 0; t < 2; t++) {
            java.util.Arrays.fill(member[t], -1);
            tactics[t] = null;
            phases[t] = null;
        }
        for (int t = 0; t < teams.size(); t++) {
            TeamTacticsComponent tc = tacticsMap.get(teams.get(t));
            tactics[tc.team.ordinal()] = tc;
            TeamPhaseComponent ph = phaseMap.get(teams.get(t));
            phases[tc.team.ordinal()] = ph != null ? ph : new TeamPhaseComponent(tc.team.ordinal());
        }
        for (int i = 0; i < n; i++) {
            BrainComponent br = players.brain[i];
            brain[i] = br != null ? br : new BrainComponent();
            index[i] = players.index[i];
            side[i] = body[i].team.ordinal();
            whims[i] = world.random().fork("ai:decision:" + index[i]);
            btRng[i] = world.random().fork("ai:bt:" + index[i]);
            rankSeed[i] = world.random().fork("ai:rank:" + index[i]).getSeed();
            if (athlete[i] == null || move[i] == null || act[i] == null) {
                throw new IllegalStateException("an AI player needs athlete, move and action components");
            }
            int k = body[i].slot;
            if (k >= 0 && k < 11) {
                member[side[i]][k] = i;
            }
        }
        builtFor[0] = null;
        builtFor[1] = null;
        cached = n;
        cachedTeams = teams.size();
        syncKeepers(0);
        syncKeepers(1);
    }
}
