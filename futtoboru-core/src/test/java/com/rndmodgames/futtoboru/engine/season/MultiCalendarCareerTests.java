package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.team.ReserveCompetitions;
import com.rndmodgames.futtoboru.engine.temporal.CalendarRules;
import com.rndmodgames.futtoboru.engine.temporal.CalendarRulesTestAccess;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;

/**
 * C2-15 (D73, COMPETITIONS_V2 section 3): a small 1893 world with England's Football League and Argentina's league
 * both live. Each league's season days come from its own country's calendar (England: the April turn and the 1 May
 * rollover; Argentina 1893: the calendar year, league 23 April to 20 August, rollover 1 January), and the answers are
 * the same whichever calendar the career itself runs on (an England career or an Argentine one).
 */
class MultiCalendarCareerTests {

    /** Argentina's 1893 calendar block, as {@code season-1893/seasons/1893/season.json} gives it */
    private static final String ARGENTINA_1893 = "{\"country\":\"argentina\",\"inverted\":true,\"rollover\":\"01-01\","
            + "\"league\":{\"opens\":{\"onOrAfter\":\"04-23\",\"weekday\":\"sunday\"},"
            + "\"closes\":{\"onOrBefore\":\"08-20\",\"weekday\":\"sunday\"},\"founding\":\"02-21\",\"sources\":[]}}";

    private Map<Integer, CalendarRules> before;
    private Map<String, Map<Integer, CalendarRules>> beforeCountries;
    private League fl;
    private League afl;

    @BeforeEach
    void world() {
        before = CalendarRulesTestAccess.installed();
        beforeCountries = CalendarRulesTestAccess.installedCountries();
        CalendarRules argentina = CalendarRules.read(new JsonReader().parse(ARGENTINA_1893), i -> null);
        CalendarRules.install(Map.of(), Map.of("argentina", Map.of(1893, argentina)));
        fl = new League();
        fl.setName("The Football League"); // England's leagues keep no country id
        afl = new League();
        afl.setName("Argentine Association Football League");
        afl.setCountryDataId("argentina");
    }

    @AfterEach
    void restore() {
        ContractCalendar.useEngland();
        CalendarRules.install(before, beforeCountries);
    }

    @Test
    void anEnglandCareerRunsBothLeaguesOnTheirOwnCalendars() {
        ContractCalendar.useEngland();
        simulate();
    }

    @Test
    void anArgentineCareerRunsBothLeaguesOnTheirOwnCalendars() {
        ContractCalendar.useCalendarYear("argentina", Month.APRIL, Month.AUGUST);
        simulate();
    }

    @Test
    void theLeaguesNameTheirCalendarCountry() {
        assertEquals("england", Leagues.calendarCountry(fl));
        assertEquals("england", Leagues.calendarCountry(null));
        assertEquals("argentina", Leagues.calendarCountry(afl));
    }

    /** day by day from 1 March 1893 to 31 May 1894: both leagues' openings, Argentina's rollover, England's */
    private void simulate() {
        String england = Leagues.calendarCountry(fl);
        String argentina = Leagues.calendarCountry(afl);
        int englandRollovers = 0;
        int argentineRollovers = 0;
        int lastEngland = Integer.MIN_VALUE;
        int lastArgentine = Integer.MIN_VALUE;
        for (LocalDate day = LocalDate.of(1893, 3, 1); !day.isAfter(LocalDate.of(1894, 5, 31)); day = day.plusDays(1)) {
            int y = day.getYear();
            int aprilTurn = day.getMonthValue() >= 4 ? y : y - 1;
            int mayRollover = day.getMonthValue() >= 5 ? y : y - 1;
            // England: the season turns in April, is played and its engagements run to the 1 May rollover
            assertEquals(aprilTurn, SeasonCalendar.startYearOf(day, england), day + " England start year");
            assertEquals(aprilTurn, TestMatches.yearOf(fl, day.atStartOfDay()), day + " test-match year");
            assertEquals(mayRollover, SeasonCalendar.playedSeasonOf(day, england), day + " England played season");
            assertEquals(mayRollover, ContractCalendar.seasonOf(england, day), day + " England engagements");
            assertEquals(ContractCalendar.seasonName(england, mayRollover), ReserveCompetitions.seasonOf(day),
                    day + " reserve season");
            // Argentina 1893: the calendar year, rolled over on 1 January
            assertEquals(y, SeasonCalendar.startYearOf(day, argentina), day + " Argentine start year");
            assertEquals(y, SeasonCalendar.playedSeasonOf(day, argentina), day + " Argentine played season");
            assertEquals(y, ContractCalendar.seasonOf(argentina, day), day + " Argentine engagements");
            if (mayRollover != lastEngland) {
                englandRollovers++;
                lastEngland = mayRollover;
            }
            if (y != lastArgentine) {
                argentineRollovers++;
                lastArgentine = y;
            }
        }
        assertEquals(3, englandRollovers, "1892-93, 1893-94 (1 May 1893), 1894-95 (1 May 1894)");
        assertEquals(2, argentineRollovers, "1893 then 1894 (rolled on 1 January 1894)");

        // each league's season days from its own calendar
        SeasonCalendar arg1893 = SeasonCalendar.forDate(LocalDate.of(1893, 6, 1), afl.getCountryDataId());
        assertEquals(LocalDate.of(1893, 4, 23), arg1893.leagueOpening());
        assertEquals(LocalDate.of(1893, 8, 20), arg1893.leagueClosing());
        assertEquals("1893", arg1893.label());
        assertEquals(LocalDate.of(1894, 1, 1), arg1893.rolloverDay());
        SeasonCalendar eng1893 = SeasonCalendar.forDate(LocalDate.of(1893, 6, 1), fl.getCountryDataId());
        assertEquals(1893, eng1893.getStartYear());
        assertEquals(Month.SEPTEMBER, eng1893.leagueOpening().getMonth());
        assertEquals("1893-94", eng1893.label());
        assertEquals(LocalDate.of(1894, 5, 1), eng1893.rolloverDay());

        // the engagements' rollovers: 1 May for England's clubs, 1 January for Argentina's
        assertEquals(LocalDateTime.of(1894, 5, 1, 0, 0), ContractCalendar.nextSeasonStart(england, 1893));
        assertEquals(LocalDateTime.of(1894, 1, 1, 0, 0), ContractCalendar.nextSeasonStart(argentina, 1893));
        assertEquals("1893-94", ContractCalendar.seasonName(england, 1893));
        assertEquals("1893", ContractCalendar.seasonName(argentina, 1893));
    }
}
