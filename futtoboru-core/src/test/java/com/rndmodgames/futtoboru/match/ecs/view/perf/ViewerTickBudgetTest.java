package com.rndmodgames.futtoboru.match.ecs.view.perf;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.DrawObserver;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneInput;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneParams;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneParticipant;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneType;
import com.rndmodgames.futtoboru.match.ecs.scene.TrialScenes;
import com.rndmodgames.futtoboru.match.ecs.view.ActorLabels;
import com.rndmodgames.futtoboru.match.ecs.view.GroundStands;
import com.rndmodgames.futtoboru.match.ecs.view.IndexActorSprites;
import com.rndmodgames.futtoboru.match.ecs.view.LabelPass;
import com.rndmodgames.futtoboru.match.ecs.view.MatchViewer;
import com.rndmodgames.futtoboru.match.ecs.view.PitchArt;
import com.rndmodgames.futtoboru.match.ecs.view.ViewFrame;
import com.rndmodgames.futtoboru.match.ecs.view.ViewerClock;
import com.rndmodgames.futtoboru.match.watch.SceneWatchView;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * VIEW-PERF: the CPU cost of building one viewer frame, headless ({@link NoGl}, a {@link BatchCounts} batch that
 * counts instead of drawing), for every quality tier on the two views the game shows: the watch screen's view of a
 * seeded ECS match (as {@code MatchWatchView} sets it up: stands, crowd, daylight, every name shown) and the trial
 * scene view of R-06 ({@link SceneWatchView#sceneFrame}, a trial match). The simulation's own tick is timed apart and
 * left out: the number is the viewer's work per frame (interpolation capture, the replay recorder and every draw
 * pass). The median, p95 and bytes allocated per frame go to {@code target/viewer-perf.txt}.
 *
 * The budget is advisory (D30 placeholder): over it the test prints a warning; with
 * {@code -Dfuttoboru.viewerPerf.strict=true} it fails.
 */
@Tag("slow")
class ViewerTickBudgetTest {

    static final String STRICT_PROPERTY = "futtoboru.viewerPerf.strict";
    static final int WARMUP = 600;
    static final int FRAMES = 600;
    static final int WIDTH = 1280;
    static final int HEIGHT = 720;
    static final double FRAME_SECONDS = 1.0 / 60;
    static final long SEED = 1888L;

    /**
     * p95 ms per frame per tier, placeholder (D30): the frame is 16.7 ms at 60 Hz and the GPU, the HUD and the
     * simulation need their share, so the viewer's CPU build gets about half of it at the top tier.
     */
    static double budgetMs(String tier) {
        return switch (tier) {
            case GraphicsQuality.LOW -> 4.0;
            case GraphicsQuality.MEDIUM -> 5.0;
            case GraphicsQuality.HIGH -> 6.5;
            default -> 8.0;
        };
    }

    record Result(String scene, String tier, double medianMs, double p95Ms, double maxMs, long bytesPerFrame,
            double simMsPerFrame, String passes) {
    }

    /** Time and bytes per draw pass (the heaviest go in the report, to point at a hot spot). */
    static final class PassMeter implements DrawObserver {
        final java.util.Map<String, long[]> byPass = new java.util.LinkedHashMap<>();
        private long t;
        private long b;

        @Override
        public void beforePass(DrawPass pass) {
            b = allocated();
            t = System.nanoTime();
        }

        @Override
        public void afterPass(DrawPass pass) {
            long dt = System.nanoTime() - t;
            long db = allocated() - b;
            long[] v = byPass.computeIfAbsent(pass.getClass().getSimpleName(), k -> new long[2]);
            v[0] += dt;
            v[1] += db;
        }

        /** the {@code n} passes with the most time per frame: name ms/KB */
        String top(int n, int frames) {
            return byPass.entrySet().stream().sorted((x, y) -> Long.compare(y.getValue()[0], x.getValue()[0]))
                    .limit(n).map(e -> String.format(Locale.ROOT, "%s %.3fms/%dKB", e.getKey(),
                            e.getValue()[0] / 1e6 / frames, e.getValue()[1] / 1024 / frames))
                    .collect(java.util.stream.Collectors.joining(", "));
        }
    }

    /** One view to measure: a viewer whose simulation step is timed apart. */
    interface Scene {
        MatchViewer viewer();

        /** nanoseconds the simulation step took since the last call */
        long takeSimNanos();

        /** bytes the simulation step allocated since the last call */
        long takeSimBytes();

        void dispose();
    }

    private static final List<Result> RESULTS = new ArrayList<>();

    @BeforeAll
    static void install() {
        NoGl.install();
    }

    @AfterAll
    static void uninstallAndReport() throws IOException {
        try {
            write();
        } finally {
            NoGl.uninstall();
        }
    }

    /** A simulation step that keeps its own time. */
    static final class TimedStep implements Runnable {
        private final Runnable step;
        long nanos;
        long bytes;

        TimedStep(Runnable step) {
            this.step = step;
        }

        @Override
        public void run() {
            long b = allocated();
            long t = System.nanoTime();
            step.run();
            nanos += System.nanoTime() - t;
            bytes += allocated() - b;
        }

        long take() {
            long n = nanos;
            nanos = 0;
            return n;
        }
    }

    static GraphicsQuality tier(String level) {
        GraphicsQuality gfx = GraphicsQuality.load();
        gfx.select(level);
        return gfx;
    }

    static ActorLabels.Names surnames() {
        String[] names = new String[32];
        for (int i = 0; i < names.length; i++) {
            names[i] = "Surname" + i;
        }
        return new ActorLabels.Names() {
            @Override
            public String surname(int team, int slot) {
                return names[(team * 16 + slot) & 31];
            }

            @Override
            public String position(int team, int slot) {
                return null;
            }
        };
    }

    /** The watch screen's view of a seeded ECS match, as MatchWatchView builds it (without the save). */
    static Scene ecsMatch(String level, BatchCounts counts) {
        EcsMatchInput.Side stub = EcsMatchInput.Side.stub();
        EcsMatchInput input = new EcsMatchInput("view-perf", new UniformPitch(Surface.DRY, PitchConditions.DAMP), 0,
                45, stub, stub, false, 6000);
        EcsMatchEngine.Live live = new EcsMatchEngine().start(input, RandomSource.seeded(SEED));
        ViewFrame frame = new ViewFrame(tier(level));
        frame.setPitch(new PitchGeometry(PitchParams.defaults1888()), PitchArt.Style.of1888(), SEED);
        frame.setCrowdSeed(SEED);
        frame.setVfxSeed(SEED * 0x9E3779B97F4A7C15L + 21);
        frame.setSprites(new IndexActorSprites());
        frame.setLabelMode(LabelPass.Mode.ALL);
        frame.setNames(surnames());
        frame.setDaylight(LocalDateTime.of(1888, 10, 6, 15, 30), Double.NaN, Double.NaN);
        frame.setPlace("preston-north-end");
        frame.setCrowdSize(6000);
        frame.setStands(GroundStands.shared().layout("deepdale"));
        frame.setBatch(counts.batch());
        TimedStep step = new TimedStep(live::tick);
        MatchViewer viewer = new MatchViewer(live.world(), frame, clock(live.world()), step);
        frame.viewCamera().resize(WIDTH, HEIGHT);
        return scene(viewer, step);
    }

    static SceneParticipant man(long id, Position pos, SceneParticipant.Side side, SceneParticipant.Role role) {
        AthleteInputs a = AthleteInputs.stub(pos).withSkills(13, 13, 13, 13, 13).withSpeed(13);
        return new SceneParticipant(id, "Man" + id, a, side, role);
    }

    /** R-06's trial scene view: a trial match on a training field, names over every man. */
    static Scene trialScene(String level, BatchCounts counts) {
        List<SceneParticipant> men = List.of(
                man(9, Position.GOALKEEPER, SceneParticipant.Side.A, SceneParticipant.Role.MATE),
                man(21, Position.GOALKEEPER, SceneParticipant.Side.B, SceneParticipant.Role.MATE),
                man(22, Position.FULL_BACK, SceneParticipant.Side.B, SceneParticipant.Role.MATE),
                man(1, Position.CENTRE_FORWARD, SceneParticipant.Side.B, SceneParticipant.Role.TRIALIST));
        SceneInput in = new SceneInput(SceneType.TRIAL_MATCH, "scene:view-perf", new UniformPitch(Surface.DRY,
                PitchConditions.DRY), men, new SceneParams(4 * 60 * 30, 0, 0, 1), 300);
        TrialScenes.Live live = TrialScenes.start(in, RandomSource.seeded(SEED));
        ViewFrame frame = SceneWatchView.sceneFrame(tier(level), live, "preston-north-end", surnames());
        frame.setBatch(counts.batch());
        TimedStep step = new TimedStep(live::tick);
        MatchViewer viewer = new MatchViewer(live.world(), frame, clock(live.world()), step);
        frame.viewCamera().resize(WIDTH, HEIGHT);
        return scene(viewer, step);
    }

    /** No wall-clock budget, so every run ticks the same. */
    static ViewerClock clock(MatchWorld world) {
        return new ViewerClock(world.tickSeconds(), 16, 60, 1.0, () -> 0L);
    }

    static Scene scene(MatchViewer viewer, TimedStep step) {
        return new Scene() {
            @Override
            public MatchViewer viewer() {
                return viewer;
            }

            @Override
            public long takeSimNanos() {
                return step.take();
            }

            @Override
            public long takeSimBytes() {
                long b = step.bytes;
                step.bytes = 0;
                return b;
            }

            @Override
            public void dispose() {
                viewer.dispose();
            }
        };
    }

    /** the JVM's per-thread allocation counter, or null where it has none (the bytes then read 0) */
    private static final com.sun.management.ThreadMXBean ALLOC = ManagementFactory
            .getThreadMXBean() instanceof com.sun.management.ThreadMXBean sun && sun.isThreadAllocatedMemorySupported()
                    ? sun : null;

    /** Bytes this thread allocated so far (the bean looked up once: a lookup per call allocated ~800 B itself). */
    static long allocated() {
        return ALLOC == null ? 0 : ALLOC.getCurrentThreadAllocatedBytes();
    }

    static Result measure(String name, String level, Scene scene) {
        MatchViewer viewer = scene.viewer();
        for (int i = 0; i < WARMUP; i++) {
            viewer.frame(FRAME_SECONDS);
        }
        scene.takeSimNanos();
        scene.takeSimBytes();
        double[] ms = new double[FRAMES];
        long simNanos = 0;
        PassMeter meter = new PassMeter();
        viewer.world().setDrawObserver(meter);
        long bytes0 = allocated();
        for (int i = 0; i < FRAMES; i++) {
            long t = System.nanoTime();
            viewer.frame(FRAME_SECONDS);
            long total = System.nanoTime() - t;
            long sim = scene.takeSimNanos();
            simNanos += sim;
            ms[i] = Math.max(0, total - sim) / 1e6;
        }
        long simBytes = scene.takeSimBytes();
        long bytes = allocated() - bytes0 - simBytes;
        Arrays.sort(ms);
        return new Result(name, level, ms[FRAMES / 2], ms[(int) Math.ceil(FRAMES * 0.95) - 1], ms[FRAMES - 1],
                bytes / FRAMES, simNanos / 1e6 / FRAMES, meter.top(6, FRAMES));
    }

    interface SceneMaker {
        Scene make(String level, BatchCounts counts);
    }

    private static void runAllTiers(String name, SceneMaker maker) {
        boolean strict = Boolean.getBoolean(STRICT_PROPERTY);
        List<String> over = new ArrayList<>();
        for (String level : GraphicsQuality.QUALITIES) {
            BatchCounts counts = new BatchCounts();
            Scene scene = maker.make(level, counts);
            try {
                Result r = measure(name, level, scene);
                RESULTS.add(r);
                System.out.println("VIEW-PERF " + line(r));
                if (r.p95Ms() > budgetMs(level)) {
                    over.add(level + " p95 " + fmt(r.p95Ms()) + " ms > " + fmt(budgetMs(level)));
                }
                assertTrue(counts.drawCalls() > 0, name + " " + level + ": something was drawn");
            } finally {
                scene.dispose();
            }
        }
        if (!over.isEmpty()) {
            String msg = "VIEW-PERF " + name + " over the advisory budget: " + over;
            System.out.println("WARNING " + msg);
            assertTrue(!strict, msg);
        }
    }

    @Test
    void theWatchScreenViewOfAnEcsMatchBuildsAFrameInBudgetAtEveryTier() {
        runAllTiers("ecs-match", ViewerTickBudgetTest::ecsMatch);
    }

    @Test
    void theTrialSceneViewBuildsAFrameInBudgetAtEveryTier() {
        runAllTiers("trial-scene", ViewerTickBudgetTest::trialScene);
    }

    static String fmt(double v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }

    static String line(Result r) {
        return String.format(Locale.ROOT, "%-11s %-6s median %.3f ms  p95 %.3f ms  max %.3f ms  alloc %d B/frame"
                + "  (sim %.3f ms/frame, not counted)  budget p95 %.1f ms"
                + "\n    heaviest passes: %s", r.scene(),
                r.tier(), r.medianMs(), r.p95Ms(), r.maxMs(), r.bytesPerFrame(), r.simMsPerFrame(),
                budgetMs(r.tier()), r.passes());
    }

    private static void write() throws IOException {
        if (RESULTS.isEmpty()) {
            return;
        }
        StringBuilder out = new StringBuilder();
        out.append("VIEW-PERF viewer CPU cost per frame, headless (NoGl + BatchCounts), ").append(WIDTH).append('x')
                .append(HEIGHT).append(", ").append(FRAMES).append(" frames of 1/60 s after ").append(WARMUP)
                .append(" warm-up; simulation time left out; budget advisory (D30), strict with -D")
                .append(STRICT_PROPERTY).append("=true\n");
        for (Result r : RESULTS) {
            out.append(line(r)).append('\n');
        }
        Path target = Paths.get("target");
        Files.createDirectories(target);
        Files.write(target.resolve("viewer-perf.txt"), out.toString().getBytes(StandardCharsets.UTF_8));
    }
}
