package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.Arrays;

import com.badlogic.ashley.core.ComponentMapper;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionCommand;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.body.MoveCommand;

/**
 * View-side ring buffer of drawn poses for the goal replay (E-21j, D24): the position of every drawn entity (ball,
 * bodies, officials, in {@link InterpolationPass} order) at each of the last {@code capacity} simulation ticks.
 * Pre-allocated on the first record and never grown, so memory is bounded; it only copies {@link ViewTransform}s, it
 * never reads or writes simulation state.
 *
 * <p>E-21j-FIX: each frame also keeps what the sprite chooser reads per man (velocity, facing, down / injury / charge /
 * stumble / wind-up / celebrate, action cue), so a replay draws the men as they were, not as they are now.
 */
public final class ReplayBuffer {

    /** About 20 s at 30 Hz. */
    public static final int DEFAULT_TICKS = 20 * 30;

    private final int capacity;
    private final long[] ticks;
    private float[] data;
    /** {@link #VIEW} floats per entity per frame: the pose state of the man (see the constants). */
    private float[] view;
    private final ComponentMapper<BodyComponent> bodies = ComponentMapper.getFor(BodyComponent.class);
    private final ComponentMapper<BallComponent> balls = ComponentMapper.getFor(BallComponent.class);
    private final ComponentMapper<InjuryComponent> injuries = ComponentMapper.getFor(InjuryComponent.class);
    private final ComponentMapper<MoveCommand> commands = ComponentMapper.getFor(MoveCommand.class);
    private final ComponentMapper<ActionCommand> actionCommands = ComponentMapper.getFor(ActionCommand.class);
    private final ComponentMapper<PossessionComponent> possessions = ComponentMapper.getFor(PossessionComponent.class);
    private final ComponentMapper<IdentityComponent> ids = ComponentMapper.getFor(IdentityComponent.class);
    private final ComponentMapper<AthleteComponent> athletes = ComponentMapper.getFor(AthleteComponent.class);
    private final ComponentMapper<PlayStateComponent> playStates = ComponentMapper.getFor(PlayStateComponent.class);
    private static final PoseCues.Cue[] CUES = PoseCues.Cue.values();
    private int entities;
    private long written;
    /** ANIM-02: the two trainers per frame, {@link #TRAINER} floats each (x, y, animation, direction). */
    private float[] trainers;
    public static final int TRAINER = 9;
    /** ANIM-03 adds the man he helps off: his key (-1 none), drawn position and velocity. */
    public static final int T_X = 0, T_Y = 1, T_ANIM = 2, T_DIR = 3, T_MAN = 4, T_MX = 5, T_MY = 6, T_MVX = 7, T_MVY = 8;

    /** Floats of pose state per entity per frame. */
    public static final int VIEW = 11;
    public static final int VX = 0, VY = 1, VZ = 2, FACING = 3, SPIN = 4, SATURATION = 5, FLAGS = 6, INJURY = 7,
            CUE = 8, CUE_AGE = 9, CUE_HEADING = 10;
    public static final int F_BODY = 1, F_DOWN = 2, F_CHARGE = 4, F_STUMBLE = 8, F_WINDUP = 16, F_CELEBRATE = 32,
            F_BALL = 64, F_DEJECTED = 128, F_HOLD = 256,
            F_ARMS = 512, F_HANDSHAKE = 1024,
            /** VIEW-DIVE: a keeper in the air of his dive / on the ground after it (read from the body). */
            F_DIVE = 2048, F_DIVED = 4096,
            /** ANIM-09: worn out (match reserve), and bare-headed after a gust took his cap. */
            F_TIRED = 8192, F_BARE = 16384, F_STOPPED = 32768;

    public ReplayBuffer(int capacity) {
        if (capacity < 2) {
            throw new IllegalArgumentException("capacity " + capacity);
        }
        this.capacity = capacity;
        this.ticks = new long[capacity];
    }

    /** Stores the current (last captured) position of every entity as one more frame. */
    public void record(InterpolationPass interpolation, long tick) {
        record(interpolation, tick, null);
    }

