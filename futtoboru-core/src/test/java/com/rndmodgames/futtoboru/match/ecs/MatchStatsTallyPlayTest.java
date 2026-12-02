package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.engine.report.MatchStats.Row;

/**
 * MD-02f: a seeded ECS match gives plausible pass and charge counts, the same on a second run. That the tally leaves
 * the simulation alone is pinned by {@link EcsPlayGoldenTest} (same match, unchanged golden hash).
 */
@Tag("slow")
class MatchStatsTallyPlayTest {

    private static EcsMatchResult play() {
        return new EcsMatchEngine().play(new EcsMatchInput("m1", new UniformPitch(Surface.DRY, PitchConditions.DRY)),
                RandomSource.seeded(1888L).fork("match:m1"));
    }

    @Test
    void seededMatchHasPlausiblePassesTheSameTwice() {
        EcsMatchResult a = play();
        EcsMatchResult b = play();
        assertEquals(a.stats(), b.stats(), "the stats are deterministic");
        assertEquals(a.finalStateHash(), b.finalStateHash());
        MatchStats s = MatchStats.decode(a.stats());
        assertNotNull(s, a.stats());
        String line = a.stats();
        System.out.println("MD-02f stats " + line);
        for (boolean home : new boolean[] { true, false }) {
            int passes = s.value(Row.PASSES, home);
            int found = s.value(Row.PASSES_FOUND, home);
            int pct = s.value(Row.PASS_PERCENT, home);
            assertTrue(passes > 0, line);
            assertTrue(found >= 0 && found <= passes, line);
            assertTrue(pct >= 30 && pct <= 95, "pass % " + pct + " in " + line);
            assertTrue(s.value(Row.FAIR_CHARGES, home) >= 0, line);
            assertTrue(s.value(Row.TACKLES, home) >= 0, line);
        }
        assertTrue(s.value(Row.FAIR_CHARGES, true) + s.value(Row.FAIR_CHARGES, false) > 0, line);
    }
}
