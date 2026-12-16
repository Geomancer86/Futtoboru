package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
 * PACK-95 (D61 L1): the 1895-96 follow-on pack {@code season-1895-96}: the real calendar, the FA Cup format, two
 * League divisions of 16, the Southern League (10 + 9) and the test matches as editions of the season. The referee's
 * full control (core event ifab-1895-referee-full-control, 1 Sep 1895) fires in this season (PackALawsTest pins the
 * rule). Not a New Game start.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class Pack95FollowOnTests extends BaseTest {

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
    void theFollowOnPackGivesEighteenNinetyFiveItsRulesButNoStart() {
        newGame();
        GameData data = DatabaseLoader.getInstance().getGameData();
        assertNotNull(data.get(GameData.SEASON, "1895-96"), "1895-96 is loaded");
        assertFalse(data.isStartSeason("1895-96"), "a follow-on season is not offered at New Game");
        assertEquals(1895, ContractCalendar.seasonOf(LocalDate.of(1895, 5, 1)), "1 May 1895 is 1895-96");
        assertEquals(LocalDate.of(1895, 9, 7), SeasonCalendar.forSeason(1895, "england").leagueOpening(),
                "the first First Division Saturday of 1895-96");
        CupFormat cup = data.cupFormat("fa-cup", "1895-96");
        assertNotNull(cup, "the 1895-96 FA Cup format");
        assertEquals(32, cup.properClubs(), "32 clubs in the first round proper");
    }

    @Test
    void theSeasonHoldsTheLeagueTheSouthernLeagueAndTheTestMatches() {
        newGame();
        GameData data = DatabaseLoader.getInstance().getGameData();
        for (String id : List.of("football-league-1895-96", "football-league-second-1895-96", "southern-league-1895-96",
                "southern-league-second-1895-96", "football-league-test-matches-1895-96")) {
            assertNotNull(data.get(GameData.EDITION, id), id);
        }
        assertEquals(16, data.get(GameData.EDITION, "football-league-1895-96").refs("participants").size());
        assertEquals(16, data.get(GameData.EDITION, "football-league-second-1895-96").refs("participants").size());
        assertEquals(10, data.get(GameData.EDITION, "southern-league-1895-96").refs("participants").size());
        assertEquals(9, data.get(GameData.EDITION, "southern-league-second-1895-96").refs("participants").size());
    }

    /** The rollover from 1894-95: the bot plays to the first League Saturday of 1895-96, nothing breaks on the way. */
    @Test
    @org.junit.jupiter.api.Tag("slow")
    void aCareerRollsIntoEighteenNinetyFive() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        LocalDate until = LocalDate.of(1895, 9, 9);
        for (int guard = 0; guard < 4000 && g.getGameDate().toLocalDate().isBefore(until); guard++) {
            bot.playDay();
        }
        assertFalse(g.getGameDate().toLocalDate().isBefore(until), "the career reached 9 September 1895");
        League one = Leagues.byDataId(g, "southern-league");
        League two = Leagues.byDataId(g, "southern-league-second");
        assertNotNull(one, "the Southern League exists");
        assertNotNull(two, "Division Two exists");
        assertEquals(10, one.getLeagueClubs().size(), "Division One: the 1895-96 edition (New Brompton up; the career may manage a member)");
        assertEquals(9, two.getLeagueClubs().size(), "Division Two: the 1895-96 edition (three newcomers)");
        assertTrue(one.getLeagueClubs().stream().mapToInt(Club::getMatchesPlayed).sum() > 0, "its opening day was played");
        assertEquals(16, Leagues.byDataId(g, "football-league").getLeagueClubs().size());
        assertEquals(16, Leagues.byDataId(g, "football-league-second").getLeagueClubs().size());
    }
}
