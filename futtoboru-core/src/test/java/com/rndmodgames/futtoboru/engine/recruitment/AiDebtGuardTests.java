package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** FIX-AIDEBT: the AI debt guard of {@link AiSigningRateTest} passes honest season ends and catches the three failures */
class AiDebtGuardTests {

    @Test
    void smallSteadyOverdraftsPass() {
        // seed 1 at FIX-AIDEBT: Linfield in debt each year, but not deeper each time
        assertDoesNotThrow(() -> AiSigningRateTest.assertAiDebtBounded(List.of(
                Map.of("Linfield", 26.0, "Notts County", 259.0), Map.of("Linfield", 79.0), Map.of("Linfield", 60.0))));
        // a slide that stays shallow is a small club's ordinary year
        assertDoesNotThrow(() -> AiSigningRateTest.assertAiDebtBounded(List.of(
                Map.of("Witton", 3.0), Map.of("Witton", 79.0), Map.of("Witton", 117.0))));
    }

    @Test
    void tooMuchDebtFails() {
        assertThrows(AssertionError.class, () -> AiSigningRateTest.assertAiDebtBounded(List.of(
                Map.of("Stoke", 700.0))));
        assertThrows(AssertionError.class, () -> AiSigningRateTest.assertAiDebtBounded(List.of(
                Map.of("A", 500.0, "B", 500.0, "C", 500.0, "D", 500.0, "E", 100.0))));
    }

    @Test
    void aClubSlidingIntoDebtFails() {
        assertThrows(AssertionError.class, () -> AiSigningRateTest.assertAiDebtBounded(List.of(
                Map.of("Sheffield Wednesday", 125.0), Map.of("Sheffield Wednesday", 232.0),
                Map.of("Sheffield Wednesday", 268.0))));
    }
}
