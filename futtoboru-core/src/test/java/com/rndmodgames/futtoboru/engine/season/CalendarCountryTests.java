package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/** DC-03a (D80): a league's calendar country is its own, else its country's: no "else England" default. */
class CalendarCountryTests extends BaseTest {

    private static League of(String country, String calendarCountry) {
        League l = new League();
        if (country != null) {
            l.setCountry(DatabaseLoader.getInstance().getCountryByDataId(country));
        }
        l.setCountryDataId(calendarCountry);
        return l;
    }

    @Test
    void eachCountryResolvesItsOwnCalendarCountry() {
        assertEquals("england", Leagues.calendarCountry(of("england", null)));
        assertEquals("scotland", Leagues.calendarCountry(of("scotland", "scotland")));
        assertEquals("argentina", Leagues.calendarCountry(of("argentina", "argentina")));
        assertEquals("argentina", Leagues.calendarCountry(of("argentina", null)), "the league's country, not England");
        assertEquals("england", Leagues.calendarCountry(new League()), "a bare league: the legacy country");
        assertEquals("england", Leagues.calendarCountry(null));
    }
}
