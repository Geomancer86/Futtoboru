package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.career.DressingRoom;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.grounds.GroundWorks;
import com.rndmodgames.futtoboru.engine.report.TacticLedger;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.team.MatchFitness;
import com.rndmodgames.futtoboru.engine.training.TrainingTuning;
import com.rndmodgames.futtoboru.engine.vices.VicesTuning;
import com.rndmodgames.futtoboru.system.newgame.StartDate;

/**
 * ARG-PLAY-2: every season window the engine asks of {@link SeasonWindow}: on England's year exactly the old English
 * dates; on the calendar year (Argentina 1893, league April to August) the year, its league months and its close
 * season.
 */
class SeasonWindowTests {

    private static LocalDate d(int y, int m, int day) {
        return LocalDate.of(y, m, day);
    }

    private static void argentina() {
        ContractCalendar.useCalendarYear(Month.APRIL, Month.AUGUST);
    }

    @AfterEach
    void england() {
        ContractCalendar.useEngland();
    }

    // -------------------------------------------------------------- season year (tuning keys from July, football year from August)

    @Test
    void englandSeasonYearTurnsOnTheOldMonths() {
        for (int m = 1; m <= 12; m++) {
            LocalDate day = d(1889, m, 15);
            assertEquals(m >= 7 ? 1889 : 1888, SeasonWindow.yearOf(day, Month.JULY), "July " + day);
            assertEquals(m >= 8 ? 1889 : 1888, SeasonWindow.yearOf(day, Month.AUGUST), "August " + day);
            assertEquals(m >= 4 ? 1889 : 1888, SeasonWindow.yearOf(day, Month.APRIL), "April " + day);
            assertEquals(SeasonWindow.yearOf(day, Month.JULY), TrainingTuning.seasonOf(day));
            assertEquals(SeasonWindow.yearOf(day, Month.JULY), VicesTuning.seasonOf(day));
            assertEquals(SeasonWindow.yearOf(day, Month.JULY), TacticLedger.seasonOf(day));
            assertEquals(SeasonWindow.yearOf(day, Month.JULY), TacticContext.seasonOf(day.atStartOfDay()));
            assertEquals(SeasonWindow.yearOf(day, Month.AUGUST), DressingRoom.yearOf(day));
            assertEquals(SeasonWindow.yearOf(day, Month.APRIL), CommitteeManager.footballYear(day.atStartOfDay()));
        }
        assertEquals("1888-89", SeasonWindow.label(d(1889, 3, 1), Month.JULY));
    }

    @Test
    void argentineSeasonYearIsTheCalendarYear() {
        argentina();
        for (int m = 1; m <= 12; m++) {
            LocalDate day = d(1893, m, 15);
            assertEquals(1893, TrainingTuning.seasonOf(day));
            assertEquals(1893, VicesTuning.seasonOf(day));
            assertEquals(1893, TacticLedger.seasonOf(day));
            assertEquals(1893, TacticContext.seasonOf(day.atStartOfDay()));
            assertEquals(1893, DressingRoom.yearOf(day));
            assertEquals(1893, CommitteeManager.footballYear(day.atStartOfDay()), "committee year " + day);
        }
        assertEquals("1893", SeasonWindow.label(d(1893, 3, 1), Month.JULY));
    }

    // -------------------------------------------------------------- "this season so far" (stats from 1 August)

    @Test
    void seasonSoFarStartsOnFirstAugustOrFirstJanuary() {
        assertEquals(d(1888, 8, 1), SeasonWindow.startOf(d(1889, 3, 2), Month.AUGUST));
        assertEquals(d(1889, 8, 1), SeasonWindow.startOf(d(1889, 8, 1), Month.AUGUST));
        assertEquals(d(1888, 7, 1), SeasonWindow.startOfSeason(1888, Month.JULY));
        assertEquals(d(1889, 6, 30), SeasonWindow.endOfSeason(1888, Month.JULY));
        argentina();
        assertEquals(d(1893, 1, 1), SeasonWindow.startOf(d(1893, 7, 2), Month.AUGUST));
        assertEquals(d(1893, 1, 1), SeasonWindow.startOfSeason(1893, Month.JULY));
        assertEquals(d(1893, 12, 31), SeasonWindow.endOfSeason(1893, Month.JULY));
    }

    // -------------------------------------------------------------- league months (wages/stances from 1 September, fitness)

