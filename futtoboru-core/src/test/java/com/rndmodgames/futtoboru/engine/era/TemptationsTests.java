package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/** ASM-21: the shipped temptation kinds load cleanly in the full data and are dated. */
class TemptationsTests {

    @Test
    void fullDataLoadsTheFileWithoutErrorsAndKindsAreDated() {
        assertEquals("", GameData.loadDefault().getReport().errorsText());
        assertFalse(Temptations.available("xx", LocalDate.of(1890, 1, 1)).isEmpty());
        assertTrue(Temptations.available("xx", LocalDate.of(1965, 8, 1)).size()
                > Temptations.available("xx", LocalDate.of(1890, 1, 1)).size());
    }
}
