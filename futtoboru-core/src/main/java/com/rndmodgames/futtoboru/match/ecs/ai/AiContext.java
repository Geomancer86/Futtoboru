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
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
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

    private final ComponentMapper<BodyComponent> bodyMap = ComponentMapper.getFor(BodyComponent.class);
    private final ComponentMapper<AthleteComponent> athleteMap = ComponentMapper.getFor(AthleteComponent.class);
    private final ComponentMapper<InjuryComponent> injuryMap = ComponentMapper.getFor(InjuryComponent.class);
    private final ComponentMapper<MoveCommand> moveMap = ComponentMapper.getFor(MoveCommand.class);
    private final ComponentMapper<ActionCommand> actMap = ComponentMapper.getFor(ActionCommand.class);
    private final ComponentMapper<SkillComponent> skillMap = ComponentMapper.getFor(SkillComponent.class);
    private final ComponentMapper<PerceptionComponent> perceptionMap = ComponentMapper.getFor(PerceptionComponent.class);
    private final ComponentMapper<IdentityComponent> idMap = ComponentMapper.getFor(IdentityComponent.class);
    private final ComponentMapper<TeamTacticsComponent> tacticsMap = ComponentMapper.getFor(TeamTacticsComponent.class);
    private final ComponentMapper<BrainComponent> brainMap = ComponentMapper.getFor(BrainComponent.class);
    private final ComponentMapper<TeamPhaseComponent> phaseMap = ComponentMapper.getFor(TeamPhaseComponent.class);

    final MatchWorld world;
    final AiParams p;
    final ActionParams ap;
    final BodyParams bp;
    final PitchGeometry pitch;
    /** E-19d: the tick counts and per-think chance at this match's tick rate (tuned at 30 Hz, 10 Hz AI). */
    final int armTicks, keeperHoldTicks;
    final double hl, hw, postY;
    final double cruiseShare;
    /** B-06H stage 1: phase thresholds, confirm and recover time. */
    final TeamPhase.Limits phaseLimits;
    final long confirmTicks, recoverTicks;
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
    /** The offside snapshot tick each player last judged himself on, and what he concluded (E-16b). */
    long[] judgedSnapshot = new long[0];
    boolean[] believesOffside = new boolean[0];
    /** A forward's run beyond the line lasts until this tick. */
    long[] runUntil = new long[0];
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
        this.phaseLimits = new TeamPhase.Limits(secondsToTicks(p.thirdHoldS), secondsToTicks(p.lostBallS),
                secondsToTicks(p.pressHoldS), secondsToTicks(p.pressGiveUpS), hl / 3, p.finalThirdHystM, p.pressDeepM);
        this.confirmTicks = secondsToTicks(p.possessionConfirmS);
        this.recoverTicks = secondsToTicks(p.recoverS);
    }

    /** The shape knobs of side {@code team}'s current phase (S1-03). */
    double[] knobs(int team) {
        return knobs[phases[team].phase];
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
        BrainProfiles brains = p.brains;
        for (int i = 0; i < cached; i++) {
            TeamTacticsComponent tc = tactics[side[i]];
            int k = body[i].slot;
            int slot = k >= 0 && k < tc.slotOf.length ? tc.slotOf[k] : TeamTacticsComponent.NO_SLOT;
            brain[i].profile = slot == TeamTacticsComponent.NO_SLOT ? -1
                    : brains.indexOf(tc.shape.slot(slot).position().getLine().ordinal(), tc.style.ordinal());
        }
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
                    tc.goneOff(k, tc.slotOf[k] == 0 ? bestHandler(side[i], i) : -1);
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
                athlete[j].setKeeper(tc.slotOf[k] == 0);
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

    /** Move toward (x, y) at up to {@code speed}, slowing on arrival; round a man lying in the way (E-21-PUSH). */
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
        move[i].toward(b.x, b.y, x, y, s);
    }

    /** The men on the ground this tick (knocked down, or injured off and not yet helped off). */
    void gatherLying() {
        lyingCount = 0;
        for (int j = 0; j < cached; j++) {
            if (body[j].isDown() || injury[j] != null && injury[j].liesOnField()) {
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

    double cruise(int i) {
        AthleteComponent a = athlete[i];
        return a.topSpeed * cruiseShare * (0.75 + 0.25 * a.reserve);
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

    void cache(ImmutableArray<Entity> players, ImmutableArray<Entity> teams) {
        int n = players.size();
        body = new BodyComponent[n];
        athlete = new AthleteComponent[n];
        injury = new InjuryComponent[n];
        move = new MoveCommand[n];
        act = new ActionCommand[n];
        skill = new SkillComponent[n];
        perception = new PerceptionComponent[n];
        brain = new BrainComponent[n];
        whims = new RandomSource[n];
        judgedSnapshot = new long[n];
        java.util.Arrays.fill(judgedSnapshot, -1);
        believesOffside = new boolean[n];
        runUntil = new long[n];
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
            Entity e = players.get(i);
            body[i] = bodyMap.get(e);
            athlete[i] = athleteMap.get(e);
            injury[i] = injuryMap.get(e);
            move[i] = moveMap.get(e);
            act[i] = actMap.get(e);
            SkillComponent s = skillMap.get(e);
            skill[i] = s != null ? s : SkillComponent.AVERAGE;
            perception[i] = perceptionMap.get(e);
            BrainComponent br = brainMap.get(e);
            brain[i] = br != null ? br : new BrainComponent();
            IdentityComponent id = idMap.get(e);
            index[i] = id == null ? i : id.index;
            side[i] = body[i].team.ordinal();
            whims[i] = world.random().fork("ai:decision:" + index[i]);
            if (athlete[i] == null || move[i] == null || act[i] == null) {
                throw new IllegalStateException("an AI player needs athlete, move and action components");
            }
            int k = body[i].slot;
            if (k >= 0 && k < 11) {
                member[side[i]][k] = i;
            }
        }
        cached = n;
        cachedTeams = teams.size();
        syncKeepers(0);
        syncKeepers(1);
    }
}
