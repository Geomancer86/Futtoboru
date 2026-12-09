package com.rndmodgames.futtoboru.match.ecs.view;

import com.rndmodgames.futtoboru.match.ecs.MatchSystems;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * The viewer loop of one match (E-21a, docs/design/MATCH_VIEWER_PLAN.md §2): installs the draw passes
 * ({@link MatchSystems#installDrawPasses(MatchWorld, ViewFrame)}), and per frame runs the due simulation ticks under
 * the {@link ViewerClock}'s caps, captures positions for interpolation after every tick, fills the {@link ViewFrame}
 * and draws. Screens own one viewer per shown match; headless runs never create one.
 */
public final class MatchViewer {

    private final MatchWorld world;
    private final ViewFrame frame;
    private final ViewerClock clock;
    private final InterpolationPass interpolation;
    private final Runnable step;
    /** VIEW-QPICK: times the first real frames on a machine never measured; null otherwise (headless, chosen, done). */
    private com.rndmodgames.futtoboru.ui.gfx.QualityPick.Probe qualityProbe;
    private boolean paused;
    private final ReplayBuffer recorder = new ReplayBuffer(ReplayBuffer.DEFAULT_TICKS);
    private ReplayBuffer replayClip;
    private double replayAt;
    /** MD-02d: the replay follows the match speed (a lead-in clip) instead of normal speed (the goal replay) */
    private boolean replayAtMatchSpeed;
    /** D-10: the goal replay's own speed (a share of normal) and whether it wears the newsprint plate */
    private double replaySpeed = 1.0;
    private boolean replayPlate;
    /** SND-04b: every live sound cue with its tick, so a replay re-emits the cues of the ticks it shows. */
    private final SoundCueRing soundRing = new SoundCueRing();
    private final SoundCuePass sounds;
    /** SND-04b: the last replay tick whose ring cues were re-emitted. */
    private long replayHeardTick;
    private PreMatchScene intro;
    private PostMatchScene outro;
    private ShootoutScene shootout;
    private HalfTimeScene halfTime;
    /** E-02: what the era gate needs to know about this match; null = unknown (every era-gated look stays off). */
    private AtmosphereContext atmosphere;
    /** TS-03: a trial day's own weather (view only), null: the world's pitch gives it. */
    private Surface weatherSurface;
    private double weatherWetness;

    /** A viewer with the default clock and the shipped quality knobs. */
    public MatchViewer(MatchWorld world) {
        this(world, new ViewFrame(GraphicsQuality.load()), new ViewerClock(world.tickSeconds()));
    }

    public MatchViewer(MatchWorld world, ViewFrame frame, ViewerClock clock) {
        this(world, frame, clock, new PoseSource[0]);
    }

    /** With extra pose sources (bodies without a simulation pose source yet; the debug viewer's stand-ins). */
    public MatchViewer(MatchWorld world, ViewFrame frame, ViewerClock clock, PoseSource... extraPoses) {
        this(world, frame, clock, world::tick, extraPoses);
    }

    /**
     * With the step that runs one simulation tick (default {@code world::tick}): a match screen passes the engine's
     * own per-tick step (events, goals) so the watched match is the one the engine records (E-21f). The step must
     * tick the world once and nothing else that changes it.
     */
    public MatchViewer(MatchWorld world, ViewFrame frame, ViewerClock clock, Runnable tick, PoseSource... extraPoses) {
        if (world == null || frame == null || clock == null || tick == null) {
            throw new IllegalArgumentException("world, frame and clock are required");
        }
        if (clock.stepSeconds() != world.tickSeconds()) {
            throw new IllegalArgumentException("clock step " + clock.stepSeconds() + " != tick " + world.tickSeconds());
        }
        this.world = world;
        this.frame = frame;
        frame.setTickSeconds(world.tickSeconds());
        this.clock = clock;
        this.qualityProbe = com.rndmodgames.futtoboru.ui.gfx.QualityPick.firstOpen(frame.quality());
        MatchSystems.installDrawPasses(world, frame, extraPoses);
        this.interpolation = world.engine().getSystem(InterpolationPass.class);
        if (world.params().rules != null) { // VIEW-SUBS: no bench before the era allows substitutes
            frame.subs().setRule(world.params().rules.substitutesAllowed());
        }
        if (interpolation == null) {
            throw new IllegalStateException("MatchSystems.installDrawPasses must install the InterpolationPass");
        }
        interpolation.setCelebration(frame.celebration());
        for (var e : world.engine().getEntitiesFor(
                com.badlogic.ashley.core.Family.all(com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent.class).get())) {
            com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent play =
                    e.getComponent(com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent.class);
            frame.setAbandoned(play.abandonAtTick > 0); // VIEW-DARKSTOP
            frame.setAbandonWhy(play.abandonAtTick > 0 ? play.abandonWhy : null); // ENG-FOGSTOP: which caption
        }
        SoundCuePass sounds = world.engine().getSystem(SoundCuePass.class);
        this.sounds = sounds;
        if (sounds != null) {
            sounds.setRing(soundRing); // SND-04b: live cues kept beside the replay buffer
            sounds.setRefereeOnField(world.params().rules == null || world.params().rules.refereeOnField());
        }
        this.step = () -> {
            tick.run();
            interpolation.capture();
            if (sounds != null) {
                sounds.capture(world.tickCount()); // SND-04a: every tick, so fast-forward misses no shot
            }
            recorder.record(interpolation, world.tickCount(), frame);
        };
    }

    /** E-02: the match's atmosphere context, set once by the match screen before the first frame; passes ignore it yet. */
    public void setAtmosphere(AtmosphereContext atmosphere) {
        this.atmosphere = atmosphere;
        frame.setExhibitionPlan(atmosphere == null ? null : atmosphere.exhibition());
        frame.setAtmosphere(atmosphere, frame.atmosphereEra());
    }

    /** E-03: as above, with the era table the haze, embers and flares ask. */
    public void setAtmosphere(AtmosphereContext atmosphere, AtmosphereEra era) {
        this.atmosphere = atmosphere;
        frame.setExhibitionPlan(atmosphere == null ? null : atmosphere.exhibition());
        frame.setAtmosphere(atmosphere, era);
        frame.setGroundCountry(countryOf(atmosphere));
    }

    /**
     * VIEW-PAPELITOS: the home ground's country id from the game data (the home club's {@code country}), or null when
     * there is no data (headless scenes) or no ground. The watch screen's region stays "england" for the older looks.
     */
    static String countryOf(AtmosphereContext ctx) {
        if (ctx == null || ctx.groundId() == null) {
            return null;
        }
        try {
            var data = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGameData();
            var club = data == null ? null : data.get("club", ctx.groundId());
            return club == null ? null : club.str("country", null);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    /**
     * TS-03: draws this day's weather over a scene simulated on the default pitch (view only; the sim never reads
     * it). {@code null} gives the world's own pitch back.
     */
    public void setWeather(Surface surface, double wetness) {
        this.weatherSurface = surface;
        this.weatherWetness = wetness;
    }

    /** VIEW-65: the era look of the match's day, set once by the match screen. */
    public void setEraLook(EraLook look) {
        frame.setEraLook(look);
    }

    public AtmosphereContext atmosphere() {
        return atmosphere;
    }

    /**
     * One frame: due ticks (none while paused), then every draw pass.
     *
     * @param frameSeconds real time since the last frame
     * @return ticks run
     */
    public int frame(double frameSeconds) {
        if (qualityProbe == null) {
            return frameBody(frameSeconds);
        }
        long began = System.nanoTime();
        int steps = frameBody(frameSeconds);
        if (!paused) { // a paused match draws less: not the machine's pace
            qualityProbe.sample(frameSeconds, System.nanoTime() - began);
        }
        if (qualityProbe.done()) {
            qualityProbe = null;
        }
        return steps;
    }

    private int frameBody(double frameSeconds) {
        boolean introOn = intro != null && intro.active();
        if (introOn) {
            this.intro.advance(frameSeconds);
        }
        boolean outroOn = outro != null && outro.active();
        if (outroOn && replayClip == null) {
            outro.advance(frameSeconds);
        }
        boolean halfOn = halfTime != null && halfTime.active();
        boolean shootoutOn = shootout != null && shootout.active(); // ER66-09b
        if (shootoutOn && replayClip == null) {
            shootout.advance(frameSeconds);
        }
        if (halfOn && replayClip == null) {
            halfTime.advance(frameSeconds);
        }
        if (replayClip != null && !paused) {
            replayAt += frameSeconds * (replayAtMatchSpeed ? clock.speed() : replaySpeed) / world.tickSeconds();
            if (replayAt >= replayClip.size() - 1) {
                stopReplay();
            }
        }
        boolean replaying = replayClip != null;
        if (replaying && sounds != null) { // SND-04b: the replay's own cues, tick by tick as it shows them
            long shown = shownTick();
            if (shown > replayHeardTick) {
                sounds.replay(replayHeardTick, shown);
            }
            replayHeardTick = shown;
        }
        boolean scene = introOn || outroOn || halfOn || shootoutOn;
        int steps = paused || replaying || scene ? 0 : clock.runFrame(frameSeconds, step);
        interpolation.setReplay(replayClip, replayAt);
        frame.setPaused(paused);
        frame.setReplaying(replaying);
        frame.setPlate(replaying && replayPlate);
        frame.setMatchSpeed(clock.speed());
        frame.setWetness(weatherSurface != null ? weatherWetness : world.pitch().wetness());
        frame.setSurface(weatherSurface != null ? weatherSurface : world.pitch().surfaceAt(0, 0));
        frame.setPatches(world.pitch() instanceof com.rndmodgames.futtoboru.match.ecs.PatchPitch p ? p : null); // A-10, read only
        var ball = world.engine().getSystem(com.rndmodgames.futtoboru.match.ecs.ball.BallSystem.class);
        if (ball != null) {
            frame.setWind(ball.physics().windX(), ball.physics().windY()); // C-12: read only, never written back
        }
        frame.begin(frameSeconds, paused || replaying || scene ? 1.0 : clock.alpha(), world.tickCount());
        world.draw(frame);
        return steps;
    }

    /**
     * F-21: shows the pre-match scene before kick-off: no ticks run and the scene overrides the drawn positions of the
     * players and officials until it ends or is skipped; the simulation starts unchanged afterwards. {@code null}
     * for none.
     */
    public void setIntro(PreMatchScene scene) {
        this.intro = scene;
        frame.setIntro(scene);
        interpolation.setIntro(scene);
    }

    public PreMatchScene intro() {
        return intro;
    }

    /**
     * ANIM-04: shows the full-time scene: no ticks run and the scene overrides the drawn positions of the players,
     * officials and trainers until it ends or is skipped. It never touches the simulation or the replay buffer.
     * {@code null} for none.
     */
    public void setOutro(PostMatchScene scene) {
        this.outro = scene;
        if (scene != null) {
            scene.setStopped(frame.darkStop()); // VIEW-DARKSTOP: the referee waves them off, no cheers
        }
        frame.setOutro(scene);
        interpolation.setOutro(scene);
    }

    public PostMatchScene outro() {
        return outro;
    }

    /**
     * ER66-09b: shows the penalty shoot-out after a level tie: no ticks run and the scene overrides the drawn positions
     * of the players, officials and the ball until it ends or is skipped. It never touches the simulation or the
     * replay buffer. {@code null} for none.
     */
    public void setShootout(ShootoutScene scene) {
        this.shootout = scene;
        frame.setShootout(scene);
        interpolation.setShootout(scene);
    }

    public ShootoutScene shootout() {
        return shootout;
    }

    /**
     * ANIM-05: shows the half-time scene: no ticks run and the scene overrides the drawn positions of the players,
     * officials and trainers until it ends or is skipped; it meets the simulation's positions again at its end.
     * {@code null} for none.
     */
    public void setHalfTime(HalfTimeScene scene) {
        this.halfTime = scene;
        frame.setHalfTime(scene);
        interpolation.setHalfTime(scene);
    }

    public HalfTimeScene halfTime() {
        return halfTime;
    }

    /**
     * SND-04b: the match's event log, for the referee's whistle and the crowd triggers of the cue tap (the match screen
     * passes {@code live.events()} before the first frame). Null: ball and body cues only.
     */
    public void setEventLog(com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog log) {
        frame.subs().setEventLog(log); // VIEW-SUBS: the substitutions logged are walked on and off
        if (sounds != null) {
            sounds.setEventLog(log);
        }
    }

    /** SND-04b: the sound cues of the last ticks run, by tick, for replays. */
    public SoundCueRing soundRing() {
        return soundRing;
    }

    /** The poses of the last ~20 s of ticks run through this viewer. */
    public ReplayBuffer recorder() {
        return recorder;
    }

    /**
     * Plays {@code clip} (a {@link ReplayBuffer#copyFrom copy} of the recorder, normally) at normal speed in place of
     * the live match: no ticks run until it ends or {@link #stopReplay()}; the simulation stays on the tick it was.
     */
    public void startReplay(ReplayBuffer clip) {
        startReplay(clip, false);
    }

    /**
     * MD-02d: as {@link #startReplay(ReplayBuffer)}; with {@code atMatchSpeed} the clip plays at the match speed
     * (1x/2x/4x), as the lead-in of a key or extended clip does. A paused viewer holds any replay on its frame.
     */
    public void startReplay(ReplayBuffer clip, boolean atMatchSpeed) {
        if (clip == null || clip.size() < 2 || clip.entities() == 0) {
            return;
        }
        replayAtMatchSpeed = atMatchSpeed;
        replaySpeed = 1.0;
        replayPlate = false;
        replayClip = clip;
        replayAt = 0;
        replayHeardTick = clip.tickAt(0) - 1;
        frame.setReplaying(true); // SND-04b: live cue capture waits from now, not from the next frame
        interpolation.setReplay(clip, 0);
        int b = ballIndex();
        if (b >= 0 && b < clip.entities()) {
            frame.viewCamera().snapTo(clip.at(0, b, 0));
        }
    }

    /**
     * MATCH-UX-7: moves the replay now playing to {@code leadTicks} before {@code tick} (the frame of that tick, held in
     * the clip), so a clicked incident starts where it began. No-op when no replay is up. View only.
     */
    public void seekReplay(long tick, long leadTicks) {
        if (replayClip == null) {
            return;
        }
        int k = 0;
        while (k < replayClip.size() - 2 && replayClip.tickAt(k) < tick - leadTicks) {
            k++;
        }
        replayAt = k;
        replayHeardTick = replayClip.tickAt(k) - 1;
        interpolation.setReplay(replayClip, replayAt);
        int b = ballIndex();
        if (b >= 0 && b < replayClip.entities()) {
            frame.viewCamera().snapTo(replayClip.at(k, b, 0));
        }
    }

    /**
     * D-10: the replay of a goal: the last {@link ReplayPlate#SECONDS} of {@code clip} at {@code speed} (a share of
     * normal; half speed unless Reduce motion), in the newsprint plate and the sepia grade. View only; a lead-in clip
     * ({@link #startReplay(ReplayBuffer, boolean)}) never wears the plate.
     */
    public void startGoalReplay(ReplayBuffer clip, double speed) {
        startReplay(clip, false);
        if (replayClip != null) {
            replaySpeed = Math.max(0.1, Math.min(1.0, speed));
            replayPlate = true;
        }
    }

    /** Back to the live match, on the same tick. */
    public void stopReplay() {
        if (replayClip == null) {
            return;
        }
        replayClip = null;
        replayPlate = false;
        frame.setPlate(false);
        frame.setReplaying(false); // SND-04b: the ticks after the replay are heard live again
        interpolation.setReplay(null, 0);
        int b = ballIndex();
        if (b >= 0) {
            frame.viewCamera().snapTo(interpolation.get(b).currX());
        }
    }

    public boolean replaying() {
        return replayClip != null;
    }

    /** MD-02d: the simulation tick of the replay frame on screen, or the world's tick when not replaying. */
    public long shownTick() {
        if (replayClip == null) {
            return world.tickCount();
        }
        int k = (int) Math.floor(replayAt);
        return replayClip.tickAt(Math.max(0, Math.min(replayClip.size() - 1, k)));
    }

    /**
     * MD-02d: runs up to {@code maxTicks} simulation ticks at once, not drawn (positions are still captured and
     * recorded, so a lead-in clip can show the last of them), stopping early after any tick for which {@code stop}
     * answers true. It is the same step the live frames run, so the match is the same either way.
     *
     * @return ticks run
     */
    public int runAhead(int maxTicks, java.util.function.BooleanSupplier stop) {
        int run = 0;
        while (run < maxTicks) {
            step.run();
            run++;
            if (stop.getAsBoolean()) {
                break;
            }
        }
        return run;
    }

    private int ballIndex() {
        CameraPass camera = world.engine().getSystem(CameraPass.class);
        ViewTransform ball = camera == null ? null : camera.ball();
        for (int i = 0; ball != null && i < interpolation.size(); i++) {
            if (interpolation.get(i) == ball) {
                return i;
            }
        }
        return -1;
    }

    /** Paused: no ticks, the view clock stops, passes still draw (at alpha 1, the last tick). */
    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public boolean paused() {
        return paused;
    }

    public void setSpeed(double speed) {
        clock.setSpeed(speed);
    }

    public MatchWorld world() {
        return world;
    }

    public ViewFrame view() {
        return frame;
    }

    public ViewerClock clock() {
        return clock;
    }

    public InterpolationPass interpolation() {
        return interpolation;
    }

    /** Frees the viewer's GPU art (render thread). */
    public void dispose() {
        frame.disposeArt();
    }
}
