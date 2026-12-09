package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.data.Season;

/**
 * MC-03 (D58 rail 3): a second country has its own season calendar. The fake country is test data
 * (calendars/fake-southern-country.json): a calendar-year season, Sunday league from March to November, its own
 * rollover. England (no country, or one without a calendar) keeps today's dates.
 */
class CountryCalendarTests {

    private Map<Integer, CalendarRules> before;
    private Map<String, Map<Integer, CalendarRules>> beforeCountries;

    @BeforeEach
    void install() throws Exception {
        before = CalendarRules.installed();
        beforeCountries = CalendarRules.installedCountries();
        String json;
        try (InputStream in = getClass().getResourceAsStream("/calendars/fake-southern-country.json")) {
            json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        CalendarRules fake = CalendarRules.read(new JsonReader().parse(json), i -> "fake-cup");
        CalendarRules.install(before, Map.of("fakeland", Map.of(1891, fake)));
    }

    @AfterEach
    void restore() {
        CalendarRules.install(before, beforeCountries);
    }

    @Test
    void aCountryWithoutACalendarKeepsEnglands() {
        SeasonCalendar england = SeasonCalendar.forSeason(1888);
        for (SeasonCalendar c : List.of(SeasonCalendar.forSeason(1888, null), SeasonCalendar.forSeason(1888, "england"))) {
            assertEquals(england.leagueOpening(), c.leagueOpening());
            assertEquals(england.leagueClosing(), c.leagueClosing());
            assertEquals(england.cupFinal(), c.cupFinal());
        }
        assertEquals(LocalDate.of(1888, 9, 8), england.leagueOpening());
        assertEquals(LocalDate.of(1889, 5, 1), england.rolloverDay(), "England rolls on 1 May");
        assertEquals(LocalDate.of(1888, 4, 17), england.foundingDay(), "the 1888 league founding day");
        assertEquals("1888-89", england.label());
        assertEquals(1888, SeasonCalendar.startYearOf(LocalDate.of(1889, 3, 31), "england"));
        assertEquals(1889, SeasonCalendar.startYearOf(LocalDate.of(1889, 4, 1), "england"));
    }

    @Test
    void theSecondCountryHasItsOwnDates() {
        SeasonCalendar c = SeasonCalendar.forSeason(1891, "fakeland");
        assertEquals(LocalDate.of(1891, 3, 1), c.leagueOpening());
        assertEquals(DayOfWeek.SUNDAY, c.leagueOpening().getDayOfWeek());
        assertEquals(LocalDate.of(1891, 11, 29), c.leagueClosing());
        assertEquals(LocalDate.of(1891, 4, 5), c.cupOpens());
        assertEquals(LocalDate.of(1891, 10, 25), c.cupFinal());
        assertEquals(LocalDate.of(1892, 1, 15), c.rolloverDay(), "its own rollover, in the next calendar year");
        assertEquals(LocalDate.of(1891, 2, 10), c.foundingDay());
        List<LocalDateTime> days = c.leagueMatchDays(20, null);
        assertEquals(20, days.size());
        for (LocalDateTime d : days) {
            assertEquals(DayOfWeek.SUNDAY, d.getDayOfWeek(), d.toString());
            assertEquals(1891, d.getYear(), "an inverted season lies inside its calendar year");
        }
        assertFalse(c.cupSaturdays().contains(days.get(0).toLocalDate()));
        assertTrue(c.cupRoundDates(3).get(2).toLocalDate().equals(c.cupFinal()));
    }

    @Test
    void anInvertedSeasonIsTheCalendarYearAndLabelledByIt() {
        assertEquals(1891, SeasonCalendar.startYearOf(LocalDate.of(1891, 1, 1), "fakeland"));
        assertEquals(1891, SeasonCalendar.startYearOf(LocalDate.of(1891, 12, 31), "fakeland"));
        assertEquals(1892, SeasonCalendar.startYearOf(LocalDate.of(1892, 1, 1), "fakeland"));
        assertEquals("1891", SeasonCalendar.forDate(LocalDate.of(1891, 6, 1), "fakeland").label());
        assertEquals("1891-92", Season.label(1891), "the northern label is unchanged");
        // the same date is one season for England and another for the inverted country
        assertEquals(1890, SeasonCalendar.startYearOf(LocalDate.of(1891, 2, 1)));
        assertEquals(1891, SeasonCalendar.startYearOf(LocalDate.of(1891, 2, 1), "fakeland"));
    }

    @Test
    void englandIsUnchangedWhileTheOtherCountryIsInstalled() {
        // PACK-91: England's 1891 opening is whatever the installed English rules give (5 Sep 1891 once the shipped
        // season-1891-92 pack is loaded by an earlier test, the code default 12 Sep alone): the fake country leaves it
        LocalDate withFake = SeasonCalendar.forSeason(1891).leagueOpening();
        CalendarRules.install(before, beforeCountries);
        assertEquals(SeasonCalendar.forSeason(1891).leagueOpening(), withFake);
        assertTrue(withFake.equals(LocalDate.of(1891, 9, 12)) || withFake.equals(LocalDate.of(1891, 9, 5)), withFake.toString());
        assertEquals(1890, SeasonCalendar.forDate(LocalDate.of(1891, 3, 1)).getStartYear());
    }
}
