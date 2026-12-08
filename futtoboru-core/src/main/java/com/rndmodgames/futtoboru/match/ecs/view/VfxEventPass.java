// Shape of DarkBlade's VfxEventSystem (simulation facts to a view event queue once per tick), ported under D23/D24.
package com.rndmodgames.futtoboru.match.ecs.view;

import java.time.LocalDateTime;
import java.util.Arrays;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallSystem;
import com.rndmodgames.futtoboru.match.ecs.body.ContactRecord;
import com.rndmodgames.futtoboru.match.ecs.body.ContactSystem;
import com.rndmodgames.futtoboru.match.ecs.laws.OfficialComponent;

/**
 * VFX-01 (E-21d, rule 3): turns what the match did into view events for {@link ParticlePass}, read only, once per
 * new simulation tick: a ball landing from the air (the ball's ground contact counter, as the event detector reads
 * it; in a puddle also a splash, VIEW-SURFACE), a header (the tick's action records), a strike of the woodwork
 * (the ball system's frame contacts, the same fact {@code ChanceDetector} logs as WOODWORK). On a cold day (the kick-off's month, frozen ground or snow) every
 * man on the pitch breathes out a cloud now and then, on a rhythm of the view clock fixed per man by the match's
 * {@link ViewFrame#vfxSeed()}. Nothing here touches the simulation; replays and the pre-match scene feed nothing.
 */
public final class VfxEventPass extends EntitySystem implements DrawPass {

    /** A landing slower than this (m/s) throws nothing up. placeholder (D30) */
    static final double BOUNCE_MIN_SPEED = 2.5;
    /** Ball speed (m/s) that gives a full-strength burst. placeholder (D30) */
    static final double FULL_SPEED = 16.0;
    /** Height of a man's mouth, m. */
    static final double MOUTH_Z = 1.65;
    /** Seconds between two breaths of a man, shortest and longest. placeholder (D30) */
    static final double BREATH_MIN_S = 2.2;
    static final double BREATH_MAX_S = 3.4;
    /** Men whose breath is followed (players and officials; any beyond are skipped). */
    static final int MAX_MEN = 64;
    private static final double BALL_RADIUS = 0.11;
    /** C-10: speed lost in one tick (m/s) that throws up turf as a slide, and the drop of a full-strength one. placeholder (D30) */
    static final double SLIDE_DROP = 2.5;
    static final double SLIDE_FULL_DROP = 8.0;
    /** A shot's foot speed (m/s) at full strength; the keeper's incoming speed that counts as a dive. placeholder (D30) */
    static final double SHOT_FULL_SPEED = 28.0;
    static final double DIVE_MIN_SPEED = 9.0;
    /** A man in water splashes on every this many ticks of his own (staggered by his index); lowest speed (m/s) to splash. */
    static final int STEP_EVERY_TICKS = 9;
    static final double STEP_MIN_SPEED = 2.0;
    /** At most this many slides and steps per tick (the ring holds 64). */
    static final int MAX_MOTION_EVENTS = 4;

    private final ViewFrame view;
    private final InterpolationPass interpolation;
    private final ComponentMapper<IdentityComponent> ids = ComponentMapper.getFor(IdentityComponent.class);
    private final ComponentMapper<OfficialComponent> officials = ComponentMapper.getFor(OfficialComponent.class);
    private final ComponentMapper<BallComponent> balls = ComponentMapper.getFor(BallComponent.class);
    private long lastTick = Long.MIN_VALUE;
    private int lastGroundContacts = -1;
    private long lastFrameContacts = -1;
    private final long[] breathSlot = new long[MAX_MEN];
    private final double[] lastVx = new double[MAX_MEN];
    private final double[] lastVy = new double[MAX_MEN];
    private final long[] lastMotionTick = new long[MAX_MEN];
    private double cold;
    private final AtmosphereEmitters atmosphere;
    private final Fireworks fireworks;
    private final PressPhotographers press = new PressPhotographers();
    private final Squibs squibs;

    public VfxEventPass(ViewFrame view, InterpolationPass interpolation) {
        super(SystemPriority.DRAW_EVENTS);
        this.view = view;
        this.interpolation = interpolation;
        this.atmosphere = new AtmosphereEmitters(view);
        this.fireworks = new Fireworks(view);
        this.squibs = new Squibs(view);
        Arrays.fill(breathSlot, Long.MIN_VALUE);
        Arrays.fill(lastMotionTick, Long.MIN_VALUE);
    }

