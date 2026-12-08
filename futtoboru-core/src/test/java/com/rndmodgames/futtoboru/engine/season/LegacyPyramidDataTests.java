package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.temporal.CalendarRules;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.tables.authority.AuthorityOverview;

/**
 * DC-06w2 (D80: a new country is data only): the legacy pyramid, its top, its Second and Third Divisions, its body,
 * its national cup, the no-data calendar and the end of the dribbling game all come from the data, not from literals.
 */
class LegacyPyramidDataTests {

    @Test
    void legacyPyramidAndItsDivisionsComeFromTheData() {
        assertEquals("england-fl", Leagues.legacyPyramid());
        assertEquals("football-league", Leagues.legacyTop());
        assertEquals("football-league-second", SecondDivision.dataId());
        assertEquals("football-league-third", Pyramids.firstAt(Leagues.legacyPyramid(), 3));
        assertNull(Pyramids.firstAt("nowhere", 2));
        assertEquals(List.of("football-league", "fa", "ifab"), AuthorityOverview.bodies());
    }

    @Test
    void nationalCupIsThePyramidField() {
        assertEquals("fa-cup", Pyramids.nationalCupOf("england-fl"));
        assertNull(Pyramids.nationalCupOf("nowhere"));
        assertEquals("fa-cup", ReElectionManager.nationalCupOf(null, null), "no league: the legacy pyramid's cup");
    }

    @Test
    void noDataCalendarIsTheCoreSeasonsCalendar() {
        CalendarRules d = CalendarRules.DEFAULTS;
        assertEquals("fa-cup", d.cup(null).getCompetition());
        assertEquals(1888, d.seasonOf(LocalDate.of(1889, 3, 30)));
        assertEquals(1889, d.seasonOf(LocalDate.of(1889, 5, 1)));
        assertFalse(d.isInverted());
    }

    @Test
    void dribblingGameEndsWithTheEraEvent() {
        EraProfile.Event e = EraProfile.loadDefault().events().stream()
                .filter(x -> x.id().equals("press-1900-combination-play")).findFirst().orElseThrow();
        assertEquals(1900, e.effective().getYear());
        assertTrue(e.silent(), "an engine-only boundary: never news (EraEventScheduler skips it)");
    }
}
