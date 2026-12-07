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
}
