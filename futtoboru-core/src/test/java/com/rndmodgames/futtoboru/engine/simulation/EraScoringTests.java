package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

/** CAL65-FIX: the post-war scoring level touches nothing before 1946 and scales both engines after it. */
class EraScoringTests {

    @Test
    void beforeTheWarEveryFactorIsExactlyOne() {
        for (LocalDate d : new LocalDate[] { null, LocalDate.of(1888, 9, 8), LocalDate.of(1939, 9, 2),
                LocalDate.of(1946, 6, 30) }) {
            assertEquals(1.0, EraScoring.goals(d, "england"));
            assertEquals(1.0, EraScoring.goals(d, "scotland"));
            assertTrue(EraScoring.ecsTuning(d, "england").isEmpty());
            assertTrue(EraScoring.ecsTuning(d, "scotland").isEmpty());
        }
    }

    @Test
    void afterTheWarBothEnginesScoreLessAndScotlandMoreThanEngland() {
        LocalDate d = LocalDate.of(1965, 8, 21);
        double england = EraScoring.goals(d, "england");
        double scotland = EraScoring.goals(d, "scotland");
        assertTrue(england < 1 && scotland < 1 && england < scotland, england + " / " + scotland);
        double coverEngland = EraScoring.ecsTuning(d, "england").get("ai.coverBehindMinM");
        double coverScotland = EraScoring.ecsTuning(d, null).get("ai.coverBehindMinM");
        assertEquals(2.8, coverEngland);
        assertEquals(2.8, coverScotland); // no country: the English figure
        assertTrue(EraScoring.ecsTuning(d, "scotland").get("ai.coverBehindMinM") > coverEngland);
        // the tuning paths are real PhysicsParams paths (an unknown path throws)
        new com.rndmodgames.futtoboru.match.ecs.PhysicsParams().withTuning(EraScoring.ecsTuning(d, "scotland"));
    }

    @Test
    void theAdapterLaysThePostWarTuningOverTheClocksCalibration() {
        // CAL65-FIXb: engine/ticks.json sets its own keeper reach and away noise; after 1946 the era's values win,
        // before it the clock's stay
        EcsMatchEngineAdapter adapter = new EcsMatchEngineAdapter();
        MatchFixture f = MatchEngineContractTests.fixture(new MatchWeather(
                com.rndmodgames.futtoboru.match.ecs.Surface.DRY, 0.0));
        TickProfiles ticks = TickProfiles.loadDefault();
        com.rndmodgames.futtoboru.match.ecs.TickProfile unwatched = ticks.unwatched(null); // the clock a match nobody watches runs
        java.util.Map<String, Double> clock = ticks.tuning(unwatched);
        com.rndmodgames.futtoboru.match.ecs.PhysicsParams prewar = adapter.engineFor(at(f, 1938), unwatched).params();
        assertEquals(clock.get("action.diveReachMinM"), prewar.action.diveReachMinM, 1e-12);
        assertEquals(clock.get("action.awayNoiseGain"), prewar.action.awayNoiseGain, 1e-12);
        com.rndmodgames.futtoboru.match.ecs.PhysicsParams postwar = adapter.engineFor(at(f, 1965), unwatched).params();
        assertEquals(0.40, postwar.action.diveReachMinM, 1e-12);
        assertEquals(0.62, postwar.action.diveReachMaxM, 1e-12);
        assertEquals(0.6, postwar.action.awayNoiseGain, 1e-12);
        assertEquals(2.8, postwar.ai.coverBehindMinM, 1e-12);
    }

    @Test
    void theDataRowsReproduceTheOldJavaConstants() {
        // CAL-DATA: era/scoring.json holds what were EraScoring's constants (bit for bit, no re-pin)
        EraScoring.Table t = EraScoring.table();
        for (LocalDate d : new LocalDate[] { LocalDate.of(1888, 9, 8), LocalDate.of(1925, 9, 5) }) {
            for (String c : new String[] { "england", "scotland", "argentina", null }) {
                assertEquals(null, t.at(d, c));
                assertEquals(1.0, EraScoring.goals(d, c));
                assertTrue(EraScoring.ecsTuning(d, c).isEmpty());
            }
        }
        assertEquals(null, t.at(LocalDate.of(1946, 6, 30), "england"));
        LocalDate d = LocalDate.of(1965, 8, 21);
        java.util.Map<String, Double> english = java.util.Map.of("ai.coverBehindMinM", 2.8,
                "action.diveReachMinM", 0.40, "action.diveReachMaxM", 0.62, "action.awayNoiseGain", 0.6);
        for (String c : new String[] { "england", "argentina", null }) {
            EraScoring.Row r = t.at(d, c);
            assertEquals(0.62, r.goals());
            assertEquals(1.21, r.homeAdvantage());
            assertEquals(2.5, r.strengthExponent());
            assertEquals(english, EraScoring.ecsTuning(d, c));
        }
        EraScoring.Row scotland = t.at(d, "scotland");
        assertEquals(0.75, scotland.goals());
        assertEquals(1.21, scotland.homeAdvantage());
        assertEquals(2.5, scotland.strengthExponent());
        assertEquals(java.util.Map.of("ai.coverBehindMinM", 3.5, "action.awayNoiseGain", 0.4),
                EraScoring.ecsTuning(d, "scotland"));
        assertEquals(LocalDate.of(1946, 7, 1), t.at(LocalDate.of(1946, 7, 1), "england").from());
    }

    private static MatchFixture at(MatchFixture f, int year) {
        return new MatchFixture(f.matchKey(), f.home(), f.away(), java.time.LocalDateTime.of(year, 10, 1, 15, 0),
                f.weather(), false, f.homeSheet(), f.awaySheet());
    }
}
