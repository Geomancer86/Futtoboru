package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.autotest.PlayerBot;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.FoundedLeague;

/**
 * SCO-1890 (D58, D60 P2): the Scottish League is founded by its data on 30 April 1890. Its eleven founders wait in the
 * database (built as of that day) and are not in an 1888 game; on the day they enter the world, the league joins the
 * game with its 1890-91 season on Scotland's calendar (16 August 1890 to 9 May 1891) and 110 fixtures; Scotland rolls
 * over on 1 June, not England's 1 May.
 */
class ScottishLeagueFoundingTests extends BaseTest {

    static final String SCOTTISH = "scottish-league";
    static final LocalDateTime FOUNDED = LocalDateTime.of(1890, 4, 30, 0, 0);

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static PlayerBot newGame() {
        PlayerBot.Strategy s = new PlayerBot.Strategy();
        s.clubDataId = "nottingham-forest";
        s.alsoCountries = List.of("scotland", "ireland");
        return PlayerBot.newGame(1888L, s);
    }

    private static FoundedLeague founded(DatabaseLoader db) {
        for (FoundedLeague f : db.getFoundedLeagues()) {
            if (SCOTTISH.equals(f.competitionDataId())) {
                return f;
            }
        }
        return null;
    }

    @Test
    void scotlandHasItsOwnCalendarAndRolloverDay() {
        newGame(); // the database (and with it the calendars) of a new game
        SeasonCalendar c = SeasonCalendar.forSeason(1890, "scotland");
        assertEquals(LocalDate.of(1890, 8, 16), c.leagueOpening());
        assertEquals(LocalDate.of(1891, 5, 9), c.leagueClosing());
        assertEquals(LocalDate.of(1891, 6, 1), c.rolloverDay(), "Scotland rolls over on 1 June");
        assertEquals(LocalDate.of(1890, 4, 30), c.foundingDay());
        assertEquals("1890-91", c.label());
        assertEquals(1890, LeagueFoundingDay.firstSeason(LocalDate.of(1890, 4, 30), "scotland"));
        assertEquals(1890, SeasonCalendar.startYearOf(LocalDate.of(1891, 5, 31), "scotland"));
        assertEquals(1891, SeasonCalendar.startYearOf(LocalDate.of(1891, 6, 1), "scotland"));
        assertEquals(LocalDate.of(1889, 5, 1), SeasonCalendar.forSeason(1888).rolloverDay(), "England unchanged");
        // PACK-90: the 1890-91 pack's own calendar (the real first League Saturday, 6 Sep 1890)
        assertEquals(LocalDate.of(1890, 9, 6), SeasonCalendar.forSeason(1890, "england").leagueOpening());
    }