    /** As {@link #record(InterpolationPass, long)}, and with {@code frame} also the pose state of every man. */
    public void record(InterpolationPass interpolation, long tick, ViewFrame frame) {
        if (data == null) {
            if (interpolation.size() == 0) {
                return;
            }
            entities = interpolation.size();
            data = new float[capacity * entities * 3];
            view = new float[capacity * entities * VIEW];
        }
        if (frame != null && trainers == null) {
            trainers = new float[capacity * 2 * TRAINER];
        }
        int slot = (int) (written % capacity);
        int base = slot * entities * 3;
        int n = Math.min(entities, interpolation.size());
        for (int i = 0; i < n; i++) {
            ViewTransform t = interpolation.get(i);
            data[base + i * 3] = (float) t.currX();
            data[base + i * 3 + 1] = (float) t.currY();
            data[base + i * 3 + 2] = (float) t.currZ();
        }
        recordView(interpolation, frame, slot, n);
        if (frame != null) {
            TrainerLife life = frame.trainers();
            for (int team = 0; team < 2; team++) {
                int o = (slot * 2 + team) * TRAINER;
                trainers[o + T_X] = (float) life.x(team);
                trainers[o + T_Y] = (float) life.y(team);
                trainers[o + T_ANIM] = life.anim(team);
                trainers[o + T_DIR] = life.dir(team);
                trainers[o + T_MAN] = life.helpKey(team);
                trainers[o + T_MX] = (float) life.helpX(team);
                trainers[o + T_MY] = (float) life.helpY(team);
                trainers[o + T_MVX] = (float) life.helpVx(team);
                trainers[o + T_MVY] = (float) life.helpVy(team);
            }
        }
        ticks[slot] = tick;
        written++;
    }

