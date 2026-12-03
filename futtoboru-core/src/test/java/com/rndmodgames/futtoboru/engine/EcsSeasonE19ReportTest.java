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

    @Test
    void aSoakTestsFailureStaysOnTop() {
        String first = EcsSeasonE19SoakTests
                .gateReport(List.of("soak (ecs): FIRST FAILING seed 102 FAILED x"), E19, true).get(0);
        assertTrue(first.startsWith("soak (ecs): FIRST FAILING seed 102 FAILED x | E19-SOAK"), first);
    }

    @Test
    void aLocalRerunDoesNotStackTopLines() {
        List<String> once = EcsSeasonE19SoakTests.gateReport(List.of("soak (ecs): all seeds green"), E19, true);
        assertEquals(once, EcsSeasonE19SoakTests.gateReport(once, E19, true));
    }
}
