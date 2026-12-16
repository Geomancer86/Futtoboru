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
 * PACK-01 (D61 L1): the 1901-02 follow-on pack {@code season-1901-02}: the real calendar, the FA Cup format, two
 * League divisions of 18, and a Southern League that carries on AI-run (no sourced edition, open: R-SL-EDITIONS). Not a New Game start.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class Pack01FollowOnTests extends BaseTest {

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
    void theFollowOnPackGivesNineteenHundredItsRulesButNoStart() {
        newGame();
        GameData data = DatabaseLoader.getInstance().getGameData();
        assertNotNull(data.get(GameData.SEASON, "1901-02"), "1901-02 is loaded");
        assertFalse(data.isStartSeason("1901-02"), "a follow-on season is not offered at New Game");
        assertEquals(1901, ContractCalendar.seasonOf(LocalDate.of(1901, 5, 1)), "1 May 1901 is 1901-02");
        assertEquals(LocalDate.of(1901, 9, 7), SeasonCalendar.forSeason(1901, "england").leagueOpening(),
                "the first First Division Saturday of 1901-02");
        CupFormat cup = data.cupFormat("fa-cup", "1901-02");
        assertNotNull(cup, "the 1901-02 FA Cup format");
        assertEquals(32, cup.properClubs(), "32 clubs in the first round proper");
    }

    @Test
    void theSeasonHoldsTheTwoLeagueDivisionsOfEighteenAndTheCup() {
        newGame();
        GameData data = DatabaseLoader.getInstance().getGameData();
        for (String id : List.of("football-league-1901-02", "football-league-second-1901-02", "fa-cup-1901-02")) {
            assertNotNull(data.get(GameData.EDITION, id), id);
        }
        assertEquals(18, data.get(GameData.EDITION, "football-league-1901-02").refs("participants").size());
        assertEquals(18, data.get(GameData.EDITION, "football-league-second-1901-02").refs("participants").size());
        // automatic promotion and relegation replaced the Test matches in 1898-99: no Test-match edition
        assertNull(data.get(GameData.EDITION, "football-league-test-matches-1901-02"));
        // no sourced Southern League edition exists after 1897-98 (open: R-SL-EDITIONS): the AI-run league carries on
        assertNull(data.get(GameData.EDITION, "southern-league-1901-02"));
    }

    /** The rollover from 1900-01: the bot plays past the 1901-02 opening Saturday (7 Sep 1901), nothing breaks on the way. */
    @Test
    @org.junit.jupiter.api.Tag("slow")
    void aCareerRollsIntoNineteenOneTwo() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        LocalDate until = LocalDate.of(1901, 9, 12);
        for (int guard = 0; guard < 6000 && g.getGameDate().toLocalDate().isBefore(until); guard++) {
            bot.playDay();
        }
        assertFalse(g.getGameDate().toLocalDate().isBefore(until), "the career reached 12 September 1901");
        League one = Leagues.byDataId(g, "southern-league");
        League two = Leagues.byDataId(g, "southern-league-second");
        assertNotNull(one, "the Southern League exists");
        assertNotNull(two, "Division Two exists");
        assertTrue(one.getLeagueClubs().size() >= 10, "Division One carries on AI-run, size unsourced (open: R-SL-EDITIONS), now " + one.getLeagueClubs().size());
        assertTrue(two.getLeagueClubs().size() >= 10, "Division Two carries on AI-run, size unsourced (open: R-SL-EDITIONS), now " + two.getLeagueClubs().size());
        assertTrue(one.getLeagueClubs().stream().mapToInt(Club::getMatchesPlayed).sum() > 0, "its opening day was played");
        assertEquals(18, Leagues.byDataId(g, "football-league").getLeagueClubs().size());
        assertEquals(18, Leagues.byDataId(g, "football-league-second").getLeagueClubs().size());
    }
}