    @Override
    public void draw(FrameContext frame) {
        boolean on = view.quality().on(ParticlePass.MODULE);
        boolean live = !view.replaying() && (view.intro() == null || !view.intro().active());
        if (view.tick() != lastTick) {
            lastTick = view.tick();
            readTick(on && live);
        }
        cold = coldness(view.kickOff(), view.surface(), view.wetness());
        // E-03: with an atmosphere context the era table also has a say over breath; none = the old, ungated look
        boolean breathAllowed = view.atmosphere() == null || AtmosphereEmitters.allowed(view, AtmosphereEmitters.BREATH);
        if (on && live && cold > 0 && breathAllowed) {
            breathe();
        }
        if (on && live) {
            atmosphere.emit();
            fireworks.emit();
            press.emit(view);
            squibs.emit();
            refereeLooksAtHisWatch(); // VIEW-DARKCUE
        }
    }

    /** VIEW-DARKCUE: the "light is going" cue of this view (tests; the caption is drawn by {@link LabelPass}). */
    DarknessCue darknessCue() {
        return atmosphere.darknessCue();
    }

    /** VIEW-DARKCUE: at a glance beat of the dusk the referee holds the raised-arm pose (watch, then sky). View only. */
    private void refereeLooksAtHisWatch() {
        double now = view.viewSeconds();
        if (!atmosphere.darknessCue().glance(now)) {
            return;
        }
        for (int i = 0; i < interpolation.size(); i++) {
            Entity e = interpolation.get(i).entity;
            OfficialComponent o = officials.get(e);
            if (o != null && o.isReferee()) {
                view.cues().start(ids.get(e).index, PoseCues.Cue.SIGNAL, Double.NaN, now);
                return;
            }
        }
    }

    /** VIEW-SQUIBS: the away end's squibs of this view (tests). */
    Squibs squibs() {
        return squibs;
    }

    /** E-06: the occasion display of this view (tests). */
    Fireworks fireworks() {
        return fireworks;
    }

    private void readTick(boolean emit) {
        long seed = view.vfxSeed();
        long tick = view.tick();
        double now = view.viewSeconds();
        BallComponent ball = ball();
        if (ball != null) {
            int contacts = ball.groundContacts;
            if (emit && lastGroundContacts >= 0 && contacts > lastGroundContacts) {
                double speed = ball.speed();
                if (speed >= BOUNCE_MIN_SPEED) {
                    view.vfx().push(VfxCatalog.Event.BOUNCE, view.pitchMap().x(ball.contactX), view.pitchMap().y(ball.contactY), 0, speed / FULL_SPEED,
                            ball.vx, ball.vy, VfxEvents.seedOf(seed, tick, VfxCatalog.Event.BOUNCE, 0), now);
                }
                // VIEW-SURFACE: a landing in standing water also splashes (and ripples the puddle)
                MarksPass marks = getEngine() == null ? null : getEngine().getSystem(MarksPass.class);
                if (marks != null && marks.ballLanded(view.pitchMap().x(ball.contactX), view.pitchMap().y(ball.contactY))) {
                    view.vfx().push(VfxCatalog.Event.PUDDLE, view.pitchMap().x(ball.contactX), view.pitchMap().y(ball.contactY), 0,
                            0.4 + Math.min(1, speed / FULL_SPEED), ball.vx, ball.vy,
                            VfxEvents.seedOf(seed, tick, VfxCatalog.Event.PUDDLE, 0), now);
                }
            }
            lastGroundContacts = contacts;
        }
        if (getEngine() == null) {
            return;
        }
        BallSystem ballSystem = getEngine().getSystem(BallSystem.class);
        if (ballSystem != null) {
            long frames = ballSystem.frameContacts();
            if (emit && lastFrameContacts >= 0 && frames > lastFrameContacts) {
                double vx = ball != null ? ball.vx : 0;
                double vy = ball != null ? ball.vy : 0;
                double strength = ball != null ? 0.5 + ball.speed() / FULL_SPEED : 1;
                view.vfx().push(VfxCatalog.Event.WOODWORK, view.pitchMap().x(ballSystem.contactX()), view.pitchMap().y(ballSystem.contactY()),
                        ballSystem.contactZ() + BALL_RADIUS, strength, vx, vy,
                        VfxEvents.seedOf(seed, tick, VfxCatalog.Event.WOODWORK, 0), now);
            }
            lastFrameContacts = frames;
        }
        readMotion(emit, seed, tick, now);
        ContactSystem contacts = getEngine().getSystem(ContactSystem.class);
        if (emit && contacts != null) {
            for (int k = 0; k < contacts.contactCount(); k++) {
                ContactRecord c = contacts.contact(k);
                if (!c.aCharged && !c.bCharged) {
                    continue;
                }
                // the charger drives along the normal from him to the other man
                double sign = c.aCharged ? 1 : -1;
                view.vfx().push(VfxCatalog.Event.CHARGE, view.pitchMap().x(c.x), view.pitchMap().y(c.y), 0.9, 0.3 + c.closingSpeed / 8, sign * c.nx,
                        sign * c.ny, VfxEvents.seedOf(seed, tick, VfxCatalog.Event.CHARGE, k), now);
            }
        }
        ActionSystem actions = getEngine().getSystem(ActionSystem.class);
        if (emit && actions != null) {
            readActions(actions, seed, tick, now);
            int n = 0;
            for (int k = 0; k < actions.recordCount(); k++) {
                ActionRecord r = actions.record(k);
                if (r.outcome != ActionRecord.HEADED) {
                    continue;
                }
                double speed = Math.max(r.incomingSpeed, Math.sqrt(r.afterVx * r.afterVx + r.afterVy * r.afterVy));
                view.vfx().push(VfxCatalog.Event.HEADER, view.pitchMap().x(r.beforeX), view.pitchMap().y(r.beforeY), r.beforeZ + BALL_RADIUS,
                        0.3 + speed / FULL_SPEED, r.afterVx, r.afterVy,
                        VfxEvents.seedOf(seed, tick, VfxCatalog.Event.HEADER, n++), now);
            }
        }
    }

