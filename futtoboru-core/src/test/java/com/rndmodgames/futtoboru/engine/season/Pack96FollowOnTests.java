package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.autotest.PlayerBot;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.CupFormat;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * PACK-96 (D61 L1): the 1896-97 follow-on pack {@code season-1896-97}: the real calendar, the FA Cup format, two
 * League divisions of 16, the Southern League (12 + 13) and the test matches as editions of the season. Not a New Game start.
 */
class Pack96FollowOnTests extends BaseTest {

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
    void theFollowOnPackGivesEighteenNinetySixItsRulesButNoStart() {
        newGame();
        GameData data = DatabaseLoader.getInstance().getGameData();
        assertNotNull(data.get(GameData.SEASON, "1896-97"), "1896-97 is loaded");
        assertFalse(data.isStartSeason("1896-97"), "a follow-on season is not offered at New Game");
        assertEquals(1896, ContractCalendar.seasonOf(LocalDate.of(1896, 5, 1)), "1 May 1896 is 1896-97");
        assertEquals(LocalDate.of(1896, 9, 5), SeasonCalendar.forSeason(1896, "england").leagueOpening(),
                "the first First Division Saturday of 1896-97");
        CupFormat cup = data.cupFormat("fa-cup", "1896-97");
        assertNotNull(cup, "the 1896-97 FA Cup format");
        assertEquals(32, cup.properClubs(), "32 clubs in the first round proper");
    }

    @Test
    void theSeasonHoldsTheLeagueTheSouthernLeagueAndTheTestMatches() {
        newGame();
        GameData data = DatabaseLoader.getInstance().getGameData();
        for (String id : List.of("football-league-1896-97", "football-league-second-1896-97", "southern-league-1896-97",
                "southern-league-second-1896-97", "football-league-test-matches-1896-97")) {
            assertNotNull(data.get(GameData.EDITION, id), id);
        }
        assertEquals(16, data.get(GameData.EDITION, "football-league-1896-97").refs("participants").size());
        assertEquals(16, data.get(GameData.EDITION, "football-league-second-1896-97").refs("participants").size());
        assertEquals(12, data.get(GameData.EDITION, "southern-league-1896-97").refs("participants").size());
        assertEquals(13, data.get(GameData.EDITION, "southern-league-second-1896-97").refs("participants").size());
    }

    /** The rollover from 1895-96: the bot plays to the first League Saturday of 1896-97, nothing breaks on the way. */
    @Test
    @org.junit.jupiter.api.Tag("slow")
    void aCareerRollsIntoEighteenNinetySix() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        LocalDate until = LocalDate.of(1896, 9, 8);
        for (int guard = 0; guard < 4000 && g.getGameDate().toLocalDate().isBefore(until); guard++) {
            bot.playDay();
        }
        assertFalse(g.getGameDate().toLocalDate().isBefore(until), "the career reached 8 September 1896");
        League one = Leagues.byDataId(g, "southern-league");
        League two = Leagues.byDataId(g, "southern-league-second");
        assertNotNull(one, "the Southern League exists");
        assertNotNull(two, "Division Two exists");
        // sizes of a career that carries the 1894 founders on; if FIX-LEAGUE-ENTRY lands, the 1896-97 edition (12 + 13) is taken instead: re-pin to 12 and 13
        assertEquals(9, one.getLeagueClubs().size(), "the 1894 founders carry on (no entry rule yet)");
        assertEquals(7, two.getLeagueClubs().size());
        assertTrue(one.getLeagueClubs().stream().mapToInt(Club::getMatchesPlayed).sum() > 0, "its opening day was played");
        assertEquals(16, Leagues.byDataId(g, "football-league").getLeagueClubs().size());
        assertEquals(16, Leagues.byDataId(g, "football-league-second").getLeagueClubs().size());
    }
}
