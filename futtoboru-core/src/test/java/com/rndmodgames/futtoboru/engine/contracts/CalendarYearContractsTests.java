package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * ARG-PLAY-1 (D43): engagements on the calendar year (Argentina 1893) end on 31 December and start again on
 * 1 January; the retained list opens on 17 December; the close season is the months outside the league. England's
 * year (the default, and after {@link ContractCalendar#useEngland()}) is unchanged.
 */
class CalendarYearContractsTests {

    @AfterEach
    void england() {
        ContractCalendar.useEngland();
    }

    @Test
    void englandIsTheDefaultAndUnchanged() {
        assertFalse(ContractCalendar.isCalendarYear());
        assertEquals(LocalDateTime.of(1894, 4, 30, 23, 59, 59), ContractCalendar.seasonEnd(1893));
        assertEquals(LocalDateTime.of(1894, 5, 1, 0, 0), ContractCalendar.nextSeasonStart(1893));
        assertEquals(LocalDate.of(1894, 4, 16), ContractCalendar.retainedListOpens(1893));
        assertEquals(1892, ContractCalendar.seasonOf(LocalDate.of(1893, 4, 30)));
        assertEquals(1893, ContractCalendar.seasonOf(LocalDate.of(1893, 5, 1)));
        assertTrue(ContractCalendar.isCloseSeason(LocalDate.of(1893, 6, 1)));
        assertFalse(ContractCalendar.isCloseSeason(LocalDate.of(1893, 10, 1)));
        assertEquals("1893-94", ContractCalendar.seasonName(1893));
    }

    @Test
    void aCalendarYearSeasonEndsOn31December() {
        ContractCalendar.useCalendarYear(Month.APRIL, Month.AUGUST);
        assertTrue(ContractCalendar.isCalendarYear());
        assertEquals(LocalDateTime.of(1893, 12, 31, 23, 59, 59), ContractCalendar.seasonEnd(1893));
        assertEquals(LocalDateTime.of(1894, 1, 1, 0, 0), ContractCalendar.nextSeasonStart(1893));
        assertEquals(LocalDate.of(1893, 12, 17), ContractCalendar.retainedListOpens(1893));
        assertEquals("1893", ContractCalendar.seasonName(1893));
    }

    @Test
    void theSeasonIsTheYear() {
        ContractCalendar.useCalendarYear(Month.APRIL, Month.AUGUST);
        assertEquals(1893, ContractCalendar.seasonOf(LocalDate.of(1893, 1, 1)));
        assertEquals(1893, ContractCalendar.seasonOf(LocalDate.of(1893, 5, 1)), "no 1 May rollover");
        assertEquals(1893, ContractCalendar.seasonOf(LocalDate.of(1893, 12, 31)));
        assertEquals(1894, ContractCalendar.seasonOf(LocalDate.of(1894, 1, 1)));
    }

    @Test
    void theCloseSeasonIsOutsideTheLeague() {
        ContractCalendar.useCalendarYear(Month.APRIL, Month.AUGUST);
        assertFalse(ContractCalendar.isCloseSeason(LocalDate.of(1893, 4, 23)), "league opens in April");
        assertFalse(ContractCalendar.isCloseSeason(LocalDate.of(1893, 6, 15)), "English summer = Argentine league");
        assertFalse(ContractCalendar.isCloseSeason(LocalDate.of(1893, 8, 20)));
        assertTrue(ContractCalendar.isCloseSeason(LocalDate.of(1893, 9, 1)));
        assertTrue(ContractCalendar.isCloseSeason(LocalDate.of(1893, 12, 25)));
        assertTrue(ContractCalendar.isCloseSeason(LocalDate.of(1894, 2, 1)));
    }

    @Test
    void aLeagueAcrossNewYearWraps() {
        ContractCalendar.useCalendarYear(Month.OCTOBER, Month.MARCH);
        assertFalse(ContractCalendar.isCloseSeason(LocalDate.of(1893, 1, 10)));
        assertFalse(ContractCalendar.isCloseSeason(LocalDate.of(1893, 11, 10)));
        assertTrue(ContractCalendar.isCloseSeason(LocalDate.of(1893, 6, 10)));
    }
}
