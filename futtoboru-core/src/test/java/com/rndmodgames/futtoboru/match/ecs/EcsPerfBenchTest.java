package com.rndmodgames.futtoboru.match.ecs;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.EntitySystem;
import com.rndmodgames.futtoboru.engine.random.RandomSource;

/**
 * Headless benchmark (E-19b): plays stub matches and prints microseconds per tick for each simulation system. Not an
 * assertion test; the goldens pin the results. Systems are driven by hand in priority order (as the engine does) so
 * each can be timed.
 */
@Tag("slow")
class EcsPerfBenchTest {

    @Test
    void printsMicrosecondsPerTickPerSystem() {
        int matches = Integer.getInteger("bench.matches", 3);
        int warm = 1;
        EcsMatchEngine engine = new EcsMatchEngine();
        RandomSource game = RandomSource.seeded(1888L);
        double[] total = null;
        String[] names = null;
        long ticks = 0;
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
            long n = live.totalTicks();
            long t0 = System.nanoTime();
            for (long t = 0; t < n; t++) {
                for (int i = 0; i < nanos.length; i++) {
                    long a = System.nanoTime();
                    systems.get(i).update(dt);
                    nanos[i] += System.nanoTime() - a;
                }
                w.tick();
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
            ticks += n;
            System.out.printf("BENCH match %d wall %.2f s (%.2f us/tick)%n", m, wall / 1e9, wall / 1e3 / n);
        }
        double sum = 0;
        for (int i = 0; i < total.length; i++) {
            System.out.printf("BENCH %-18s %7.3f us/tick%n", names[i], total[i] / 1e3 / ticks);
            sum += total[i];
        }
        System.out.printf("BENCH %-18s %7.3f us/tick%n", "TOTAL(systems)", sum / 1e3 / ticks);
    }
}
