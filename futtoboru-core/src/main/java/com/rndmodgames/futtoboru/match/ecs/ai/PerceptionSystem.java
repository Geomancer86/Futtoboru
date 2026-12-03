package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.match.ecs.Families;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.random.SplittableRandomSource;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.SimSystem;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;

/**
 * Perception (E-15, §4.1): each player's noisy, delayed view of the ball and the other players.
 *
 * <ul>
 * <li>Every tick the true positions go into a short ring buffer; a player's beliefs come from the snapshot
 * {@link AiParams#reactionTicks} ago (reaction time), so he acts on where things were.</li>
 * <li>A player refreshes at the think rate ({@code PhysicsParams.thinkEveryTicks}: 10 Hz), staggered by player
 * ({@code (tick + i) % think == 0}), so the cost is flat over ticks.</li>
 * <li>Noise on position and velocity grows with distance; behind his back (outside the view cone) it is
 * {@link AiParams#behindFactor} times larger. Uniform noise with the sigma of the parameter (one draw per value, a
 * fixed count per refresh) from the player's own {@code ai:perception:<index>} fork. A perception rating (E-01) will
 * scale it later; everyone sees alike for now.</li>
 * </ul>
 * Only players with a {@link PerceptionComponent} take part (worlds without AI are untouched). No allocation per tick
 * once the player set is fixed.
 */
public final class PerceptionSystem extends EntitySystem implements SimSystem {

    private static final double SQRT3 = Math.sqrt(3);

    private final ComponentMapper<BodyComponent> bodyMap = ComponentMapper.getFor(BodyComponent.class);
    private final ComponentMapper<PerceptionComponent> perceptionMap = ComponentMapper.getFor(PerceptionComponent.class);
    private final ComponentMapper<InjuryComponent> injuryMap = ComponentMapper.getFor(InjuryComponent.class);
    private final ComponentMapper<IdentityComponent> idMap = ComponentMapper.getFor(IdentityComponent.class);
    private final ComponentMapper<BallComponent> ballMap = ComponentMapper.getFor(BallComponent.class);

    private final MatchWorld world;
    private final AiParams p;
    private final int think;
    private final int thinks;
    private final int reaction;
    private final int history;

    private ImmutableArray<Entity> players;
    private ImmutableArray<Entity> balls;
    private int cached = -1;
    private BodyComponent[] body = new BodyComponent[0];
    private PerceptionComponent[] perception = new PerceptionComponent[0];
    private InjuryComponent[] injury = new InjuryComponent[0];
    private RandomSource[] noise = new RandomSource[0];
    /**
     * ENG-PERF1 (A-05): the SplitMix64 state of each player's fork when it is a {@link SplittableRandomSource} (always,
     * in play): the ~89 draws per refresh advance this counter inline instead of calling through the interface. The
     * numbers are the fork's own ({@code nextDouble}), bit for bit; a fork of another kind (tests) keeps the call.
     */
    private long[] state = new long[0];
    private boolean[] inline = new boolean[0];
    /** [history][4 * n]: x, y, vx, vy per player. */
    private double[][] past = new double[0][0];
    /** [history][6]: ball centre x, y, z (lowest point) and velocity. */
    private final double[][] pastBall;
    private long recorded;

    public PerceptionSystem(MatchWorld world) {
        super(SystemPriority.PERCEPTION);
        this.world = world;
        this.p = world.params().ai;
        this.think = world.params().thinkEveryTicks;
        this.thinks = world.params().thinksPerCycle;
        this.reaction = world.params().ticks(p.reactionTicks); // E-19d: the same reaction time at any tick rate
        this.history = reaction + 1;
        this.pastBall = new double[history][6];
    }

    /** Players that perceive: a body and a perception component. */
    public static Family family() {
        return Families.all(BodyComponent.class, PerceptionComponent.class);
    }

    @Override
    public void addedToEngine(Engine engine) {
        players = engine.getEntitiesFor(family());
        balls = engine.getEntitiesFor(Families.all(BallComponent.class));
    }

