package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.engine.report.MatchStats.Row;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;

/**
 * MD-02f: a seeded ECS match gives plausible pass and charge counts, the same on a second run. That the tally leaves
 * the simulation alone is pinned by {@link EcsPlayGoldenTest} (same match, unchanged golden hash). MD-02h: the stats
 * built from the stored log alone equal the live tally's, field by field (a match nobody watched = a watched one).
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
            // ENG-MEN2: completion is the CAL pass's number (B-03 race; harness ~28 %); this floor only catches a broken
            // tally, not a calibration
            assertTrue(pct >= 15 && pct <= 95, "pass % " + pct + " in " + line);
            assertTrue(s.value(Row.FAIR_CHARGES, home) >= 0, line);
            assertTrue(s.value(Row.TACKLES, home) >= 0, line);
        }
        assertTrue(s.value(Row.FAIR_CHARGES, true) + s.value(Row.FAIR_CHARGES, false) > 0, line);
    }

    @Test
    void statsFromTheStoredLogEqualTheLiveTally() {
        for (Surface surface : new Surface[] { Surface.DRY, Surface.MUDDY }) {
            EcsMatchInput input = new EcsMatchInput("m1", new UniformPitch(surface,
                    surface == Surface.DRY ? PitchConditions.DRY : 0.8));
            EcsMatchEngine.Live live = new EcsMatchEngine().start(input, RandomSource.seeded(1888L).fork("match:m1"));
            while (!live.finished()) {
                live.tick();
            }
            MatchStats watched = MatchStats.fromEvents(live.events(), live.tally());
            MatchEventLog stored = MatchEventLog.decode(live.events().encode());
            MatchStats unwatched = MatchStats.fromEvents(stored, null);
            System.out.println("MD-02h " + surface + " " + unwatched.encode() + " passes logged "
                    + stored.count(MatchEventType.PASS) + " charges " + stored.count(MatchEventType.CHARGE));
            for (Row row : Row.values()) {
                for (boolean home : new boolean[] { true, false }) {
                    assertEquals(watched.value(row, home), unwatched.value(row, home),
                            surface + " " + row + (home ? " home" : " away"));
                }
            }
            assertEquals(watched.encode(), live.result().stats(), "the result keeps the same numbers");
            assertTrue(unwatched.value(Row.PASSES, true) > 0);
            // PASS-WHY: the men's passes and long balls add up to the team rows
            com.rndmodgames.futtoboru.engine.report.PlayerMatchStats men =
                    com.rndmodgames.futtoboru.engine.report.PlayerMatchStats.fromEvents(stored);
            for (boolean home : new boolean[] { true, false }) {
                assertEquals(unwatched.value(Row.PASSES, home), men.total(home,
                        com.rndmodgames.futtoboru.engine.report.PlayerMatchStats.Count.PASSES), surface + " passes");
                assertEquals(unwatched.value(Row.LONG_BALLS, home), men.total(home,
                        com.rndmodgames.futtoboru.engine.report.PlayerMatchStats.Count.LONG_BALLS), surface + " long");
            }
        }
    }
}