    /** C-10: shots struck and keepers going to ground, from the tick's action records. */
    private void readActions(ActionSystem actions, long seed, long tick, double now) {
        int shots = 0;
        int dives = 0;
        for (int k = 0; k < actions.recordCount(); k++) {
            ActionRecord r = actions.record(k);
            if (r.outcome == ActionRecord.KICKED && r.intent == ActionIntent.SHOT) {
                view.vfx().push(VfxCatalog.Event.SHOT, view.pitchMap().x(r.beforeX), view.pitchMap().y(r.beforeY), 0.05, r.footSpeed / SHOT_FULL_SPEED,
                        -r.afterVx, -r.afterVy, VfxEvents.seedOf(seed, tick, VfxCatalog.Event.SHOT, shots++), now);
            } else if (r.handled && (r.outcome == ActionRecord.CAUGHT || r.outcome == ActionRecord.PARRIED
                    || r.outcome == ActionRecord.PUNCHED)
                    && (r.incomingSpeed >= DIVE_MIN_SPEED || r.beforeZ < 0.5)) {
                view.vfx().push(VfxCatalog.Event.SAVE_DIVE, view.pitchMap().x(r.beforeX), view.pitchMap().y(r.beforeY), 0.05,
                        r.incomingSpeed / FULL_SPEED, r.afterVx, r.afterVy,
                        VfxEvents.seedOf(seed, tick, VfxCatalog.Event.SAVE_DIVE, dives++), now);
            }
        }
    }

