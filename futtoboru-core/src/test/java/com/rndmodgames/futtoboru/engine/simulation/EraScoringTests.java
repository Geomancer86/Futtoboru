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
        assertEquals(EraScoring.POSTWAR_ECS_COVER_M, coverEngland);
        assertEquals(EraScoring.POSTWAR_ECS_COVER_M, coverScotland); // no country: the English figure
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
        assertEquals(EraScoring.POSTWAR_ECS_DIVE_REACH_MIN_M, postwar.action.diveReachMinM, 1e-12);
        assertEquals(EraScoring.POSTWAR_ECS_DIVE_REACH_MAX_M, postwar.action.diveReachMaxM, 1e-12);
        assertEquals(EraScoring.POSTWAR_ECS_AWAY_NOISE, postwar.action.awayNoiseGain, 1e-12);
        assertEquals(EraScoring.POSTWAR_ECS_COVER_M, postwar.ai.coverBehindMinM, 1e-12);
    }

    private static MatchFixture at(MatchFixture f, int year) {
        return new MatchFixture(f.matchKey(), f.home(), f.away(), java.time.LocalDateTime.of(year, 10, 1, 15, 0),
                f.weather(), false, f.homeSheet(), f.awaySheet());
    }
}
