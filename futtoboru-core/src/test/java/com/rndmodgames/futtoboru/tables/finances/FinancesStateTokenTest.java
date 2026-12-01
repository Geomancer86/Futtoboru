package com.rndmodgames.futtoboru.tables.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

/** U-20 lane D: the balance and the profit or loss in the summary card are green when not a loss, red when one. */
class FinancesStateTokenTest {

    @Test
    void aLossIsRedAnythingElseGreen() {
        assertEquals("state.negative", FinancesScreenTable.stateToken(new BigDecimal("-104.86")));
        assertEquals("state.positive", FinancesScreenTable.stateToken(BigDecimal.ZERO));
        assertEquals("state.positive", FinancesScreenTable.stateToken(new BigDecimal("190.26")));
        assertEquals("state.positive", FinancesScreenTable.stateToken(null));
    }
}
