// Shape of DarkBlade's VfxEventSystem (simulation facts to a view event queue once per tick), ported under D23/D24.
package com.rndmodgames.futtoboru.match.ecs.view;

import java.time.LocalDateTime;
import java.util.Arrays;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.EntitySystem;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallSystem;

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

    private final ViewFrame view;
    private final InterpolationPass interpolation;
    private final ComponentMapper<IdentityComponent> ids = ComponentMapper.getFor(IdentityComponent.class);
    private final ComponentMapper<BallComponent> balls = ComponentMapper.getFor(BallComponent.class);
    private long lastTick = Long.MIN_VALUE;
    private int lastGroundContacts = -1;
    private long lastFrameContacts = -1;
    private final long[] breathSlot = new long[MAX_MEN];
    private double cold;

    public VfxEventPass(ViewFrame view, InterpolationPass interpolation) {
        super(SystemPriority.DRAW_EVENTS);
        this.view = view;
        this.interpolation = interpolation;
        Arrays.fill(breathSlot, Long.MIN_VALUE);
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
        if (on && live && cold > 0) {
            breathe();
        }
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
                    view.vfx().push(VfxCatalog.Event.BOUNCE, ball.contactX, ball.contactY, 0, speed / FULL_SPEED,
                            ball.vx, ball.vy, VfxEvents.seedOf(seed, tick, VfxCatalog.Event.BOUNCE, 0), now);
                }
                // VIEW-SURFACE: a landing in standing water also splashes (and ripples the puddle)
                MarksPass marks = getEngine() == null ? null : getEngine().getSystem(MarksPass.class);
                if (marks != null && marks.ballLanded(ball.contactX, ball.contactY)) {
                    view.vfx().push(VfxCatalog.Event.PUDDLE, ball.contactX, ball.contactY, 0,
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
                view.vfx().push(VfxCatalog.Event.WOODWORK, ballSystem.contactX(), ballSystem.contactY(),
                        ballSystem.contactZ() + BALL_RADIUS, strength, vx, vy,
                        VfxEvents.seedOf(seed, tick, VfxCatalog.Event.WOODWORK, 0), now);
            }
            lastFrameContacts = frames;
        }
        ActionSystem actions = getEngine().getSystem(ActionSystem.class);
        if (emit && actions != null) {
            int n = 0;
            for (int k = 0; k < actions.recordCount(); k++) {
                ActionRecord r = actions.record(k);
                if (r.outcome != ActionRecord.HEADED) {
                    continue;
                }
                double speed = Math.max(r.incomingSpeed, Math.sqrt(r.afterVx * r.afterVx + r.afterVy * r.afterVy));
                view.vfx().push(VfxCatalog.Event.HEADER, r.beforeX, r.beforeY, r.beforeZ + BALL_RADIUS,
                        0.3 + speed / FULL_SPEED, r.afterVx, r.afterVy,
                        VfxEvents.seedOf(seed, tick, VfxCatalog.Event.HEADER, n++), now);
            }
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

    /** The coldness of the last frame (tests). */
    public double cold() {
        return cold;
    }
}
