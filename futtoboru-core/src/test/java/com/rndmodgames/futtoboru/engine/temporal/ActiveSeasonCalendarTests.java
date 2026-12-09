package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.Month;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;

/**
 * ARG-PLAY-2b: a season question without a country ({@link SeasonCalendar#startYearOf(LocalDate)},
 * {@link SeasonCalendar#playedSeasonOf}, {@link SeasonCalendar#forDate(LocalDate)}) follows the career's calendar:
 * England's April turn on an England career (unchanged), the start country's calendar year on a calendar-year
 * career. The cups and the data keys keep England's reckoning ({@link SeasonCalendar#forCupDate},
 * {@link SeasonCalendar#defaultStartYearOf}). The country is the fake calendar-year country of the test data
 * (rollover 15 January).
 */
class ActiveSeasonCalendarTests {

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
        ContractCalendar.useEngland();
        CalendarRules.install(before, beforeCountries);
    }

    @Test
    void anEnglandCareerKeepsTheAprilTurn() {
        ContractCalendar.useEngland();
        for (int m = 1; m <= 12; m++) {
            LocalDate day = LocalDate.of(1893, m, 10);
            int england = m >= 4 ? 1893 : 1892;
            assertEquals(england, SeasonCalendar.startYearOf(day), day.toString());
            assertEquals(england, SeasonCalendar.defaultStartYearOf(day), day.toString());
            assertEquals(england, SeasonCalendar.forDate(day).getStartYear(), day.toString());
            assertNull(SeasonCalendar.forDate(day).getCountry());
        }
        assertEquals(1892, SeasonCalendar.playedSeasonOf(LocalDate.of(1893, 4, 15)), "April closes 1892-93");
        assertEquals(1893, SeasonCalendar.playedSeasonOf(LocalDate.of(1893, 5, 15)));
        assertEquals(1892, SeasonCalendar.playedSeasonOf(LocalDate.of(1893, 2, 15)));
    }

    @Test
    void aCalendarYearCareerFollowsItsCountry() {
        ContractCalendar.useCalendarYear("fakeland", Month.MARCH, Month.NOVEMBER);
        for (int m = 1; m <= 12; m++) {
            LocalDate day = LocalDate.of(1892, m, 20);
            assertEquals(1892, SeasonCalendar.startYearOf(day), day.toString());
            assertEquals(1892, SeasonCalendar.forDate(day).getStartYear(), day.toString());
            assertEquals("fakeland", SeasonCalendar.forDate(day).getCountry());
            assertEquals("1892", SeasonCalendar.forDate(day).label());
        }
        // the season before still runs to the country's rollover (15 January)
        assertEquals(1891, SeasonCalendar.playedSeasonOf(LocalDate.of(1892, 1, 10)));
        assertEquals(1892, SeasonCalendar.playedSeasonOf(LocalDate.of(1892, 1, 20)));
        assertEquals(1892, SeasonCalendar.playedSeasonOf(LocalDate.of(1892, 12, 31)));
    }

    @Test
    void cupsAndDataKeysKeepEnglandsReckoning() {
        ContractCalendar.useCalendarYear("fakeland", Month.MARCH, Month.NOVEMBER);
        LocalDate february = LocalDate.of(1892, 2, 20);
        assertEquals(1891, SeasonCalendar.defaultStartYearOf(february));
        assertEquals(1891, SeasonCalendar.forCupDate(february).getStartYear());
        assertNull(SeasonCalendar.forCupDate(february).getCountry());
        // a country without a calendar of its own is England's, whatever the career's calendar
        assertEquals(1891, SeasonCalendar.startYearOf(february, "england"));
        assertEquals(1891, SeasonCalendar.startYearOf(february, null));
    }

    @Test
    void aCalendarYearWithoutACountryIsTheYear() {
        ContractCalendar.useCalendarYear(Month.APRIL, Month.AUGUST);
        LocalDate february = LocalDate.of(1893, 2, 20);
        assertEquals(1893, SeasonCalendar.startYearOf(february));
        assertEquals(1893, SeasonCalendar.playedSeasonOf(february));
        assertNull(ContractCalendar.country());
    }
}
