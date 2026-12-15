package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** FIX-TICKER-GATE: the breakdown shows only when something is taken off the gross gate */
class GateFactsDeductionTest {

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    @Test
    void nothingTakenOffIsOneFigure() {
        assertFalse(GateFacts.hasDeduction(new GateFacts.Facts(d("76"), d("0"), d("0"), d("76"), 0.5)));
    }

    @Test
    void aLevyOrAShareIsTheBreakdown() {
        assertTrue(GateFacts.hasDeduction(new GateFacts.Facts(d("76"), d("4"), d("0"), d("72"), 0.5)));
        assertTrue(GateFacts.hasDeduction(new GateFacts.Facts(d("76"), d("0"), d("-30"), d("46"), 0.5)));
    }
}
