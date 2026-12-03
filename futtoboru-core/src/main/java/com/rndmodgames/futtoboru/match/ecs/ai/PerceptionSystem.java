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
 * belief, and each belief about another man is computed when first read ({@link PerceptionComponent}). A perception
 * rating (E-01) will scale it later; everyone sees alike for now.</li>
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

    /** A-09: the perceivers' shared roster slice (Decision reads the same one). */
    private MatchRoster.Slice players;
    private ImmutableArray<Entity> balls;
    private int cached = -1;
    private BodyComponent[] body = new BodyComponent[0];
    private PerceptionComponent[] perception = new PerceptionComponent[0];
    private InjuryComponent[] injury = new InjuryComponent[0];
    /** A-06: the seed of each player's {@code ai:perception:<index>} fork, the key of his counter-based noise. */
    private long[] seed = new long[0];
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
            perception[i].refresh(p, i, past[from], me.x, me.y, me.vx, me.vy, me.fx, me.fy, seed[i], tick - back,
                    pastBall[from]);
        }
    }

    /** E-19e: square distance from a man to the true ball (the same in perception and decision this tick). */
    static double d2(BodyComponent b, BallComponent ball) {
        double dx = b.x - ball.x;
        double dy = b.y - ball.y;
        return dx * dx + dy * dy;
    }

    private void cache() {
        int n = players.refresh();
        body = players.body;
        perception = players.perception;
        injury = players.injury;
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
        cached = n;
    }
}
