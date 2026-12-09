package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;

/**
 * PACE-2: a match day's results do not depend on how it is computed: one by one on this thread, or on the day pool
 * while the ECS warm-up match ({@link EcsWarmUp}) plays beside it. Prints the cold day's wall and the warm day's
 * (advisory; the wall time of a whole day is {@code engine.MatchDayPaceTest}).
 */
@Tag("slow") // six ECS matches, three times
class MatchDayPaceTests extends BaseTest {

    private static final int CLUBS = 12;

    @Test
    void aDayOnThePoolBesideTheWarmUpEqualsTheSerialDay() throws InterruptedException {
        EngineTestWorld world = new EngineTestWorld(application, CLUBS);
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(1889), new EcsMatchEngineAdapter());
        List<MatchSimulator.Prepared> prepared = new ArrayList<>();
        for (int i = 0; i < CLUBS; i += 2) {
            Match m = world.leagueMatch(world.club(i), world.club(i + 1));
            prepared.add(sim.prepare(m));
        }
        long t0 = System.nanoTime();
        EcsWarmUp.start();
        assertTrue(EcsWarmUp.started());
        List<MatchOutcome> pooled = sim.computeAll(prepared); // cold, beside the warm-up
        long coldMs = (System.nanoTime() - t0) / 1_000_000;
        EcsWarmUp.await();
        List<MatchOutcome> serial = new ArrayList<>();
        for (MatchSimulator.Prepared p : prepared) {
            serial.add(sim.compute(p));
        }
        long t1 = System.nanoTime();
        List<MatchOutcome> again = sim.computeAll(prepared);
        long warmMs = (System.nanoTime() - t1) / 1_000_000;
        assertEquals(keys(serial), keys(pooled), "pool beside the warm-up v one by one");
        assertEquals(keys(serial), keys(again), "pool again v one by one");
        System.out.println("PACE-2 day of " + prepared.size() + " ECS matches: cold " + coldMs + " ms, warm " + warmMs
                + " ms, " + Runtime.getRuntime().availableProcessors() + " processors");
    }

    @Test
    void theWarmUpMatchPlays() {
        EcsWarmUp.playOnce(); // throws if the stub match cannot be built or played
    }

    /** MatchInjury has no equals: outcomes compared with their injuries written out by value. */
    static List<String> keys(List<MatchOutcome> outcomes) {
        List<String> out = new ArrayList<>();
        for (MatchOutcome o : outcomes) {
            out.add(o.toString().replaceAll("MatchInjury@[0-9a-f]+", "I") + " | " + injuries(o.homeInjuries())
                    + " | " + injuries(o.awayInjuries()));
        }
        return out;
    }

    private static String injuries(List<MatchInjury> list) {
        if (list == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder();
        for (MatchInjury i : list) {
            sb.append(i.getPersonId()).append('/').append(i.getKind()).append('/').append(i.getMinute()).append('/')
                    .append(i.getReturnedMinute()).append('/').append(i.getDaysOut()).append('/').append(i.getCall())
                    .append('/').append(i.getInPlay()).append(';');
        }
        return sb.toString();
    }
}