    @Test
    void leagueMonthsAreSeptemberToAprilOrTheArgentineLeague() {
        assertEquals(d(1888, 9, 1), SeasonWindow.leagueMonthsStart(d(1889, 2, 10)));
        assertEquals(d(1889, 9, 1), SeasonWindow.leagueMonthsStart(1889));
        assertEquals(d(1889, 4, 30), SeasonWindow.leagueMonthsEnd(d(1888, 10, 6)));
        assertEquals(d(1889, 4, 30), SeasonWindow.leagueMonthsEnd(d(1889, 3, 6)));
        assertEquals(d(1888, 9, 1), MatchFitness.seasonStart(d(1889, 4, 20)));
        assertNull(MatchFitness.seasonStart(d(1889, 6, 1)));
        assertTrue(SeasonWindow.isFirstLeagueMonth(d(1889, 9, 2)));
        argentina();
        assertEquals(d(1893, 4, 1), SeasonWindow.leagueMonthsStart(d(1893, 6, 10)));
        assertEquals(d(1893, 8, 31), SeasonWindow.leagueMonthsEnd(d(1893, 5, 6)));
        assertEquals(d(1893, 4, 1), MatchFitness.seasonStart(d(1893, 7, 20)));
        assertNull(MatchFitness.seasonStart(d(1893, 10, 1)), "October is the Argentine close season");
        assertTrue(SeasonWindow.isFirstLeagueMonth(d(1893, 4, 23)));
        assertFalse(SeasonWindow.isFirstLeagueMonth(d(1893, 9, 4)));
    }

    // -------------------------------------------------------------- playing season / close season (candidates, reserves, works)

    @Test
    void playingAndCloseSeasonFollowTheLeague() {
        for (int m = 1; m <= 12; m++) {
            LocalDate day = d(1889, m, 1);
            boolean england = m >= 9 || m <= 4;
            assertEquals(england, SeasonWindow.inPlayingSeason(day), "England " + day);
            assertEquals(m >= 5 && m <= 8, GroundWorks.closeSeason(day.atStartOfDay()), "works " + day);
        }
        argentina();
        for (int m = 1; m <= 12; m++) {
            LocalDate day = d(1893, m, 1);
            boolean league = m >= 4 && m <= 8;
            assertEquals(league, SeasonWindow.inPlayingSeason(day), "Argentina " + day);
            assertEquals(!league, GroundWorks.closeSeason(day.atStartOfDay()), "works " + day);
        }
    }

    // -------------------------------------------------------------- close season start (tours), the paper's catch-up

    @Test
    void closeSeasonStartsInMayOrAfterTheArgentineLeague() {
        assertEquals(d(1890, 5, 1), SeasonWindow.closeSeasonStart(1890));
        assertEquals(d(1890, 5, 1), SeasonWindow.lastCloseSeasonStart(d(1890, 9, 1)));
        assertEquals(d(1889, 5, 1), SeasonWindow.lastCloseSeasonStart(d(1890, 3, 1)));
        argentina();
        assertEquals(d(1893, 9, 1), SeasonWindow.closeSeasonStart(1893));
        assertEquals(d(1893, 9, 1), SeasonWindow.lastCloseSeasonStart(d(1894, 4, 2)));
    }

    // -------------------------------------------------------------- the turn: trainer review (1 May), not-retained lists (May)

    @Test
    void theSeasonTurnsOnFirstMayOrFirstJanuary() {
        assertTrue(SeasonWindow.isTurnDay(d(1889, 5, 1)));
        assertFalse(SeasonWindow.isTurnDay(d(1889, 4, 30)));
        assertFalse(SeasonWindow.isTurnDay(d(1890, 1, 1)));
        assertTrue(SeasonWindow.isTurnMonth(d(1889, 5, 20)));
        assertFalse(SeasonWindow.isTurnMonth(d(1890, 1, 20)));
        argentina();
        assertTrue(SeasonWindow.isTurnDay(d(1894, 1, 1)));
        assertFalse(SeasonWindow.isTurnDay(d(1893, 5, 1)));
        assertTrue(SeasonWindow.isTurnMonth(d(1894, 1, 20)));
        assertFalse(SeasonWindow.isTurnMonth(d(1893, 5, 20)));
    }

    // -------------------------------------------------------------- pre-season (desk day, committee meeting), the wait for a late League

    @Test
    void preseasonIsAugustOrTheMonthBeforeTheArgentineLeague() {
        assertEquals(d(1888, 8, 1), SeasonWindow.preseasonStart(1888));
        assertEquals(d(1888, 7, 1), SeasonWindow.leagueWaitEnds(1888));
        LocalDateTime april = LocalDateTime.of(1888, 4, 1, 4, 0);
        assertEquals(LocalDateTime.of(1888, 8, 1, 4, 0), StartDate.AUGUST.deskDay(april));
        argentina();
        assertEquals(d(1893, 3, 1), SeasonWindow.preseasonStart(1893));
        assertEquals(d(1893, 2, 1), SeasonWindow.leagueWaitEnds(1893));
        assertEquals(LocalDateTime.of(1893, 3, 1, 4, 0), StartDate.AUGUST.deskDay(LocalDateTime.of(1893, 1, 1, 4, 0)));
    }
}
