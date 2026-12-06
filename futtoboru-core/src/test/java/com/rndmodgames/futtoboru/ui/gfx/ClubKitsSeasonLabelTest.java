package com.rndmodgames.futtoboru.ui.gfx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import java.time.Month;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewData;

/**
 * ARG-PLAY-2b: a kit's season label is the career's: England's "1893-94" (July starts a season), unchanged; "1893"
 * all year on an Argentine calendar-year career.
 */
class ClubKitsSeasonLabelTest {

    @AfterEach
    void england() {
        ContractCalendar.useEngland();
    }

    @Test
    void englandKeepsTheJulySeason() {
        assertEquals("1892-93", ClubKits.seasonOf(LocalDate.of(1893, 3, 1)));
        assertEquals("1893-94", ClubKits.seasonOf(LocalDate.of(1893, 9, 1)));
        assertEquals("1899-00", ClubKits.seasonOf(LocalDate.of(1899, 7, 1)));
        assertEquals("1893-94", MatchPreviewData.seasonOf(LocalDate.of(1893, 9, 1)));
        assertNull(ClubKits.seasonOf(null));
    }

    @Test
    void anArgentineCareerLabelsTheCalendarYear() {
        ContractCalendar.useCalendarYear("argentina", Month.APRIL, Month.AUGUST);
        assertEquals("1893", ClubKits.seasonOf(LocalDate.of(1893, 3, 1)));
        assertEquals("1893", ClubKits.seasonOf(LocalDate.of(1893, 9, 1)));
        assertEquals("1893", MatchPreviewData.seasonOf(LocalDate.of(1893, 12, 31)));
    }
}
