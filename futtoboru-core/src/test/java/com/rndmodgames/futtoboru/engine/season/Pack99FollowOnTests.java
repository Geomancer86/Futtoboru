package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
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
 * PACK-99 (D61 L1): the 1899-1900 follow-on pack {@code season-1899-1900}: the real calendar, the FA Cup format, two
 * League divisions of 16, the Southern League (12 + 12) and the test matches as editions of the season. Not a New Game start.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class Pack99FollowOnTests extends BaseTest {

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
    void theFollowOnPackGivesEighteenNinetyNineItsRulesButNoStart() {
        newGame();
        GameData data = DatabaseLoader.getInstance().getGameData();
        assertNotNull(data.get(GameData.SEASON, "1899-1900"), "1899-1900 is loaded");
        assertFalse(data.isStartSeason("1899-1900"), "a follow-on season is not offered at New Game");
        assertEquals(1899, ContractCalendar.seasonOf(LocalDate.of(1899, 5, 1)), "1 May 1899 is 1899-1900");
        assertEquals(LocalDate.of(1899, 9, 2), SeasonCalendar.forSeason(1899, "england").leagueOpening(),
                "the first First Division Saturday of 1899-1900");
        CupFormat cup = data.cupFormat("fa-cup", "1899-1900");
        assertNotNull(cup, "the 1899-1900 FA Cup format");
        assertEquals(32, cup.properClubs(), "32 clubs in the first round proper");
    }

    @Test
    void theSeasonHoldsTheTwoLeagueDivisionsOfEighteenAndTheCup() {
        newGame();
        GameData data = DatabaseLoader.getInstance().getGameData();
        for (String id : List.of("football-league-1899-1900", "football-league-second-1899-1900", "fa-cup-1899-1900")) {
            assertNotNull(data.get(GameData.EDITION, id), id);
        }
        assertEquals(18, data.get(GameData.EDITION, "football-league-1899-1900").refs("participants").size());
        assertEquals(18, data.get(GameData.EDITION, "football-league-second-1899-1900").refs("participants").size());
        // automatic promotion and relegation replaced the Test matches in 1898-99: no Test-match edition
        assertNull(data.get(GameData.EDITION, "football-league-test-matches-1899-1900"));
        // no sourced Southern League edition exists for 1898-99 or 1899-1900 (R-407 stops at 1897-98): the AI-run league carries on
        assertNull(data.get(GameData.EDITION, "southern-league-1899-1900"));
    }

    /** The rollover from 1898-99: the bot plays to the Southern League opening Saturday (2 Sep) of 1899-1900, nothing breaks on the way. */
    @Test
    @org.junit.jupiter.api.Tag("slow")
    void aCareerRollsIntoEighteenNinetyNine() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        LocalDate until = LocalDate.of(1899, 9, 6);
        for (int guard = 0; guard < 5000 && g.getGameDate().toLocalDate().isBefore(until); guard++) {
            bot.playDay();
        }
        assertFalse(g.getGameDate().toLocalDate().isBefore(until), "the career reached 6 September 1899");
        League one = Leagues.byDataId(g, "southern-league");
        League two = Leagues.byDataId(g, "southern-league-second");
        assertNotNull(one, "the Southern League exists");
        assertNotNull(two, "Division Two exists");
        assertEquals(12, one.getLeagueClubs().size(), "Division One: the 1897-98 membership carries on (no sourced edition staged; open: R-SL-EDITIONS)");
        assertTrue(two.getLeagueClubs().size() >= 10, "Division Two carries on (12 in 1897-98), now " + two.getLeagueClubs().size());
        assertTrue(one.getLeagueClubs().stream().mapToInt(Club::getMatchesPlayed).sum() > 0, "its opening day was played");
        assertEquals(18, Leagues.byDataId(g, "football-league").getLeagueClubs().size());
        assertEquals(18, Leagues.byDataId(g, "football-league-second").getLeagueClubs().size());
    }
}
