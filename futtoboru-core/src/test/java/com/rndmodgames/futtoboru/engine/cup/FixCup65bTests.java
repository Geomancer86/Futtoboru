package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchSimulator;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;

/** FIX-CUP65-B (CUP65-07, -10, -11, -13). */
class FixCup65bTests extends BaseTest {

    private static void country(Club club, String id) {
        Country c = new Country();
        c.setDataId(id);
        club.setCountry(c);
    }

    private static Club men(long clubId) {
        Club club = new Club("Test " + clubId);
        club.setId(clubId);
        for (int i = 0; i < 11; i++) {
            Person person = new Person();
            person.setId(clubId * 100 + i);
            Player p = new Player();
            p.setId(clubId * 100 + i);
            p.setPerson(person);
            club.getPlayers().add(p);
        }
        return club;
    }

    @Test
    void aWorldMatchWithNoSheetStillCreditsEveryExtraTimeGoalToAMan() {
        Match m = new Match();
        ExtraTimeScorers.credit(m, men(1), men(2), 2, 4, RandomSource.seeded(5L));
        assertEquals(2, m.getHomeScorerIds().size());
        assertEquals(4, m.getAwayScorerIds().size());
        assertEquals(4, m.getAwayGoalMinutes().size());
    }

    @Test
    void aNeutralCupSemiOrFinalFillsTheGroundButALeagueMatchDoesNot() {
        Match cup = new Match();
        cup.setMatchType(Match.CUP_MATCH);
        cup.setVenue("wembley");
        assertTrue(MatchSimulator.neutralCupGate(cup, 100000, 0.0, 60000) >= 85000);
        assertEquals(100000, MatchSimulator.neutralCupGate(cup, 100000, 1.0, 60000));
        assertEquals(100000, MatchSimulator.neutralCupGate(cup, 100000, 0.5, 100000), "never above capacity");
        Match home = new Match();
        home.setMatchType(Match.CUP_MATCH);
        assertEquals(20000, MatchSimulator.neutralCupGate(home, 100000, 1.0, 20000), "a home ground: unchanged");
        Match league = new Match();
        league.setMatchType(Match.LEAGUE_MATCH);
        league.setVenue("x");
        assertEquals(20000, MatchSimulator.neutralCupGate(league, 100000, 1.0, 20000));
    }

    @Test
    void aContinentalFinalGroundIsOfAThirdCountryNeverAFinalists() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        for (int i = 0; i < 4; i++) {
            world.club(i).getStadium().setDataId("ground-" + i);
        }
        country(world.club(0), "a");
        country(world.club(1), "b");
        country(world.club(2), "a");
        country(world.club(3), "c");
        Match tie = new Match();
        tie.setId(9L);
        tie.setHomeClubId(world.club(0).getId());
        tie.setAwayClubId(world.club(1).getId());
        Match r1 = new Match();
        r1.setHomeClubId(world.club(2).getId());
        r1.setAwayClubId(world.club(3).getId());
        assertEquals("ground-3", NeutralVenues.thirdCountryGround(world.game, tie, List.of(tie, r1),
                RandomSource.seeded(1L)));
    }

    @Test
    void theCupCalendarNamesItsSourcedDays() {
        SeasonCalendar cal = SeasonCalendar.forSeason(1965);
        java.util.Set<LocalDate> days = cal.cupDays();
        assertTrue(days.containsAll(cal.cupSaturdays()));
        assertTrue(days.containsAll(cal.cupSecondLegs().values()));
    }
}
