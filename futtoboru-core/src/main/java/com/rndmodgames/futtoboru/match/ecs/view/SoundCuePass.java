package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.ashley.core.ComponentMapper;
import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallSystem;
import com.rndmodgames.futtoboru.match.ecs.body.ContactRecord;
import com.rndmodgames.futtoboru.match.ecs.body.ContactSystem;

/**
 * SND-04a (D77, docs/design/MATCH_SOUND.md §1, the cue tap): turns what the ball and the men did in a simulation tick
 * into {@link SoundCue}s in the view's {@link SoundCues} ring, read only, the shape of {@link VfxEventPass}. Kicks,
 * passes and shots (the tick's {@code KICKED} action records by intent), headers, touches, blocks, keeper handling,
 * the ball landing (the ball's ground contact counter), the woodwork (the ball system's frame contacts, on the tick of
 * the strike) and charges and falls (the contact records). Each cue gets a strength 0..1, a pan from its {@code x}
 * against the camera, a FAR and WET flag and a variant seed mixed from {@link ViewFrame#vfxSeed()}, the tick and the
 * cue's order in the tick: never the simulation's randomness. At 2x touches, blocks and bounces drop out; at 4x only
 * shots and the woodwork stay ({@link SoundCue#heardAt}).
 *
 * <p>The viewer calls {@link #capture(long)} after every simulation tick it runs (so fast-forward misses no shot);
 * {@link #draw(FrameContext)} catches up a tick nobody captured. Replays, the pre-match, half-time and post-match
 * scenes run no ticks and so feed nothing. Output only: the simulation never reads this pass, and nothing here imports
 * audio (AudioOutputOnlyGuardTest); SND-05 plays the cues.
 */
public final class SoundCuePass extends EntitySystem implements DrawPass {

    /** Foot speed (m/s) of a full-strength kick, pass and shot; incoming speed of a full touch or save. placeholder (D30) */
    static final double KICK_FULL = 30.0;
    static final double PASS_FULL = 25.0;
    static final double SHOT_FULL = 32.0;
    static final double HEADER_FULL = 25.0;
    static final double TOUCH_FULL = 25.0;
    static final double KEEPER_FULL = 25.0;
    /** A landing slower than this (m/s) is silent; the speed of a full bounce. placeholder (D30) */
    static final double BOUNCE_MIN_SPEED = 3.0;
    static final double BOUNCE_FULL = 20.0;
    /** Woodwork: base strength plus speed over this. placeholder (D30) */
    static final double WOODWORK_BASE = 0.5;
    static final double WOODWORK_FULL = 25.0;
    /** Charge: base strength plus closing speed over this. placeholder (D30) */
    static final double CHARGE_BASE = 0.3;
    static final double CHARGE_FULL = 8.0;
    /** Pan limit (never hard left or right) and the half view width used before the camera knows its size. */
    static final double PAN_LIMIT = 0.8;
    static final double DEFAULT_HALF_VIEW_M = 30.0;
    /** Further than this from the camera centre (m) a cue is FAR (the player lowers it 4 dB). */
    public static final double FAR_M = 60.0;
    private static final long SALT = 0x5D0C_0E5A_D04AL;
    private static final SoundCue[] KICK_BY_INTENT = new SoundCue[ActionIntent.values().length];

    static {
        for (ActionIntent i : ActionIntent.values()) {
            KICK_BY_INTENT[i.ordinal()] = i == ActionIntent.SHOT ? SoundCue.SHOT
                    : (i == ActionIntent.PASS || i == ActionIntent.CROSS ? SoundCue.PASS : SoundCue.KICK);
        }
    }

    private final ViewFrame view;
    private final ComponentMapper<BallComponent> balls = ComponentMapper.getFor(BallComponent.class);
    private ImmutableArray<Entity> ballEntities;
    private long lastTick = Long.MIN_VALUE;
    private int lastGroundContacts = -1;
    private long lastFrameContacts = -1;
    private long cueTick;
    private int ordinal;

    public SoundCuePass(ViewFrame view) {
        super(SystemPriority.DRAW_SOUND_CUES);
        this.view = view;
    }

    @Override
    public void addedToEngine(Engine engine) {
        ballEntities = engine.getEntitiesFor(Family.all(BallComponent.class).get());
    }

    @Override
    public void removedFromEngine(Engine engine) {
        ballEntities = null;
    }

    @Override
    public void draw(FrameContext frame) {
        boolean live = !view.replaying() && (view.intro() == null || !view.intro().active());
        if (live) {
            capture(view.tick());
        }
    }

    /** Reads simulation tick {@code tick} once (a second call for the same tick does nothing). */
    public void capture(long tick) {
        if (tick == lastTick || getEngine() == null) {
            return;
        }
        boolean first = lastTick == Long.MIN_VALUE;
        lastTick = tick;
        beginTick(tick);
        Engine engine = getEngine();
        BallComponent ball = ball();
        if (ball != null) {
            int contacts = ball.groundContacts;
            if (!first && lastGroundContacts >= 0 && contacts > lastGroundContacts) {
                ballLanded(ball.contactX, ball.contactY, ball.speed());
            }
            lastGroundContacts = contacts;
        }
        BallSystem ballSystem = engine.getSystem(BallSystem.class);
        if (ballSystem != null) {
            long frames = ballSystem.frameContacts();
            if (!first && lastFrameContacts >= 0 && frames > lastFrameContacts) {
                woodwork(ballSystem.contactX(), ballSystem.contactY(), ball != null ? ball.speed() : WOODWORK_FULL);
            }
            lastFrameContacts = frames;
        }
        ActionSystem actions = engine.getSystem(ActionSystem.class);
        if (actions != null) {
            for (int k = 0; k < actions.recordCount(); k++) {
                action(actions.record(k));
            }
        }
        ContactSystem contacts = engine.getSystem(ContactSystem.class);
        if (contacts != null) {
            for (int k = 0; k < contacts.contactCount(); k++) {
                contact(contacts.contact(k));
            }
        }
    }

