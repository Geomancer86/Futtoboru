package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.zip.Deflater;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.utils.BufferUtils;
import com.badlogic.gdx.utils.ScreenUtils;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchSystems;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallSystem;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodySpawner;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.body.MoveCommand;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * VIEW-TOUR: renders scripted, seeded moments of the match viewer into an offscreen (hidden-window) FrameBuffer, one
 * PNG per shot, for the producer to review. Output: {@code -Dfuttoboru.tour.out=<dir>} (default
 * {@code target/viewer-tour}); {@code -Dfuttoboru.tour.only=<scene,...>} renders just those. Shots whose label starts
 * with {@code strip} are kept for GIFs (a frame every 6th). No GL: the test is skipped. Output is private art, never
 * committed.
 */
@Tag("slow")
class ViewerTourTest {

    static final int W = 1280;
    static final int H = 720;

    @Test
    void rendersTheTour() {
        File out = new File(System.getProperty("futtoboru.tour.out", "target/viewer-tour"));
        out.mkdirs();
        Tour tour = new Tour(out, System.getProperty("futtoboru.tour.only", ""));
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("viewer tour");
        config.setWindowedMode(W, H);
        config.setInitialVisible(false);
        config.useVsync(false);
        try {
            new Lwjgl3Application(tour, config);
        } catch (RuntimeException | Error t) {
            if (!tour.started) {
                assumeTrue(false, "VIEW-TOUR skipped: no GL context available (" + t + ")");
            }
            throw t;
        }
        if (tour.failure != null) {
            throw new AssertionError("tour failed", tour.failure);
        }
        assertTrue(tour.shots > 0, "no shots written");
    }

    /** One scene under construction: the world, viewer and the debug steering. */
    static final class Ctx {
        MatchWorld world;
        MatchViewer viewer;
        PitchGeometry pitch;
        Entity[] players;
        BallComponent ball;
        BallSystem ballSystem;
        Random kicks = new Random(1888);
        double kickCooldown;
        double restSeconds;
        boolean steering = true;
        int frame;

        double[] place(int slot, double attack) {
            Shape.Slot s = Shape.TWO_THREE_FIVE.slot(slot);
            double hl = pitch.halfLength();
            double hw = pitch.halfWidth();
            double x = attack * (-hl * (1 - s.depth() * 0.95)) + ball.x * (slot == 0 ? 0.08 : 0.55);
            double y = attack * s.lateral() * hw * 0.85 + ball.y * (slot == 0 ? 0.15 : 0.25);
            return new double[] { clamp(x, -hl + 1, hl - 1), clamp(y, -hw + 1, hw - 1) };
        }

        void kick(double tx, double ty) {
            double heading = Math.atan2(ty - ball.y, tx - ball.x);
            double distance = Math.hypot(tx - ball.x, ty - ball.y);
            boolean lofted = kicks.nextDouble() < 0.5;
            double speed = Math.min(26, 6 + distance * (lofted ? 0.35 : 0.45));
            double elevation = Math.toRadians(lofted ? 25 + kicks.nextDouble() * 20 : 3);
            ballSystem.physics().kick(ball, ball.massKg * speed, elevation, heading, (kicks.nextDouble() - 0.5) * 20);
        }

        /** The debug "AI" of ViewerDebugApp: hold a 2-3-5 place; the nearest two of each side chase the ball. */
        void steer(double dt) {
            kickCooldown -= dt;
            restSeconds = ball.speed() < 1.0 && ball.z < 0.05 ? restSeconds + dt : 0;
            if (restSeconds > 2.5) {
                kick((kicks.nextDouble() * 2 - 1) * (pitch.halfLength() - 8),
                        (kicks.nextDouble() * 2 - 1) * (pitch.halfWidth() - 6));
                restSeconds = 0;
            }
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
        }

        static double clamp(double v, double lo, double hi) {
            return v < lo ? lo : (v > hi ? hi : v);
        }
    }

    /** A scene: set-up, optional per-frame hook, and the frames to shoot. */
    record Scene(String name, Surface surface, double wetness, int crowd, int magnification, boolean steer,
            java.util.function.Consumer<Ctx> setup, java.util.function.BiConsumer<Ctx, Integer> hook,
            String[] labels, int[] shotFrames) {
    }

    static final class Tour extends ApplicationAdapter {
        final File out;
        final String only;
        volatile boolean started;
        volatile Throwable failure;
        int shots;
        final List<Scene> scenes = new ArrayList<>();

        Tour(File out, String only) {
            this.out = out;
            this.only = only;
        }

        private static int[] every(int from, int to, int step) {
            List<Integer> l = new ArrayList<>();
            for (int f = from; f <= to; f += step) {
                l.add(f);
            }
            return l.stream().mapToInt(Integer::intValue).toArray();
        }

        private static String[] labels(String prefix, int[] frames) {
            String[] s = new String[frames.length];
            for (int i = 0; i < s.length; i++) {
                s[i] = prefix + String.format("%05d", frames[i]);
            }
            return s;
        }