    private void recordView(InterpolationPass interpolation, ViewFrame frame, int slot, int n) {
        int base = slot * entities * VIEW;
        double ballX = 0;
        double ballY = 0;
        PossessionComponent possession = null;
        com.badlogic.ashley.core.Entity ballPlay = null;
        for (int i = 0; i < n; i++) {
            ViewTransform b = interpolation.get(i);
            if (balls.get(b.entity) != null) {
                possession = possessions.get(b.entity);
                ballPlay = b.entity;
                ballX = b.currX();
                ballY = b.currY();
                break;
            }
        }
        double dt = frame == null ? 1.0 / 30 : frame.tickSeconds();
        for (int i = 0; i < n; i++) {
            ViewTransform t = interpolation.get(i);
            int o = base + i * VIEW;
            Arrays.fill(view, o, o + VIEW, 0f);
            view[o + CUE_HEADING] = Float.NaN;
            BodyComponent body = bodies.get(t.entity);
            BallComponent ball = balls.get(t.entity);
            if (body != null) {
                int flags = F_BODY;
                view[o + VX] = (float) body.vx;
                view[o + VY] = (float) body.vy;
                view[o + FACING] = (float) body.facing();
                if (body.isDown()) {
                    flags |= F_DOWN;
                }
                InjuryComponent injury = injuries.get(t.entity);
                view[o + INJURY] = injury == null ? 0 : injury.state;
                MoveCommand cmd = commands.get(t.entity);
                if (cmd != null && cmd.charge) {
                    flags |= F_CHARGE;
                }
                if (!body.isDown() && body.stumbleTicks > 0) {
                    flags |= F_STUMBLE;
                }
                if (body.diveTicks > 0) {
                    flags |= F_DIVE;
                } else if (body.diveRecoverTicks > 0) {
                    flags |= F_DIVED;
                }
                ActionCommand armed = actionCommands.get(t.entity);
                if (armed != null) {
                    double dx = ballX - t.currX();
                    double dy = ballY - t.currY();
                    if (PoseCues.windup(armed.intent, armed.result == ActionCommand.RESULT_PENDING,
                            Math.sqrt(dx * dx + dy * dy))) {
                        flags |= F_WINDUP;
                    }
                }
                if (frame != null) {
                    int key = ids.get(t.entity).index;
                    double now = frame.viewSeconds();
                    view[o + CUE] = frame.cues().cue(key, now).ordinal();
                    view[o + CUE_AGE] = (float) frame.cues().age(key, now);
                    view[o + CUE_HEADING] = (float) frame.cues().heading(key);
                    boolean keeper = ViewKeepers.keeper(interpolation.getEngine(), body); // VIEW-NOKEEPER
                    if (frame.moment().celebrating(body.team, body.slot, keeper, now)) {
                        flags |= F_CELEBRATE;
                    }
                    if (frame.celebration().celebrating(body.team, body.slot, now)) {
                        flags |= F_ARMS;
                    }
                    if (frame.celebration().handshaking(key)) {
                        flags |= F_HANDSHAKE;
                    }
                    if (frame.moment().dejected(body.team, body.slot, keeper, now)) {
                        flags |= F_DEJECTED;
                    }
                    if (possession != null && possession.held && possession.holderIndex == ids.get(t.entity).index) {
                        flags |= F_HOLD;
                    }
                    AthleteComponent athlete = athletes.get(t.entity);
                    if (athlete != null && IndexActorSprites.tired(athlete.reserve)) {
                        flags |= F_TIRED;
                    }
                    if (frame.capWind().bare(body.team.ordinal(), body.slot)) {
                        flags |= F_BARE;
                    }
                    PlayStateComponent play = ballPlay == null ? null : playStates.get(ballPlay);
                    if (play != null && play.stopped()) {
                        flags |= F_STOPPED;
                    }
                }
                view[o + FLAGS] = flags;
            } else if (ball != null) {
                view[o + VX] = (float) ball.vx;
                view[o + VY] = (float) ball.vy;
                view[o + VZ] = (float) ball.vz;
                view[o + SPIN] = (float) ball.spin;
                view[o + SATURATION] = (float) ball.saturation;
                view[o + FLAGS] = F_BALL;
            } else {
                // officials without a body: the drawn velocity comes from the positions
                view[o + VX] = (float) ((t.currX() - t.prevX()) / dt);
                view[o + VY] = (float) ((t.currY() - t.prevY()) / dt);
                if (frame != null) {
                    // ANIM-02: an umpire's flag, the referee's signal
                    int key = ids.get(t.entity).index;
                    double now = frame.viewSeconds();
                    view[o + CUE] = frame.cues().cue(key, now).ordinal();
                    view[o + CUE_AGE] = (float) frame.cues().age(key, now);
                }
            }
        }
    }

    /** Copies the recorded pose state of entity {@code e} at frame position {@code k} (nearest earlier frame) into {@code p}. */
    void fillPose(double k, int e, ActorSprites.Pose p, double tickSeconds) {
        if (view == null || e >= entities || size() == 0) {
            return;
        }
        int k0 = (int) Math.max(0, Math.min(size() - 1, Math.floor(k)));
        int o = slotOf(k0) * entities * VIEW + e * VIEW;
        p.vx = view[o + VX];
        p.vy = view[o + VY];
        p.vz = view[o + VZ];
        p.spin = view[o + SPIN];
        p.saturation = view[o + SATURATION];
        int flags = (int) view[o + FLAGS];
        if ((flags & F_BODY) != 0) {
            p.facing = view[o + FACING];
            p.hasFacing = true;
            p.down = (flags & F_DOWN) != 0;
            p.injury = (int) view[o + INJURY];
            p.charge = (flags & F_CHARGE) != 0;
            p.stumble = (flags & F_STUMBLE) != 0;
            p.windup = (flags & F_WINDUP) != 0;
            p.celebrate = (flags & F_CELEBRATE) != 0;
            p.arms = (flags & F_ARMS) != 0;
            p.handshake = (flags & F_HANDSHAKE) != 0;
            p.diving = (flags & F_DIVE) != 0;
            p.dived = (flags & F_DIVED) != 0;
            p.dejected = (flags & F_DEJECTED) != 0;
            p.holding = (flags & F_HOLD) != 0;
            p.tired = (flags & F_TIRED) != 0;
            p.bare = (flags & F_BARE) != 0;
            p.stopped = (flags & F_STOPPED) != 0;
            p.cue = CUES[(int) view[o + CUE]];
            p.cueAge = view[o + CUE_AGE] + (k - k0) * tickSeconds;
            p.cueHeading = view[o + CUE_HEADING];
        } else if ((flags & F_BALL) == 0) {
            p.cue = CUES[(int) view[o + CUE]];
            p.cueAge = view[o + CUE_AGE] + (k - k0) * tickSeconds;
        }
    }

