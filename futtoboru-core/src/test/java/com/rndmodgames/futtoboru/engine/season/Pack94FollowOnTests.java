package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.autotest.PlayerBot;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.CupFormat;
import com.rndmodgames.futtoboru.system.data.FoundedLeague;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * PACK-94 (D61 L1): the 1894-95 follow-on pack {@code season-1894-95}. A career that reaches 1 May 1894 reads the
 * pack: the real 1894-95 calendar, the season's FA Cup format, the Football League's two divisions of 16, the test
 * matches as a competition of the season, and the Southern League (founded 1894) as an AI league of two divisions
 * that enter the world on the founding day and play 1894-95 on England's calendar. The season is not a New Game start.
 */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class Pack94FollowOnTests extends BaseTest {

    static final LocalDateTime FOUNDED = LocalDateTime.of(1894, 6, 1, 0, 0);

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static PlayerBot newGame() {
        PlayerBot.Strategy s = new PlayerBot.Strategy();
        s.clubDataId = "stoke";
        return PlayerBot.newGame(1888L, s);
    }

    @Test
    void theFollowOnPackGivesEighteenNinetyFourItsRulesButNoStart() {
        newGame();
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db.getGameData();
        assertNotNull(data.get(GameData.SEASON, "1894-95"), "1894-95 is loaded");
        assertFalse(data.isStartSeason("1894-95"), "a follow-on season is not offered at New Game");
        assertEquals(1894, ContractCalendar.seasonOf(LocalDate.of(1894, 5, 1)), "1 May 1894 is 1894-95");
        assertEquals(LocalDate.of(1894, 9, 1), SeasonCalendar.forSeason(1894, "england").leagueOpening(),
                "the first First Division Saturday of 1894-95");
        CupFormat cup = data.cupFormat("fa-cup", "1894-95");
        assertNotNull(cup, "the 1894-95 FA Cup format");
        assertEquals(32, cup.properClubs(), "32 clubs in the first round proper");
    }

    @Test
    void theSeasonHoldsTheFootballLeagueTheSouthernLeagueAndTheTestMatches() {
        newGame();
        GameData data = DatabaseLoader.getInstance().getGameData();
        for (String id : List.of("football-league-1894-95", "football-league-second-1894-95", "southern-league-1894-95",
                "southern-league-second-1894-95", "football-league-test-matches-1894-95")) {
            assertNotNull(data.get(GameData.EDITION, id), id);
        }
        assertEquals(9, data.get(GameData.EDITION, "southern-league-1894-95").refs("participants").size());
        assertEquals(7, data.get(GameData.EDITION, "southern-league-second-1894-95").refs("participants").size());
    }

    @Test
    void theSouthernLeagueIsFoundedOnItsDayAndPlaysItsFixtures() {
        SaveGame g = newGame().game();
        DatabaseLoader db = DatabaseLoader.getInstance();
        FoundedLeague f = db.getFoundedLeagues().stream()
                .filter(x -> "southern-league".equals(x.competitionDataId())).findFirst().orElse(null);
        assertNotNull(f, "the Southern League is a founded league in the data");
        assertEquals(FOUNDED, f.founded());
        assertEquals(9, f.founders().size());
        assertNull(Leagues.byDataId(g, "southern-league"), "not in an 1888 game");

        LeagueFoundingDay.Context ctx = new LeagueFoundingDay.Context(g, db, application.random(), null);
        g.setGameDate(FOUNDED.minusDays(1));
        assertTrue(LeagueFoundingDay.daily(ctx, g.getGameDate()).stream()
                .noneMatch(l -> l.getDataId().startsWith("southern-league")), "nothing the day before");
        g.setGameDate(FOUNDED);
        List<League> founded = LeagueFoundingDay.daily(ctx, g.getGameDate());
        assertEquals(2, founded.stream().filter(l -> l.getDataId().startsWith("southern-league")).count(),
                "both Southern League divisions on the day");
        League one = founded.stream().filter(l -> "southern-league".equals(l.getDataId())).findFirst().orElseThrow();
        assertEquals(9, one.getLeagueClubs().size());
        Set<Long> fixtures = new HashSet<>();
        for (Club c : one.getLeagueClubs()) {
            assertNotNull(g.getClubById(c.getId()), c.getName() + " entered the world");
            assertTrue(c.getPlayers().size() >= 11, c.getName() + " fields eleven");
            for (Match m : c.getScheduledMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH) {
                    fixtures.add(m.getId());
                    LocalDate d = m.getMatchDateTime().toLocalDate();
                    assertFalse(d.isBefore(LocalDate.of(1894, 9, 1)), d.toString());
                    assertFalse(d.isAfter(LocalDate.of(1895, 6, 30)), d.toString());
                }
            }
        }
        assertEquals(72, fixtures.size(), "a double round robin of 9 clubs");
    }

    /**
     * The rollover from 1893-94: the bot plays its career to the first Saturday of the 1894-95 League; the Southern
     * League is founded by its data on the way and has played its opening day, the pack's calendar is the game's.
     */
    @Test
    @org.junit.jupiter.api.Tag("slow")
    void aCareerRollsIntoEighteenNinetyFourWithTheSouthernLeague() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        LocalDate until = LocalDate.of(1894, 9, 3);
        for (int guard = 0; guard < 3000 && g.getGameDate().toLocalDate().isBefore(until); guard++) {
            bot.playDay();
        }
        assertFalse(g.getGameDate().toLocalDate().isBefore(until), "the career reached 3 September 1894");
        League one = Leagues.byDataId(g, "southern-league");
        League two = Leagues.byDataId(g, "southern-league-second");
        assertNotNull(one, "the Southern League exists");
        assertNotNull(two, "Division Two exists");
        assertEquals(9, one.getLeagueClubs().size());
        assertEquals(7, two.getLeagueClubs().size());
        assertTrue(one.getLeagueClubs().stream().mapToInt(Club::getMatchesPlayed).sum() > 0, "its opening day was played");
        assertNotNull(Leagues.byDataId(g, "football-league"), "the Football League plays on");
        assertNotNull(Leagues.byDataId(g, "football-league-second"), "and so does its Second Division");
    }
}