        private void define() {
            // per-man looks, close up at kick-off
            scenes.add(new Scene("looks", Surface.DRY, 0.0, 4000, 6, false, c -> { }, null,
                    new String[] { "closeup" }, new int[] { 90 }));
            scenes.add(new Scene("looks-wide", Surface.DRY, 0.0, 4000, 2, true, c -> { }, null,
                    new String[] { "both-teams" }, new int[] { 600 }));
            // play: walks, dribbles, tackles, traps, appeals, keeper bounce, run-ups, shoulder charges
            int[] play = { 300, 600, 900, 1200, 1500, 1800, 2400, 3000, 3600, 4500 };
            scenes.add(new Scene("play", Surface.DRY, 0.1, 8000, 2, true, c -> { }, null,
                    labels("t", play), play));
            // snow: footprints
            int[] snow = { 1800, 3600, 5400 };
            scenes.add(new Scene("snow", Surface.FROZEN, 0.3, 4000, 2, true, c -> { }, null,
                    labels("t", snow), snow));
            int[] snowHeavy = { 3600, 7200 };
            scenes.add(new Scene("snow-heavy", Surface.FROZEN, 0.8, 4000, 3, true, c -> { }, null,
                    labels("t", snowHeavy), snowHeavy));
            // rain: puddles
            int[] rain = { 2400, 5400 };
            scenes.add(new Scene("rain", Surface.WET, 0.9, 4000, 2, true, c -> { }, null,
                    labels("t", rain), rain));
            // crowd fill, cheering
            scenes.add(new Scene("crowd", Surface.DRY, 0.0, 14000, 2, false, c -> {
                c.viewer.view().setCrowdMood(0.9);
            }, null, new String[] { "full-and-cheering" }, new int[] { 150 }));
            // goal frames on the line, both ends
            scenes.add(new Scene("goal-frames", Surface.DRY, 0.0, 4000, 2, false, c -> {
                c.ball.x = c.pitch.halfLength() - 6;
                c.ball.y = 0;
            }, null, new String[] { "east-goal" }, new int[] { 180 }));
            scenes.add(new Scene("goal-frames-west", Surface.DRY, 0.0, 4000, 2, false, c -> {
                c.ball.x = -c.pitch.halfLength() + 6;
                c.ball.y = 0;
            }, null, new String[] { "west-goal" }, new int[] { 180 }));
            // 1888 goal handshake (ANIM-05): a goal at frame 300, shots 0.5-2.5 s after
            int[] hs = every(300, 450, 6);
            int[] hsShots = every(318, 438, 6);
            scenes.add(new Scene("goal-handshake", Surface.DRY, 0.0, 6000, 2, true, c -> { },
                    (c, f) -> {
                        if (f == 300) {
                            double hl = c.pitch.halfLength();
                            c.ball.x = hl - 10;
                            c.ball.y = 2;
                            c.steering = false;
                            double[][] at = { { hl - 12, 2 }, { hl - 10, 5 }, { hl - 14, -1 }, { hl - 9, -2 } };
                            int[] who = { 9, 7, 10, 6 };
                            for (int i = 0; i < who.length; i++) {
                                BodyComponent bb = c.players[who[i]].getComponent(BodyComponent.class);
                                bb.x = at[i][0];
                                bb.y = at[i][1];
                                bb.vx = 0;
                                bb.vy = 0;
                                c.players[who[i]].getComponent(MoveCommand.class).stop();
                            }
                            c.viewer.view().viewCamera().snapTo(hl - 12);
                            c.viewer.view().moment().onEvent(new MatchEvent(f, 1, MatchEventType.GOAL, Team.HOME,
                                    MatchEvent.ref(Team.HOME.ordinal(), 9), -1, hl, 0.0, 0),
                                    c.viewer.view().viewSeconds(), null);
                        }
                    }, labels("strip", hsShots), hsShots));
            // trainer attends a man who is down, helps him off (ANIM-02/03)
            int[] tr = every(360, 1500, 30);
            scenes.add(new Scene("trainer", Surface.DRY, 0.0, 4000, 2, false, c -> { },
                    (c, f) -> {
                        if (f == 300) {
                            Entity e = c.players[8];
                            BodyComponent b = e.getComponent(BodyComponent.class);
                            b.x = 0;
                            b.y = -c.pitch.halfWidth() + 3; // beside the near touchline, so the trainer is close
                            e.getComponent(InjuryComponent.class).injure(InjuryComponent.OFF, 0, 600);
                            b.downTicks = 60 * 600;
                            c.ball.x = 14;
                            c.ball.y = -4;
                            c.viewer.view().viewCamera().snapTo(0);
                        }
                    }, labels("strip", tr), tr));
            // half-time scene (ANIM-05) and full-time scene (ANIM-04)
            int[] half = every(30, 450, 15);
            scenes.add(new Scene("halftime", Surface.DRY, 0.0, 4000, 2, true, c -> { },
                    (c, f) -> {
                        if (f == 10) {
                            c.steering = false;
                            HalfTimeScene h = new HalfTimeScene(c.pitch);
                            h.setHomeSide(-1);
                            c.viewer.setHalfTime(h);
                        }
                    }, labels("strip", half), shifted(half, 10)));
            int[] full = every(30, 810, 15);
            scenes.add(new Scene("fulltime", Surface.DRY, 0.0, 4000, 2, true, c -> { },
                    (c, f) -> {
                        if (f == 10) {
                            c.steering = false;
                            PostMatchScene p = new PostMatchScene(c.pitch);
                            p.setHomeSide(-1);
                            c.viewer.setOutro(p);
                        }
                    }, labels("strip", full), shifted(full, 10)));
            // silence unused warning for the helper
            assertTrue(hs.length > 0);
        }

