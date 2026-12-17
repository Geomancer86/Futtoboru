package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * CAL65-FIX, CAL-DATA, CAL-65d/e: the post-war scoring level touches nothing before 1946 and scales both engines after
 * it, from the dated rows of era/scoring.json laid general, then country, then competition.
 */
class EraScoringTests {

    @Test
    void beforeTheWarEveryFactorIsExactlyOne() {
        EraScoring.Table t = EraScoring.table();
        for (LocalDate d : new LocalDate[] { null, LocalDate.of(1888, 9, 8), LocalDate.of(1925, 9, 5),
                LocalDate.of(1939, 9, 2), LocalDate.of(1946, 6, 30) }) {
            for (String c : new String[] { "england", "scotland", "argentina", null }) {
                for (String comp : new String[] { null, "football-league", "scottish-league" }) {
                    assertNull(t.at(d, c, comp));
                    assertEquals(1.0, EraScoring.goals(d, c, comp));
                    assertTrue(EraScoring.ecsTuning(d, c, comp).isEmpty());
                }
            }
        }
    }

    @Test
    void afterTheWarBothEnginesScoreLessAndScotlandMoreThanEngland() {
        LocalDate d = LocalDate.of(1965, 8, 21);
        double england = EraScoring.goals(d, "england");
        double scotland = EraScoring.goals(d, "scotland");
        assertTrue(england < 1 && scotland < 1 && england < scotland, england + " / " + scotland);
        double coverEngland = EraScoring.ecsTuning(d, "england").get("ai.coverBehindMinM");
        assertEquals(coverEngland, EraScoring.ecsTuning(d, null).get("ai.coverBehindMinM")); // no country: the default
        assertTrue(EraScoring.ecsTuning(d, "scotland").get("ai.coverBehindMinM") > coverEngland);
        // every row's tuning paths are real PhysicsParams paths (an unknown path throws), and none holds before 1946
        for (EraScoring.Row r : EraScoring.table().rows()) {
            new com.rndmodgames.futtoboru.match.ecs.PhysicsParams().withTuning(r.ecs());
            assertTrue(!r.from().isBefore(LocalDate.of(1946, 7, 1)), r.id());
        }
    }

    @Test
    void theRowsLayGeneralThenCountryThenCompetitionAndNothingHoldsBeforeTheirDay() {
        EraScoring.Table rows = EraScoring.parse(List.of("{\"rows\": ["
                + "{\"id\": \"g\", \"from\": \"1946-07-01\", \"goals\": 0.6, \"homeAdvantage\": 1.2, \"drawPull\": 0.0,"
                + " \"ecs\": {\"a.x\": 1.0, \"a.y\": 2.0}},"
                + "{\"id\": \"l\", \"from\": \"1960-07-01\", \"competition\": \"testland-league\", \"drawPull\": 0.3,"
                + " \"ecs\": {\"a.y\": 5.0}},"
                + "{\"id\": \"c\", \"from\": \"1946-07-01\", \"country\": \"testland\", \"goals\": 0.5,"
                + " \"ecs\": {\"a.x\": 3.0, \"a.y\": 4.0}}]}"));
        assertEquals(3, rows.rows().size());
        EraScoring.Row general = rows.at(LocalDate.of(1965, 1, 1), "elsewhere", null);
        assertEquals(0.6, general.goals());
        assertEquals(1.2, general.homeAdvantage());
        assertTrue(Double.isNaN(general.strengthExponent())); // not set: the engine's own
        assertEquals(Map.of("a.x", 1.0, "a.y", 2.0), general.ecs());
        EraScoring.Row league = rows.at(LocalDate.of(1965, 1, 1), "testland", "testland-league");
        assertEquals(0.5, league.goals());
        assertEquals(1.2, league.homeAdvantage());
        assertEquals(0.3, league.drawPull());
        assertEquals("l", league.id());
        assertEquals(Map.of("a.x", 3.0, "a.y", 5.0), league.ecs());
        assertEquals(0.0, rows.at(LocalDate.of(1955, 1, 1), "testland", "testland-league").drawPull());
        assertNull(rows.at(LocalDate.of(1939, 9, 2), "testland", "testland-league"));
        // a later file's row of one id replaces the earlier in place; two rows of one scope on one day are refused
        EraScoring.Table modded = EraScoring.parse(List.of("{\"rows\": [{\"id\": \"g\", \"from\": \"1946-07-01\","
                + " \"goals\": 0.6}]}", "{\"rows\": [{\"id\": \"g\", \"from\": \"1946-07-01\", \"goals\": 0.9}]}"));
        assertEquals(0.9, modded.at(LocalDate.of(1965, 1, 1), null).goals());
        assertThrows(IllegalArgumentException.class, () -> EraScoring.parse(List.of("{\"rows\": ["
                + "{\"id\": \"a\", \"from\": \"1946-07-01\", \"competition\": \"x\", \"goals\": 0.6},"
                + "{\"id\": \"b\", \"from\": \"1946-07-01\", \"competition\": \"x\", \"goals\": 0.7}]}")));
        assertThrows(IllegalArgumentException.class, () -> EraScoring.parse(List.of(
                "{\"rows\": [{\"id\": \"a\", \"from\": \"1946-07-01\", \"drawPull\": 0.9}]}")));
        assertThrows(IllegalArgumentException.class, () -> EraScoring.parse(List.of(
                "{\"rows\": [{\"id\": \"a\", \"from\": \"1946-07-01\"}]}")));
    }