    // ---- the tap: one fact in, at most a cue or two out (package-private for scripted tests) -----------------------

    /** Starts the cues of a tick (the ordinal that seeds each variant restarts). */
    void beginTick(long tick) {
        cueTick = tick;
        ordinal = 0;
    }

    /** One action record of the tick. */
    void action(ActionRecord r) {
        switch (r.outcome) {
            case ActionRecord.KICKED: {
                SoundCue cue = KICK_BY_INTENT[r.intent.ordinal()];
                double full = cue == SoundCue.SHOT ? SHOT_FULL : (cue == SoundCue.PASS ? PASS_FULL : KICK_FULL);
                emit(cue, r.footSpeed / full, r.beforeX, r.beforeY, 0);
                break;
            }
            case ActionRecord.HEADED: {
                double out = Math.sqrt(r.afterVx * r.afterVx + r.afterVy * r.afterVy + r.afterVz * r.afterVz);
                emit(SoundCue.HEADER, Math.max(r.incomingSpeed, out) / HEADER_FULL, r.beforeX, r.beforeY, 0);
                break;
            }
            case ActionRecord.TOUCHED:
                emit(SoundCue.TOUCH, r.incomingSpeed / TOUCH_FULL, r.beforeX, r.beforeY, 0);
                break;
            case ActionRecord.BLOCKED:
            case ActionRecord.TACKLED:
                emit(SoundCue.BLOCK, r.incomingSpeed / TOUCH_FULL, r.beforeX, r.beforeY, 0);
                break;
            case ActionRecord.CAUGHT:
            case ActionRecord.PARRIED:
            case ActionRecord.PUNCHED:
                if (r.handled) {
                    SoundCue cue = r.outcome == ActionRecord.CAUGHT ? SoundCue.KEEPER_CATCH
                            : (r.outcome == ActionRecord.PARRIED ? SoundCue.KEEPER_PARRY : SoundCue.KEEPER_PUNCH);
                    emit(cue, r.incomingSpeed / KEEPER_FULL, r.beforeX, r.beforeY, 0);
                }
                break;
            default:
                break;
        }
    }

    /** One contact record of the tick: a charge, and a man going down. */
    void contact(ContactRecord c) {
        if (c.aCharged || c.bCharged) {
            emit(SoundCue.CHARGE, CHARGE_BASE + c.closingSpeed / CHARGE_FULL, c.x, c.y, 0);
        }
        if (c.aFall == ContactRecord.DOWN || c.bFall == ContactRecord.DOWN) {
            emit(SoundCue.FALL, CHARGE_BASE + c.closingSpeed / CHARGE_FULL, c.x, c.y, 0);
        }
    }

    /** The ball came down at engine spot {@code x,y} at {@code speed} m/s. */
    void ballLanded(double x, double y, double speed) {
        if (speed >= BOUNCE_MIN_SPEED) {
            emit(SoundCue.BOUNCE, speed / BOUNCE_FULL, x, y, wetGround() ? SoundCues.WET : 0);
        }
    }

    /** The ball struck a post or the bar at engine spot {@code x,y}, leaving at {@code speed} m/s. */
    void woodwork(double x, double y, double speed) {
        emit(SoundCue.WOODWORK, WOODWORK_BASE + speed / WOODWORK_FULL, x, y, 0);
    }

    private void emit(SoundCue cue, double strength, double simX, double simY, int flags) {
        int n = ordinal++;
        if (!cue.heardAt(view.matchSpeed())) {
            return;
        }
        PitchMap map = view.pitchMap();
        double x = map.x(simX);
        double y = map.y(simY);
        ViewCamera cam = view.viewCamera();
        double camX = cam.x();
        double half = cam.worldX(cam.orthoWidth(), 0) - camX;
        if (!(half > 1)) {
            half = DEFAULT_HALF_VIEW_M;
        }
        double dx = x - camX;
        double pan = Math.max(-PAN_LIMIT, Math.min(PAN_LIMIT, dx / half));
        if (Math.sqrt(dx * dx + y * y) > FAR_M) {
            flags |= SoundCues.FAR;
        }
        double s = Double.isNaN(strength) ? 0 : strength;
        view.soundCues().push(cue, cueTick, s, pan, x, y, flags, seedOf(view.vfxSeed(), cueTick, cue, n));
    }

    private boolean wetGround() {
        return view.surface() != Surface.FROZEN && view.wetness() >= PitchConditions.DAMP;
    }

    private BallComponent ball() {
        if (ballEntities == null || ballEntities.size() == 0) {
            return null;
        }
        return balls.get(ballEntities.first());
    }

    /**
     * The variant seed of cue number {@code n} of kind {@code cue} in {@code tick} of the match whose view seed is
     * {@code viewSeed}: SplitMix mixes only (MATCH_SOUND §0 rule 2), salted apart from the particle seeds.
     */
    public static long seedOf(long viewSeed, long tick, SoundCue cue, int n) {
        return VfxEvents.mix(VfxEvents.mix(VfxEvents.mix(viewSeed ^ SALT) + tick) + cue.ordinal() * 0x9E3779B97F4A7C15L + n);
    }
}
