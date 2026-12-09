package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.era.EraRules;

/** DC-06r2 (D80): the instalment day and the trial-match gate year are dated rows of core/era/events.json. */
class MovedEraRulesTests {

    @Test
    void instalmentsComeFromTheRow() {
        assertEquals(LocalDate.of(1946, 1, 1), EraRules.eventDate("fee-1946-instalments"));
        BigDecimal big = new BigDecimal("30000");
        assertEquals(1, CrossBorderFees.parts(CrossBorderFees.USD, big, LocalDate.of(1945, 12, 31)));
        assertEquals(2, CrossBorderFees.parts(CrossBorderFees.USD, big, LocalDate.of(1946, 1, 1)));
        assertEquals(1, CrossBorderFees.parts(CrossBorderFees.USD, new BigDecimal("100"), LocalDate.of(1950, 1, 1)));
    }

    @Test
    void trialGateComesFromTheRow() {
        assertEquals(LocalDate.of(1889, 1, 1), EraRules.eventDate("trial-1889-gate"));
        assertFalse(TrialMatches.hasGate(1888));
        assertTrue(TrialMatches.hasGate(1889));
        assertTrue(TrialMatches.hasGate(1965));
    }
}