    @Test
    void theShippedRowsKeepCal65dsInstantNumbersAndTheEcsTuning() {
        // CAL-65d's instant table moved into era/scoring.json unchanged; CAL-DATA's ECS rows unchanged where not tuned
        EraScoring.Table t = EraScoring.table();
        LocalDate d = LocalDate.of(1965, 8, 21);
        EraScoring.Row england = t.at(d, "england", null);
        assertEquals(0.62, england.goals());
        assertEquals(1.21, england.homeAdvantage());
        assertEquals(2.5, england.strengthExponent());
        assertEquals(0.0, england.drawPull());
        // FIX-FOULS65: the post-war cover man holds behind the first defender, chargers hold off a man's back sooner;
        // CAL-DRIFT (ecs-0.75): post-war keepers 0.40/0.62 and 0.22/0.45 to 0.15/0.35 (AI sheets back in the bands);
        // CAL-DRAWS (ecs-0.76): away noise 0.6 to 0.7 (home wins 49-50 % to ~53 %, real 53.5);
        // FIX-CAL88 (ecs-0.82): closing down holds back in the own third from 1946 only
        assertEquals(Map.of("ai.coverBehindMinM", 2.8, "ai.coverHoldsBehindMate", 1.0, "ai.closingHoldsBack", 1.0, "ai.chargeBehindCos", 0.4,
                "action.diveReachMinM", 0.15, "action.diveReachMaxM", 0.35, "action.awayNoiseGain", 0.7),
                england.ecs());
        EraScoring.Row second = t.at(d, "england", "football-league-second");
        assertEquals(0.645, second.goals());
        assertEquals(1.34, second.homeAdvantage());
        assertEquals(1.6, second.strengthExponent());
        assertEquals(0.5, second.drawPull());
        EraScoring.Row scotland = t.at(d, "scotland", null);
        assertEquals(0.75, scotland.goals());
        assertEquals(Map.of("ai.coverBehindMinM", 3.5, "ai.coverHoldsBehindMate", 1.0, "ai.closingHoldsBack", 1.0, "ai.chargeBehindCos", 0.4,
                "action.diveReachMinM", 0.15, "action.diveReachMaxM", 0.35, "action.awayNoiseGain", 0.4),
                scotland.ecs());
        EraScoring.Row argentina = t.at(d, "argentina", "argentine-primera-division");
        assertEquals(0.46, argentina.goals());
        assertEquals(0.42, argentina.drawPull());
        assertEquals(LocalDate.of(1946, 7, 1), t.at(LocalDate.of(1946, 7, 1), "england").from());
    }

