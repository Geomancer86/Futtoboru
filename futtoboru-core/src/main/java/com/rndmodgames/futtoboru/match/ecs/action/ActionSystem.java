package com.rndmodgames.futtoboru.match.ecs.action;

import com.rndmodgames.futtoboru.match.ecs.Families;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.CrowdSystem;
import com.rndmodgames.futtoboru.match.ecs.MatchRoster;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams.SurfaceParams;
import com.rndmodgames.futtoboru.match.ecs.SimSystem;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallPhysics;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyParams;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.body.KitComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * Ball actions (E-14, docs/design/MATCH_ENGINE_ECS.md §4.1): turns each player's {@link ActionCommand} into a physical
 * impulse on the ball, once per tick after locomotion and before the ball flies.
 *
 * <ul>
 * <li><b>Reach:</b> a player plays the ball only when it is within his reach for the action: feet up to
 * {@link ActionParams#footMaxZ}, head in the head band (plus a jump by heading skill), keeper hands up to
 * {@link ActionParams#handMaxZ} (plus a jump by handling). A stumbling player reaches less; a player on the ground or
 * off the field not at all. An action stays armed for {@link ActionParams#armTicks} waiting for the ball. When
 * several players can play the ball in one tick, the nearest plays it (ties: creation order); the rest are
 * {@link ActionCommand#RESULT_CONTESTED}.</li>
 * <li><b>Kicks:</b> the {@link LaunchSolver} gives the launch velocity the kicker aims for, planned with the roll drag
 * he expects ({@link ActionParams#groundReading}) and the ball mass he felt at kick-off. The needed velocity change
 * becomes a foot speed through the BKP §1.5 impulse model with the reference foot mass, capped by his kicking rating;
 * then Gaussian noise on direction, elevation, foot speed and spin, scaled by skill, fatigue, pressure, ball
 * saturation, awkward angle and stumbling. The impulse that reaches the ball uses the real boot
 * ({@link KitComponent#kickEffectiveMassKg}: heavy wet boots kick harder) and the real ball mass (a soaked ball leaves
 * slower). Noise is on these inputs only: no dice decide the result (§4.1).</li>
 * <li><b>Touches:</b> a dribble touch pushes the ball ahead toward the target; a ball arriving faster than the
 * player can cushion (control by technique and dribbling, worse with a wet ball) keeps part of its pace.</li>
 * <li><b>Headers:</b> only in head range; the outgoing speed is capped at neck drive + restitution x incoming speed.
 * Each header draws on the {@code action:lace} fork: a lace strike ({@link ActionParams#laceStrikeShare}) and, rarely,
 * a cut (x {@link ActionParams#laceCutWetFactor} with a saturated ball) that gives the player a knock.</li>
 * <li><b>Keeper:</b> catch, punch and keeper's throw only where the season's law allows hands (own half in 1888-89,
 * own penalty area from 1912); elsewhere the command is refused ({@link ActionCommand#RESULT_ILLEGAL_HANDLING}). A
 * ball faster than he can hold is parried. While he holds it, the ball sits in his hands
 * ({@link PossessionComponent#held}; the ball system leaves it alone); beyond {@link ActionParams#maxCarrySteps} steps
 * (1883 law) he must let it go and the ball drops. He releases it with a punt (any kick), a throw or a bounce
 * (dribble touch). Knocked down while holding: the ball drops loose (charging the keeper is fair in 1888-89).</li>
 * <li><b>Records:</b> every action of the tick goes to a reused {@link ActionRecord}; {@link PossessionComponent}
 * keeps who touched the ball last.</li>
 * </ul>
 * Determinism (§2.1): doubles, no trig (directions are rotated with the rational half-angle form; on JDK 17
 * StrictMath.sin/cos allocate), noise from the {@code action:noise} fork with a fixed four draws per action, no
 * allocation per tick once the player set is fixed.
 */
public final class ActionSystem extends EntitySystem implements SimSystem {

    /** Actions kept per tick; more are counted in {@link #droppedRecords()} but not recorded. */
    public static final int MAX_RECORDS_PER_TICK = 32;

    private static final int NOT_IN_REACH = -1;
    private static final int ILLEGAL = -2;

    private final ComponentMapper<BallComponent> ballMap = ComponentMapper.getFor(BallComponent.class);
    private final ComponentMapper<PossessionComponent> possessionMap = ComponentMapper.getFor(PossessionComponent.class);

    private final MatchWorld world;
    private final PhysicsParams pp;
    private final ActionParams a;
    private final BodyParams bp;
    private final BallPhysics physics;
    private final LaunchSolver solver;
    /** E-19d: instants per tick the ball is offered to reach ({@link PhysicsParams#reachSamples()}). */
    private final int reachSamples;
    /** E-19d: where the bodies stand for the reach test, as a share of their move this tick (1 = where they are). */
    private double bodyShare = 1;
    private final RandomSource noise;
    private final RandomSource lace;
    /** B-16: the instinctive handball draws. */
    private final RandomSource hands;
    /** ENG-FIX1 (B-11): one draw per contested header, the aerial duel. */
    private final RandomSource duel;
    /** B-04: ticks a missed tackle leaves the tackler wrong-footed. */
    private final int tackleMissTicks;
    private long tackles;
    private long tackleMisses;
    private long handballs;
    private MatchEnds ends = new MatchEnds(Team.HOME);
    private boolean homeGround;
    /** PITCH-01b: shot speed gained per unit of downhill aim along x (gain x grade; 0: a level ground). */
    private double slopeShot;
    private CrowdSystem crowd;
    /** CAL-25: the score, for a side that has lost heart (null: no laws, as in drills); looked up once. */
    private com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent play;
    private boolean playLooked;
    /** TAC-08: each side's understanding (by {@link Team} ordinal) and whether it plays combination at kick-off. */
    private final com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding[] understanding = {
            com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding.NEUTRAL,
            com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding.NEUTRAL };
    private final boolean[] combination = new boolean[2];
    private PitchGeometry pitch = new PitchGeometry(PitchParams.defaults1888());

    private final ActionRecord[] records = new ActionRecord[MAX_RECORDS_PER_TICK];
    private int recordCount;
    private long dropped;
    private long totalActions;
    private long laceStrikes;
    /** B-10 / B-11 counters ({@link #headers()}). */
    private long headers, aerialDuels, chestControls, crosses;
    private long laceCuts;

    /** A-09: the actors' shared roster slice. */
    private MatchRoster.Slice players;
    private ImmutableArray<Entity> balls;
    private int cached = -1;
    private BodyComponent[] body = new BodyComponent[0];
    private AthleteComponent[] athlete = new AthleteComponent[0];
    private KitComponent[] kit = new KitComponent[0];
    private InjuryComponent[] injury = new InjuryComponent[0];
    private ActionCommand[] command = new ActionCommand[0];
    private SkillComponent[] skill = new SkillComponent[0];
    private int[] index = new int[0];
    private int[] cand = new int[0];
    private double[] candDist = new double[0];
    private boolean[] executed = new boolean[0];

    // scratch results (no allocation)
    private double dvx, dvy, dvz;
    private double lastNoiseFactor;

    public ActionSystem(MatchWorld world) {
        super(SystemPriority.ACTION);
        this.world = world;
        this.pp = world.params();
        this.a = pp.action;
        this.bp = pp.body;
        this.physics = new BallPhysics(pp);
        this.solver = new LaunchSolver(pp, world.tickSeconds() / pp.ballSubsteps);
        this.reachSamples = pp.reachSamples();
        this.noise = world.random().fork("action:noise");
        this.lace = world.random().fork("action:lace");
        this.hands = world.random().fork("action:hands");
        this.duel = world.random().fork("action:duel");
        this.tackleMissTicks = pp.ticks(a.tackleMissTicks);
        for (int i = 0; i < records.length; i++) {
            records[i] = new ActionRecord();
        }
    }

    /** Players that can act: body, athlete and an action command. */
    public static Family family() {
        return Families.all(BodyComponent.class, AthleteComponent.class, ActionCommand.class);
    }

    @Override
    public void addedToEngine(Engine engine) {
        players = world.roster().slice(family());
        balls = engine.getEntitiesFor(Families.all(BallComponent.class));
    }

    /**
     * Played on the home club's ground (E-20): the away side's input noise grows by
     * {@link ActionParams#awayNoiseGain}. Default false (a neutral ground, as in drills and scenarios).
     */
    public void setHomeGround(boolean homeGround) {
        this.homeGround = homeGround;
    }

    /** A-10 wind: the day's wind the kickers allow for (the launch solver flies it), m/s; not the gust. */
    public void setWind(double airVx, double airVy) {
        solver.setWind(airVx, airVy);
    }

    /**
     * PITCH-01b: the ground falls {@code grade} m per m toward the EAST goal (negative: WEST): a shot struck downhill
     * leaves the foot a shade harder, uphill a shade softer ({@link com.rndmodgames.futtoboru.match.ecs.PhysicsParams#slopeShotGain}).
     */
    public void setSlope(double grade) {
        this.slopeShot = world.params().slopeShotGain * grade;
    }

    public double slopeShot() {
        return slopeShot;
    }

    /**
     * TAC-08: side {@code team}'s understanding (null: neutral) for the noise of its passes and crosses; {@code
     * combinationPlay}: the side plays the passing game (it feels a pair's want of understanding most).
     */
    public void setUnderstanding(Team team, com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding u,
            boolean combinationPlay) {
        understanding[team.ordinal()] = u != null ? u : com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding.NEUTRAL;
        combination[team.ordinal()] = combinationPlay;
    }

    /** The crowd whose mood gives a small confidence effect on the noise (E-18); null: none. */
    public void setCrowd(CrowdSystem crowd) {
        this.crowd = crowd;
    }

    /** Which side defends which goal (keeper's own half); change at half-time. Default: home defends west. */
    public void setEnds(MatchEnds ends) {
        if (ends == null) {
            throw new IllegalArgumentException("ends");
        }
        this.ends = ends;
    }

    /** The ground (goal lines for the 1912 penalty-area law). Default: 110 x 70 yd. */
    public void setPitch(PitchGeometry pitch) {
        if (pitch == null) {
            throw new IllegalArgumentException("pitch");
        }
        this.pitch = pitch;
    }

    @Override
    public void update(float ignoredFrameDelta) {
        recordCount = 0;
        if (players.refresh() != cached) {
            cache();
        }
        if (balls.size() == 0) {
            expireAll();
            return;
        }
        Entity ballEntity = balls.get(0);
        BallComponent ball = ballMap.get(ballEntity);
        PossessionComponent poss = possessionMap.get(ballEntity);
        if (poss == null) {
            poss = new PossessionComponent(); // once per match
            ballEntity.add(poss);
        }
        if (!playLooked && a.heartGain > 0) {
            play = ballEntity.getComponent(com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent.class);
            playLooked = play != null;
        }
        long tick = world.tickCount();
        int n = cached;

        // 1. the keeper's hands: drop the ball if he went down, else carry it
        int holder = poss.held ? slotOf(poss.holderIndex) : -1;
        if (poss.held && (holder < 0 || body[holder].isDown() || injury[holder] != null && injury[holder].isOff())) {
            double steps = poss.carrySteps(a.stepLengthM);
            beginRecord(holder, ActionIntent.NONE, ball, tick);
            poss.release();
            if (holder >= 0) {
                ball.vx = body[holder].vx;
                ball.vy = body[holder].vy;
            }
            ball.vz = 0;
            ball.state = BallComponent.AIR;
            endRecord(ActionRecord.DROPPED_KNOCKED_DOWN, ball, 0, 0, true, steps);
            holder = -1;
        } else if (poss.held) {
            BodyComponent hb = body[holder];
            double mx = hb.x - poss.holderLastX;
            double my = hb.y - poss.holderLastY;
            if (!hb.isDiving()) { // B-01: flying and sliding with a dive's catch are no steps
                poss.carriedM += Math.sqrt(mx * mx + my * my);
            }
            poss.holderLastX = hb.x;
            poss.holderLastY = hb.y;
            pin(ball, hb);
        }

        // 2. who can play the ball now
        for (int i = 0; i < n; i++) {
            executed[i] = false;
        }
        int samples = poss.held ? 1 : reachSamples;
        bodyShare = samples > 1 ? 1.0 / samples : 1; // E-19d: as at 30 Hz, the bodies one 30 Hz step ahead of the ball
        int c = candidates(ball, poss, tick);
        // E-19d: at a coarse tick, also at the 30 Hz instants inside it (the ball moved on by then), so a fast ball
        // cannot skip through a man's reach between two ticks; played there, it flies only the rest of the tick
        if (c == 0 && samples > 1) {
            double x0 = ball.x;
            double y0 = ball.y;
            double z0 = ball.z;
            double vz0 = ball.vz;
            double h = world.tickSeconds() / samples;
            for (int s = 1; s < samples && c == 0; s++) {
                double t = h * s;
                ball.x = x0 + ball.vx * t;
                ball.y = y0 + ball.vy * t;
                if (ball.state == BallComponent.AIR) {
                    ball.z = z0 + vz0 * t - 0.5 * pp.gravity * t * t;
                    ball.vz = vz0 - pp.gravity * t;
                    if (ball.z < 0) {
                        break; // it lands first: the next tick offers it again after the bounce
                    }
                }
                if (Math.abs(ball.x) > pitch.halfLength() || Math.abs(ball.y) > pitch.halfWidth()) {
                    break; // over a line first: the laws see it
                }
                bodyShare = (s + 1) / (double) samples;
                c = candidates(ball, poss, tick);
                if (c > 0) {
                    ball.usedS = t;
                }
            }
            if (c == 0) {
                ball.x = x0;
                ball.y = y0;
                ball.z = z0;
                ball.vz = vz0;
            }
        }
        bodyShare = 1;

        // 3. the nearest plays it (ENG-FIX1: a header the other side's man jumps for too is an aerial duel)
        boolean played = false;
        int duelled = -1;
        int by = -1;
        for (int k = 0; k < c; k++) {
            int i = cand[k];
            if (i == duelled) {
                continue; // the other man of the aerial duel below: already finished
            }
            executed[i] = true;
            if (!played && command[i].intent == ActionIntent.HEADER) {
                int j = challenger(i, ball);
                if (j >= 0) {
                    aerialDuels++;
                    executed[j] = true;
                    if (outjumps(j, i, ball)) {
                        missed(i);
                        finish(command[i], ActionCommand.RESULT_CONTESTED, tick);
                        execute(j, ball, poss, tick);
                        finish(command[j], ActionCommand.RESULT_DONE, tick);
                        played = true;
                        duelled = j;
                        by = j;
                        continue;
                    }
                    missed(j);
                    finish(command[j], ActionCommand.RESULT_CONTESTED, tick);
                    duelled = j;
                }
            }
            if (played) {
                missed(i);
                if (command[i].intent == ActionIntent.HEADER && duelled < 0 && by >= 0
                        && body[i].team != body[by].team) {
                    aerialDuels++; // B-11: out-jumped (in strict reach the same tick, no duel resolved above)
                }
                finish(command[i], ActionCommand.RESULT_CONTESTED, tick);
                continue;
            }
            execute(i, ball, poss, tick);
            finish(command[i], ActionCommand.RESULT_DONE, tick);
            played = true;
            by = i;
        }

        // 3b. nobody played it: an outfielder it comes at may handle it (B-16), else a body of the other side in its
        // path stops or deflects it
        if (!played && !poss.held && !handball(ball, poss, tick)) {
            block(ball, poss, tick);
        }

        // 4. carrying limit (1883): still holding beyond the steps allowed -> the ball must go
        if (poss.held) {
            holder = slotOf(poss.holderIndex);
            double steps = poss.carrySteps(a.stepLengthM);
            if (steps > a.maxCarrySteps) {
                beginRecord(holder, ActionIntent.NONE, ball, tick);
                poss.release();
                poss.carryLimitReleases++;
                ball.vz = 0;
                ball.state = BallComponent.AIR;
                endRecord(ActionRecord.RELEASED_CARRY_LIMIT, ball, 0, 0, true, steps);
            }
        }

        // 5. armed commands that did not act wait one tick less
        for (int i = 0; i < n; i++) {
            ActionCommand cmd = command[i];
            if (!executed[i] && cmd.armed() && --cmd.armTicksLeft <= 0) {
                missed(i);
                finish(cmd, ActionCommand.RESULT_EXPIRED, tick);
            }
        }
    }

    /**
     * B-04: a tackle that did not win the ball (beaten to it, or the lunge spent) leaves him wrong-footed: the lunge
     * is over and he stumbles. Only a lunge still going for the ball can meet the man (a trip, B-16).
     */
    private void missed(int i) {
        if (command[i].intent == ActionIntent.TACKLE) {
            tackleMisses++;
            body[i].lungeTicks = 0;
            body[i].stumbleTicks = Math.max(body[i].stumbleTicks, tackleMissTicks);
        }
    }

    /**
     * B-16: an outfielder on his feet going for the ball (a touch or a header armed) that it comes at between foot and
     * head height, within his hand reach, where neither his foot nor his head can play it, has once per armed action
     * a chance to handle it by instinct ({@link ActionParams#handballChanceMax} to {@code Min} by concentration; one
     * draw on the {@code action:hands} fork per check, in player order). Handled, the ball drops at his feet and the
     * laws hear the appeal. True if someone handled it.
     */
    private boolean handball(BallComponent ball, PossessionComponent poss, long tick) {
        if (ball.z <= a.footMaxZ || ball.z >= a.headMinZ || ball.state != BallComponent.AIR) {
            return false;
        }
        for (int i = 0; i < cached; i++) {
            ActionCommand cmd = command[i];
            if (executed[i] || cmd.handChecked
                    || cmd.intent != ActionIntent.DRIBBLE_TOUCH && cmd.intent != ActionIntent.HEADER) {
                continue;
            }
            BodyComponent b = body[i];
            if (athlete[i].isKeeper() || b.isDown() || b.isDiving() || injury[i] != null && injury[i].isOff()) {
                continue;
            }
            double dx = ball.x - b.x;
            double dy = ball.y - b.y;
            double reach = b.radius + a.handReachM;
            if (dx * dx + dy * dy > reach * reach || dx * (ball.vx - b.vx) + dy * (ball.vy - b.vy) >= 0) {
                continue; // out of his hands' reach, or going away from him
            }
            cmd.handChecked = true;
            double chance = lerp(a.handballChanceMax, a.handballChanceMin, skill[i].concentration);
            if (hands.nextDouble() >= chance) {
                continue;
            }
            handballs++;
            executed[i] = true;
            beginRecord(i, cmd.intent, ball, tick);
            ball.vx = b.vx;
            ball.vy = b.vy;
            ball.vz = 0;
            ball.spin = 0;
            endRecord(ActionRecord.HANDLED, ball, 0, 0, true, 0);
            poss.touch(index[i], b.team.ordinal(), ActionIntent.NONE, tick);
            finish(cmd, ActionCommand.RESULT_DONE, tick);
            return true;
        }
        return false;
    }

    /**
     * The armed men who can play the ball where it is now, nearest first, into {@code cand}; refuses illegal handling.
     * Men already done this tick are skipped. Returns how many.
     */
    private int candidates(BallComponent ball, PossessionComponent poss, long tick) {
        int c = 0;
        for (int i = 0; i < cached; i++) {
            ActionCommand cmd = command[i];
            if (executed[i] || !cmd.armed()) {
                continue;
            }
            double d = reach(i, cmd.intent, ball, poss);
            if (d == ILLEGAL) {
                finish(cmd, ActionCommand.RESULT_ILLEGAL_HANDLING, tick);
                executed[i] = true;
                continue;
            }
            if (d == NOT_IN_REACH) {
                continue;
            }
            if (cmd.intent == ActionIntent.TACKLE) {
                d -= tackleReach(i); // B-04: the lunging foot
            } else if (cmd.intent == ActionIntent.HEADER) {
                // B-11 the aerial duel: won by reach at the meeting tick, not by who stands nearest: each metre of
                // jump above the ball's height counts as aerialReachWeight metres nearer (body contact: ContactSystem)
                d -= a.aerialReachWeight * Math.max(0, jumpTop(i) - ball.z);
                d -= cmd.edgeM; // TAC66-27b: a corner set-up man attacking the ball (0 in open play)
            }
            int at = c++;
            while (at > 0 && candDist[at - 1] > d) {
                cand[at] = cand[at - 1];
                candDist[at] = candDist[at - 1];
                at--;
            }
            cand[at] = i;
            candDist[at] = d;
        }
        return c;
    }

    private void expireAll() {
        if (players.refresh() != cached) {
            cache();
        }
        for (int i = 0; i < cached; i++) {
            ActionCommand cmd = command[i];
            if (cmd.armed() && --cmd.armTicksLeft <= 0) {
                finish(cmd, ActionCommand.RESULT_EXPIRED, world.tickCount());
            }
        }
    }

    private void cache() {
        int n = players.refresh();
        body = players.body;
        athlete = players.athlete;
        kit = players.kit;
        injury = players.injury;
        command = players.action;
        skill = players.skill;
        index = players.index;
        cand = new int[n];
        candDist = new double[n];
        executed = new boolean[n];
        cached = n;
    }

    private int slotOf(int creationIndex) {
        for (int i = 0; i < cached; i++) {
            if (index[i] == creationIndex) {
                return i;
            }
        }
        return -1;
    }

    private static void finish(ActionCommand cmd, int result, long tick) {
        cmd.intent = ActionIntent.NONE;
        cmd.armTicksLeft = 0;
        cmd.result = result;
        cmd.resultTick = tick;
    }

    private void pin(BallComponent ball, BodyComponent hb) {
        double out = hb.radius * 0.5;
        ball.x = hb.x + hb.fx * out;
        ball.y = hb.y + hb.fy * out;
        ball.z = a.holdZ;
        ball.vx = hb.vx;
        ball.vy = hb.vy;
        ball.vz = 0;
        ball.spin = 0;
        ball.state = BallComponent.AIR;
    }

    // ---- reach ----------------------------------------------------------------------------------------------------

    /**
     * ENG-FIX1 (B-11) the aerial duel: the man of the other side who jumps for the ball {@code i} is about to head: armed
     * for a header, on his feet, with the ball inside his header reach plus {@link ActionParams#duelReachM} (he arrives,
     * jumps into him) and below his jump top plus as much. Before, a duel counted only when both men were inside strict
     * reach on the same tick, and the nearer always won: 0.03 a match against ~8 headers. The best placed such man (by
     * horizontal distance), -1 none. No draws.
     */
    private int challenger(int i, BallComponent ball) {
        if (a.duelReachM <= 0) {
            return -1;
        }
        int team = body[i].team.ordinal();
        int best = -1;
        double bestD = Double.MAX_VALUE;
        for (int j = 0; j < cached; j++) {
            ActionCommand cmd = command[j];
            BodyComponent b = body[j];
            if (j == i || executed[j] || cmd.intent != ActionIntent.HEADER || !cmd.armed() || b.team.ordinal() == team
                    || b.isDown() || b.diveRecoverTicks > 0 || injury[j] != null && injury[j].isOff()) {
                continue;
            }
            double f = b.stumbleTicks > 0 ? a.stumbleReachFactor : 1;
            double dx = ball.x - b.x;
            double dy = ball.y - b.y;
            double d = Math.sqrt(dx * dx + dy * dy);
            double top = a.headMaxZ + (jumpTop(j) - a.headMaxZ) * f + a.duelReachM;
            // TAC66-27b: a corner set-up man attacking the ball reaches further into the duel (0 in open play)
            if (d <= b.radius + a.headReachM * f + a.duelReachM + Math.max(0, cmd.edgeM) && ball.z >= a.headMinZ - a.duelReachM
                    && ball.z <= top && d < bestD) {
                best = j;
                bestD = d;
            }
        }
        return best;
    }

    /**
     * ENG-FIX1 (B-11): whether challenger {@code j} wins the aerial duel against {@code i}, the man the ball reached
     * first: each scores {@link #duelScore}, and j wins with his share of the two (one draw on the
     * {@code action:duel} fork per duel).
     */
    private boolean outjumps(int j, int i, BallComponent ball) {
        double sj = duelScore(j, ball);
        double si = duelScore(i, ball);
        // TAC66-27b: a man running in from a planned run takes a zonal man's set jump at the rim of his zone (none in
        // open play)
        if (command[i].edgeZone && command[j].runIn || command[j].edgeZone && command[i].runIn) {
            double t = command[i].edgeZone ? setUpEdge(i) : -setUpEdge(j);
            si = Math.max(0.1 * a.duelBase, si - t);
            sj = Math.max(0.1 * a.duelBase, sj + t);
        }
        return duel.nextDouble() * (si + sj) < sj;
    }

    /**
     * ENG-FIX1 (B-11) a man's aerial duel score, all placeholders under D30: a base, his jumping, his heading weighted
     * by the season's heading readiness (era: heading was a minority skill in 1888), strength and courage, and the
     * reach his jump gives him over the ball ({@link ActionParams#aerialReachWeight} per metre), less his distance to
     * it beyond his body circle; never below a tenth of the base.
     */
    private double duelScore(int i, BallComponent ball) {
        SkillComponent sk = skill[i];
        BodyComponent b = body[i];
        double dx = ball.x - b.x;
        double dy = ball.y - b.y;
        double gap = Math.max(0, Math.sqrt(dx * dx + dy * dy) - b.radius);
        double v = a.duelBase + a.duelJumpW * sk.jumping + a.duelHeadingW * sk.heading * pp.rules.headingReadiness()
                + a.duelStrengthW * athlete[i].strength01 + a.duelCourageW * sk.courage
                + a.aerialReachWeight * (Math.max(0, jumpTop(i) - ball.z) - gap)
                + (a.aerialReachWeight + a.setUpDuelW) * command[i].edgeM; // TAC66-27b: 0 in open play
        return Math.max(0.1 * a.duelBase, v);
    }

    /** TAC66-27b: the duel score a set-up man's edge gives him. */
    private double setUpEdge(int i) {
        return (a.aerialReachWeight + a.setUpDuelW) * command[i].edgeM;
    }

    /** Horizontal distance to the ball if player {@code i} can do {@code intent} now, else NOT_IN_REACH or ILLEGAL. */
    private double reach(int i, ActionIntent intent, BallComponent ball, PossessionComponent poss) {
        BodyComponent b = body[i];
        if (b.isDown() || injury[i] != null && injury[i].isOff()) {
            return NOT_IN_REACH;
        }
        boolean mine = poss.held && poss.holderIndex == index[i];
        if (b.diveRecoverTicks > 0 && !mine) {
            return NOT_IN_REACH; // B-01: down after a dive
        }
        double f = b.stumbleTicks > 0 ? a.stumbleReachFactor : 1;
        double bx = bodyShare >= 1 ? b.x : b.prevX + (b.x - b.prevX) * bodyShare;
        double by = bodyShare >= 1 ? b.y : b.prevY + (b.y - b.prevY) * bodyShare;
        double dx = ball.x - bx;
        double dy = ball.y - by;
        double d = Math.sqrt(dx * dx + dy * dy);
        switch (intent) {
            case KEEPER_CATCH:
            case KEEPER_PUNCH:
                if (!athlete[i].isKeeper() || !handsAllowed(b.team, ball.x, ball.y)) {
                    return ILLEGAL;
                }
                if (mine) {
                    return intent == ActionIntent.KEEPER_CATCH ? 0 : NOT_IN_REACH;
                }
                if (poss.held) {
                    return NOT_IN_REACH;
                }
                double hands = a.handReachM
                        + (b.diveTicks > 0 ? lerp(a.diveReachMinM, a.diveReachMaxM, skill[i].handling) : 0);
                return d <= b.radius + hands * f
                        && ball.z <= a.handMaxZ + lerp(a.keeperJumpMinM, a.keeperJumpMaxM, skill[i].handling) * f
                                ? d : NOT_IN_REACH;
            case THROW_IN:
                if (mine) {
                    return 0;
                }
                if (poss.held) {
                    return NOT_IN_REACH;
                }
                return d <= b.radius + a.handReachM * f && ball.z <= a.handMaxZ ? d : NOT_IN_REACH;
            case HEADER:
                if (poss.held) {
                    return NOT_IN_REACH;
                }
                double top = a.headMaxZ + (jumpTop(i) - a.headMaxZ) * f;
                // TAC66-27b: a corner set-up man attacking the ball meets it further out (0 in open play)
                return d <= b.radius + a.headReachM * f + Math.max(0, command[i].edgeM) && ball.z >= a.headMinZ && ball.z <= top
                        ? d : NOT_IN_REACH;
            case TACKLE: // B-04: only while lunging, with the longer foot
                if (poss.held || b.lungeTicks <= 0) {
                    return NOT_IN_REACH;
                }
                double lunge = a.footReachM + tackleReach(i);
                return d <= b.radius + lunge * f && ball.z <= a.footMaxZ * f ? d : NOT_IN_REACH;
            default: // feet: kicks and touches
                if (mine) {
                    return 0;
                }
                if (poss.held) {
                    return NOT_IN_REACH;
                }
                if (intent == ActionIntent.DRIBBLE_TOUCH && ball.state == BallComponent.AIR && ball.vz < 0
                        && ball.z > a.footMaxZ * f && !athlete[i].isKeeper()) {
                    // B-11: a dropping ball between foot and head brought down on the chest (Dini's dead band)
                    return d <= b.radius + a.chestReachM * f && ball.z <= a.chestMaxZ * f ? d : NOT_IN_REACH;
                }
                return d <= b.radius + a.footReachM * f && ball.z <= a.footMaxZ * f ? d : NOT_IN_REACH;
        }
    }

    /**
     * B-11: the top of player i's header reach standing tall and jumping, m: the head band's top plus his jump
     * (worst to best by heading, {@link ActionParams#jumpingShare} of it by jumping).
     */
    private double jumpTop(int i) {
        SkillComponent hs = skill[i];
        return a.headMaxZ + lerp(a.jumpMinM, a.jumpMaxM, hs.heading + (hs.jumping - hs.heading) * a.jumpingShare);
    }

    private static final int THROW_IN_RESTART = RestartType.THROW_IN.ordinal();
    private static final int FREE_KICK_RESTART = RestartType.FREE_KICK.ordinal();
    private static final int CORNER_RESTART = RestartType.CORNER_KICK.ordinal();
    private static final int PENALTY_RESTART = RestartType.PENALTY_KICK.ordinal();

    /**
     * B-14: the skill a kick is played with: technique for a pass or cross, kicking otherwise; a restart's taker shares
     * his free-kick, corner or penalty rating in it ({@link ActionParams#setPieceShare}); a shot at a ball off the
     * ground shares trickShots, a shot from beyond {@link ActionParams#longShotFromM} longShots.
     */
    private double kickSkill(SkillComponent s, ActionCommand cmd, BallComponent ball) {
        ActionIntent intent = cmd.intent;
        double sk = intent == ActionIntent.PASS || intent == ActionIntent.CROSS ? s.technique : s.kicking;
        int sp = cmd.setPiece;
        if (sp >= 0) {
            double r = sp == FREE_KICK_RESTART ? s.freeKicks
                    : sp == CORNER_RESTART ? s.cornerKicks : sp == PENALTY_RESTART ? s.penaltyKicks : -1;
            return r < 0 ? sk : sk + (r - sk) * a.setPieceShare;
        }
        if (intent == ActionIntent.SHOT) {
            if (ball.z > a.trickShotMinZ) {
                return sk + (s.trickShots - sk) * a.trickShotShare;
            }
            if (horizontal(ball, cmd.targetX, cmd.targetY) > a.longShotFromM) {
                return sk + (s.longShots - sk) * a.longShotShare;
            }
        }
        return sk;
    }

    /** May a keeper of {@code team} use his hands at (x, y) under this season's law? */
    public boolean handsAllowed(Team team, double x, double y) {
        int s = ends.endDefendedBy(team).sign();
        if (pp.rules.keeperHandling() == ActionParams.KeeperHandling.OWN_HALF) {
            return x * s >= 0;
        }
        double depth = pitch.halfLength() - x * s;
        return depth >= 0 && depth <= a.penaltyAreaDepthM && Math.abs(y) <= a.penaltyAreaHalfWidthM;
    }

    // ---- execution -------------------------------------------------------------------------------------------------

    private void execute(int i, BallComponent ball, PossessionComponent poss, long tick) {
        ActionCommand cmd = command[i];
        ActionIntent intent = cmd.intent;
        BodyComponent b = body[i];
        SkillComponent s = skill[i];
        boolean mine = poss.held && poss.holderIndex == index[i];
        double steps = mine ? poss.carrySteps(a.stepLengthM) : 0;
        totalActions++;
        beginRecord(i, intent, ball, tick);
        if (pending != null) {
            pending.targetX = cmd.targetX;
            pending.targetY = cmd.targetY;
            pending.targetZ = cmd.targetZ;
        }
        double rvx = ball.vx - b.vx;
        double rvy = ball.vy - b.vy;
        double incoming = Math.sqrt(rvx * rvx + rvy * rvy + ball.vz * ball.vz);
        double sat = ball.saturation;
        SurfaceParams surface = pp.surface(world.pitch().surfaceAt(ball.x, ball.y));

        if (intent.isKick()) {
            if (mine) {
                poss.release(); // a punt out of his hands
                ball.vx = b.vx;
                ball.vy = b.vy;
                ball.vz = 0;
            }
            double sk = kickSkill(s, cmd, ball);
            double factor = noiseFactor(i, ball, cmd.targetX, cmd.targetY, sat);
            if (intent == ActionIntent.SHOT) {
                factor *= lerp(a.shotNoiseAtSoft, 1, cmd.power); // B-02: placed is truer than struck
                if (cmd.setPiece == PENALTY_RESTART) {
                    factor *= a.penaltyNoiseScale; // CAL-25: a dead ball in his own time
                }
            } else if (intent == ActionIntent.PASS || intent == ActionIntent.CROSS) {
                factor *= understandingFactor(i, cmd.targetX, cmd.targetY); // TAC-08: men new to each other
                factor *= 1 + a.biteNoise * athlete[i].tired(bp); // FATIGUE-BITE: tired legs give the ball away
                if (athlete[i].interchangeNoise != 0) {
                    factor *= 1 + athlete[i].interchangeNoise; // TAC66-26: a man in another's place
                }
                factor *= 1 + interchangeTargetNoise(i, cmd.targetX, cmd.targetY); // TAC66-26: or to one
            }
            double planMass = ball.startMassKg > 0 ? ball.startMassKg : ball.massKg;
            double d = horizontal(ball, cmd.targetX, cmd.targetY);
            double kRef = pp.footEffectiveMassKg * (1 + pp.footKickRestitution) / (pp.footEffectiveMassKg + planMass);
            double footMax = lerp(a.footSpeedMin, a.footSpeedMax, s.kicking);
            if (intent == ActionIntent.SHOT && slopeShot != 0 && d > 1e-9) {
                footMax *= 1 + slopeShot * (cmd.targetX - ball.x) / d; // PITCH-01b: downhill shots carry more
            }
            if (intent == ActionIntent.PASS && cmd.targetZ <= 0 && ball.z <= 0) {
                double plannedRoll = pp.dry.rollDrag + a.groundReading * (surface.rollDrag - pp.dry.rollDrag);
                solver.ground(ball.x, ball.y, cmd.targetX, cmd.targetY, a.groundArrival(cmd.power), plannedRoll); // B-03: the weight
            } else {
                double t0;
                double tz = cmd.targetZ < 0 ? 0 : cmd.targetZ;
                switch (intent) {
                    case CROSS:
                        t0 = solver.loftTime(d, ball.z, tz, a.crossLoft);
                        break;
                    case CLEAR:
                        t0 = solver.loftTime(d, ball.z, tz, a.clearLoft);
                        break;
                    case SHOT:
                        double v = lerp(a.shotPowerMin, a.shotPowerMax, cmd.power) * footMax * kRef;
                        t0 = d / v;
                        break;
                    default:
                        t0 = solver.loftTime(d, ball.z, tz, a.lobLoft);
                        break;
                }
                solver.air(ball.x, ball.y, ball.z, cmd.targetX, cmd.targetY, tz, t0, cmd.spin, planMass, surface);
            }
            kick(i, ball, sk, factor, kRef, footMax, cmd.spin);
            if (intent == ActionIntent.CROSS) {
                crosses++;
            }
            endRecord(ActionRecord.KICKED, ball, lastFoot, lastImpulse, mine, steps);
        } else if (intent == ActionIntent.DRIBBLE_TOUCH) {
            if (mine) {
                poss.release(); // the keeper's bounce: the ball leaves his hands, the step count starts again
                ball.vx = b.vx;
                ball.vy = b.vy;
                ball.vz = -a.bounceSpeedMps;
                ball.state = BallComponent.AIR;
                endRecord(ActionRecord.BOUNCED, ball, 0, ball.massKg * a.bounceSpeedMps, true, steps);
            } else {
                if (ball.z > a.footMaxZ) {
                    chestControls++; // B-11: brought down on the chest
                }
                touch(i, ball, cmd, sat, incoming);
                endRecord(ActionRecord.TOUCHED, ball, 0, lastImpulse, false, 0);
            }
        } else if (intent == ActionIntent.TACKLE) {
            tackle(i, ball, cmd, sat);
            endRecord(ActionRecord.TACKLED, ball, 0, lastImpulse, false, 0);
        } else if (intent == ActionIntent.HEADER) {
            double factor = noiseFactor(i, ball, cmd.targetX, cmd.targetY, sat);
            double drive = lerp(a.headDriveMin, a.headDriveMax, s.heading);
            double maxOut = drive + a.headRestitution * incoming;
            double tz = cmd.targetZ < 0 ? 0 : cmd.targetZ;
            double d = horizontal(ball, cmd.targetX, cmd.targetY);
            solver.air(ball.x, ball.y, ball.z, cmd.targetX, cmd.targetY, tz, d / maxOut, 0, ball.massKg, surface);
            capSolved(maxOut);
            redirect(ball, s.heading, factor, 0);
            headers++;
            ActionRecord r = endRecord(ActionRecord.HEADED, ball, 0, lastImpulse, false, 0);
            laceCheck(i, sat, r);
        } else if (intent == ActionIntent.KEEPER_CATCH) {
            if (mine) {
                endRecord(ActionRecord.CAUGHT, ball, 0, 0, true, steps); // already holding
            } else {
                double factor = noiseFactor(i, ball, ball.x - rvx, ball.y - rvy, sat);
                double catchable = lerp(a.catchSpeedMin, a.catchSpeedMax, s.handling) * (1 - a.wetCatchPenalty * sat)
                        * (b.diveTicks > 0 ? a.diveCatchFactor : 1);
                // the hands meet the ball well or badly: noise on the cushioning, not a dice roll on the catch
                double hands = 1 + noise.nextGaussian() * a.noiseScale * factor
                        * lerp(a.speedSigmaWorst, a.speedSigmaBest, s.handling);
                noise.nextGaussian(); // fixed four draws per action
                noise.nextGaussian();
                noise.nextGaussian();
                if (incoming <= catchable * hands) {
                    poss.hold(index[i], b.x, b.y);
                    double j = ball.massKg * incoming;
                    pin(ball, b);
                    endRecord(ActionRecord.CAUGHT, ball, 0, j, true, 0);
                } else {
                    // parried: the ball comes off the hands where they met it (FIX-CORNERS): the normal part of the
                    // relative velocity reflects with restitution, the glancing part keeps a share, so a ball met
                    // to one side of him is pushed wide (and often behind: a corner), one met square comes back
                    parry(b, ball, rvx, rvy);
                    redirectNoNoise(ball);
                    endRecord(ActionRecord.PARRIED, ball, 0, lastImpulse, true, 0);
                }
            }
        } else if (intent == ActionIntent.KEEPER_PUNCH) {
            double factor = noiseFactor(i, ball, cmd.targetX, cmd.targetY, sat);
            double ps = s.handling + (s.punching - s.handling) * a.punchingShare; // B-14
            double maxOut = lerp(a.punchDriveMin, a.punchDriveMax, ps) + a.punchRestitution * incoming;
            double tz = cmd.targetZ < 0 ? 0 : cmd.targetZ;
            double d = horizontal(ball, cmd.targetX, cmd.targetY);
            solver.air(ball.x, ball.y, ball.z, cmd.targetX, cmd.targetY, tz,
                    solver.loftTime(d, ball.z, tz, a.lobLoft), 0, ball.massKg, surface);
            capSolved(maxOut);
            redirect(ball, ps, factor, 0);
            endRecord(ActionRecord.PUNCHED, ball, 0, lastImpulse, true, 0);
        } else if (intent == ActionIntent.THROW_IN) {
            if (mine) {
                poss.release();
            }
            double out = b.radius * 0.5;
            ball.x = b.x + b.fx * out;
            ball.y = b.y + b.fy * out;
            ball.z = a.throwReleaseZ;
            ball.vx = b.vx;
            ball.vy = b.vy;
            ball.vz = 0;
            ball.spin = 0;
            ball.state = BallComponent.AIR;
            double factor = noiseFactor(i, ball, cmd.targetX, cmd.targetY, sat);
            double ts = cmd.setPiece == THROW_IN_RESTART ? s.technique + (s.throwIns - s.technique) * a.setPieceShare
                    : s.technique; // B-14: a throw-in by throwIns, the keeper's throw by technique
            double maxOut = lerp(a.throwSpeedMin, a.throwSpeedMax, ts);
            double tz = cmd.targetZ < 0 ? 0 : cmd.targetZ;
            double d = horizontal(ball, cmd.targetX, cmd.targetY);
            solver.air(ball.x, ball.y, ball.z, cmd.targetX, cmd.targetY, tz,
                    solver.loftTime(d, ball.z, tz, a.lobLoft), 0, ball.massKg, surface);
            capSolved(maxOut);
            redirect(ball, ts, factor, 0);
            endRecord(ActionRecord.THROWN, ball, 0, lastImpulse, mine, steps);
        }
        if (cmd.through && intent == ActionIntent.PASS) {
            poss.throughBalls[b.team.ordinal()]++; // TAC65-06: a stat only, not hashed
        }
        poss.touch(index[i], b.team.ordinal(), intent, tick);
    }

    /**
     * FIX-CORNERS: a ball nobody plays still hits whoever stands in its path. The first body of the side that did not
     * touch it last (team-mates let it run or play it, the AI's choice) that the ball meets within this tick (a man
     * waiting to play it with an armed action only when the ball would be past him by the next tick), below
     * {@link ActionParams#blockMaxZ}, at {@link ActionParams#blockMinSpeedMps} or faster relative to him, turns it:
     * the relative velocity reflects off his body circle along the contact normal with
     * {@link ActionParams#blockRestitution}, the glancing part keeps {@link ActionParams#blockTangentKeep}. A glancing
     * hit on a shot or cross goes on toward the goal line: the defenders' touch, a corner. No dice: geometry only.
     */
    private void block(BallComponent ball, PossessionComponent poss, long tick) {
        double hl = pitch.halfLength();
        double hw = pitch.halfWidth();
        if (Math.abs(ball.x) > hl || Math.abs(ball.y) > hw || ball.z > a.blockMaxZ && ball.vz >= 0) {
            return;
        }
        double dt = world.tickSeconds();
        double rb = pp.ballRadiusM;
        double min2 = a.blockMinSpeedMps * a.blockMinSpeedMps;
        // E-19c: what does not change across the bodies, read once; the cheap geometric tests before the lookups
        double bx = ball.x;
        double by = ball.y;
        double bvx = ball.vx;
        double bvy = ball.vy;
        double leg = ball.z <= a.footMaxZ ? a.blockLegM : 0;
        int lastTeam = poss.lastTouchTeam;
        int best = -1;
        double bestT = Double.MAX_VALUE;
        for (int i = 0; i < cached; i++) {
            BodyComponent b = body[i];
            double rx = bx - b.x;
            double ry = by - b.y;
            double rvx = bvx - b.vx;
            double rvy = bvy - b.vy;
            double v2 = rvx * rvx + rvy * rvy;
            double dot = rx * rvx + ry * rvy;
            if (v2 < min2 || dot >= 0) {
                continue; // too slow to matter, or going away from him
            }
            if (b.team.ordinal() == lastTeam || b.isDown() || injury[i] != null && injury[i].isOff()) {
                continue;
            }
            if (command[i].armed() && (rx + rvx * dt) * rvx + (ry + rvy * dt) * rvy < 0) {
                continue; // he waits to play it and it is still coming at the next tick: his action meets it
            }
            double reach = b.radius + rb + leg;
            double c = rx * rx + ry * ry - reach * reach;
            if (c < 0) {
                continue; // already inside his circle (at his feet): his to play, not a block
            }
            double disc = dot * dot - v2 * c;
            if (disc < 0) {
                continue;
            }
            double t = (-dot - Math.sqrt(disc)) / v2;
            if (t > dt || t >= bestT) {
                continue;
            }
            double z = ball.z + ball.vz * t;
            if (z > a.blockMaxZ || z < -rb) {
                continue;
            }
            best = i;
            bestT = t;
        }
        if (best < 0) {
            return;
        }
        BodyComponent b = body[best];
        double reach = b.radius + rb + (ball.z <= a.footMaxZ ? a.blockLegM : 0);
        double rvx = ball.vx - b.vx;
        double rvy = ball.vy - b.vy;
        double nx = (ball.x + rvx * bestT - b.x) / reach;
        double ny = (ball.y + rvy * bestT - b.y) / reach;
        double vn = rvx * nx + rvy * ny; // < 0: coming in
        double tx = rvx - vn * nx;
        double ty = rvy - vn * ny;
        double outX = b.vx + tx * a.blockTangentKeep - a.blockRestitution * vn * nx;
        double outY = b.vy + ty * a.blockTangentKeep - a.blockRestitution * vn * ny;
        double outZ = ball.vz * a.blockVerticalKeep;
        beginRecord(best, ActionIntent.NONE, ball, tick);
        dvx = outX - ball.vx;
        dvy = outY - ball.vy;
        dvz = outZ - ball.vz;
        applyDelta(ball);
        ball.spin = 0;
        blocks++;
        endRecord(ActionRecord.BLOCKED, ball, 0, lastImpulse, false, 0);
        poss.touch(index[best], b.team.ordinal(), ActionIntent.NONE, tick);
    }

    /** Parry off the hands at the contact point (normal from his body centre to the ball); sets the solver velocity. */
    private void parry(BodyComponent b, BallComponent ball, double rvx, double rvy) {
        double nx = ball.x - b.x;
        double ny = ball.y - b.y;
        double rv = Math.sqrt(rvx * rvx + rvy * rvy);
        double n = Math.sqrt(nx * nx + ny * ny);
        if (n < 1e-9 || rv < 1e-9) {
            nx = rv < 1e-9 ? 1 : -rvx / rv;
            ny = rv < 1e-9 ? 0 : -rvy / rv;
        } else {
            nx /= n;
            ny /= n;
        }
        double vn = rvx * nx + rvy * ny;
        if (vn > 0) { // met it as it passed him: the hands face the ball, square
            nx = -rvx / rv;
            ny = -rvy / rv;
            vn = -rv;
        }
        double tx = rvx - vn * nx;
        double ty = rvy - vn * ny;
        solver.vx = b.vx + tx * a.parryTangentKeep - a.parryRestitution * vn * nx;
        solver.vy = b.vy + ty * a.parryTangentKeep - a.parryRestitution * vn * ny;
        solver.vz = -ball.vz * a.parryRestitution;
    }

    private long blocks;

    /** Balls stopped or deflected by a body in their path so far ({@link #block}). */
    public long blocks() {
        return blocks;
    }

    private double lastFoot;
    private double lastImpulse;

    /** Foot kick toward the solved launch velocity (BKP §1.5), noise on the inputs. */
    private void kick(int i, BallComponent ball, double sk, double factor, double kRef, double footMax,
            double spin) {
        dvx = solver.vx - ball.vx;
        dvy = solver.vy - ball.vy;
        dvz = solver.vz - ball.vz;
        double dv = Math.sqrt(dvx * dvx + dvy * dvy + dvz * dvz);
        double foot = dv / kRef;
        if (foot > footMax) {
            foot = footMax; // cannot swing harder: the ball falls short
        }
        double gDir = noise.nextGaussian();
        double gElev = noise.nextGaussian();
        double gSpeed = noise.nextGaussian();
        double gSpin = noise.nextGaussian();
        double scale = a.noiseScale * factor;
        rotate(gDir * scale * lerp(a.dirSigmaWorst, a.dirSigmaBest, sk),
                gElev * scale * lerp(a.elevSigmaWorst, a.elevSigmaBest, sk));
        foot *= 1 + gSpeed * scale * lerp(a.speedSigmaWorst, a.speedSigmaBest, sk);
        if (foot < 0) {
            foot = 0;
        }
        if (foot > footMax * 1.1) {
            foot = footMax * 1.1;
        }
        double len = Math.sqrt(dvx * dvx + dvy * dvy + dvz * dvz);
        double mEff = kit[i] != null ? kit[i].kickEffectiveMassKg(pp.footEffectiveMassKg, bp) : pp.footEffectiveMassKg;
        double j = physics.footImpulse(foot, ball.massKg, mEff);
        if (len > 0) {
            physics.applyImpulse(ball, j * dvx / len, j * dvy / len, j * dvz / len);
        }
        ball.spin = spin + gSpin * scale * lerp(a.spinSigmaWorst, a.spinSigmaBest, sk);
        lastFoot = foot;
        lastImpulse = j;
    }

    /** Header, punch, throw: velocity change to the (capped) solved velocity, with noise. */
    private void redirect(BallComponent ball, double sk, double factor, double spin) {
        dvx = solver.vx - ball.vx;
        dvy = solver.vy - ball.vy;
        dvz = solver.vz - ball.vz;
        double gDir = noise.nextGaussian();
        double gElev = noise.nextGaussian();
        double gSpeed = noise.nextGaussian();
        double gSpin = noise.nextGaussian();
        double scale = a.noiseScale * factor;
        rotate(gDir * scale * lerp(a.dirSigmaWorst, a.dirSigmaBest, sk),
                gElev * scale * lerp(a.elevSigmaWorst, a.elevSigmaBest, sk));
        double k = 1 + gSpeed * scale * lerp(a.speedSigmaWorst, a.speedSigmaBest, sk);
        if (k < 0) {
            k = 0;
        }
        dvx *= k;
        dvy *= k;
        dvz *= k;
        applyDelta(ball);
        ball.spin = spin + gSpin * scale * lerp(a.spinSigmaWorst, a.spinSigmaBest, sk);
    }

    /** Velocity change to the solved velocity without noise (parry: the noise was in the hands). */
    private void redirectNoNoise(BallComponent ball) {
        dvx = solver.vx - ball.vx;
        dvy = solver.vy - ball.vy;
        dvz = solver.vz - ball.vz;
        applyDelta(ball);
        ball.spin = 0;
    }

    private void applyDelta(BallComponent ball) {
        double m = ball.massKg;
        lastImpulse = m * Math.sqrt(dvx * dvx + dvy * dvy + dvz * dvz);
        physics.applyImpulse(ball, m * dvx, m * dvy, m * dvz);
    }

    /** Dribble touch or first touch: push the ball ahead toward the target; fast balls are only partly cushioned. */
    private void touch(int i, BallComponent ball, ActionCommand cmd, double sat, double incoming) {
        BodyComponent b = body[i];
        SkillComponent s = skill[i];
        double tx = cmd.targetX - ball.x;
        double ty = cmd.targetY - ball.y;
        double d = Math.sqrt(tx * tx + ty * ty);
        double ux = d > 1e-9 ? tx / d : b.fx;
        double uy = d > 1e-9 ? ty / d : b.fy;
        double along = b.vx * ux + b.vy * uy;
        double speed = (along > 0 ? along : 0) + lerp(a.dribbleTouchMin, a.dribbleTouchMax, cmd.power);
        double control = 0.5 * (s.technique + s.dribbling);
        double controllable = lerp(a.controlSpeedMin, a.controlSpeedMax, control) * (1 - a.wetControlPenalty * sat);
        double share = incoming <= controllable ? 1 : controllable / incoming;
        solver.vx = ball.vx + (ux * speed - ball.vx) * share;
        solver.vy = ball.vy + (uy * speed - ball.vy) * share;
        solver.vz = ball.vz + (0 - ball.vz) * share;
        double factor = noiseFactor(i, ball, cmd.targetX, cmd.targetY, sat);
        redirect(ball, control, factor, 0);
    }

    /**
     * B-04: the lunging foot pokes the ball toward the target at the tackler's poke speed (worst to best tackling);
     * the whole incoming pace is taken off it (a tackle meets the ball, it does not cushion it); input noise as a
     * touch. His lunge is over: he won the ball, so it cannot become a trip.
     */
    private void tackle(int i, BallComponent ball, ActionCommand cmd, double sat) {
        BodyComponent b = body[i];
        SkillComponent s = skill[i];
        double tx = cmd.targetX - ball.x;
        double ty = cmd.targetY - ball.y;
        double d = Math.sqrt(tx * tx + ty * ty);
        double ux = d > 1e-9 ? tx / d : b.fx;
        double uy = d > 1e-9 ? ty / d : b.fy;
        double speed = lerp(a.tacklePokeMin, a.tacklePokeMax, s.tackling);
        solver.vx = ux * speed;
        solver.vy = uy * speed;
        solver.vz = 0;
        double factor = noiseFactor(i, ball, cmd.targetX, cmd.targetY, sat);
        redirect(ball, s.tackling, factor, 0);
        b.lungeTicks = 0;
        tackles++;
    }

    /** B-04: tackles that won the ball, and tackles missed (expired or beaten to the ball), so far this match. */
    public long tackles() {
        return tackles;
    }

    public long tackleMisses() {
        return tackleMisses;
    }

    /** B-16: balls an outfielder handled by instinct so far this match. */
    public long handballs() {
        return handballs;
    }

    /** Scales the solved velocity down to {@code maxOut}. */
    private void capSolved(double maxOut) {
        double v = Math.sqrt(solver.vx * solver.vx + solver.vy * solver.vy + solver.vz * solver.vz);
        if (v > maxOut && v > 0) {
            double k = maxOut / v;
            solver.vx *= k;
            solver.vy *= k;
            solver.vz *= k;
        }
    }

    /**
     * Rotates (dvx, dvy, dvz) by about {@code yaw} around the vertical and {@code pitchAngle} in the vertical plane.
     * Rational half-angle form (t = angle / 2): exact rotations, no trig; the angle is 2 atan(t) ~ the input.
     */
    private void rotate(double yaw, double pitchAngle) {
        double t = 0.5 * yaw;
        double c = (1 - t * t) / (1 + t * t);
        double s = 2 * t / (1 + t * t);
        double x = c * dvx - s * dvy;
        double y = s * dvx + c * dvy;
        dvx = x;
        dvy = y;
        double h = Math.sqrt(dvx * dvx + dvy * dvy);
        if (h > 1e-12) {
            t = 0.5 * pitchAngle;
            c = (1 - t * t) / (1 + t * t);
            s = 2 * t / (1 + t * t);
            double h2 = c * h - s * dvz;
            double z2 = s * h + c * dvz;
            double k = h2 / h;
            dvx *= k;
            dvy *= k;
            dvz = z2;
        }
    }

    /**
     * CAL-25: the noise multiplier of side {@code team} by the score: 1 until it is {@link ActionParams#heartFromGoals}
     * behind, then 1 + heartGain per goal of deficit from there (at most {@link ActionParams#heartMaxSteps} steps).
     */
    double heart(Team team) {
        int deficit = play.goals(team.other()) - play.goals(team);
        double steps = deficit - a.heartFromGoals + 1;
        if (steps <= 0) {
            return 1;
        }
        return 1 + a.heartGain * Math.min(steps, a.heartMaxSteps);
    }

    /** B-04: the lunging foot's extra reach by his tackling; FATIGUE-BITE: shorter as he tires. */
    private double tackleReach(int i) {
        return lerp(a.tackleReachMinM, a.tackleReachMaxM, skill[i].tackling)
                * (1 - a.biteTackleReach * athlete[i].tired(bp));
    }

    /** fatigue x pressure x wet ball x awkward angle x stumble multiplier for player {@code i} aiming at (tx, ty). */
    private double noiseFactor(int i, BallComponent ball, double tx, double ty, double sat) {
        BodyComponent b = body[i];
        AthleteComponent at = athlete[i];
        double fatigue = 1 - 0.5 * (at.stamina + at.reserve);
        double min2 = Double.MAX_VALUE;
        for (int j = 0; j < cached; j++) {
            BodyComponent o = body[j];
            if (o.team == b.team || injury[j] != null && injury[j].isOff()) {
                continue;
            }
            double dx = o.x - b.x;
            double dy = o.y - b.y;
            double d2 = dx * dx + dy * dy;
            if (d2 < min2) {
                min2 = d2;
            }
        }
        double pressure = min2 == Double.MAX_VALUE ? 0 : 1 - Math.sqrt(min2) / a.pressureRadiusM;
        if (pressure < 0) {
            pressure = 0;
        }
        double dx = tx - ball.x;
        double dy = ty - ball.y;
        double d = Math.sqrt(dx * dx + dy * dy);
        double awkward = d > 1e-9 ? 0.5 * (1 - (b.fx * dx + b.fy * dy) / d) : 0;
        double f = (1 + a.fatigueGain * fatigue) * (1 + a.pressureGain * pressure) * (1 + a.wetBallGain * sat)
                * (1 + a.awkwardGain * awkward) * (b.stumbleTicks > 0 ? 1 + a.stumbleGain : 1)
                * (homeGround && b.team == Team.AWAY ? 1 + a.awayNoiseGain : 1);
        if (crowd != null) {
            f *= 1 - CrowdSystem.CONFIDENCE_GAIN * crowd.support(b.x, b.y, b.team);
        }
        if (play != null) {
            f *= heart(b.team);
        }
        lastNoiseFactor = f;
        return f;
    }

    /**
     * TAC-08: the noise factor of a pass or cross from cohesion: the pair of the passer and the team-mate nearest the
     * target (the man it is meant for) under the neutral point plays it less true ("failed to take several passes
     * intended for him", Preston 1889), over it a little truer. 1 for a side without readings. No draws, no allocation.
     */
    private double understandingFactor(int i, double tx, double ty) {
        BodyComponent b = body[i];
        int t = b.team.ordinal();
        com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding u = understanding[t];
        if (u.neutral()) {
            return 1;
        }
        int best = -1;
        double bd = Double.MAX_VALUE;
        for (int j = 0; j < cached; j++) {
            BodyComponent o = body[j];
            if (j == i || o.team != b.team || injury[j] != null && injury[j].isOff()) {
                continue;
            }
            double dx = o.x - tx;
            double dy = o.y - ty;
            double d2 = dx * dx + dy * dy;
            if (d2 < bd) {
                bd = d2;
                best = j;
            }
        }
        if (best < 0) {
            return 1;
        }
        double c = u.pair(b.slot, body[best].slot);
        double deficit = u.cohesionDeficit(c);
        if (deficit > 0) {
            return 1 + a.understandingPassGain * deficit * (combination[t] ? 1 : a.understandingOtherShare);
        }
        return 1 - a.understandingPassLift * u.cohesionSurplus(c);
    }

    /**
     * TAC66-26: the pass noise share of the team-mate nearest the target when he plays a place not his own under fluid
     * interchange (the passer does not know where that man will be); 0 for him at his own place, and for every side
     * without the setting. No draws.
     */
    private double interchangeTargetNoise(int i, double tx, double ty) {
        BodyComponent b = body[i];
        int best = -1;
        double bd = Double.MAX_VALUE;
        for (int j = 0; j < cached; j++) {
            BodyComponent o = body[j];
            if (j == i || o.team != b.team || injury[j] != null && injury[j].isOff()) {
                continue;
            }
            double dx = o.x - tx;
            double dy = o.y - ty;
            double d2 = dx * dx + dy * dy;
            if (d2 < bd) {
                bd = d2;
                best = j;
            }
        }
        return best < 0 ? 0 : athlete[best].interchangeNoise;
    }

    /** Lace strike and cut on a header (BKP §1.5; rare, anecdotal): draws on the {@code action:lace} fork. */
    private void laceCheck(int i, double sat, ActionRecord r) {
        if (!a.laced) {
            return;
        }
        boolean strike = lace.nextDouble() < a.laceStrikeShare;
        if (!strike) {
            return;
        }
        laceStrikes++;
        boolean cut = lace.nextDouble() < laceCutChance(sat);
        if (r != null) {
            r.laceStrike = true;
            r.laceCut = cut;
        }
        if (cut) {
            laceCuts++;
            if (injury[i] != null) {
                injury[i].injure(InjuryComponent.KNOCK, lastImpulse, pp.ticks(bp.knockTicks));
            }
        }
    }

    /** Chance that a lace strike cuts, for a ball at {@code saturation} 0..1. */
    public double laceCutChance(double saturation) {
        double p = a.laceCutChance * (1 + (a.laceCutWetFactor - 1) * saturation);
        return p > 1 ? 1 : p;
    }

    private static double horizontal(BallComponent ball, double tx, double ty) {
        double dx = tx - ball.x;
        double dy = ty - ball.y;
        return Math.sqrt(dx * dx + dy * dy);
    }

    private static double lerp(double lo, double hi, double t) {
        return lo + (hi - lo) * t;
    }

    // ---- records ---------------------------------------------------------------------------------------------------

    private ActionRecord pending;

    private void beginRecord(int i, ActionIntent intent, BallComponent ball, long tick) {
        lastNoiseFactor = 1;
        lastImpulse = 0;
        lastFoot = 0;
        if (recordCount == records.length) {
            dropped++;
            pending = null;
            return;
        }
        ActionRecord r = records[recordCount++];
        r.clear();
        r.tick = tick;
        r.actor = i >= 0 ? index[i] : -1;
        r.team = i >= 0 ? body[i].team.ordinal() : -1;
        r.intent = intent;
        r.beforeX = ball.x;
        r.beforeY = ball.y;
        r.beforeZ = ball.z;
        r.beforeVx = ball.vx;
        r.beforeVy = ball.vy;
        r.beforeVz = ball.vz;
        if (i >= 0) {
            double rvx = ball.vx - body[i].vx;
            double rvy = ball.vy - body[i].vy;
            r.incomingSpeed = Math.sqrt(rvx * rvx + rvy * rvy + ball.vz * ball.vz);
        }
        pending = r;
    }

    private ActionRecord endRecord(int outcome, BallComponent ball, double foot, double impulse, boolean handled,
            double steps) {
        ActionRecord r = pending;
        pending = null;
        if (r == null) {
            return null;
        }
        r.outcome = outcome;
        r.afterX = ball.x;
        r.afterY = ball.y;
        r.afterZ = ball.z;
        r.afterVx = ball.vx;
        r.afterVy = ball.vy;
        r.afterVz = ball.vz;
        r.afterSpin = ball.spin;
        r.footSpeed = foot;
        r.impulseNs = impulse;
        r.noiseFactor = lastNoiseFactor;
        r.handled = handled;
        r.carrySteps = steps;
        return r;
    }

    // ---- results of this tick -------------------------------------------------------------------------------------

    /** Actions recorded in the current tick. */
    public int recordCount() {
        return recordCount;
    }

    /** The k-th action of this tick (reused next tick). */
    public ActionRecord record(int k) {
        if (k < 0 || k >= recordCount) {
            throw new IndexOutOfBoundsException(k);
        }
        return records[k];
    }

    /** Actions beyond {@link #MAX_RECORDS_PER_TICK} so far (not recorded). */
    public long droppedRecords() {
        return dropped;
    }

    /** Ball actions executed so far this match. */
    public long totalActions() {
        return totalActions;
    }

    /** Headers that met the lace / that cut, so far this match. */
    public long laceStrikes() {
        return laceStrikes;
    }

    public long laceCuts() {
        return laceCuts;
    }

    /**
     * B-10 / B-11 (FUT-03 "team and era"): headers played, aerial duels (ENG-FIX1: a header the other side jumped for
     * too, won or lost, {@code challenger}), balls brought down on the chest and crosses kicked, so far this match.
     * Counters only (advisory bands), never read by the simulation.
     */
    public long headers() {
        return headers;
    }

    public long aerialDuels() {
        return aerialDuels;
    }

    public long chestControls() {
        return chestControls;
    }

    public long crosses() {
        return crosses;
    }
}
