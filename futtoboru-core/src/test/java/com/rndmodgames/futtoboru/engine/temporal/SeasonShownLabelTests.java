package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Month;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;

/** ARGREV-05: the season label shown follows the career country's calendar shape from data, not a literal. */
class SeasonShownLabelTests {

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
        ContractCalendar.useEngland();
    }

    @Test
    void splitYearCareersKeepTheDash() {
        ContractCalendar.useEngland();
        assertEquals("1965-66", Season.shown(1965));
        assertEquals("1888-89", Season.shown(1888));
    }

    @Test
    void calendarYearCareerReadsTheYear() {
        ContractCalendar.useCalendarYear("fakeland", Month.MARCH, Month.NOVEMBER);
        assertEquals("1965", Season.shown(1965));
        assertEquals("1967", Season.shown(1967));
    }
}
