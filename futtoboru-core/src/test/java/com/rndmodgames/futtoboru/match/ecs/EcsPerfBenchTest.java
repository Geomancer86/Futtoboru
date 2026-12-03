package com.rndmodgames.futtoboru.match.ecs;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.EntitySystem;
import com.rndmodgames.futtoboru.engine.random.RandomSource;

/**
 * Headless benchmark (E-19b, E-19c): plays stub matches and prints microseconds per tick for each simulation system
 * plus the after-tick readers (event detector with its stats, live tally), CPU per match on one core, and the wall time
 * of a 1888-89 match day (6 league games) on a pool of 4 threads, as {@code MatchSimulator.computeAll} plays it.
 * Advisory only: it prints against the budget of docs/design/MATCH_ENGINE_ECS.md §6 and never asserts a timing (that
 * would flake on a loaded Jenkins agent); the goldens pin the results. Systems are driven by hand in priority order (as
 * the engine does) so each can be timed. {@code -Dbench.matches=N} sets the timed matches (default 3).
 * E-19d: each test runs once per tick profile of {@code engine/ticks.json} (the watched one and the default unwatched
 * one; {@code -Dbench.profile=watched|unwatched} for one only), each block headed by its profile. Ticks per match
 * differ by profile, so compare the CPU per match, not the microseconds per tick.
 */
@Tag("slow")
class EcsPerfBenchTest {

    /** Budget (§6): CPU per match headless on one core, and a 6-game match day on 4 cores. */
    private static final double BUDGET_MATCH_S = 1.0;
    private static final double BUDGET_DAY_S = 2.0;
    private static final int DAY_GAMES = 6;
    private static final int DAY_THREADS = 4;

    /** The profiles to bench: the data's watched and default unwatched clocks. */
    /** E-19e: the engine a match at {@code profile} runs, with that clock's tuning and AI bands from the data. */
    private static EcsMatchEngine engineFor(TickProfile profile) {
        return new EcsMatchEngine(com.rndmodgames.futtoboru.engine.simulation.TickProfiles.loadDefault()
                .apply(new PhysicsParams(), profile));
    }

    private static List<TickProfile> profiles() {
        com.rndmodgames.futtoboru.engine.simulation.TickProfiles t =
                com.rndmodgames.futtoboru.engine.simulation.TickProfiles.loadDefault();
        String only = System.getProperty("bench.profile", "");
        List<TickProfile> out = new ArrayList<>();
        for (String c : System.getProperty("bench.clocks", "").split(",")) {
            if (!c.isBlank()) {
                out.add(TickProfile.decode(c)); // e.g. -Dbench.clocks=15:4:2,15:4:3 (hz:substeps:every[:thinks])
            }
        }
        if (!out.isEmpty()) {
            return out;
        }
        if (!"unwatched".equals(only)) {
            out.add(t.watched());
        }
        if (!"watched".equals(only) && !out.contains(t.unwatched(null))) { // ENG-30HZ: one clock, benched once
            out.add(t.unwatched(null));
        }
        return out;
    }

    @Test
    void printsMicrosecondsPerTickPerSystem() {
        for (TickProfile p : profiles()) {
            microsecondsPerTick(p);
        }
    }

    @Test
    void printsMatchDayWallTimeOnFourThreads() throws Exception {
        for (TickProfile p : profiles()) {
            matchDay(p);
        }
    }