    /** Whether the trainers were recorded with the frames. */
    boolean hasTrainers() {
        return trainers != null && size() > 0;
    }

    /** Trainer {@code team}'s field ({@link #T_X} ...) at frame position {@code k} (nearest earlier frame). */
    float trainerAt(double k, int team, int field) {
        int k0 = (int) Math.max(0, Math.min(size() - 1, Math.floor(k)));
        return trainers[(slotOf(k0) * 2 + team) * TRAINER + field];
    }

    /** Recorded pose value ({@link #FACING} ...) of entity {@code e} at frame {@code k}. */
    public float viewAt(int k, int e, int field) {
        return view[slotOf(k) * entities * VIEW + e * VIEW + field];
    }

    /** Frames held (at most the capacity). */
    public int size() {
        return (int) Math.min(written, capacity);
    }

    public int capacity() {
        return capacity;
    }

    /** Entities per frame. */
    public int entities() {
        return entities;
    }

    /** Simulation tick of frame {@code k} (0 = oldest held). */
    public long tickAt(int k) {
        return ticks[slotOf(k)];
    }

    /** Component {@code axis} (0 x, 1 y, 2 z) of entity {@code e} at frame position {@code k}, blended between frames. */
    public float sample(double k, int e, int axis) {
        int k0 = (int) Math.floor(k);
        int last = size() - 1;
        if (k0 >= last) {
            return at(last, e, axis);
        }
        if (k0 < 0) {
            return at(0, e, axis);
        }
        float a = at(k0, e, axis);
        float b = at(k0 + 1, e, axis);
        return (float) (a + (b - a) * (k - k0));
    }

    public float at(int k, int e, int axis) {
        return data[slotOf(k) * entities * 3 + e * 3 + axis];
    }

    private int slotOf(int k) {
        if (k < 0 || k >= size()) {
            throw new IndexOutOfBoundsException(k + " of " + size());
        }
        return (int) ((written - size() + k) % capacity);
    }

    /** Replaces this buffer's frames with a chronological copy of {@code other} (same capacity; arrays allocated once). */
    public void copyFrom(ReplayBuffer other) {
        copyLast(other, Integer.MAX_VALUE);
    }

    /**
     * MD-02d: replaces this buffer's frames with a chronological copy of the last {@code frames} frames of
     * {@code other} (all it holds when it holds fewer); same capacity.
     */
    public void copyLast(ReplayBuffer other, int frames) {
        if (other.capacity != capacity) {
            throw new IllegalArgumentException("capacity differs");
        }
        if (other.data == null) {
            written = 0;
            return;
        }
        if (data == null || entities != other.entities) {
            data = new float[capacity * other.entities * 3];
            view = new float[capacity * other.entities * VIEW];
            entities = other.entities;
        }
        if (other.trainers != null && trainers == null) {
            trainers = new float[capacity * 2 * TRAINER];
        }
        int n = Math.max(0, Math.min(frames, other.size()));
        int skip = other.size() - n;
        int stride = entities * 3;
        for (int k = 0; k < n; k++) {
            int s = other.slotOf(skip + k);
            System.arraycopy(other.data, s * stride, data, k * stride, stride);
            System.arraycopy(other.view, s * entities * VIEW, view, k * entities * VIEW, entities * VIEW);
            if (other.trainers != null) {
                System.arraycopy(other.trainers, s * 2 * TRAINER, trainers, k * 2 * TRAINER, 2 * TRAINER);
            }
            ticks[k] = other.ticks[s];
        }
        written = n;
    }
}
