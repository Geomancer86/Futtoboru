package com.rndmodgames.futtoboru.match.ecs.view.perf;

import java.util.Random;

import com.badlogic.ashley.core.Entity;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchSystems;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallSystem;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodySpawner;
import com.rndmodgames.futtoboru.match.ecs.body.MoveCommand;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.view.ActorSprites;
import com.rndmodgames.futtoboru.match.ecs.view.IndexActorSprites;
import com.rndmodgames.futtoboru.match.ecs.view.MatchViewer;
import com.rndmodgames.futtoboru.match.ecs.view.StandInPlayers;
import com.rndmodgames.futtoboru.match.ecs.view.ViewFrame;
import com.rndmodgames.futtoboru.match.ecs.view.ViewerClock;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * E-21k: the deterministic viewer benchmark scene. A seeded world (22 real bodies, ball, 3 officials, a 9000 crowd,
 * drizzle on a damp pitch) is driven by a scripted "AI" (hold a 2-3-5 place, the nearest two chase the ball, a kick
 * now and then) and drawn for a fixed number of frames of 1/60 s under a fixed camera path: the first 40 percent
 * normal, then the wide view, then magnification 2, then the normal view again. The viewer clock has no wall-clock
 * budget, so the same seed gives the same ticks, the same camera and the same draws every run (the draw numbers are
 * exact for a given batch; the times are the machine's). Headless: pass a {@link BatchCounts} batch under
 * {@code NoGl}; real GL: pass a {@code SpriteBatch} and a {@link GlCounters} ({@link ViewerBenchmarkApp}).
 */
public final class ViewerBenchmark {

    public static final long SEED = 1888L;
    public static final double FRAME_SECONDS = 1.0 / 60;

    private final MatchWorld world;
    private final MatchViewer viewer;
    private final FrameProfile profile;
    private final PitchGeometry pitch = new PitchGeometry(PitchParams.defaults1888());
    private final Entity[] players;
    private final BallComponent ball;
    private final BallSystem ballSystem;
    private final Random kicks;
    private final int width;
    private final int height;
    private double kickCooldown;
    private int frame;

    /**
     * @param batch where the passes draw (a {@link BatchCounts#batch()} or a real {@code SpriteBatch}); null draws
     *        nothing
     * @param counter the GL numbers source for the profile; may be null (time only)
     * @param sprites the actor sprites ({@code new IndexActorSprites()} loads the baked sheets, needs a GL or NoGl)
     */
    public ViewerBenchmark(long seed, Batch batch, RenderCounter counter, ActorSprites sprites, int width,
            int height) {
        this.width = width;
        this.height = height;
        world = new MatchWorld(new PhysicsParams(), new UniformPitch(Surface.DRY, PitchConditions.DAMP),
                RandomSource.seeded(seed).fork("match:viewer-bench"));
        MatchSystems.installSimulation(world);
        players = BodySpawner.spawnDefault(world, pitch);
        ball = BallComponent.atRest(0, 0, world.params().ballDryMassKg);
        world.spawn(SpawnRole.BALL).add(ball);
        for (int i = 0; i < 3; i++) {
            world.spawn(SpawnRole.OFFICIAL);
        }
        ballSystem = world.engine().getSystem(BallSystem.class);
        kicks = new Random(seed);
        ViewFrame view = new ViewFrame(GraphicsQuality.load());
        view.setPitch(pitch, com.rndmodgames.futtoboru.match.ecs.view.PitchArt.Style.of1888(), seed);
        view.setSprites(sprites == null ? ActorSprites.NONE : sprites);
        view.setCrowdSize(9000);
        view.setCrowdMood(0.5);
        view.setBatch(batch);
        viewer = new MatchViewer(world, view, new ViewerClock(world.tickSeconds(), 16, 60, 1.0, () -> 0L),
                new StandInPlayers(world, pitch.halfLength(), pitch.halfWidth()));
        view.viewCamera().resize(width, height);
        profile = new FrameProfile();
        profile.setCounter(counter);
        world.setDrawObserver(profile);
        kick(0, 0);
    }

    /** The default scene: baked sprites, 1280 x 720, counting batch. Needs {@code NoGl} (or a GL). */
    public static ViewerBenchmark headless(BatchCounts counts) {
        return new ViewerBenchmark(SEED, counts.batch(), counts, new IndexActorSprites(), 1280, 720);
    }

    public MatchWorld world() {
        return world;
    }

    public MatchViewer viewer() {
        return viewer;
    }

    public FrameProfile profile() {
        return profile;
    }

    /** Runs one scripted frame (steer, camera path, viewer frame); returns the ticks run. */
    public int step(int totalFrames) {
        steer(FRAME_SECONDS);
        camera(frame, totalFrames);
        int ticks = viewer.frame(FRAME_SECONDS);
        profile.frameDone();
        frame++;
        return ticks;
    }

    /**
     * Runs {@code warmup} frames (not counted), resets the profile, then {@code frames} frames.
     *
     * @return the state hash at the end (the same every run for one seed)
     */
    public long run(int warmup, int frames) {
        int total = warmup + frames;
        for (int i = 0; i < warmup; i++) {
            step(total);
        }
        profile.reset();
        for (int i = 0; i < frames; i++) {
            step(total);
        }
        return world.stateHash();
    }

    private void camera(int index, int total) {
        var cam = viewer.view().viewCamera();
        double at = total <= 0 ? 0 : (double) index / total;
        boolean wide = at >= 0.4 && at < 0.7;
        int magnification = at >= 0.7 && at < 0.85 ? 2 : 0;
        if (cam.wide() != wide) {
            cam.setWide(wide);
        }
        if (magnification > 0 && cam.magnification() != magnification) {
            cam.setMagnification(magnification);
            cam.resize(width, height);
        } else if (magnification == 0 && at >= 0.85 && cam.magnification() == 2) {
            cam.autoMagnification();
            cam.resize(width, height);
        }
    }

    private double[] place(int slot, double attack) {
        Shape.Slot s = Shape.TWO_THREE_FIVE.slot(slot);
        double hl = pitch.halfLength();
        double hw = pitch.halfWidth();
        double x = attack * (-hl * (1 - s.depth() * 0.95)) + ball.x * (slot == 0 ? 0.08 : 0.55);
        double y = attack * s.lateral() * hw * 0.85 + ball.y * (slot == 0 ? 0.15 : 0.25);
        return new double[] { clamp(x, -hl + 1, hl - 1), clamp(y, -hw + 1, hw - 1) };
    }

    private void steer(double dt) {
        kickCooldown -= dt;
        for (int side = 0; side < 2; side++) {
            double attack = side == 0 ? 1 : -1;
            int first = -1;
            int second = -1;
            double d1 = Double.MAX_VALUE;
            double d2 = Double.MAX_VALUE;
            for (int k = 1; k < 11; k++) {
                BodyComponent b = players[side * 11 + k].getComponent(BodyComponent.class);
                double d = Math.hypot(ball.x - b.x, ball.y - b.y);
                if (d < d1) {
                    second = first;
                    d2 = d1;
                    first = k;
                    d1 = d;
                } else if (d < d2) {
                    second = k;
                    d2 = d;
                }
            }
            for (int k = 0; k < 11; k++) {
                Entity e = players[side * 11 + k];
                BodyComponent b = e.getComponent(BodyComponent.class);
                MoveCommand cmd = e.getComponent(MoveCommand.class);
                if (k == first) {
                    cmd.toward(b.x, b.y, ball.x - attack * 0.4, ball.y, d1 > 12 ? 6.8 : 5.0);
                    if (d1 < 1.1 && ball.z < 0.6 && kickCooldown <= 0) {
                        kick(attack * (8 + kicks.nextDouble() * (pitch.halfLength() - 12)),
                                (kicks.nextDouble() * 2 - 1) * (pitch.halfWidth() - 6));
                        kickCooldown = 0.8;
                    }
                    continue;
                }
                double[] target = k == second
                        ? new double[] { ball.x - attack * 6, ball.y + (b.y > ball.y ? 5 : -5) }
                        : place(k, attack);
                double d = Math.hypot(target[0] - b.x, target[1] - b.y);
                if (d < 0.8) {
                    cmd.stop();
                } else {
                    cmd.toward(b.x, b.y, target[0], target[1], Math.min(k == second ? 6.0 : 4.2, 0.6 + d * 0.5));
                }
            }
        }
        if (ball.speed() < 1.0 && ball.z < 0.05 && kickCooldown <= -2.5) {
            kick((kicks.nextDouble() * 2 - 1) * (pitch.halfLength() - 8),
                    (kicks.nextDouble() * 2 - 1) * (pitch.halfWidth() - 6));
            kickCooldown = 0.8;
        }
    }

    private void kick(double tx, double ty) {
        double heading = Math.atan2(ty - ball.y, tx - ball.x);
        double distance = Math.hypot(tx - ball.x, ty - ball.y);
        boolean lofted = kicks.nextDouble() < 0.5;
        double speed = Math.min(26, 6 + distance * (lofted ? 0.35 : 0.45));
        double elevation = Math.toRadians(lofted ? 25 + kicks.nextDouble() * 20 : 3);
        ballSystem.physics().kick(ball, ball.massKg * speed, elevation, heading, (kicks.nextDouble() - 0.5) * 20);
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    public void dispose() {
        viewer.dispose();
    }
}
