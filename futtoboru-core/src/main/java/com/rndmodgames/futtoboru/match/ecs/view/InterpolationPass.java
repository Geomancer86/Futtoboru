package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.Arrays;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.utils.ImmutableArray;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;

/**
 * First draw pass of every frame (docs/design/MATCH_VIEWER_PLAN.md §2.3; DarkBlade has no equivalent, it draws at
 * the simulation rate). The 30 Hz simulation is shown at the display rate by blending each drawn entity's last two
 * simulated positions by the frame's alpha into its {@link ViewTransform}.
 *
 * <ul>
 * <li>{@link #capture()} stores the current simulation position as "current" and the old current as "previous".
 * {@link MatchViewer} calls it after every tick, so with several ticks in one frame "previous" is still the tick
 * just before the last one. A frame drawn after ticks nobody captured (a caller ticking the world directly) captures
 * itself: after exactly one tick that is the same; after a jump of several ticks the entity snaps (no blend across
 * the jump).</li>
 * <li>Writes only its own {@link ViewTransform}s; reads simulation components through {@link PoseSource}s. The draw
 * guard proves the simulation state is untouched.</li>
 * <li>No allocation per frame once every drawn entity has its slot.</li>
 * </ul>
 */
public final class InterpolationPass extends EntitySystem implements DrawPass {

    private final MatchWorld world;
    private final PoseSource[] sources;
    private final ImmutableArray<?>[] entities;
    private final ComponentMapper<IdentityComponent> ids = ComponentMapper.getFor(IdentityComponent.class);
    private final double[] xyz = new double[3];

    /** Slot per entity creation index. */
    private ViewTransform[] slots = new ViewTransform[32];
    /** Slots in first-capture order, for iteration. */
    private ViewTransform[] live = new ViewTransform[32];
    private int liveCount;
    private long capturedTick = -1;
    private ReplayBuffer replay;
    private double replayAt;
    private PreMatchScene intro;
    private PostMatchScene outro;
    private ShootoutScene shootout;
    private HalfTimeScene halfTime;
    private GoalCelebration celebration;
    private TrainerLife trainers;
    private SetPieceRunUp runUp;
    private KnockBack knock;
    private double lastAlpha;
    private ViewFrame mapFrame;

    public InterpolationPass(MatchWorld world, PoseSource... sources) {
        super(SystemPriority.DRAW_INTERPOLATION);
        if (world == null || sources.length == 0) {
            throw new IllegalArgumentException("a world and at least one pose source are required");
        }
        this.world = world;
        this.sources = sources.clone();
        this.entities = new ImmutableArray<?>[sources.length];
    }

    /**
     * PITCH-01a: scales the simulated positions into the frame's drawn pitch ({@link ViewFrame#pitchMap()}) as they are
     * captured; without a frame (or with the identity map) they pass through unchanged.
     */
    public InterpolationPass mapInto(ViewFrame frame) {
        this.mapFrame = frame;
        return this;
    }

    @Override
    public void addedToEngine(Engine engine) {
        for (int i = 0; i < sources.length; i++) {
            entities[i] = engine.getEntitiesFor(sources[i].family());
        }
    }

    /** Stores the simulation positions of the current tick (once per tick; a second call in the same tick is free). */
    public void capture() {
        long now = world.tickCount();
        if (now == capturedTick) {
            return;
        }
        PitchMap map = mapFrame == null ? PitchMap.IDENTITY : mapFrame.pitchMap();
        boolean mapped = !map.identity();
        for (int s = 0; s < sources.length; s++) {
            PoseSource source = sources[s];
            ImmutableArray<?> list = entities[s];
            if (list == null) {
                continue;
            }
            for (int i = 0; i < list.size(); i++) {
                Entity e = (Entity) list.get(i);
                ViewTransform t = slot(e);
                source.read(e, xyz);
                if (mapped) {
                    xyz[0] = map.x(xyz[0]);
                    xyz[1] = map.y(xyz[1]);
                }
                if (t.tick >= 0 && t.tick == now - 1) {
                    t.prevX = t.currX;
                    t.prevY = t.currY;
                    t.prevZ = t.currZ;
                } else {
                    t.prevX = xyz[0];
                    t.prevY = xyz[1];
                    t.prevZ = xyz[2];
                }
                t.currX = xyz[0];
                t.currY = xyz[1];
                t.currZ = xyz[2];
                t.tick = now;
            }
        }
        capturedTick = now;
    }

    @Override
    public void draw(FrameContext frame) {
        if (replay != null) {
            for (int i = 0; i < liveCount && i < replay.entities(); i++) {
                ViewTransform t = live[i];
                t.x = replay.sample(replayAt, i, 0);
                t.y = replay.sample(replayAt, i, 1);
                t.z = replay.sample(replayAt, i, 2);
            }
            if (replay.hasTrainers()) {
                for (int team = 0; team < 2; team++) {
                    int key = (int) replay.trainerAt(replayAt, team, ReplayBuffer.T_MAN);
                    ViewTransform t = key < 0 || key >= slots.length ? null : slots[key];
                    if (t != null) {
                        t.x = replay.trainerAt(replayAt, team, ReplayBuffer.T_MX);
                        t.y = replay.trainerAt(replayAt, team, ReplayBuffer.T_MY);
                    }
                }
            }
            return;
        }
        capture();
        double a = frame.alpha();
        a = a < 0 ? 0 : (a > 1 ? 1 : a);
        for (int i = 0; i < liveCount; i++) {
            ViewTransform t = live[i];
            t.x = (float) (t.prevX + (t.currX - t.prevX) * a);
            t.y = (float) (t.prevY + (t.currY - t.prevY) * a);
            t.z = (float) (t.prevZ + (t.currZ - t.prevZ) * a);
        }
        if (intro != null && intro.active()) {
            intro.apply(this);
        }
        if (shootout != null && shootout.active()) {
            shootout.apply(this); // ER66-09b
        }
        if (outro != null && outro.active()) {
            outro.apply(this);
        }
        if (halfTime != null && halfTime.active()) {
            halfTime.apply(this);
        }
        if (celebration != null) {
            celebration.apply(this, frame.viewSeconds(), world.tickSeconds());
        }
        lastAlpha = a;
        placeHelped();
        placeRunUp();
        placeKnock(frame.viewSeconds());
    }