    @Override
    public void update(float ignoredFrameDelta) {
        if (players.size() != cached) {
            cache();
        }
        int n = cached;
        if (n == 0 || balls.size() == 0) {
            return;
        }
        BallComponent ball = ballMap.get(balls.get(0));
        long tick = world.tickCount();
        int at = (int) (tick % history);
        double[] snap = past[at];
        for (int i = 0; i < n; i++) {
            BodyComponent b = body[i];
            snap[4 * i] = b.x;
            snap[4 * i + 1] = b.y;
            snap[4 * i + 2] = b.vx;
            snap[4 * i + 3] = b.vy;
        }
        double[] sb = pastBall[at];
        sb[0] = ball.x;
        sb[1] = ball.y;
        sb[2] = ball.z;
        sb[3] = ball.vx;
        sb[4] = ball.vy;
        sb[5] = ball.vz;
        recorded++;

        long back = Math.min(reaction, recorded - 1);
        int from = (int) ((tick - back) % history);
        int phase = (int) (tick % think);
        int stagger = 0;
        boolean banded = p.banded();
        for (int i = 0; i < n; i++) {
            int sum = phase + stagger; // (tick + i) % think == 0: both terms are below think
            stagger = stagger + 1 == think ? 0 : stagger + 1;
            if (!PhysicsParams.thinksAt(sum >= think ? sum - think : sum, think, thinks)
                    || injury[i] != null && injury[i].isOff()) {
                continue;
            }
            if (banded && !AiParams.bandThinks(tick, i, think, p.bandEvery(d2(body[i], ball)))) {
                continue; // E-19e: far from the ball, he re-reads the field less often
            }
            refresh(i, past[from], pastBall[from], tick - back);
        }
    }

    private void refresh(int i, double[] snap, double[] sb, long seen) {
        BodyComponent me = body[i];
        PerceptionComponent pc = perception[i];
        pc.seenTick = seen;

        double d = dist(me, sb[0], sb[1]);
        double k = behind(me, sb[0], sb[1], d);
        double sp = (p.ballSigmaBaseM + p.ballSigmaPerM * d) * k;
        double sv = (p.velSigmaBase + p.velSigmaPerM * d) * k;
        pc.ballX = sb[0] + u(i) * sp;
        pc.ballY = sb[1] + u(i) * sp;
        double z = sb[2] + u(i) * sp * 0.5;
        pc.ballZ = z < 0 ? 0 : z;
        pc.ballVx = sb[3] + u(i) * sv;
        pc.ballVy = sb[4] + u(i) * sv;
        pc.ballVz = sb[5];

        for (int j = 0; j < cached; j++) {
            if (j == i) {
                pc.x[j] = me.x;
                pc.y[j] = me.y;
                pc.vx[j] = me.vx;
                pc.vy[j] = me.vy;
                continue;
            }
            double ox = snap[4 * j];
            double oy = snap[4 * j + 1];
            double dj = dist(me, ox, oy);
            double kj = behind(me, ox, oy, dj);
            double s = (p.playerSigmaBaseM + p.playerSigmaPerM * dj) * kj;
            double v = (p.velSigmaBase + p.velSigmaPerM * dj) * kj;
            pc.x[j] = ox + u(i) * s;
            pc.y[j] = oy + u(i) * s;
            pc.vx[j] = snap[4 * j + 2] + u(i) * v;
            pc.vy[j] = snap[4 * j + 3] + u(i) * v;
        }
    }

    /** E-19e: square distance from a man to the true ball (the same in perception and decision this tick). */
    static double d2(BodyComponent b, BallComponent ball) {
        double dx = b.x - ball.x;
        double dy = b.y - ball.y;
        return dx * dx + dy * dy;
    }

    /** Uniform noise with unit standard deviation, from player i's fork. */
    private double u(int i) {
        double d;
        if (inline[i]) {
            long z = state[i] += SplittableRandomSource.GOLDEN_GAMMA; // SplittableRandomSource.nextDouble, inlined
            d = (SplittableRandomSource.mix64(z) >>> 11) * 0x1.0p-53;
        } else {
            d = noise[i].nextDouble();
        }
        return (2 * d - 1) * SQRT3;
    }

    private double behind(BodyComponent me, double x, double y, double d) {
        if (d < 1e-6) {
            return 1;
        }
        double c = ((x - me.x) * me.fx + (y - me.y) * me.fy) / d;
        return c < p.viewCosLimit ? p.behindFactor : 1;
    }

    private static double dist(BodyComponent me, double x, double y) {
        double dx = x - me.x;
        double dy = y - me.y;
        return Math.sqrt(dx * dx + dy * dy);
    }

    private void cache() {
        int n = players.size();
        body = new BodyComponent[n];
        perception = new PerceptionComponent[n];
        injury = new InjuryComponent[n];
        noise = new RandomSource[n];
        state = new long[n];
        inline = new boolean[n];
        past = new double[history][4 * n];
        for (int i = 0; i < n; i++) {
            Entity e = players.get(i);
            body[i] = bodyMap.get(e);
            perception[i] = perceptionMap.get(e);
            injury[i] = injuryMap.get(e);
            IdentityComponent id = idMap.get(e);
            noise[i] = world.random().fork("ai:perception:" + (id == null ? i : id.index));
            inline[i] = noise[i] instanceof SplittableRandomSource; // a fresh fork: its state is its seed
            state[i] = noise[i].getSeed();
            if (perception[i].x.length != n) {
                throw new IllegalStateException("perception sized for " + perception[i].x.length + " players, " + n
                        + " perceive");
            }
        }
        recorded = 0;
        cached = n;
    }
}
