package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.game.Futtoboru;

/**
 * CARRY-92/93: the 1892 and 1893 handovers of a running career, on a hand-built world: a First Division of 16
 * (clubs 0-15), a Second Division of 12 (16-27), an Alliance (28-33) and outsiders (34-39). A Second Division club is
 * a Football League member for its wage band, money and retain and transfer (it had the Alliance's); the Second
 * Division's own 1893 meeting fills the chairs the era adds for 1893-94 (12 to 15: Liverpool, Woolwich Arsenal and
 * the others came in that way), as the First's meeting does for the First (LG-14). Every club alike (D31).
 */
class CarryChainTests extends BaseTest {

    private static final int FIRST = 16;
    private static final int SECOND = 12;
    private static final int ALLIANCE = 6;

    private EngineTestWorld world;
    private League second;
    private League alliance;

    @AfterEach
    void forget() {
        EraRules.useGame(null);
    }

    private void build() {
        world = new EngineTestWorld(new Futtoboru(1893L), 40);
        world.league.setName("Football League");
        world.league.setDataId(Leagues.FOOTBALL_LEAGUE);
        world.league.getLeagueClubs().removeAll(world.clubs.subList(FIRST, world.clubs.size()));
        for (Club c : world.clubs) {
            c.setCommittee(AnnualMeetingTests.committee(60, 4));
        }
        second = league(SecondDivision.DATA_ID, "Football League Second Division", 2, FIRST, SECOND);
        alliance = league(FoundingRule.ALLIANCE, "Football Alliance", 3, FIRST + SECOND, ALLIANCE);
        world.game.setGameDate(LocalDateTime.of(1893, 4, 20, 12, 0));
    }

    private League league(String dataId, String name, int level, int from, int size) {
        League l = new League();
        l.setId(world.game.getIdAllocator().nextId());
        l.setName(name);
        l.setDataId(dataId);
        l.setLevel(level);
        l.setRules(CompetitionRules.createHistoricalRules());
        l.setLeagueClubs(new ArrayList<>());
        world.game.getMainAuthority().getLeagues().add(l);
        for (int i = from; i < from + size; i++) {
            Leagues.join(world.game, l, world.club(i));
        }
        return l;
    }

    @Test
    void theSecondDivisionsSizeFollowsTheEra() {
        assertNull(ReElectionManager.secondDivisionSize(EraRules.at(LocalDate.of(1891, 9, 5), Leagues.FOOTBALL_LEAGUE)),
                "one division in 1891-92: no Second Division size");
        assertEquals(12, ReElectionManager.secondDivisionSize(
                EraRules.at(SeasonCalendar.forSeason(1892).leagueOpening(), Leagues.FOOTBALL_LEAGUE)), "12 in 1892-93");
        assertEquals(15, ReElectionManager.secondDivisionSize(
                EraRules.at(SeasonCalendar.forSeason(1893).leagueOpening(), Leagues.FOOTBALL_LEAGUE)), "15 in 1893-94");
    }

    @Test
    void aSecondDivisionClubHasTheLeaguesStanding() {
        build();
        Club first = world.club(0);
        Club sd = world.club(FIRST);
        Club ally = world.club(FIRST + SECOND);
        Club outsider = world.club(39);
        assertTrue(Leagues.inPyramid(world.game, first, Leagues.ENGLAND_FL));
        assertTrue(Leagues.inPyramid(world.game, sd, Leagues.ENGLAND_FL));
        assertFalse(Leagues.inPyramid(world.game, ally, Leagues.ENGLAND_FL));
        assertFalse(Leagues.inPyramid(world.game, outsider, Leagues.ENGLAND_FL));

        assertEquals(ContractBand.LEAGUE, ContractManager.standingOf(world.game, first, 1893));
        assertEquals(ContractBand.LEAGUE, ContractManager.standingOf(world.game, sd, 1893),
                "a Second Division club is a League club: the League's band and money");
        assertEquals(ContractBand.ALLIANCE, ContractManager.standingOf(world.game, ally, 1893));
        assertEquals(ContractBand.OTHER, ContractManager.standingOf(world.game, outsider, 1893));

        // retain and transfer (from 1893-94): every League club holds its retained men, both divisions
        assertFalse(ContractManager.retainsAtRollover(world.game, sd, 1892), "1 May 1893: men still go free");
        assertTrue(ContractManager.retainsAtRollover(world.game, sd, 1893), "1 May 1894: the Second holds its men");
        assertTrue(ContractManager.retainsAtRollover(world.game, first, 1893));
        assertFalse(ContractManager.retainsAtRollover(world.game, ally, 1893), "the Alliance does not");
    }

    @Test
    void theSecondDivisionsMeetingFillsTheChairsTheEraAdds() {
        build();
        CompetitionEdition season = new CompetitionEdition();
        season.setId(world.game.getIdAllocator().nextId());
        season.setName("Football League Second Division 1892-93");
        season.setStartDate(LocalDateTime.of(1892, 9, 3, 0, 0));
        season.setEndDate(LocalDateTime.of(1893, 4, 15, 0, 0));
        List<Club> table = new ArrayList<>();
        for (int i = FIRST; i < FIRST + SECOND; i++) {
            season.getParticipantClubsIds().add(world.club(i).getId());
            table.add(world.club(i));
        }
        second.getEditions().add(season);

        ReElectionManager rm = world.authorityManager.getReElectionManager();
        assertTrue(rm.open(second, season, table, world.game.getGameDate()), "the Second's meeting is called");
        ReElection vote = season.getReElection();
        assertNotNull(vote);
        assertEquals(15, (int) vote.getGrowsTo(), "the Second grows to 15 for 1893-94");
        assertEquals(3, vote.getExtraPlaces(), "three new chairs");
        assertEquals(4 + 3, (int) vote.getPlaces(), "its four retiring places plus the three new");
        assertEquals(4, vote.getRetiringIds().size());
    }

    @Test
    void theFirstDivisionKeepsSixteenIn1893() {
        build();
        CompetitionEdition season = new CompetitionEdition();
        season.setId(world.game.getIdAllocator().nextId());
        season.setName("Football League 1892-93");
        season.setStartDate(LocalDateTime.of(1892, 9, 3, 0, 0));
        List<Club> table = new ArrayList<>(world.league.getLeagueClubs());
        world.league.getEditions().add(season);
        ReElectionManager rm = world.authorityManager.getReElectionManager();
        rm.setTestMatchPlaces((l, d) -> 0); // its bottom places retire as before: only the size is under test
        rm.open(world.league, season, table, world.game.getGameDate());
        ReElection vote = season.getReElection(); // none at all when nothing is put to the vote
        assertTrue(vote == null || vote.getExtraPlaces() == 0, "no new First Division chairs in 1893");
        assertTrue(vote == null || vote.getSecondPlaces() == null,
                "the Second Division is formed once (1892), never again");
    }
}
