package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** ENGREV-21b: the board's cup aims come from dated, per-country rows; the 1888 scale is unchanged. */
class AimsRulesTests {

    @Test
    void the1888ScaleIsUnchanged() {
        assertEquals(1, AimsRules.cupTies("leading", "england", 1888));
        assertEquals(0, AimsRules.cupTies("middling", "england", 1888));
        assertEquals(0, AimsRules.cupTies("small", "england", 1888));
    }

    @Test
    void a1965LeadingClubAimsForTheLaterRounds() {
        assertEquals(3, AimsRules.cupTies("leading", "england", 1965));
        assertEquals(2, AimsRules.cupTies("middling", "england", 1965));
        assertEquals(1, AimsRules.cupTies("small", "england", 1965));
    }

    @Test
    void aCountryWithNoRowsOfItsOwnKeepsTheGeneralScale() {
        assertEquals(1, AimsRules.cupTies("leading", "nowhere", 1965));
    }
}