    /** CAL-ENG66-75: the League's goals fall in 1966 and again in 1968; 1965-66, Scotland and Argentina stay put. */
    @Test
    void englandScoresLessFrom1966AndAgainFrom1968() {
        EraScoring.Table t = EraScoring.table();
        for (String league : new String[] { null, "football-league", "football-league-second", "football-league-third",
                "football-league-fourth" }) {
            EraScoring.Row before = t.at(LocalDate.of(1966, 6, 30), "england", league);
            EraScoring.Row first = t.at(LocalDate.of(1967, 8, 19), "england", league);
            EraScoring.Row second = t.at(LocalDate.of(1970, 8, 15), "england", league);
            assertTrue(before.goals() > first.goals() && first.goals() > second.goals(), league);
            assertTrue(before.ecs().get("action.diveReachMaxM") < first.ecs().get("action.diveReachMaxM")
                    && first.ecs().get("action.diveReachMaxM") < second.ecs().get("action.diveReachMaxM"), league);
            assertEquals(before.homeAdvantage(), second.homeAdvantage(), league);
        }
        for (String[] other : new String[][] { { "scotland", "scottish-league" },
                { "argentina", "argentine-primera-division" } }) {
            assertEquals(t.at(LocalDate.of(1965, 8, 21), other[0], other[1]),
                    t.at(LocalDate.of(1970, 8, 15), other[0], other[1]), other[0]);
        }
    }

    @Test
    void theAdapterLaysThePostWarTuningOverTheClocksCalibration() {
        // CAL65-FIXb: engine/ticks.json sets its own keeper reach and away noise; after 1946 the era's values win,
        // before it the clock's stay
        EcsMatchEngineAdapter adapter = new EcsMatchEngineAdapter();
        MatchFixture f = MatchEngineContractTests.fixture(new MatchWeather(
                com.rndmodgames.futtoboru.match.ecs.Surface.DRY, 0.0));
        TickProfiles ticks = TickProfiles.loadDefault();
        com.rndmodgames.futtoboru.match.ecs.TickProfile unwatched = ticks.unwatched(null);
        Map<String, Double> clock = ticks.tuning(unwatched);
        com.rndmodgames.futtoboru.match.ecs.PhysicsParams prewar = adapter.engineFor(at(f, 1938), unwatched).params();
        assertEquals(clock.get("action.diveReachMinM"), prewar.action.diveReachMinM, 1e-12);
        assertEquals(clock.get("action.awayNoiseGain"), prewar.action.awayNoiseGain, 1e-12);
        MatchFixture f65 = at(f, 1965);
        com.rndmodgames.futtoboru.match.ecs.PhysicsParams postwar = adapter.engineFor(f65, unwatched).params();
        Map<String, Double> era = EraScoring.ecsTuning(f65.kickOff().toLocalDate(),
                com.rndmodgames.futtoboru.engine.era.EraRules.countryOf(f65.home()), f65.competition());
        assertEquals(era.get("action.diveReachMinM"), postwar.action.diveReachMinM, 1e-12);
        assertEquals(era.get("action.diveReachMaxM"), postwar.action.diveReachMaxM, 1e-12);
        assertEquals(era.get("action.awayNoiseGain"), postwar.action.awayNoiseGain, 1e-12);
        assertEquals(era.get("ai.coverBehindMinM"), postwar.ai.coverBehindMinM, 1e-12);
    }

    private static MatchFixture at(MatchFixture f, int year) {
        return new MatchFixture(f.matchKey(), f.home(), f.away(), java.time.LocalDateTime.of(year, 10, 1, 15, 0),
                f.weather(), false, f.homeSheet(), f.awaySheet());
    }
}
