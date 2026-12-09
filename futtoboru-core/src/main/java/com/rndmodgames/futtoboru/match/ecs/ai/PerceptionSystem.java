package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.match.ecs.Families;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.rndmodgames.futtoboru.match.ecs.MatchRoster;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.SimSystem;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.action.SkillComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.Sense;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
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
 * {@link AiParams#behindFactor} times larger. Uniform noise with the sigma of the parameter, counter-based on the
 * player's own {@code ai:perception:<index>} fork seed (A-06): a refresh stores the lagged snapshot and the ball
 * belief, and each belief about another man is computed when first read ({@link PerceptionComponent}). B-14: his
 * perception and concentration ratings scale it, and his concentration falls as his match reserve empties
 * ({@link AiParams#perceptionScale}).</li>
 * </ul>
 * Only players with a {@link PerceptionComponent} take part (worlds without AI are untouched). No allocation per tick
 * once the player set is fixed.
 */
public final class PerceptionSystem extends EntitySystem implements SimSystem {

    private final ComponentMapper<BallComponent> ballMap = ComponentMapper.getFor(BallComponent.class);

    private final MatchWorld world;
    private final AiParams p;
    private final int think;
    private final int thinks;
    private final int reaction;
    private final int history;
    /** B-06H IQ-08: the most extra reaction ticks Football sense adds (at this tick rate), 0 with sense off. */
    private final int maxExtra;

    /** A-09: the perceivers' shared roster slice (Decision reads the same one). */
    private MatchRoster.Slice players;
    private ImmutableArray<Entity> balls;
    private int cached = -1;
    private BodyComponent[] body = new BodyComponent[0];
    private PerceptionComponent[] perception = new PerceptionComponent[0];
    private InjuryComponent[] injury = new InjuryComponent[0];
    private SkillComponent[] skill = new SkillComponent[0];
    private AthleteComponent[] athlete = new AthleteComponent[0];
    /** A-06: the seed of each player's {@code ai:perception:<index>} fork, the key of his counter-based noise. */
    private long[] seed = new long[0];
    /** [history][4 * n]: x, y, vx, vy per player. */
    private double[][] past = new double[0][0];
    /** [history][6]: ball centre x, y, z (lowest point) and velocity. */
    private final double[][] pastBall;
    private long recorded;
    /** A-07: the ring slot of this tick's lagged snapshot (what a refresh this tick reads), -1 before the first. */
    private int lagged = -1;
    /** ENG-SIGHT-a: the day's sight limits, null when nothing limits sight (every refresh as before). */
    private com.rndmodgames.futtoboru.match.ecs.Sight sight;

    public PerceptionSystem(MatchWorld world) {
        super(SystemPriority.PERCEPTION);
        this.world = world;
        this.p = world.params().ai;
        this.think = world.params().thinkEveryTicks;
        this.thinks = world.params().thinksPerCycle;
        this.reaction = world.params().ticks(p.reactionTicks); // E-19d: the same reaction time at any tick rate
        this.maxExtra = p.sense ? world.params().ticks(p.senseMaxExtraTicks) : 0;
        this.history = reaction + maxExtra + 1; // IQ-08: the ring grows to reaction + maxExtra + 1
        this.pastBall = new double[history][6];
    }

    /**
     * ENG-SIGHT-a: the day's fog and unlit patches ({@link com.rndmodgames.futtoboru.match.ecs.Sight}); null or clear:
     * nothing limits sight. Read only through its {@code sightFactor}; no random draw.
     */
    public void setSight(com.rndmodgames.futtoboru.match.ecs.Sight s) {
        sight = s == null || s.clear() ? null : s;
    }

    /** ENG-SIGHT-a: the sight limits in force (null: none). */
    public com.rndmodgames.futtoboru.match.ecs.Sight sight() {
        return sight;
    }

    /** Players that perceive: a body and a perception component. */
    public static Family family() {
        return Families.all(BodyComponent.class, PerceptionComponent.class);
    }

    @Override
    public void addedToEngine(Engine engine) {
        players = world.roster().slice(family());
        balls = engine.getEntitiesFor(Families.all(BallComponent.class));
    }

    @Override
    public void update(float ignoredFrameDelta) {
        if (players.refresh() != cached) {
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
        lagged = from;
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
            BodyComponent me = body[i];
            SkillComponent sk = skill[i];
            AthleteComponent ath = athlete[i];
            double reserve = ath != null ? ath.reserve : 1;
            double scale = p.perceptionScale(sk.perception, sk.concentration, reserve);
            int at2 = from;
            long back2 = back;
            if (p.sense) {
                // B-06H IQ-07/IQ-08: Football sense scales his noise and adds late reactions, worse when tired
                double eff = Sense.effective(sk.sense, reserve, sk.condition, sk.concentration,
                        p.senseConcentrationLoss);
                scale *= Sense.noise(eff);
                int extra = world.params().ticks(Sense.extraReactionTicks(eff, Sense.fatigue(reserve, sk.condition),
                        sk.concentration, p.senseMaxExtraTicks));
                back2 = Math.min(reaction + Math.min(extra, maxExtra), recorded - 1);
                at2 = (int) ((tick - back2) % history);
            }
            if (sight != null) {
                perception[i].sight(sight, (tick - back2) * world.tickSeconds() / 60.0); // ENG-SIGHT-a
            }
            perception[i].refresh(p, i, past[at2], me.x, me.y, me.vx, me.vy, me.fx, me.fy, seed[i], tick - back2,
                    pastBall[at2], scale, p.behindScale(sk.perception));
        }
    }

    /**
     * A-07: this tick's lagged snapshot of the players (x, y, vx, vy per perceiver, in roster order), the one every
     * refresh this tick reads; null before the first tick. Read only.
     */
    double[] laggedPlayers() {
        return lagged < 0 ? null : past[lagged];
    }

    /** A-07: this tick's lagged ball (centre x, y, z and velocity); null before the first tick. Read only. */
    double[] laggedBall() {
        return lagged < 0 ? null : pastBall[lagged];
    }

    /** E-19e: square distance from a man to the true ball (the same in perception and decision this tick). */
    static double d2(BodyComponent b, BallComponent ball) {
        double dx = b.x - ball.x;
        double dy = b.y - ball.y;
        return dx * dx + dy * dy;
    }

    // ---- E-19b-6 noise and view-cone helpers, shared with PerceptionComponent's lazy beliefs (A-06) -----------

    private static final double SQRT3 = Math.sqrt(3);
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
        int n = players.refresh();
        body = players.body;
        perception = players.perception;
        injury = players.injury;
        skill = players.skill;
        athlete = players.athlete;
        seed = new long[n];
        past = new double[history][4 * n];
        for (int i = 0; i < n; i++) {
            seed[i] = world.random().fork("ai:perception:" + players.index[i]).getSeed();
            if (perception[i].size() != n) {
                throw new IllegalStateException("perception sized for " + perception[i].size() + " players, " + n
                        + " perceive");
            }
        }
        recorded = 0;
        lagged = -1;
        cached = n;
    }
}