        private static int[] shifted(int[] a, int by) {
            int[] r = new int[a.length];
            for (int i = 0; i < a.length; i++) {
                r[i] = a[i] + by;
            }
            return r;
        }

        @Override
        public void create() {
            started = true;
            try {
                define();
                for (Scene s : scenes) {
                    if (!only.isEmpty() && !List.of(only.split(",")).contains(s.name())) {
                        continue;
                    }
                    render(s);
                }
            } catch (Throwable t) {
                failure = t;
            } finally {
                Gdx.app.exit();
            }
        }

        private void render(Scene s) {
            long seed = 1888L;
            PitchGeometry pitch = new PitchGeometry(PitchParams.defaults1888());
            MatchWorld world = new MatchWorld(new PhysicsParams(), new UniformPitch(s.surface(), s.wetness()),
                    RandomSource.seeded(seed).fork("match:viewer-tour"));
            MatchSystems.installSimulation(world);
            Entity[] players = BodySpawner.spawnDefault(world, pitch);
            BallComponent ball = BallComponent.atRest(0, 0, world.params().ballDryMassKg);
            world.spawn(SpawnRole.BALL).add(ball);
            for (int i = 0; i < 3; i++) {
                world.spawn(SpawnRole.OFFICIAL);
            }
            GraphicsQuality quality = GraphicsQuality.load();
            quality.select(GraphicsQuality.HIGH);
            ViewFrame frame = new ViewFrame(quality);
            frame.setPitch(pitch, PitchArt.Style.of1888(), seed);
            frame.setSprites(new IndexActorSprites(IndexActorSprites.DEFAULT_SEASON, "preston-north-end", "accrington"));
            frame.setCrowdSize(s.crowd());
            SpriteBatch batch = new SpriteBatch(4000);
            frame.setBatch(batch);
            MatchViewer viewer = new MatchViewer(world, frame, new ViewerClock(world.tickSeconds(), 16, 60, 1.0, () -> 0L),
                    new StandInPlayers(world, pitch.halfLength(), pitch.halfWidth()));
            viewer.view().viewCamera().setMagnification(s.magnification());
            viewer.view().viewCamera().resize(W, H);
            Ctx c = new Ctx();
            c.world = world;
            c.viewer = viewer;
            c.pitch = pitch;
            c.players = players;
            c.ball = ball;
            c.ballSystem = world.engine().getSystem(BallSystem.class);
            c.steering = s.steer();
            s.setup().accept(c);
            if (s.steer()) {
                c.kick(10, 0);
            }
            FrameBuffer fbo = new FrameBuffer(Pixmap.Format.RGBA8888, W, H, false);
            int last = s.shotFrames()[s.shotFrames().length - 1];
            try {
                int next = 0;
                for (int f = 0; f <= last; f++) {
                    c.frame = f;
                    if (s.hook() != null) {
                        s.hook().accept(c, f);
                    }
                    if (c.steering) {
                        c.steer(1.0 / 60);
                    }
                    fbo.begin();
                    Gdx.gl.glViewport(0, 0, W, H);
                    ViewColors.clear(ArtMath.INK);
                    viewer.frame(1.0 / 60);
                    if (next < s.shotFrames().length && f == s.shotFrames()[next]) {
                        save(new File(out, s.name() + "-" + s.labels()[next] + ".png"));
                        next++;
                    }
                    fbo.end();
                }
            } finally {
                fbo.dispose();
                viewer.dispose();
                batch.dispose();
            }
        }

        private void save(File file) {
            byte[] pixels = ScreenUtils.getFrameBufferPixels(0, 0, W, H, true);
            for (int i = 3; i < pixels.length; i += 4) {
                pixels[i] = (byte) 255;
            }
            Pixmap pm = new Pixmap(W, H, Pixmap.Format.RGBA8888);
            BufferUtils.copy(pixels, 0, pm.getPixels(), pixels.length);
            PixmapIO.writePNG(Gdx.files.absolute(file.getAbsolutePath()), pm, Deflater.BEST_SPEED, false);
            pm.dispose();
            shots++;
        }
    }
}
