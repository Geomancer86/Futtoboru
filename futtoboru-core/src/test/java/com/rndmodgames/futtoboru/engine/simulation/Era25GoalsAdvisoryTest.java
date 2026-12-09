package com.rndmodgames.futtoboru.engine.simulation;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchResult;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * ERA-25 advisory (not a gate; no calibration contract exists after 1893): the 1925 offside law should raise scoring as
 * it did (First Division 1924-25 about 2.6 goals a game, 1925-26 about 3.7; Offside (association football), Wikipedia).
 * The same two average 2-3-5 sides play the same seeds on a League day of 1924-25 and of 1926-27 (the era of the day
 * sets the Laws; only the offside law differs between the two days) and the goals and offsides a game are printed.
 */
@Tag("slow")
class Era25GoalsAdvisoryTest {

    private static final int MATCHES = 48;
    private static final int HALF = 45;

    private static double[] sample(LocalDate day, int season) throws Exception {
        TickProfiles data = TickProfiles.loadDefault();
        PhysicsParams era = new PhysicsParams().withEra(EraProfile.loadDefault().at(day), season);
        EcsMatchEngine engine = new EcsMatchEngine(data.apply(era, data.unwatched(null)));
        ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, Runtime.getRuntime().availableProcessors() - 1));
        try {
            List<Future<EcsMatchResult>> futures = new java.util.ArrayList<>();
            for (int s = 0; s < MATCHES; s++) {
                String key = "era25-goals-" + s;
                long seed = 1925L * 1000 + s;
                futures.add(pool.submit(() -> {
                    EcsMatchInput in = new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0,
                            HALF,
                            new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE),
                                    EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION)),
                            new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE),
                                    EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION)));
                    EcsMatchEngine.Live live = engine.start(in, RandomSource.seeded(seed).fork("match:" + key));
                    while (!live.finished()) {
                        live.tick();
                    }
                    return live.result();
                }));
            }
            double goals = 0;
            double offsides = 0;
            for (Future<EcsMatchResult> f : futures) {
                EcsMatchResult r = f.get();
                goals += r.homeGoals() + r.awayGoals();
                offsides += r.offsides();
            }
            return new double[] { goals / MATCHES, offsides / MATCHES };
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void moreGoalsAfterTheOffsideLawOf1925() throws Exception {
        double[] before = sample(LocalDate.of(1924, 10, 4), 1924);
        double[] after = sample(LocalDate.of(1926, 10, 2), 1926);
        String line = String.format(Locale.ROOT,
                "ERA-25 advisory (%d ECS matches each, average 2-3-5 sides): 1924-25 %.2f goals, %.2f offsides a game;"
                        + " 1926-27 %.2f goals, %.2f offsides a game (real First Division about 2.6 -> 3.7): %s",
                MATCHES, before[0], before[1], after[0], after[1], after[0] > before[0] ? "more goals, as after 1925"
                        : "NOT more goals (advisory)");
        System.out.println(line);
    }
}
