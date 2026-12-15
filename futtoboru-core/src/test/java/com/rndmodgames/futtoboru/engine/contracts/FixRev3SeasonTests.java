package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.grounds.GroundWorks;
import com.rndmodgames.futtoboru.engine.simulation.MatchSimulator;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * FIX-REV3-SEASON: REV3-03 the close season (ground works) follows the club's own country window, not the career's;
 * REV3-09 a friendly's gate is below a league gate and never above the ground's capacity.
 */
class FixRev3SeasonTests extends BaseTest {

    private Club argentine;
    private Club english;

    @BeforeEach
    void worldOfTwo() {
        ContractCalendar.useEngland();
        EngineTestWorld world = new EngineTestWorld(application, 2);
        argentine = world.club(0);
        english = world.club(1);
        argentine.setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        english.setCountry(DatabaseLoader.getInstance().getCountryByDataId("england"));
    }

    @AfterEach
    void england() {
        ContractCalendar.useEngland();
    }

    @Test
    void anArgentineClubsWorksFollowItsOwnCloseSeasonInAnEnglandCareer() {
        boolean differs = false;
        for (int m = 1; m <= 12; m++) {
            LocalDateTime day = LocalDate.of(1966, m, 10).atStartOfDay();
            assertEquals(ContractCalendar.isCloseSeason(argentine, day.toLocalDate()),
                    GroundWorks.closeSeason(argentine, day), "Argentina " + day);
            boolean englishClose = m >= 5 && m <= 8;
            assertEquals(englishClose, GroundWorks.closeSeason(english, day), "England " + day);
            differs |= GroundWorks.closeSeason(argentine, day) != englishClose;
        }
        assertTrue(differs, "the Argentine window is not England's May-August");
    }

    @Test
    void anArgentineCareersEnglishClubKeepsMayToAugust() {
        ContractCalendar.useCalendarYear("argentina", Month.APRIL, Month.AUGUST);
        for (int m = 1; m <= 12; m++) {
            assertEquals(m >= 5 && m <= 8,
                    GroundWorks.closeSeason(english, LocalDate.of(1893, m, 10).atStartOfDay()), "England " + m);
        }
    }

    @Test
    void aFriendlyGateIsBelowTheLeagueGateAndWithinCapacity() {
        Match friendly = new Match();
        friendly.setMatchType(Match.FRIENDLY_MATCH);
        Match league = new Match();
        league.setMatchType(Match.LEAGUE_MATCH);
        for (int capacity : new int[] { 3000, 12000, 40000 }) {
            for (double draw = 0; draw <= 1.0; draw += 0.25) {
                int f = MatchSimulator.gateFor(capacity, draw, 1.0, 1.0, friendly);
                int l = MatchSimulator.gateFor(capacity, draw, 1.0, 1.0, league);
                assertTrue(f <= capacity, "friendly within capacity");
                assertTrue(f < l, "friendly below the league gate: " + f + " < " + l);
                assertTrue(l <= capacity);
            }
        }
        // a crowd factor above 1 still never passes the ground
        assertEquals(5000, MatchSimulator.gateFor(5000, 1.0, 2.0, 2.0, league));
    }
}
