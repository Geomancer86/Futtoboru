package com.rndmodgames.futtoboru.tables.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.Test;

/** POL-28: where the "today" line goes among a month's fixture rows. */
class FixturesMarksTests {

    private static final YearMonth MARCH = YearMonth.of(1907, 3);

    private static LocalDate d(int day) {
        return LocalDate.of(1907, 3, day);
    }

    @Test
    void theLineGoesBetweenThePlayedAndTheUnplayedRows() {
        List<LocalDate> dates = List.of(d(2), d(9), d(16), d(23));
        assertEquals(2, MonthView.todayIndex(dates, List.of(true, true, false, false), d(12), MARCH));
    }

    @Test
    void aMatchPlayedTodayStaysAboveTheLine() {
        List<LocalDate> dates = List.of(d(2), d(9), d(16));
        assertEquals(2, MonthView.todayIndex(dates, List.of(true, true, false), d(9), MARCH));
    }

    @Test
    void aMatchStillToPlayTodayIsBelowTheLine() {
        List<LocalDate> dates = List.of(d(2), d(9), d(16));
        assertEquals(1, MonthView.todayIndex(dates, List.of(true, false, false), d(9), MARCH));
    }

    @Test
    void everyRowPlayedPutsTheLineLast() {
        assertEquals(2, MonthView.todayIndex(List.of(d(2), d(9)), List.of(true, true), d(20), MARCH));
    }

    @Test
    void aMonthThatDoesNotHoldTodayHasNoLine() {
        assertEquals(-1, MonthView.todayIndex(List.of(d(2)), List.of(true), LocalDate.of(1907, 4, 3), MARCH));
        assertEquals(-1, MonthView.todayIndex(List.of(d(2)), List.of(true), null, MARCH));
    }
}