    @Test
    void theFoundersWaitInTheDatabaseAndAreNotInAnEighteenEightyEightGame() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        DatabaseLoader db = DatabaseLoader.getInstance();
        FoundedLeague f = founded(db);
        assertNotNull(f, "the Scottish League is a founded league in the data");
        assertEquals(FOUNDED, f.founded());
        assertEquals("scotland", f.countryDataId());
        assertEquals(11, f.founders().size());
        for (String id : f.founders()) {
            assertTrue(db.entersLater(id), id);
            Club club = db.getClubByDataId(id);
            assertNotNull(club, id + " has a squad");
            assertTrue(club.getPlayers().size() >= 16, id + ": " + club.getPlayers().size() + " men");
            assertNotNull(club.getStadium(), id + " has a ground");
            assertTrue(club.getStadium().getCapacity() > 0, id);
            assertEquals("scotland", club.getCountry().getDataId());
            assertNull(g.getClubById(club.getId()), id + " is not in the 1888 world");
            for (PlayerContract c : club.getPlayerContracts()) {
                assertEquals(LocalDate.of(1891, 4, 30), c.getEndDate().toLocalDate(), id + ": engaged for 1890-91");
            }
        }
        assertFalse(db.entersLater("preston-north-end"));
        assertNull(Leagues.byDataId(g, SCOTTISH));
        for (Competition c : g.getAllLeagues()) {
            assertFalse(SCOTTISH.equals(c.getDataId()), "no Scottish League record before its founding");
        }
    }

    /** SCO-SQ: every founder fields real men from the data (not generated fillers), before and after the founding day. */
    @Test
    void theFoundersFieldRealMenFromTheData() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        DatabaseLoader db = DatabaseLoader.getInstance();
        for (String id : founded(db).founders()) {
            assertTrue(realMen(db.getClubByDataId(id)) >= 14, id + " real men in the database");
        }
        LeagueFoundingDay.Context ctx = new LeagueFoundingDay.Context(g, db, application.random(), null);
        g.setGameDate(FOUNDED);
        League sl = scottish(LeagueFoundingDay.daily(ctx, g.getGameDate()));
        for (Club c : sl.getLeagueClubs()) {
            assertTrue(realMen(c) >= 14, c.getName() + " real men in the career");
        }
    }

    private static League scottish(List<League> leagues) {
        return leagues.stream().filter(l -> SCOTTISH.equals(l.getDataId())).findFirst().orElse(null);
    }

    private static long realMen(Club club) {
        return club.getPlayers().stream().filter(p -> p.getPerson() != null && p.getPerson().getDataId() != null).count();
    }

    @Test
    void theLeagueIsFoundedOnItsDayWithItsFirstSeasonAndFixtures() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        DatabaseLoader db = DatabaseLoader.getInstance();
        LeagueFoundingDay.Context ctx = new LeagueFoundingDay.Context(g, db, application.random(), null);
        int clubs = g.getAllClubs().size();

        g.setGameDate(FOUNDED.minusDays(1));
        // PACK-90: the Irish League (14 March 1890) is founded when the day jumps past it; Scotland waits
        assertNull(scottish(LeagueFoundingDay.daily(ctx, g.getGameDate())), "nothing the day before");
        clubs = g.getAllClubs().size(); // the Irish founders who entered on that call

        g.setGameDate(FOUNDED);
        List<League> founded = LeagueFoundingDay.daily(ctx, g.getGameDate());
        League sl = scottish(founded);
        assertNotNull(sl);
        assertEquals("Scottish League", sl.getName());
        assertEquals("scotland", sl.getCountryDataId());
        assertTrue(g.getMainAuthority().getLeagues().contains(sl));
        assertEquals(sl, Leagues.byDataId(g, SCOTTISH));
        assertEquals(11, sl.getLeagueClubs().size());
        assertEquals(1, founded.size());
        // PACK-89 re-pin: the 19 league-less Scottish clubs enter the same day (LeaguelessClubsTests)
        assertEquals(clubs + 11 + 19, g.getAllClubs().size(), "the founders enter the world");
        assertTrue(Leagues.inTwoLeagues(g).isEmpty());
        for (Club c : sl.getLeagueClubs()) {
            assertNotNull(g.getClubById(c.getId()));
            assertNotNull(c.getCommittee(), c.getName() + " has its committee");
        }

        assertEquals(1, sl.getEditions().size());
        CompetitionEdition first = sl.getEditions().get(0);
        assertEquals("Scottish League 1890-91", first.getName());
        assertEquals(LocalDate.of(1890, 8, 16), first.getStartDate().toLocalDate());
        assertEquals(LocalDate.of(1891, 5, 9), first.getEndDate().toLocalDate());
        assertEquals(11, first.getParticipantClubsIds().size());

        Long competition = Leagues.competitionIdOf(g, sl);
        assertNotNull(competition, "the league's competition record joined the game");
        Set<Long> fixtures = new HashSet<>();
        Set<String> pairs = new HashSet<>();
        for (Club c : sl.getLeagueClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH) {
                    fixtures.add(m.getId());
                    pairs.add(m.getHomeClubId() + ">" + m.getAwayClubId());
                    assertEquals(competition, m.getCompetitionId());
                    LocalDate d = m.getMatchDateTime().toLocalDate();
                    assertFalse(d.isBefore(LocalDate.of(1890, 8, 16)), d.toString());
                    assertFalse(d.isAfter(LocalDate.of(1891, 5, 9)), d.toString());
                    assertEquals(DayOfWeek.SATURDAY, d.getDayOfWeek(), d.toString());
                }
            }
        }
        assertEquals(110, fixtures.size(), "a double round robin of 11 clubs");
        assertEquals(110, pairs.size(), "each club at home to each other once");

        assertTrue(LeagueFoundingDay.daily(ctx, FOUNDED.plusDays(1)).isEmpty(), "founded once");
        assertEquals(1, Leagues.all(g).stream().filter(l -> SCOTTISH.equals(l.getDataId())).count());
    }
}
