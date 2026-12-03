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
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.MatchSystems;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallSystem;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodySpawner;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.body.MoveCommand;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.laws.LawsSystem;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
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
        Entity ballEntity;
        Entity[] officials;
        PlayStateComponent play;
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

        // ---- round 2 (ANIM-09) scripting helpers: pin men, hold a restart, start view cues --------------------------

        BodyComponent body(int i) {
            return players[i].getComponent(BodyComponent.class);
        }

        /** Stands man {@code i} at (x, y) facing {@code facing}, not moving (every frame: the sim would drift him). */
        void pin(int i, double x, double y, double facing) {
            BodyComponent b = body(i);
            b.x = x;
            b.y = y;
            b.vx = 0;
            b.vy = 0;
            b.face(facing);
            players[i].getComponent(MoveCommand.class).stop();
        }

        int key(Entity e) {
            return e.getComponent(IdentityComponent.class).index;
        }

        double now() {
            return viewer.view().viewSeconds();
        }

        PoseCues cues() {
            return viewer.view().cues();
        }

        /** Takes the laws off the world and holds a stopped play state, so the scene's restart stays as scripted. */
        void holdPlay() {
            LawsSystem laws = world.engine().getSystem(LawsSystem.class);
            if (laws != null) {
                world.engine().removeSystem(laws);
            }
            play = PlayStateComponent.attach(ballEntity, new MatchEnds(Team.HOME), Team.HOME, 45, world.params().tickHz);
            play.started = true;
        }

        void restart(RestartType type, Team team, double x, double y, double inSeconds) {
            play.phase = PlayStateComponent.STOPPED;
            play.restartType = type.ordinal();
            play.restartTeam = team.ordinal();
            play.restartX = x;
            play.restartY = y;
            play.readyTick = world.tickCount() + Math.round(inSeconds / world.tickSeconds());
            ball.x = x;
            ball.y = y;
            ball.z = 0;
            ball.vx = ball.vy = ball.vz = 0;
        }

        boolean ready() {
            return play.readyTick <= world.tickCount();
        }

        void release() {
            play.phase = PlayStateComponent.IN_PLAY;
            play.restartType = -1;
        }

        /** The pitch y that is drawn on screen row 75 (of the 144 art rows): the men of a scene stand there, in view. */
        double rowY() {
            return viewer.view().viewCamera().groundYAtRow(75);
        }

        void follow(double x) {
            viewer.view().viewCamera().snapTo(x);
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
            defineRound2();
            // silence unused warning for the helper
            assertTrue(hs.length > 0);
        }

        /** ANIM-09 round 2: the moments the producer asked to see live (scripted; the debug steering is off). */
        private void defineRound2() {
            double hl = 52.5;
            int[] strip = every(30, 330, 6);
            // goal-kick run-up: the taker steps back, runs up, kicks (restart ready 3.2 s in)
            scenes.add(new Scene("r2-goalkick", Surface.DRY, 0.0, 3000, 5, false, c -> c.holdPlay(), (c, f) -> {
                double sx = -c.pitch.halfLength() + 5.5;
                if (f == 0) {
                    c.restart(RestartType.GOAL_KICK, Team.HOME, sx, c.rowY(), 3.2);
                    c.follow(sx);
                }
                if (f > 0 && c.play.restartType >= 0) {
                    c.pin(5, sx, c.rowY(), 0);
                    if (c.ready()) {
                        c.cues().start(c.key(c.players[5]), PoseCues.Cue.KICK, Double.NaN, c.now());
                        c.release();
                        c.kick(12, c.rowY() + 4);
                    }
                }
            }, labels("strip", strip), strip));
            // throw-in run-up and throw (near touchline)
            scenes.add(new Scene("r2-throwin", Surface.DRY, 0.0, 3000, 5, false, c -> c.holdPlay(), (c, f) -> {
                double sy = -c.pitch.halfWidth();
                if (f == 0) {
                    c.restart(RestartType.THROW_IN, Team.HOME, 10, sy, 3.0);
                    c.follow(10);
                }
                if (f > 0 && c.play.restartType >= 0) {
                    c.pin(6, 10, sy + 0.3, Math.PI / 2);
                    if (c.ready()) {
                        c.cues().start(c.key(c.players[6]), PoseCues.Cue.THROW, Double.NaN, c.now());
                        c.release();
                        c.kick(16, sy + 14);
                    }
                }
            }, labels("strip", strip), strip));
            // umpire flag and referee signal
            int[] flag = every(40, 220, 6);
            scenes.add(new Scene("r2-umpire-flag", Surface.DRY, 0.0, 3000, 6, false, c -> { }, (c, f) -> {
                ViewTransform u = c.viewer.interpolation().of(c.officials[1]);
                if (u != null) {
                    c.follow(u.x);
                    c.ball.x = u.x;
                    c.ball.y = c.rowY() - 4;
                    c.ball.vx = c.ball.vy = c.ball.vz = 0;
                }
                if (f == 60) {
                    c.cues().start(c.key(c.officials[1]), PoseCues.Cue.FLAG, Double.NaN, c.now());
                }
                if (f == 150) {
                    c.cues().start(c.key(c.officials[0]), PoseCues.Cue.SIGNAL, Double.NaN, c.now());
                    ViewTransform r = c.viewer.interpolation().of(c.officials[0]);
                    if (r != null) {
                        c.follow(r.x);
                    }
                }
            }, labels("strip", flag), flag));
            // heading duel: two men go up for a high ball, one heads it
            int[] duel = every(36, 150, 4);
            scenes.add(new Scene("r2-heading-duel", Surface.DRY, 0.0, 3000, 6, false, c -> c.follow(0), (c, f) -> {
                c.pin(8, -0.6, c.rowY(), 0);
                c.pin(16, 0.7, c.rowY(), Math.PI);
                c.ball.x = 0;
                c.ball.y = c.rowY();
                c.ball.vx = c.ball.vy = c.ball.vz = 0;
                c.ball.z = f < 70 ? 3.0 : 1.9;
                if (f == 60) {
                    c.cues().contest(c.key(c.players[8]), c.now());
                    c.cues().contest(c.key(c.players[16]), c.now());
                }
                if (f == 72) {
                    c.cues().start(c.key(c.players[8]), PoseCues.Cue.HEADER_LEAP, Double.NaN, c.now());
                }
            }, labels("strip", duel), duel));
            // keeper dive: launch, flight, landing on his side, getting up
            int[] dive = every(48, 330, 6);
            scenes.add(new Scene("r2-keeper-dive", Surface.DRY, 0.0, 3000, 6, false, c -> c.follow(-hl + 3), (c, f) -> {
                BodyComponent k = c.body(0);
                c.pin(0, -hl + 2, c.rowY() - (f < 100 ? Math.min(1.8, Math.max(0, (f - 60) * 0.045)) : 1.8), 0);
                if (f >= 60 && f < 100) {
                    k.diveTicks = 5;
                    k.vy = -3;
                } else if (f >= 100 && f < 230) {
                    k.diveTicks = 0;
                    k.diveRecoverTicks = 10;
                } else {
                    k.diveRecoverTicks = 0;
                }
                c.ball.x = -hl + 2;
                c.ball.y = c.rowY() - 5.5;
                c.ball.z = 0.5;
                c.ball.vx = c.ball.vy = c.ball.vz = 0;
            }, labels("strip", dive), dive));
            // shoulder charge: brace and stagger
            int[] charge = every(48, 200, 4);
            scenes.add(new Scene("r2-shoulder-charge", Surface.DRY, 0.0, 3000, 6, false, c -> c.follow(0), (c, f) -> {
                if (f < 80) {
                    c.pin(8, -1.4, c.rowY(), 0);
                    c.pin(16, 0.2, c.rowY(), Math.PI);
                } else {
                    c.pin(8, -0.5, c.rowY(), 0);
                }
                c.ball.x = 0;
                c.ball.y = c.rowY() - 6;
                c.ball.vx = c.ball.vy = c.ball.vz = 0;
                if (f == 80) {
                    c.cues().startSpan(c.key(c.players[8]), PoseCues.Cue.BRACE, c.now(), 0.5);
                    c.cues().startSpan(c.key(c.players[16]), PoseCues.Cue.STAGGER, c.now(), 0.6);
                    c.viewer.view().knock().start(c.key(c.players[16]), 1, 0, 0.8, c.now());
                    c.pin(16, 0.2, c.rowY(), Math.PI);
                }
            }, labels("strip", charge), charge));
            // tired men in a stoppage (hands on the knees) next to a fresh man
            int[] tired = every(60, 240, 12);
            scenes.add(new Scene("r2-tired", Surface.DRY, 0.0, 3000, 5, false, c -> {
                c.holdPlay();
                c.follow(0);
            }, (c, f) -> {
                c.play.phase = PlayStateComponent.STOPPED;
                for (int i = 1; i <= 4; i++) {
                    AthleteComponent a = c.players[i].getComponent(AthleteComponent.class);
                    if (a != null) {
                        a.reserve = i == 3 ? 1.0 : 0.1;
                    }
                }
                c.pin(1, -6, c.rowY(), -Math.PI / 2);
                c.pin(2, -3, c.rowY(), -Math.PI / 2);
                c.pin(3, 0, c.rowY(), -Math.PI / 2);
                c.pin(4, 3, c.rowY(), -Math.PI / 2);
                c.ball.x = 0;
                c.ball.y = c.rowY() - 8;
                c.ball.vx = c.ball.vy = c.ball.vz = 0;
            }, labels("strip", tired), tired));
            // wind: hair and caps sway; a gust takes a keeper's cap (scripted), which tumbles and lies
            int[] wind = every(30, 330, 6);
            scenes.add(new Scene("r2-wind-cap", Surface.DRY, 0.0, 3000, 6, false, c -> {
                c.ballSystem.setWind(9, 0, 0, 0);
                c.follow(-hl + 6);
            }, (c, f) -> {
                c.pin(0, -hl + 6, c.rowY(), -Math.PI / 2);
                c.pin(1, -hl + 8, c.rowY(), -Math.PI / 2);
                c.pin(2, -hl + 10, c.rowY(), -Math.PI / 2);
                c.ball.x = -hl + 8;
                c.ball.y = c.rowY() - 8;
                c.ball.vx = c.ball.vy = c.ball.vz = 0;
                c.ballSystem.setWind(9, 0, 0, 0);
                if (f == 90) {
                    c.viewer.view().capWind().blowNow(0, 0, c.now(), 9, 0);
                    c.viewer.view().capWind().blowNow(0, 1, c.now(), 9, 0);
                }
            }, labels("strip", wind), wind));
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
            Entity ballEntity = world.spawn(SpawnRole.BALL);
            ballEntity.add(ball);
            Entity[] officials = new Entity[3];
            for (int i = 0; i < 3; i++) {
                officials[i] = world.spawn(SpawnRole.OFFICIAL);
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
            c.ballEntity = ballEntity;
            c.officials = officials;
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
