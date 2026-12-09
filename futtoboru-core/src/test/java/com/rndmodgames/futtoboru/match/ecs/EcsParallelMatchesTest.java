package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * FIX-04 (Soak #5): ECS matches played at once on a thread pool (the match day, E-19a) never share state. Short
 * matches so the worlds are built (Ashley's static Family builder) while other matches tick, give their half-time
 * talks (F-16) and start their live tally (F-12b): each result equals the same match played alone.
 */
@Tag("slow")
class EcsParallelMatchesTest {

    private static final int MATCHES = 12;
    private static final int ROUNDS = 15;

    private static EcsMatchResult play(EcsMatchEngine engine, int m) {
        EcsMatchInput in = new EcsMatchInput("p" + m,
                new UniformPitch(m % 2 == 0 ? Surface.DRY : Surface.WET, m % 2 == 0 ? PitchConditions.DRY
                        : PitchConditions.RAIN), 0, 1);
        EcsMatchEngine.Live live = engine.start(in, RandomSource.seeded(1888L).fork("match:p" + m));
        live.autoTalks(Team.HOME, Team.AWAY);
        while (!live.finished()) {
            live.tick();
        }
        return live.result();
    }

    /** A match started (world built, live tally made) and its first ticks played: the world's hash then. */
    private static long opening(EcsMatchEngine engine, int m) {
        EcsMatchInput in = new EcsMatchInput("o" + m, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0, 1);
        EcsMatchEngine.Live live = engine.start(in, RandomSource.seeded(1889L).fork("match:o" + m));
        live.order(m % 2 == 0 ? Team.HOME : Team.AWAY, com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand.Kind.TALK,
                1);
        for (int t = 0; t < OPENING_TICKS; t++) {
            live.tick();
        }
        return live.world().stateHash();
    }

    private static final int OPENING_TICKS = 20;

    /** Many worlds built at once while others give orders and start their tally (the racy part). */
    @Test
    void openingsBuiltAtOnceEqualTheSameOpeningsAlone() throws Exception {
        EcsMatchEngine engine = new EcsMatchEngine();
        int n = 16;
        long[] alone = new long[n];
        for (int m = 0; m < n; m++) {
            alone[m] = opening(engine, m);
        }
        ExecutorService pool = Executors.newFixedThreadPool(MATCHES);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int k = 0; k < MATCHES; k++) {
                futures.add(pool.submit(() -> {
                    for (int r = 0; r < 25; r++) {
                        for (int m = 0; m < n; m++) {
                            assertEquals(alone[m], opening(engine, m), "opening " + m);
                        }
                    }
                    return null;
                }));
            }
            for (Future<?> f : futures) {
                f.get();
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void parallelMatchesEqualTheSameMatchesPlayedAlone() throws Exception {
        EcsMatchEngine engine = new EcsMatchEngine();
        List<EcsMatchResult> alone = new ArrayList<>();
        for (int m = 0; m < MATCHES; m++) {
            alone.add(play(engine, m));
        }
        ExecutorService pool = Executors.newFixedThreadPool(MATCHES);
        try {
            for (int round = 0; round < ROUNDS; round++) {
                List<Future<EcsMatchResult>> futures = new ArrayList<>();
                for (int m = 0; m < MATCHES; m++) {
                    int match = m;
                    futures.add(pool.submit(() -> play(engine, match)));
                }
                for (int m = 0; m < MATCHES; m++) {
                    assertEquals(alone.get(m), futures.get(m).get(), "round " + round + " match " + m);
                }
            }
        } finally {
            pool.shutdownNow();
        }
    }
}
