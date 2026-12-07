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
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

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
 *
 * <p>SND-04b adds the referee's whistle and the crowd's triggers, read from the match's {@link MatchEventLog}
 * ({@link #setEventLog}) after the tick's ball and body cues. From 1891 (the referee on the pitch,
 * {@link #setRefereeOnField}): a short whistle for kick-offs, free kicks, penalties awarded (PEN-WHISTLE), corners,
 * fouls and offsides given and
 * substitutes; the goal whistle {@link #GOAL_WHISTLE_DELAY_S} after a goal; one long blast at half-time; three at full
 * time, panned from where the event was. Before 1891 (MATCH_SOUND Q8 A) one whistle from the touchline, only for an
 * appeal given and the end of each half. Crowd triggers (goal home or away, near miss, foul against a home man, save)
 * are cues on the crowd bus for the crowd model (SND-06). Every cue heard live is kept in the viewer's
 * {@link SoundCueRing}; a replay re-emits the ring's cues of the ticks it shows ({@link #replay}) and live capture
 * waits while it plays.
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
    /** SND-04b: the goal whistle sounds this long after the ball is in (seconds). placeholder (D30) */
    public static final double GOAL_WHISTLE_DELAY_S = 0.6;
    /** SND-04b: the gap between the three full-time blasts (seconds). placeholder (D30) */
    public static final double FULL_TIME_BLAST_GAP_S = 0.45;
    /** SND-04b: blasts of the full-time whistle from 1891 (one before, from the touchline). */
    public static final int FULL_TIME_BLASTS = 3;
    /** SND-04b: a second short whistle this soon after one (a foul given, then its free kick) is not blown (s). */
    static final double SHORT_WHISTLE_GAP_S = 1.0;
    /** SND-04b: how far off the touchline the referee stands before 1891 (m). */
    static final double TOUCHLINE_OFFSET_M = 3.0;
    /** SND-04b: crowd strength of an ordinary save (a big save is 1). placeholder (D30) */
    static final double SAVE_STRENGTH = 0.6;
    /** SND-07: crowd strength of a knock or a passenger (carried off is 1). */
    static final double INJURY_STRENGTH = 0.5;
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
    /** SND-04b: the match's events, read up to {@link #eventsRead}; null = no whistles or crowd triggers. */
    private MatchEventLog events;
    private int eventsRead;
    private boolean refereeOnField = true;
    private long lastShortWhistleTick = Long.MIN_VALUE;
    private SoundCueRing ring;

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
        if (getEngine() != null) { // SND-07: which way the home side attacks, for the crowd's danger
            view.setHomeAttackSign(-ViewKeepers.ownHalfSign(getEngine(), Team.HOME));
        }
        boolean live = !view.replaying() && (view.intro() == null || !view.intro().active());
        if (live) {
            capture(view.tick());
        }
    }

    /**
     * SND-04b: the match's event log, read for whistles and crowd triggers from its first event (null: none). The
     * match screen sets it before the first tick ({@link MatchViewer#setEventLog}).
     */
    public void setEventLog(MatchEventLog log) {
        this.events = log;
        this.eventsRead = 0;
        this.lastShortWhistleTick = Long.MIN_VALUE;
    }

    /** SND-04b: the referee stands on the pitch (from 1891, {@code RulesProfile.refereeOnField()}); default true. */
    public void setRefereeOnField(boolean onField) {
        this.refereeOnField = onField;
    }

    public boolean refereeOnField() {
        return refereeOnField;
    }

    /** SND-04b: where every live cue is kept for replays (null: not kept). */
    public void setRing(SoundCueRing ring) {
        this.ring = ring;
    }

    /**
     * SND-04b: a replay shows the ticks {@code (afterTick, toTick]}: re-emits their kept cues into the view's queue,
     * flagged {@link SoundCues#REPLAY}. Nothing live is read.
     *
     * @return cues re-emitted
     */
    public int replay(long afterTick, long toTick) {
        return ring == null || toTick <= afterTick ? 0 : ring.replay(afterTick, toTick, view.soundCues());
    }

    /**
     * Reads simulation tick {@code tick} once (a second call for the same tick does nothing). SND-04b: nothing while a
     * replay plays (its ring cues sound instead).
     */
    public void capture(long tick) {
        if (tick == lastTick || getEngine() == null || view.replaying()) {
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
        readEvents(tick);
    }

    /** SND-04b: the logged events up to {@code tick} not read yet. */
    void readEvents(long tick) {
        if (events == null) {
            return;
        }
        for (; eventsRead < events.size() && events.tick(eventsRead) <= tick; eventsRead++) {
            if (events.type(eventsRead) != null) {
                event(events.get(eventsRead));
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

    /**
     * SND-04b: one event of the log: the referee's whistle in the era's pattern and the crowd's trigger. Package-private
     * for scripted tests.
     */
    void event(MatchEvent e) {
        boolean home = e.side() == Team.HOME;
        switch (e.type()) {
            case KICK_OFF:
            case FREE_KICK:
            case CORNER:
            case SUBSTITUTION:
                if (refereeOnField) {
                    shortWhistle(e);
                }
                break;
            case FOUL:
                if (e.given()) {
                    shortWhistle(e);
                }
                if (e.side() == Team.AWAY) { // the offender is away: a home man was wronged
                    crowd(SoundCue.CROWD_FOUL_HOME, 1, e, true);
                }
                break;
            case OFFSIDE_APPEAL:
                if (e.given()) {
                    shortWhistle(e);
                }
                break;
            case PENALTY_AWARDED: // PEN-WHISTLE: from 1891 only (the laws give no penalty before), appealed or not
                shortWhistle(e);
                break;
            case DISPUTED_GOAL:
                if (!refereeOnField && e.given()) {
                    shortWhistle(e);
                }
                break;
            case CHARGE:
                if (e.chargeKind() == MatchEvent.CHARGE_FORBIDDEN && e.side() == Team.AWAY) {
                    crowd(SoundCue.CROWD_FOUL_HOME, 1, e, true);
                }
                break;
            case GOAL:
                if (refereeOnField) {
                    whistle(SoundCue.WHISTLE_GOAL, e, GOAL_WHISTLE_DELAY_S);
                }
                crowd(home ? SoundCue.CROWD_GOAL_HOME : SoundCue.CROWD_GOAL_AWAY, 1, e, home);
                break;
            case HALF_TIME:
                whistle(SoundCue.WHISTLE_HALF, e, 0);
                break;
            case FULL_TIME: {
                int blasts = refereeOnField ? FULL_TIME_BLASTS : 1;
                for (int b = 0; b < blasts; b++) {
                    whistle(SoundCue.WHISTLE_FULL, e, b * FULL_TIME_BLAST_GAP_S);
                }
                break;
            }
            case NEAR_MISS:
            case WOODWORK:
                crowd(SoundCue.CROWD_NEAR_MISS, 1, e, home);
                break;
            case SAVE:
                crowd(SoundCue.CROWD_SAVE, e.bigSave() ? 1 : SAVE_STRENGTH, e, home);
                break;
            case INJURY: // SND-07: the crowd hushes; a man carried off is applauded
                crowd(SoundCue.CROWD_INJURY, e.severity() == MatchEvent.CARRIED_OFF ? 1 : INJURY_STRENGTH, e, home);
                break;
            default:
                break;
        }
    }

    /** A short whistle, unless one was blown within {@link #SHORT_WHISTLE_GAP_S} (the foul and its free kick). */
    private void shortWhistle(MatchEvent e) {
        long gap = Math.round(SHORT_WHISTLE_GAP_S / view.tickSeconds());
        if (lastShortWhistleTick != Long.MIN_VALUE && e.tick() - lastShortWhistleTick < gap) {
            return;
        }
        lastShortWhistleTick = e.tick();
        whistle(SoundCue.WHISTLE_SHORT, e, 0);
    }

    /** From 1891 the referee blows where play is; before, from the touchline at halfway. */
    private void whistle(SoundCue cue, MatchEvent e, double delay) {
        if (refereeOnField) {
            PitchMap map = view.pitchMap();
            emitDrawn(cue, 1, map.x(e.x()), map.y(e.y()), 0, delay);
        } else {
            emitDrawn(cue, 1, 0, -(view.pitch().width() / 2 + TOUCHLINE_OFFSET_M), SoundCues.TOUCHLINE, delay);
        }
    }

    private void crowd(SoundCue cue, double strength, MatchEvent e, boolean home) {
        PitchMap map = view.pitchMap();
        emitDrawn(cue, strength, map.x(e.x()), map.y(e.y()), home ? SoundCues.HOME : 0, 0);
    }

    private void emit(SoundCue cue, double strength, double simX, double simY, int flags) {
        PitchMap map = view.pitchMap();
        emitDrawn(cue, strength, map.x(simX), map.y(simY), flags, 0);
    }

    private void emitDrawn(SoundCue cue, double strength, double x, double y, int flags, double delay) {
        int n = ordinal++;
        if (!cue.heardAt(view.matchSpeed())) {
            return;
        }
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
        SoundCues live = view.soundCues();
        live.push(cue, cueTick, s, pan, x, y, flags, seedOf(view.vfxSeed(), cueTick, cue, n), delay);
        if (ring != null) {
            ring.record(live, live.size() - 1);
        }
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
