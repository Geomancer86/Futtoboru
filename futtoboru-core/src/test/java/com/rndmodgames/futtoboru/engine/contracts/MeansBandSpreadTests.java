package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ContractBand;

/** BIG67-03: a means cap scales a band, it never flattens it (every re-engaged man asked the same 45,689.25). */
class MeansBandSpreadTests {

    private static ContractBand wide() {
        return ContractBand.defaults().get(0);
    }

    @Test
    void aCapBelowTheBandsMinimumKeepsAStarAboveAReserve() {
        ContractBand wide = wide();
        BigDecimal cap = ContractBand.ofShillings(Math.max(2, ContractBand.shillings(wide.getSeasonWageMin()) / 2));
        ContractBand flat = wide.cappedAt(cap);
        assertEquals(flat.getSeasonWageMin(), flat.getSeasonWageMax(), "the old cap made one number of the band");
        ContractBand scaled = wide.scaledTo(cap, ContractBand.ofShillings(1));
        assertEquals(cap, scaled.getSeasonWageMax(), "the top is the cap");
        assertTrue(scaled.getSeasonWageMin().compareTo(scaled.getSeasonWageMax()) < 0, "a spread is left");
        assertTrue(scaled.getSummerWageMin().compareTo(scaled.getSummerWageMax()) <= 0);
    }

    @Test
    void aCapAtOrAboveTheTopChangesNothing() {
        ContractBand wide = wide();
        assertSame(wide, wide.scaledTo(wide.getSeasonWageMax(), null));
    }

    @Test
    void theFloorHoldsTheLeastWage() {
        ContractBand wide = wide();
        BigDecimal floor = ContractBand.ofShillings(ContractBand.shillings(wide.getSeasonWageMax()) / 2);
        ContractBand scaled = wide.scaledTo(ContractBand.ofShillings(ContractBand.shillings(floor) + 2), floor);
        assertTrue(scaled.getSeasonWageMin().compareTo(floor) >= 0);
        assertTrue(scaled.getSeasonWageMin().compareTo(scaled.getSeasonWageMax()) <= 0);
    }
}