    /**
     * C-10: slides (the {@link MarksPass#brakeDrop} detector on each man's last tick) and, on wet ground, strides into
     * standing water. Per man, once per simulation tick; a function of the tick only.
     */
    private void readMotion(boolean emit, long seed, long tick, double now) {
        MarksPass marks = getEngine().getSystem(MarksPass.class);
        boolean water = view.surface() != Surface.FROZEN && view.wetness() >= PitchConditions.DAMP;
        double ts = view.tickSeconds();
        int slides = 0;
        int steps = 0;
        for (int i = 0; i < interpolation.size(); i++) {
            ViewTransform t = interpolation.get(i);
            IdentityComponent id = ids.get(t.entity);
            if (id == null || id.index < 0 || id.index >= MAX_MEN || (id.role != SpawnRole.HOME_PLAYER
                    && id.role != SpawnRole.AWAY_PLAYER)) {
                continue;
            }
            int m = id.index;
            if (t.tick() < 0 || t.tick() == lastMotionTick[m]) {
                continue;
            }
            double vx = (t.currX() - t.prevX()) / ts;
            double vy = (t.currY() - t.prevY()) / ts;
            boolean jump = MarksPass.teleport(vx, vy); // FIX-VIEW-BALL-LINES: the half-time change of ends is no slide
            if (jump) {
                vx = 0;
                vy = 0;
            }
            boolean known = !jump && lastMotionTick[m] != Long.MIN_VALUE && t.tick() - lastMotionTick[m] == 1;
            if (emit && known) {
                double drop = MarksPass.brakeDrop(lastVx[m], lastVy[m], vx, vy);
                if (drop >= SLIDE_DROP && slides < MAX_MOTION_EVENTS) {
                    view.vfx().push(VfxCatalog.Event.SLIDE, t.currX(), t.currY(), 0.05,
                            Math.min(1, drop / SLIDE_FULL_DROP), lastVx[m], lastVy[m],
                            VfxEvents.seedOf(seed, tick, VfxCatalog.Event.SLIDE, m), now);
                    slides++;
                } else if (water && marks != null && steps < MAX_MOTION_EVENTS && Math.hypot(vx, vy) >= STEP_MIN_SPEED
                        && (t.tick() + m) % STEP_EVERY_TICKS == 0 && marks.footLanded(t.currX(), t.currY())) {
                    view.vfx().push(VfxCatalog.Event.STEP_WET, t.currX(), t.currY(), 0.03,
                            Math.min(1, Math.hypot(vx, vy) / 8), vx, vy,
                            VfxEvents.seedOf(seed, tick, VfxCatalog.Event.STEP_WET, m), now);
                    steps++;
                }
            }
            lastVx[m] = vx;
            lastVy[m] = vy;
            lastMotionTick[m] = t.tick();
        }
    }

    private BallComponent ball() {
        for (int i = 0; i < interpolation.size(); i++) {
            ViewTransform t = interpolation.get(i);
            IdentityComponent id = ids.get(t.entity);
            if (id != null && id.role == SpawnRole.BALL) {
                return balls.get(t.entity);
            }
        }
        return null;
    }

    /** Each man breathes out when his own rhythm passes a beat; on a mild cold day only some beats show. */
    private void breathe() {
        long seed = view.vfxSeed();
        double now = view.viewSeconds();
        double lean = ViewWeather.lean(view.wetness(), now);
        for (int i = 0; i < interpolation.size(); i++) {
            ViewTransform t = interpolation.get(i);
            IdentityComponent id = ids.get(t.entity);
            if (id == null || id.index < 0 || id.index >= MAX_MEN || (id.role != SpawnRole.HOME_PLAYER
                    && id.role != SpawnRole.AWAY_PLAYER && id.role != SpawnRole.OFFICIAL)) {
                continue;
            }
            long man = VfxEvents.mix(seed * 31 + id.index);
            double period = BREATH_MIN_S + unit(man) * (BREATH_MAX_S - BREATH_MIN_S);
            double phase = unit(VfxEvents.mix(man)) * period;
            long beat = (long) Math.floor((now + phase) / period);
            long last = breathSlot[id.index];
            breathSlot[id.index] = beat;
            if (last == Long.MIN_VALUE || beat == last) {
                continue;
            }
            long s = VfxEvents.seedOf(seed, beat, VfxCatalog.Event.BREATH, id.index);
            if (unit(s) >= cold) {
                continue;
            }
            double born = beat * period - phase;
            view.vfx().push(VfxCatalog.Event.BREATH, t.x, t.y, MOUTH_Z, cold, 0.3 + lean, 0, s, born);
        }
    }

    private static double unit(long bits) {
        return (bits >>> 11) * 0x1.0p-53;
    }

    /**
     * How cold the day looks 0..1: midwinter (December to February) or frozen ground or snow 1, November and March
     * 0.6, otherwise 0. No date (a scene) and soft ground: 0. placeholder (D30)
     */
    public static double coldness(LocalDateTime kickOff, Surface surface, double wetness) {
        if (surface == Surface.FROZEN || ViewWeather.of(wetness, surface) == ViewWeather.Kind.SNOW) {
            return 1;
        }
        if (kickOff == null) {
            return 0;
        }
        switch (kickOff.getMonth()) {
            case DECEMBER:
            case JANUARY:
            case FEBRUARY:
                return 1;
            case NOVEMBER:
            case MARCH:
                return 0.6;
            default:
                return 0;
        }
    }

    /** The pipe haze, ember and flare sources of this match (tests). */
    public AtmosphereEmitters atmosphere() {
        return atmosphere;
    }

    /** The coldness of the last frame (tests). */
    public double cold() {
        return cold;
    }
}
