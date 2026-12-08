package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;

/** D80 DC-03a2: England is a calendar entry in data, the founding day is the calendar's, a club's climate its own country's. */
class Dc03a2CalendarDataTests extends BaseTest {

    @Test
    void englandIsNamedInDataAndKeepsItsFoundingDay() {
        assertTrue(CalendarRules.isBase("england"), "countryCalendars names England's calendar as the base");
        assertFalse(CalendarRules.isBase("scotland"));
        assertEquals(LocalDate.of(1888, 4, 17), SeasonCalendar.forSeason(1888, "england").foundingDay());
        assertEquals(LocalDate.of(1965, 4, 17), SeasonCalendar.forSeason(1965, "england").foundingDay());
    }

    @Test
    void aLeagueBlockWithoutFoundingHasNoCodeDefault() {
        CalendarRules r = CalendarRules.read(new JsonReader().parse("{\"league\":{\"midweek\":\"tuesday\"}}"), i -> null);
        assertNull(r.founding);
    }

    @Test
    void aClubWithNoCountryObjectTakesItsCountryFromTheData() {
        Club c = new Club();
        c.setDataId("celtic");
        String country = Climate.countryOf(c);
        assertEquals("scotland", country);
    }
}
