package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;

/** CONT-12: the ECS adapter's era read takes the competition's own rule: no substitute in a 1965-66 European tie. */
class EcsCompetitionRulesTests {

    @Test
    void theEngineReadsTheCompetitionsRule() {
        LocalDate day = LocalDate.of(1965, 10, 20);
        assertFalse(RulesProfile.fromEra(EcsMatchEngineAdapter.scopedEra(day, "european-cup"), 1965)
                .substitutesAllowed(), "European Cup");
        assertFalse(RulesProfile.fromEra(EcsMatchEngineAdapter.scopedEra(day, "cup-winners-cup"), 1965)
                .substitutesAllowed(), "Cup Winners' Cup");
        assertTrue(RulesProfile.fromEra(EcsMatchEngineAdapter.scopedEra(day, "football-league"), 1965)
                .substitutesAllowed(), "the League keeps its injury substitute");
    }
}
