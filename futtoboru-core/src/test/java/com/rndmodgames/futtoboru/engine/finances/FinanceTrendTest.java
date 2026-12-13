package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.finances.FinanceTrend.Move;

/** UXP-08: a figure's movement in a word. */
class FinanceTrendTest {

    private static BigDecimal n(String v) {
        return new BigDecimal(v);
    }

    @Test
    void aRiseASteadyAndAFallAreTold() {
        assertEquals(Move.RISING, FinanceTrend.of(n("120"), n("100")));
        assertEquals(Move.FALLING, FinanceTrend.of(n("80"), n("100")));
        assertEquals(Move.STEADY, FinanceTrend.of(n("102"), n("100")));
        assertEquals(Move.STEADY, FinanceTrend.of(n("0"), n("0")));
    }

    @Test
    void anOverdraftThatShrinksIsRising() {
        assertEquals(Move.RISING, FinanceTrend.of(n("-50"), n("-100")));
    }

    @Test
    void noEarlierReadingIsUnknownAndEveryMoveHasAWord() {
        assertEquals(Move.UNKNOWN, FinanceTrend.of(n("10"), null));
        assertEquals(Move.UNKNOWN, FinanceTrend.of(null, n("10")));
        for (Move m : Move.values()) {
            assertNotEquals("", FinanceTrend.wordKey(m));
        }
    }
}
