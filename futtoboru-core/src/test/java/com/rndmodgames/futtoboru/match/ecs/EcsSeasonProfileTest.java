package com.rndmodgames.futtoboru.match.ecs;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.EntitySystem;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.TickProfiles;

/**
 * ENG-PROF (E-19b, E-06): headless profile of seeded ECS matches, printed as "PROF" lines. Per profile of
 * {@code engine/ticks.json}: ticks per match, the share of each simulation system (driven by hand in priority order, as
 * {@link EcsPerfBenchTest} does), ms per match with the engine's own loop (no timers), thread-allocated bytes per match,
 * and the extrapolation to a 1888-89 league season (12 clubs, 132 games) on one core and on four threads against the
 * 2-minute target. Advisory: never asserts a timing. {@code -Dprof.matches=N} (default 4), {@code -Dprof.seed=S}.
 * Stub sides only (average players, 2-3-5 dribbling), dry pitch.
 */
@Tag("slow")
class EcsSeasonProfileTest {

    private static final int SEASON_GAMES = 132; // 12 clubs x 22
    private static final int THREADS = 4;
    private static final double TARGET_S = 120;

    @Test
    void printsPerSystemShareAndSeasonEstimate() {
        TickProfiles t = TickProfiles.loadDefault();
        profile("watched", t.watched());
        profile("unwatched", t.unwatched(null));
    }

    private static void profile(String name, TickProfile profile) {
        int matches = Integer.getInteger("prof.matches", 4);
        long seed = Long.getLong("prof.seed", 1888L);
        EcsMatchEngine engine = new EcsMatchEngine(TickProfiles.loadDefault().apply(new PhysicsParams(), profile));
        RandomSource game = RandomSource.seeded(seed);
        System.out.println("PROF profile " + name + " " + profile + " seed " + seed + " matches " + matches);

        // timed pass: each system by hand
        double[] total = null;
        String[] names = null;
        long afterNanos = 0;
        long ticks = 0;
        for (int m = -1; m < matches; m++) { // m = -1 warms the JIT
            EcsMatchEngine.Live live = engine.start(
                    new EcsMatchInput("p" + m, new UniformPitch(Surface.DRY, PitchConditions.DRY)),
                    game.fork("match:p" + m));
            List<EntitySystem> systems = new ArrayList<>();
            for (EntitySystem s : live.world().engine().getSystems()) {
                if (s instanceof SimSystem) {
                    systems.add(s);
                }
            }
            systems.sort((a, b) -> Integer.compare(a.priority, b.priority));
            for (EntitySystem s : systems) {
                s.setProcessing(false);
            }
            float dt = (float) live.world().tickSeconds();
            long[] nanos = new long[systems.size()];
            long after = 0;
            long n = live.totalTicks();
            for (long k = 0; k < n; k++) {
                for (int i = 0; i < nanos.length; i++) {
                    long a = System.nanoTime();
                    systems.get(i).update(dt);
                    nanos[i] += System.nanoTime() - a;
                }
                long a = System.nanoTime();
                live.tick();
                after += System.nanoTime() - a;
            }
            if (m < 0) {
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
            afterNanos += after;
            ticks += n;
        }
        double sum = afterNanos;
        for (double d : total) {
            sum += d;
        }
        System.out.printf(Locale.ROOT, "PROF ticks per match %d%n", ticks / matches);
        for (int i = 0; i < total.length; i++) {
            System.out.printf(Locale.ROOT, "PROF %-18s %7.3f us/tick %5.1f %%  %7.1f ms/match%n", names[i],
                    total[i] / 1e3 / ticks, 100 * total[i] / sum, total[i] / 1e6 / matches);
        }
        System.out.printf(Locale.ROOT, "PROF %-18s %7.3f us/tick %5.1f %%  %7.1f ms/match%n", "AfterTick(events)",
                afterNanos / 1e3 / ticks, 100 * afterNanos / sum, afterNanos / 1e6 / matches);

        // untimed pass: the engine's own loop
        com.sun.management.ThreadMXBean mx = (com.sun.management.ThreadMXBean) java.lang.management.ManagementFactory
                .getThreadMXBean();
        long tid = Thread.currentThread().getId();
        double wall = 0;
        long bytes = 0;
        for (int m = 0; m < matches; m++) {
            EcsMatchInput in = new EcsMatchInput("q" + m, new UniformPitch(Surface.DRY, PitchConditions.DRY));
            long b0 = mx.getThreadAllocatedBytes(tid);
            long t0 = System.nanoTime();
            engine.play(in, game.fork("match:q" + m));
            wall += (System.nanoTime() - t0) / 1e9;
            bytes += mx.getThreadAllocatedBytes(tid) - b0;
        }
        double perMatch = wall / matches;
        System.out.printf(Locale.ROOT, "PROF ms per match %.0f  allocated %.1f MB per match%n", perMatch * 1000,
                bytes / (double) matches / 1e6);
        double one = perMatch * SEASON_GAMES;
        double four = Math.ceil(SEASON_GAMES / (double) THREADS) * perMatch;
        System.out.printf(Locale.ROOT,
                "PROF season %d games: %.0f s on 1 core (%.1fx target), %.0f s on %d threads (target %.0f s: %s)%n",
                SEASON_GAMES, one, one / TARGET_S, four, THREADS, TARGET_S, four <= TARGET_S ? "inside" : "over");
    }
}
