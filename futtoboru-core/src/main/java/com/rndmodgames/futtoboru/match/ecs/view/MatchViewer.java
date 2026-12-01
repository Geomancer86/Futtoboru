package com.rndmodgames.futtoboru.match.ecs.view;

import com.rndmodgames.futtoboru.match.ecs.MatchSystems;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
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
    private boolean paused;
    private final ReplayBuffer recorder = new ReplayBuffer(ReplayBuffer.DEFAULT_TICKS);
    private ReplayBuffer replayClip;
    private double replayAt;
    private PreMatchScene intro;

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
        MatchSystems.installDrawPasses(world, frame, extraPoses);
        this.interpolation = world.engine().getSystem(InterpolationPass.class);
        if (interpolation == null) {
            throw new IllegalStateException("MatchSystems.installDrawPasses must install the InterpolationPass");
        }
        this.step = () -> {
            tick.run();
            interpolation.capture();
            recorder.record(interpolation, world.tickCount());
        };
    }

    /**
     * One frame: due ticks (none while paused), then every draw pass.
     *
     * @param frameSeconds real time since the last frame
     * @return ticks run
     */
    public int frame(double frameSeconds) {
        boolean introOn = intro != null && intro.active();
        if (introOn) {
            this.intro.advance(frameSeconds);
        }
        if (replayClip != null) {
            replayAt += frameSeconds / world.tickSeconds();
            if (replayAt >= replayClip.size() - 1) {
                stopReplay();
            }
        }
        boolean replaying = replayClip != null;
        int steps = paused || replaying || introOn ? 0 : clock.runFrame(frameSeconds, step);
        interpolation.setReplay(replayClip, replayAt);
        frame.setPaused(paused && !replaying);
        frame.setMatchSpeed(clock.speed());
        frame.setWetness(world.pitch().wetness());
        frame.setSurface(world.pitch().surfaceAt(0, 0));
        frame.begin(frameSeconds, paused || replaying || introOn ? 1.0 : clock.alpha(), world.tickCount());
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

    /** The poses of the last ~20 s of ticks run through this viewer. */
    public ReplayBuffer recorder() {
        return recorder;
    }

    /**
     * Plays {@code clip} (a {@link ReplayBuffer#copyFrom copy} of the recorder, normally) at normal speed in place of
     * the live match: no ticks run until it ends or {@link #stopReplay()}; the simulation stays on the tick it was.
     */
    public void startReplay(ReplayBuffer clip) {
        if (clip == null || clip.size() < 2 || clip.entities() == 0) {
            return;
        }
        replayClip = clip;
        replayAt = 0;
        interpolation.setReplay(clip, 0);
        int b = ballIndex();
        if (b >= 0 && b < clip.entities()) {
            frame.viewCamera().snapTo(clip.at(0, b, 0));
        }
    }

    /** Back to the live match, on the same tick. */
    public void stopReplay() {
        if (replayClip == null) {
            return;
        }
        replayClip = null;
        interpolation.setReplay(null, 0);
        int b = ballIndex();
        if (b >= 0) {
            frame.viewCamera().snapTo(interpolation.get(b).currX());
        }
    }

    public boolean replaying() {
        return replayClip != null;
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
