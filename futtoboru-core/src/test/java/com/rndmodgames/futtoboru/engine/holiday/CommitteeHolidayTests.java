package com.rndmodgames.futtoboru.engine.holiday;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.holiday.CommitteeHoliday.Until;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;

/** S2-HOLIDAY: the days the dialog's choices mean, and the picked day's bounds. */
class CommitteeHolidayTests {

    @Test
    void theEndOfTheSeasonIsTheNextFirstOfMay() {
        assertEquals(LocalDate.of(1889, 5, 1), CommitteeHoliday.dateFor(LocalDate.of(1888, 10, 20), Until.SEASON_END, null));
        // on the rollover day itself (or after it) the next season's
        assertEquals(LocalDate.of(1890, 5, 1), CommitteeHoliday.dateFor(LocalDate.of(1889, 5, 1), Until.SEASON_END, null));
        assertEquals(LocalDate.of(1890, 5, 1), CommitteeHoliday.dateFor(LocalDate.of(1889, 6, 1), Until.SEASON_END, null));
        // ROLL-FLOW: in April (the calendar's season has turned, the rollover has not) the coming 1 May, not a year on
        assertEquals(LocalDate.of(1889, 5, 1), CommitteeHoliday.dateFor(LocalDate.of(1889, 4, 1), Until.SEASON_END, null));
        assertEquals(LocalDate.of(1889, 5, 1), CommitteeHoliday.dateFor(LocalDate.of(1889, 4, 30), Until.SEASON_END, null));
        assertEquals(LocalDate.of(1889, 5, 1), CommitteeHoliday.dateFor(LocalDate.of(1889, 3, 31), Until.SEASON_END, null));
    }

    @Test
    void theLeagueOpeningIsTheNextSeasonsFirstLeagueSaturday() {
        LocalDate autumn = CommitteeHoliday.dateFor(LocalDate.of(1888, 10, 20), Until.LEAGUE_OPENING, null);
        assertEquals(SeasonCalendar.forSeason(1889).leagueOpening(), autumn);
        assertEquals(DayOfWeek.SATURDAY, autumn.getDayOfWeek());
        assertEquals(1889, autumn.getYear());
        assertEquals(9, autumn.getMonthValue());
        // in the close season the coming opening, not the one after
        assertEquals(autumn, CommitteeHoliday.dateFor(LocalDate.of(1889, 6, 1), Until.LEAGUE_OPENING, null));
        // on the opening day itself the next one
        assertEquals(SeasonCalendar.forSeason(1890).leagueOpening(),
                CommitteeHoliday.dateFor(autumn, Until.LEAGUE_OPENING, null));
    }

    @Test
    void aPickedDayIsKeptAndMustBeAheadAndWithinTheGuard() {
        LocalDate today = LocalDate.of(1888, 10, 20);
        LocalDate picked = LocalDate.of(1889, 1, 5);
        assertEquals(picked, CommitteeHoliday.dateFor(today, Until.DATE, picked));
        assertTrue(CommitteeHoliday.validDate(today, picked));
        assertFalse(CommitteeHoliday.validDate(today, today));
        assertFalse(CommitteeHoliday.validDate(today, today.minusDays(3)));
        assertFalse(CommitteeHoliday.validDate(today, today.plusDays(CommitteeHoliday.MAX_DAYS + 1)));
        assertFalse(CommitteeHoliday.validDate(today, null));
        assertNull(CommitteeHoliday.dateFor(today, Until.DATE, null));
    }
}