    private static void microsecondsPerTick(TickProfile profile) {
        int matches = Integer.getInteger("bench.matches", 3);
        int warm = 1;
        EcsMatchEngine engine = engineFor(profile);
        System.out.println("BENCH profile " + profile);
        RandomSource game = RandomSource.seeded(1888L);
        double[] total = null;
        String[] names = null;
        double afterTotal = 0;
        long ticks = 0;
        double wallSum = 0;
        for (int m = 0; m < matches + warm; m++) {
            EcsMatchInput in = new EcsMatchInput("b" + m, new UniformPitch(Surface.DRY, PitchConditions.DRY));
            EcsMatchEngine.Live live = engine.start(in, game.fork("match:b" + m));
            MatchWorld w = live.world();
            List<EntitySystem> systems = new ArrayList<>();
            for (EntitySystem s : w.engine().getSystems()) {
                if (s instanceof SimSystem) {
                    systems.add(s);
                }
            }
            systems.sort((a, b) -> Integer.compare(a.priority, b.priority));
            for (EntitySystem s : systems) {
                s.setProcessing(false);
            }
            float dt = (float) w.tickSeconds();
            long[] nanos = new long[systems.size()];
            long after = 0;
            long n = live.totalTicks();
            long t0 = System.nanoTime();
            for (long t = 0; t < n; t++) {
                for (int i = 0; i < nanos.length; i++) {
                    long a = System.nanoTime();
                    systems.get(i).update(dt);
                    nanos[i] += System.nanoTime() - a;
                }
                // the systems are off, so this is the tick's bookkeeping plus the readers: events, stats, tally
                long a = System.nanoTime();
                live.tick();
                after += System.nanoTime() - a;
            }
            long wall = System.nanoTime() - t0;
            if (m < warm) {
                continue;
            }
            if (total == null) {
                total = new double[nanos.length];
                names = new String[nanos.length];
                for (int i = 0; i < nanos.length; i++) {
                    names[i] = systems.get(i).getClass().getSimpleName();
                }
            }
            for (int i = 0; i < nanos.length; i++) {
                total[i] += nanos[i];
            }
            afterTotal += after;
            ticks += n;
            wallSum += wall / 1e9;
            System.out.printf("BENCH match %d wall %.2f s (%.2f us/tick, timers included)%n", m, wall / 1e9,
                    wall / 1e3 / n);
            com.rndmodgames.futtoboru.match.ecs.ai.DecisionSystem ds = w.engine()
                    .getSystem(com.rndmodgames.futtoboru.match.ecs.ai.DecisionSystem.class);
            if (ds != null) {
                System.out.printf("BENCH match %d GOAP planner runs %d (B-06H S3-06)%n", m, ds.plansMade());
            }
        }
        double sum = 0;
        for (int i = 0; i < total.length; i++) {
            System.out.printf("BENCH %-18s %7.3f us/tick%n", names[i], total[i] / 1e3 / ticks);
            sum += total[i];
        }
        System.out.printf("BENCH %-18s %7.3f us/tick%n", "AfterTick(events)", afterTotal / 1e3 / ticks);
        System.out.printf("BENCH %-18s %7.3f us/tick%n", "TOTAL", (sum + afterTotal) / 1e3 / ticks);

        // CPU per match on one core, untimed systems (the engine's own loop), and the bytes it allocates per tick
        com.sun.management.ThreadMXBean mx = (com.sun.management.ThreadMXBean) java.lang.management.ManagementFactory
                .getThreadMXBean();
        long tid = Thread.currentThread().getId();
        double cpu = 0;
        long bytes = 0;
        long playedTicks = 0;
        for (int m = 0; m < matches; m++) {
            EcsMatchInput in = new EcsMatchInput("c" + m, new UniformPitch(Surface.DRY, PitchConditions.DRY));
            long b0 = mx.getThreadAllocatedBytes(tid);
            long t0 = System.nanoTime();
            EcsMatchResult r = engine.play(in, game.fork("match:c" + m));
            cpu += (System.nanoTime() - t0) / 1e9;
            bytes += mx.getThreadAllocatedBytes(tid) - b0;
            playedTicks += r.ticks();
        }
        cpu /= matches;
        System.out.printf("BENCH allocated %.1f bytes/tick (whole match, set-up and result included)%n",
                (double) bytes / playedTicks);
        System.out.printf("BENCH CPU per match (1 core)  %.3f s  (budget %.1f s: %s)%n", cpu, BUDGET_MATCH_S,
                cpu <= BUDGET_MATCH_S ? "inside" : String.format("over by %.0f %%", (cpu / BUDGET_MATCH_S - 1) * 100));
    }

    private static void matchDay(TickProfile profile) throws Exception {
        EcsMatchEngine engine = engineFor(profile);
        System.out.println("BENCH profile " + profile);
        RandomSource game = RandomSource.seeded(1889L);
        ExecutorService pool = Executors.newFixedThreadPool(DAY_THREADS, r -> {
            Thread t = new Thread(r, "bench-day");
            t.setDaemon(true);
            return t;
        });
        try {
            double best = Double.MAX_VALUE;
            for (int round = 0; round < 3; round++) { // round 0 warms the JIT
                List<Future<EcsMatchResult>> futures = new ArrayList<>();
                long t0 = System.nanoTime();
                for (int g = 0; g < DAY_GAMES; g++) {
                    EcsMatchInput in = new EcsMatchInput("d" + round + "-" + g,
                            new UniformPitch(Surface.DRY, PitchConditions.DRY));
                    RandomSource rng = game.fork("match:d" + round + "-" + g);
                    futures.add(pool.submit(() -> engine.play(in, rng)));
                }
                for (Future<EcsMatchResult> f : futures) {
                    f.get();
                }
                double wall = (System.nanoTime() - t0) / 1e9;
                if (round > 0) {
                    best = Math.min(best, wall);
                    System.out.printf("BENCH match day (%d games, %d threads) wall %.2f s%n", DAY_GAMES,
                            DAY_THREADS, wall);
                }
            }
            System.out.printf("BENCH match day best %.2f s  (budget %.1f s: %s)%n", best, BUDGET_DAY_S,
                    best <= BUDGET_DAY_S ? "inside"
                            : String.format("over by %.0f %%", (best / BUDGET_DAY_S - 1) * 100));
        } finally {
            pool.shutdownNow();
        }
    }
}
