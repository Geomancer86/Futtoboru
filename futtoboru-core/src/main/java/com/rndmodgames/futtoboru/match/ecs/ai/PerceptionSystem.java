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
    /** E-19b-6: the noise factor in front (1) and behind ({@link AiParams#behindFactor}), indexed by {@link #side}. */
    private final double[] kSide = {1, 1};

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
        double lim = p.viewCosLimit;
        double lim2 = lim * lim;
        kSide[1] = p.behindFactor;
        boolean fast = inline[i];
        long st = state[i]; // E-19b-6: the fork's counter in a register for the refresh, stored back at the end

        double bx = sb[0] - me.x;
        double by = sb[1] - me.y;
        double bd2 = bx * bx + by * by;
        double d = Math.sqrt(bd2);
        double k = kSide[side(bx * me.fx + by * me.fy, bd2, d, lim, lim2)];
        double sp = (p.ballSigmaBaseM + p.ballSigmaPerM * d) * k;
        double sv = (p.velSigmaBase + p.velSigmaPerM * d) * k;
        pc.ballX = sb[0] + u(i, st += GAMMA, fast) * sp;
        pc.ballY = sb[1] + u(i, st += GAMMA, fast) * sp;
        double z = sb[2] + u(i, st += GAMMA, fast) * sp * 0.5;
        pc.ballZ = z < 0 ? 0 : z;
        pc.ballVx = sb[3] + u(i, st += GAMMA, fast) * sv;
        pc.ballVy = sb[4] + u(i, st += GAMMA, fast) * sv;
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
            double dx = ox - me.x;
            double dy = oy - me.y;
            double dd = dx * dx + dy * dy;
            double dj = Math.sqrt(dd);
            double kj = kSide[side(dx * me.fx + dy * me.fy, dd, dj, lim, lim2)];
            double s = (p.playerSigmaBaseM + p.playerSigmaPerM * dj) * kj;
            double v = (p.velSigmaBase + p.velSigmaPerM * dj) * kj;
            pc.x[j] = ox + u(i, st += GAMMA, fast) * s;
            pc.y[j] = oy + u(i, st += GAMMA, fast) * s;
            pc.vx[j] = snap[4 * j + 2] + u(i, st += GAMMA, fast) * v;
            pc.vy[j] = snap[4 * j + 3] + u(i, st += GAMMA, fast) * v;
        }
        state[i] = st;
    }

    /** E-19e: square distance from a man to the true ball (the same in perception and decision this tick). */
    static double d2(BodyComponent b, BallComponent ball) {
        double dx = b.x - ball.x;
        double dy = b.y - ball.y;
        return dx * dx + dy * dy;
    }

    private static final long GAMMA = SplittableRandomSource.GOLDEN_GAMMA;

    /**
     * Uniform noise with unit standard deviation, from player i's fork: with {@code fast} (a SplittableRandomSource),
     * {@code z} is the fork's advanced counter and this is its {@code nextDouble}, inlined; else the fork's own call.
     */
    private double u(int i, long z, boolean fast) {
        return fast ? unit(SplittableRandomSource.mix64(z) >>> 11) : (2 * noise[i].nextDouble() - 1) * SQRT3;
    }

    /** {@link #SQRT3} times 2^-52, exact (a power-of-two scale). */
    private static final double SQRT3_ULP = SQRT3 * 0x1.0p-52;

    /**
     * The noise of the 53 random bits {@code k}: {@code (2 * d - 1) * SQRT3} with {@code d = k * 2^-53}. E-19b-6:
     * {@code 2 * d - 1} is {@code (k - 2^52) * 2^-52} exactly and a power-of-two scale commutes with the rounding of
     * the product, so one subtraction and one product give the same double ({@link #unitBefore}).
     */
    static double unit(long k) {
        return (double) (k - (1L << 52)) * SQRT3_ULP;
    }

    /** The noise as it was before E-19b-6 (the reference {@link #unit} must match). */
    static double unitBefore(long k) {
        double d = k * 0x1.0p-53;
        return (2 * d - 1) * SQRT3;
    }

    /** From the square distance {@link #NEAR_HI} up, the root is surely not under {@link #NEAR_M}. */
    private static final double NEAR_M = 1e-6;
    private static final double NEAR_HI = 1.01e-12;
    /** Relative margin of the squared view test: far above its rounding error (a few 2^-53), so it never lies. */
    private static final double SQ_MARGIN = 0x1p-40;

    /**
     * 1 when the target lies outside the view cone, else 0 (an index into {@link #kSide}): {@code dot / d < lim}, with
     * {@code dot} the target vector on the facing, {@code d2} its square length and {@code d} the root of {@code d2};
     * never behind closer than {@link #NEAR_M}. E-19b-6: for a negative limit (the field's) it is decided on squares
     * and signs, with no division, no wait on the root and no branch on the answer (a mispredicted branch here was a
     * quarter of the system's time); when the squares are within {@link #SQ_MARGIN} of the limit, or for other limits,
     * by {@link #behind}. The answer is the old quotient's, bit for bit ({@link #behindExact}).
     */
    static int side(double dot, double d2, double d, double lim, double lim2) {
        if (d2 >= NEAR_HI && lim < 0 && lim > -1e100 && lim2 > 1e-200) {
            double a = dot * dot;
            double b = lim2 * d2;
            double t = b - a;
            // settled unless the squares are within the margin (rare, so this branch is predicted) and dot < 0;
            // then behind iff dot < 0 and a > b: both sign bits set (a dot of -0 gives a = 0 and t = b > 0, and t is
            // never -0 here). Java compiles a comparison's value to a branch, hence the sign bits.
            if (Math.abs(t) > b * SQ_MARGIN || dot >= 0) {
                return (int) ((Double.doubleToRawLongBits(t) & Double.doubleToRawLongBits(dot)) >>> 63);
            }
        }
        return behind(dot, d2, d, lim, lim2) ? 1 : 0;
    }

    /**
     * True when the target lies outside the view cone ({@link #side}); squares settle it away from the limit, else the
     * exact quotient.
     */
    static boolean behind(double dot, double d2, double d, double lim, double lim2) {
        if (d2 >= NEAR_HI && lim < 0 && lim > -1e100 && lim2 > 1e-200) {
            // a quotient of +-0 or more is not below a negative limit, else the squares settle it
            double a = dot * dot;
            double b = lim2 * d2;
            double m = b * SQ_MARGIN;
            boolean yes = dot < 0 & a > b + m;
            if (yes | dot >= 0 | a < b - m) {
                return yes;
            }
        } else if (d2 >= NEAR_HI && lim > 0 && lim < 1e100 && lim2 > 1e-200) {
            // a quotient of +-0 or less is below a positive limit, else the squares settle it
            double a = dot * dot;
            double b = lim2 * d2;
            double m = b * SQ_MARGIN;
            boolean yes = dot <= 0 | a < b - m;
            if (yes | a > b + m) {
                return yes;
            }
        }
        return behindExact(dot, d, lim);
    }

    /** The view test as it was before E-19b-6 (the reference {@link #behind} must match). */
    static boolean behindExact(double dot, double d, double lim) {
        return d >= NEAR_M && dot / d < lim;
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