    /** ANIM-07: the knock-back of men shouldered in a charge (set by {@link ActorPass}). */
    void setKnock(KnockBack knock) {
        this.knock = knock;
    }

    /** ANIM-07: adds each running knock-back to the drawn position (once per frame; the sim spot is untouched). */
    void placeKnock(double now) {
        if (knock == null || replay != null) {
            return;
        }
        int n = Math.min(knock.size(), slots.length);
        for (int key = 0; key < n; key++) {
            ViewTransform t = slots[key];
            if (t != null && knock.active(key, now)) {
                t.x += (float) knock.offsetX(key, now);
                t.y += (float) knock.offsetY(key, now);
            }
        }
    }

    /** ANIM-03: the trainers' view state (set by {@link ActorPass}); the man being helped off is drawn where it says. */
    void setTrainers(TrainerLife trainers) {
        this.trainers = trainers;
    }

    /** ANIM-06: the set-piece taker's run-up (set by {@link ActorPass}). */
    void setRunUp(SetPieceRunUp runUp) {
        this.runUp = runUp;
    }

    /** Shifts the run-up man from his simulated spot by the view's offset (drawn position only). */
    void placeRunUp() {
        if (runUp == null || replay != null || runUp.man() < 0) {
            return;
        }
        int key = runUp.man();
        ViewTransform t = key >= slots.length ? null : slots[key];
        if (t != null) {
            t.x = (float) (t.prevX + (t.currX - t.prevX) * lastAlpha + runUp.offsetX());
            t.y = (float) (t.prevY + (t.currY - t.prevY) * lastAlpha + runUp.offsetY());
        }
    }

    /** Puts the man a trainer is helping off at his drawn spot (the simulation has already laid him beyond the line). */
    void placeHelped() {
        if (trainers == null || replay != null) {
            return;
        }
        for (int team = 0; team < 2; team++) {
            int key = trainers.helpKey(team);
            ViewTransform t = key < 0 || key >= slots.length ? null : slots[key];
            if (t != null) {
                t.x = (float) trainers.helpX(team);
                t.y = (float) trainers.helpY(team);
            }
        }
    }

    /** F-21: the pre-match scene that overrides the drawn positions of players and officials while it plays. */
    void setIntro(PreMatchScene scene) {
        this.intro = scene;
    }

    /** ANIM-04: the full-time scene that overrides the drawn positions while it plays. */
    void setOutro(PostMatchScene scene) {
        this.outro = scene;
    }

    /** ER66-09b: the shoot-out scene that overrides the drawn positions (men and ball) while it plays. */
    void setShootout(ShootoutScene scene) {
        this.shootout = scene;
    }

    /** ANIM-05: the half-time scene that overrides the drawn positions while it plays. */
    void setHalfTime(HalfTimeScene scene) {
        this.halfTime = scene;
    }

    /** ANIM-05: the scorer's team-mates who come to shake his hand (drawn positions only). */
    void setCelebration(GoalCelebration celebration) {
        this.celebration = celebration;
    }

    /**
     * Shows recorded poses instead of the simulation's (goal replay): frame position {@code at} of {@code clip},
     * blended; the view transforms only, nothing else is touched. {@code null} returns to the live blend.
     */
    void setReplay(ReplayBuffer clip, double at) {
        this.replay = clip;
        this.replayAt = at;
    }

    /** The clip shown instead of the live match, or null. */
    ReplayBuffer replay() {
        return replay;
    }

    double replayAt() {
        return replayAt;
    }

    /** The entity's view transform, or null when no source reads it (or nothing was captured yet). */
    public ViewTransform of(Entity entity) {
        IdentityComponent id = ids.get(entity);
        if (id == null || id.index >= slots.length) {
            return null;
        }
        return slots[id.index];
    }

    /** Number of entities with a view transform. */
    public int size() {
        return liveCount;
    }

    /**
     * The {@code i}-th view transform (0..size-1), in first-capture order (pose sources in order, each in creation
     * order).
     */
    public ViewTransform get(int i) {
        if (i < 0 || i >= liveCount) {
            throw new IndexOutOfBoundsException(i + " of " + liveCount);
        }
        return live[i];
    }

    private ViewTransform slot(Entity e) {
        IdentityComponent id = ids.get(e);
        if (id == null) {
            throw new IllegalStateException("drawn entity without IdentityComponent");
        }
        int index = id.index;
        if (index >= slots.length) {
            slots = Arrays.copyOf(slots, Math.max(index + 1, slots.length * 2));
        }
        ViewTransform t = slots[index];
        if (t == null) {
            t = new ViewTransform(e);
            t.liveIndex = liveCount;
            slots[index] = t;
            if (liveCount == live.length) {
                live = Arrays.copyOf(live, live.length * 2);
            }
            live[liveCount++] = t;
        }
        return t;
    }
}
