package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Locale;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * FIX-FOULS65 (MATCHREV-02): a 1965 ECS match gave ~110 fouls a match (the REV-MATCH65 Charity Shield: 26 by minute
 * 22). Seeded matches on the 1965-66 English engine (the era's laws, the clock's calibration and the post-war
 * era/scoring.json row, as {@code EcsMatchEngineAdapter.engineFor} builds it) now give fouls per 90 inside the band; the
 * 1888-89 engine gives the same fouls as before the fix. Band placeholder (D30): no sourced foul count in docs/data;
 * 1960s First Division matches are taken at roughly 20-30 free kicks for fouls a match, widened for four seeds.
 */
@Tag("slow")
class Fouls1965EcsTest {

    /** placeholder (D30): fouls per 90 of the mean over {@link #SEEDS}. */
    private static final double BAND_LO = 15, BAND_HI = 35;
    private static final long[] SEEDS = { 100, 101, 102, 103 };
    /** The 1888-89 fouls of seeds 100 and 101 before FIX-FOULS65 (ecs-0.69): the 1888 laws play bit for bit. */
    private static final int[] FOULS_1888 = { 10, 10 };

    private static EcsMatchEngine engine(LocalDate day, int season) {
        TickProfiles ticks = TickProfiles.loadDefault();
        PhysicsParams p = ticks.apply(new PhysicsParams().withEra(EraProfile.loadDefault().at(day), season),
                ticks.unwatched(null)).withTuning(EraScoring.ecsTuning(day, "england"));
        return new EcsMatchEngine(p);
    }

    private static int fouls(EcsMatchEngine engine, long seed) {
        EcsMatchEngine.Live live = engine.start(new EcsMatchInput("fouls" + seed,
                new UniformPitch(Surface.DRY, PitchConditions.DRY)), RandomSource.seeded(seed).fork("match"));
        while (!live.finished()) {
            live.tick();
        }
        return live.result().fouls();
    }

    @Test
    void a1965MatchGivesFoulsInsideTheBand() {
        EcsMatchEngine engine = engine(LocalDate.of(1965, 8, 14), 1965);
        double sum = 0;
        int[] each = new int[SEEDS.length];
        for (int k = 0; k < SEEDS.length; k++) {
            each[k] = fouls(engine, SEEDS[k]);
            sum += each[k];
        }
        double mean = sum / SEEDS.length;
        System.out.println(String.format(Locale.ROOT, "FIX-FOULS65 1965 fouls per 90: %.1f %s", mean,
                Arrays.toString(each)));
        assertTrue(mean >= BAND_LO && mean <= BAND_HI, "1965 fouls per 90 " + mean + " outside " + BAND_LO + "-"
                + BAND_HI + " " + Arrays.toString(each));
    }

    @Test
    void the1888LawsGiveTheSameFoulsAsBefore() {
        EcsMatchEngine engine = engine(LocalDate.of(1888, 10, 1), 1888);
        int[] each = { fouls(engine, SEEDS[0]), fouls(engine, SEEDS[1]) };
        assertArrayEquals(FOULS_1888, each, "1888-89 fouls " + Arrays.toString(each));
    }
}
