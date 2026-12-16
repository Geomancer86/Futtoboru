package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.autotest.PlayerBot;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.cup.CupEntry;
import com.rndmodgames.futtoboru.engine.season.LeagueFoundingDay;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.CupFormat;

/**
 * CARRY-90 (Season 3, gate G4): at the 1 May 1890 rollover a running career reads the season-1890-91 follow-on pack,
 * whether it started in 1888-89 or was carried into 1889-90 (a database built for the 1889-90 start): the season the
 * rollover turns to is 1890, and 1890's calendar (League from 6 September), wage bands (League top 100s), economy
 * (League admission 6d) and FA Cup format (at most four qualifying rounds, 32 proper, 22 exempt) are the pack's, while 30 April 1890 still reads
 * 1889-90's (7 September, 50s, 4d).
 */
@Tag("slow") // D111: 15 s, over the 2 s of a per-merge test
class Carry90RolloverTests extends BaseTest {

    static final LocalDate LAST_DAY = LocalDate.of(1890, 4, 30);
    static final LocalDate ROLLOVER = LocalDate.of(1890, 5, 1);

    @AfterAll
    static void restore() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static DatabaseLoader built(String startSeason) {
        DatabaseLoader.chooseStartSeason(startSeason);
        DatabaseLoader.resetDatabaseLoaderInstance();
        return DatabaseLoader.getInstance();
    }

    @Test
    void anEighteenEightyEightCareerTurnsToThePacksRules() {
        rulesTurnAtTheRollover(built(null), "1888-89");
    }

    @Test
    void aCareerCarriedIntoEighteenEightyNineTurnsToThePacksRules() {
        rulesTurnAtTheRollover(built("1889-90"), "1889-90");
    }

    private static void rulesTurnAtTheRollover(DatabaseLoader db, String start) {
        assertEquals(start, db.getStartSeason(), "the database's start season");
        int before = ContractCalendar.seasonOf(LAST_DAY);
        int after = ContractCalendar.seasonOf(ROLLOVER);
        assertEquals(1889, before, "30 April 1890 is 1889-90");
        assertEquals(1890, after, "1 May 1890 is 1890-91");

        assertEquals(LocalDate.of(1889, 9, 7), SeasonCalendar.forDate(LAST_DAY.minusMonths(6)).leagueOpening(),
                start + ": 1889-90 opened on 7 September");
        assertEquals(LocalDate.of(1890, 9, 6), SeasonCalendar.forSeason(after).leagueOpening(),
                start + ": the pack's 1890-91 opening, 6 September 1890");

        assertEquals(50, ContractBand.shillings(leagueBand(db, before).getSeasonWageMax()),
                start + ": 1889-90 League top wage, shillings");
        assertEquals(100, ContractBand.shillings(leagueBand(db, after).getSeasonWageMax()),
                start + ": the pack's 1890-91 League top wage, shillings");

        assertEquals(4, ClubEconomy.forStanding(db.getEconomies(before), "league").getLeagueAdmissionPence(),
                start + ": 1889-90 League admission");
        assertEquals(6, ClubEconomy.forStanding(db.getEconomies(after), "league").getLeagueAdmissionPence(),
                start + ": the pack's 1890-91 League admission");

        assertTrue(db.getFoundedLeagues().stream().anyMatch(f -> "irish-league".equals(f.competitionDataId())),
                start + ": the Irish League is founded by the data");
    }

    private static ContractBand leagueBand(DatabaseLoader db, int season) {
        return db.getContractBands(season).stream().filter(b -> ContractBand.LEAGUE.equals(b.getStanding()))
                .findFirst().orElseThrow();
    }

    /**
     * The Irish League's founders enter on 14 March 1890, six weeks before 1890-91's engagements start: every man in
     * their squads is engaged from the founding day to 30 April 1891 (a founder the data has no men for signed his
     * from 1 May, so for six weeks he had men and no engagement).
     */
    @Test
    void theIrishFoundersMenAreEngagedFromTheFoundingDay() {
        built(null);
        PlayerBot.Strategy s = new PlayerBot.Strategy();
        s.clubDataId = "preston-north-end";
        s.alsoCountries = List.of("ireland"); // DC-03c: a league founds only for a ticked country
        SaveGame g = PlayerBot.newGame(1888L, s).game();
        DatabaseLoader db = DatabaseLoader.getInstance();
        LocalDateTime founded = LocalDateTime.of(1890, 3, 14, 0, 0);
        g.setGameDate(founded);
        java.util.Set<Long> world = new java.util.HashSet<>();
        g.getAllClubs().forEach(c -> world.add(c.getId()));
        List<League> leagues = LeagueFoundingDay.daily(
                new LeagueFoundingDay.Context(g, db, application.random(), null), founded);
        assertEquals(1, leagues.size(), "the Irish League is founded");
        int entered = 0;
        for (Club club : leagues.get(0).getLeagueClubs()) {
            assertTrue(club.getPlayers().size() >= 11, club.getName() + " fields eleven");
            if (world.contains(club.getId())) {
                continue; // in the world since 1888 (Linfield): engaged by the rollovers like every club
            }
            entered++;
            for (Player p : club.getPlayers()) {
                PlayerContract k = club.getContractForPlayer(p.getId());
                assertNotNull(k, club.getName() + ": man " + p.getId() + " is engaged");
                assertEquals(Integer.valueOf(1890), k.getSeason(), club.getName() + ": engaged for 1890-91");
                assertFalse(k.getStartDate().isAfter(founded), club.getName() + ": man " + p.getId()
                        + " engaged from the founding day, not " + k.getStartDate());
            }
        }
        assertTrue(entered > 0, "founders entered the world on the day");
    }

    @Test
    void theRolloverOpensThe1890CupByThePacksFormat() {
        built("1889-90");
        EngineTestWorld world = new EngineTestWorld(application, 40);
        world.game.setGameDate(LocalDateTime.of(1889, 5, 1, 12, 0));
        EngineTestWorld.Cup cup = world.cup(world.clubs);
        cup.competition.setDataId("fa-cup");
        cup.edition.setName("1889-90 Test Cup");
        cup.edition.setChampionsId(world.club(0).getId());
        world.game.setGameDate(SeasonCalendar.forSeason(1890).withCup("fa-cup").cupOpens().atTime(4, 0));
        world.authorityManager.checkCompetitionsSchedule();
        assertEquals(2, cup.competition.getEditions().size(), "the 1890-91 cup opened at the rollover");
        CompetitionEdition next = cup.competition.getEditions().get(1);
        assertTrue(next.getName().contains("1890-91"), next.getName());
        CupFormat format = DatabaseLoader.getInstance().getGameData().cupFormat("fa-cup", "1890-91");
        assertEquals(4, format.qualifyingRounds(), "the pack's four qualifying rounds at most");
        assertEquals(32, format.properClubs(), "the pack's 32 clubs in the first round proper");
        assertEquals(22, format.exemptCount(), "the pack's 22 exempt");
        CompetitionEdition last = cup.competition.getEditions().get(0);
        CupEntry.Entry pack = CupEntry.next(world.game, last, cup.matches,
                SeasonCalendar.forSeason(1890).withCup("fa-cup").earlyRoundsAfterFirstDraw(), format);
        assertEquals(pack.entrants(), next.getParticipantClubsIds(), "entered by the pack's format");
        assertEquals(pack.exempt(), next.getExemptClubsIds());
        assertEquals(pack.qualifyingRounds(), next.getQualifyingRounds());
    }
}
