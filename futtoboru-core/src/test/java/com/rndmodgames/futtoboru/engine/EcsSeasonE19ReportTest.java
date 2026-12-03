package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** E19-SOAK: the first line of soak-report-ecs.txt that GATE-36 (tools/dev/ecs_gate.py) reads. */
class EcsSeasonE19ReportTest {

    static final List<String> E19 = List.of("E19-SOAK seed=1888 mode=full result=PASS");

    @Test
    void greenOnlyWhenBothSoaksPass() {
        List<String> out = EcsSeasonE19SoakTests.gateReport(List.of("soak (ecs): all seeds green", "seed 101 ok"), E19,
                true);
        assertEquals("soak (ecs): all seeds green | E19-SOAK seed=1888 mode=full result=PASS", out.get(0));
        assertEquals(List.of("soak (ecs): all seeds green", "seed 101 ok"), out.subList(1, 3));
    }

    @Test
    void anE19FailureIsFirstFailing() {
        String first = EcsSeasonE19SoakTests.gateReport(List.of(), E19, false).get(0);
        assertTrue(first.startsWith("soak (ecs): FIRST FAILING E19-SOAK | E19-SOAK"), first);
        assertFalse(first.contains("all seeds green"), first);
    }

    /** ECS-SOAK2: two seeds by default; the first line covers both and names the first failing one. */
    @Test
    void theFirstLineCoversEverySeedAndNamesTheFirstFailing() {
        assertEquals("1888,1889", EcsSeasonE19SoakTests.DEFAULT_SEEDS);
        List<String> two = List.of("E19-SOAK seed=1888 mode=full result=PASS", "E19-SOAK seed=1889 mode=full result=FAIL");
        String red = EcsSeasonE19SoakTests.gateReport(List.of(), two, false).get(0);
        assertEquals("soak (ecs): FIRST FAILING E19-SOAK seed=1889 | E19-SOAK seed=1888 mode=full result=PASS"
                + " | E19-SOAK seed=1889 mode=full result=FAIL", red);
        String green = EcsSeasonE19SoakTests.gateReport(List.of(), List.of(two.get(0), two.get(0)), true).get(0);
        assertTrue(green.startsWith("soak (ecs): all seeds green | E19-SOAK seed=1888 "), green);
        assertEquals(2, green.split(" \\| E19-SOAK ").length - 1, green);
    }

    @Test
    void aSoakTestsFailureStaysOnTop() {
        String first = EcsSeasonE19SoakTests
                .gateReport(List.of("soak (ecs): FIRST FAILING seed 102 FAILED x"), E19, true).get(0);
        assertTrue(first.startsWith("soak (ecs): FIRST FAILING seed 102 FAILED x | E19-SOAK"), first);
    }

    /** DAY-PERF: the budget reads wall ms per match; CPU (inflated by the day pool's hyper-threads) is info only. */
    @Test
    void theBudgetReadsTheWallFigureNotTheCpu() {
        EcsSeasonE19SoakTests.Summary s = new EcsSeasonE19SoakTests.Summary();
        s.matches = 100;
        s.matchDays = 25;
        s.matchDaysWallMs = 30_000; // 1200 ms per match day
        s.wallMs = 40_000; // 400 ms per match
        s.cpuMs = 340_000; // 3400 ms per match on 31 threads
        s.processors = 32;
        String line = s.line(1888, 190);
        assertTrue(line.contains(" wall_ms_per_match=400 wall_ms_per_match_day=1200 budget_ms=1000"
                + " budget_basis=wall budget=OK "), line);
        assertTrue(line.contains(" cpu_info_ms_per_match=3400 "), line);
        assertTrue(line.contains(" pool_threads=31 processors=32 "), line);
        s.check(190, false);
        assertTrue(s.advisories.isEmpty(), "no budget advisory: " + s.advisories);

        s.wallMs = 150_000; // 1500 ms per match
        assertTrue(s.line(1888, 190).contains(" budget=OVER "));
        String report = EcsSeasonE19SoakTests.gateReport(List.of(), List.of(s.line(1888, 190)), true).get(0);
        assertTrue(report.startsWith("soak (ecs): all seeds green | E19-SOAK seed=1888 "), report);
    }

    @Test
    void aLocalRerunDoesNotStackTopLines() {
        List<String> once = EcsSeasonE19SoakTests.gateReport(List.of("soak (ecs): all seeds green"), E19, true);
        assertEquals(once, EcsSeasonE19SoakTests.gateReport(once, E19, true));
    }
}
