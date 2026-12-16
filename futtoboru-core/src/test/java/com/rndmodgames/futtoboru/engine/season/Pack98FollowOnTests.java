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
 * PACK-98 (D61 L1): the 1898-99 follow-on pack {@code season-1898-99}: the real calendar, the FA Cup format, two
 * League divisions of 18 (automatic promotion and relegation replace the test matches) and the Southern League (13 + 12)
 * as editions of the season. The pack is also the 1898-99 New Game start (StartSeason1898Tests); a career rolling from 1897-98 enters it.
 */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class Pack98FollowOnTests extends BaseTest {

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
    void thePackGivesEighteenNinetyEightItsRules() {
        newGame();
        GameData data = DatabaseLoader.getInstance().getGameData();
        assertNotNull(data.get(GameData.SEASON, "1898-99"), "1898-99 is loaded");
        assertTrue(data.isStartSeason("1898-99"), "the season is also a New Game start");
        assertEquals(1898, ContractCalendar.seasonOf(LocalDate.of(1898, 5, 1)), "1 May 1898 is 1898-99");
        assertEquals(LocalDate.of(1898, 9, 3), SeasonCalendar.forSeason(1898, "england").leagueOpening(),
                "the first First Division Saturday of 1898-99");
        CupFormat cup = data.cupFormat("fa-cup", "1898-99");
        assertNotNull(cup, "the 1898-99 FA Cup format");
        assertEquals(32, cup.properClubs(), "32 clubs in the first round proper");
    }

    @Test
    void theSeasonHoldsTheLeagueTheSouthernLeagueAndTheTestMatches() {
        newGame();
        GameData data = DatabaseLoader.getInstance().getGameData();
        for (String id : List.of("football-league-1898-99", "football-league-second-1898-99", "southern-league-1898-99",
                "southern-league-second-1898-99")) {
            assertNotNull(data.get(GameData.EDITION, id), id);
        }
        assertEquals(18, data.get(GameData.EDITION, "football-league-1898-99").refs("participants").size());
        assertEquals(18, data.get(GameData.EDITION, "football-league-second-1898-99").refs("participants").size());
        assertEquals(13, data.get(GameData.EDITION, "southern-league-1898-99").refs("participants").size());
        assertEquals(18, data.get(GameData.EDITION, "southern-league-second-1898-99").refs("participants").size());
    }

    /** RS-01: Division Two is two sections, London 12 and South-West 6, and the section winners play off for the title. */
    @Test
    void divisionTwoIsTheLondonAndSouthWestSections() {
        newGame();
        GameData data = DatabaseLoader.getInstance().getGameData();
        LeagueSections.Plan plan = LeagueSections.of(data.get(GameData.EDITION, "southern-league-second-1898-99"));
        assertEquals(2, plan.sections().size());
        assertEquals("London Section", plan.sections().get(0).name());
        assertEquals(12, plan.sections().get(0).clubs().size());
        assertEquals("South-West Section", plan.sections().get(1).name());
        assertEquals(List.of("cowes", "ryde", "freemantle", "sandown-bay", "eastleigh-athletic", "andover"),
                plan.sections().get(1).clubs(), "the printed South-West table, in order");
        assertEquals(LeagueSections.PLAY_OFF, plan.champion());
        for (String club : plan.sections().get(1).clubs()) {
            assertNotNull(data.get(GameData.CLUB, club), club + " is a club of the world");
        }
    }

    /** The rollover from 1897-98: the bot plays past the opening Saturday (3 Sep) of 1898-99, nothing breaks on the way. */
    @Test
    @org.junit.jupiter.api.Tag("slow")
    void aCareerRollsIntoEighteenNinetyEight() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        LocalDate until = LocalDate.of(1898, 9, 8);
        for (int guard = 0; guard < 4000 && g.getGameDate().toLocalDate().isBefore(until); guard++) {
            bot.playDay();
        }
        assertFalse(g.getGameDate().toLocalDate().isBefore(until), "the career reached 8 September 1898");
        League one = Leagues.byDataId(g, "southern-league");
        League two = Leagues.byDataId(g, "southern-league-second");
        assertNotNull(one, "the Southern League exists");
        assertNotNull(two, "Division Two exists");
        assertEquals(13, one.getLeagueClubs().size(), "Division One: the 1898-99 edition (FIX-SOUTHERN-ROLL)");
        // RS-01: London 12 + South-West 6. FIX-SECTION-VOTE (D31): the division is drawn after the League's AGM
        // (the period's order: elections in May and June, fixtures later); a club of the edition that the running
        // career's vote elected to the League (seed 1888: Wycombe Wanderers) stays there and the edition is drawn
        // without it, no club invented in its place: exactly 18 less the clubs elected away
        GameData data = DatabaseLoader.getInstance().getGameData();
        List<String> edition = data.get(GameData.EDITION, "southern-league-second-1898-99").refs("participants");
        long electedAway = g.getAllClubs().stream().filter(c -> edition.contains(c.getDataId()))
                .filter(c -> Leagues.of(g, c) != null && Leagues.of(g, c) != two).count();
        assertEquals(18 - electedAway, two.getLeagueClubs().size(), "Division Two after the 1898 AGM");
        for (String sw : List.of("cowes", "ryde", "freemantle", "sandown-bay", "eastleigh-athletic", "andover")) {
            assertTrue(two.getLeagueClubs().stream().anyMatch(c -> sw.equals(c.getDataId())), sw + " in Division Two");
        }
        // the sections hold exactly the division's clubs, and no fixture is against a club outside its section
        List<List<Club>> groups = LeagueSections.groups(two, g.getGameDate());
        assertEquals(2, groups.size(), "London and South-West");
        assertEquals(two.getLeagueClubs().size(), groups.get(0).size() + groups.get(1).size());
        for (List<Club> section : groups) {
            for (Club c : section) {
                for (com.rndmodgames.futtoboru.data.Match m : c.getScheduledMatches()) {
                    if (m.getMatchType() != null && m.getMatchType() == com.rndmodgames.futtoboru.data.Match.LEAGUE_MATCH) {
                        Long other = c.getId().equals(m.getHomeClubId()) ? m.getAwayClubId() : m.getHomeClubId();
                        assertTrue(section.stream().anyMatch(s -> s.getId().equals(other)),
                                c.getName() + ": a fixture against a club outside its section");
                    }
                }
            }
        }
        assertTrue(one.getLeagueClubs().stream().mapToInt(Club::getMatchesPlayed).sum() > 0, "its opening day was played");
        assertEquals(18, Leagues.byDataId(g, "football-league").getLeagueClubs().size());
        // the Second Division's 1898 intake is the simulated AGM vote of the running career (SEASON_PACKS design choice 3), not the real 18
        int second = Leagues.byDataId(g, "football-league-second").getLeagueClubs().size();
        assertTrue(second >= 16 && second <= 18, "Second Division after the 1898 AGM: " + second);
    }
}
