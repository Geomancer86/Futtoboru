package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.DayOfWeek;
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
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.FoundedLeague;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * PACK-90 (D61 L1, "Over the Border"): the 1890-91 follow-on pack {@code season-1890-91}. A career that reaches
 * 1890-91 plays it by the pack's rules (its own calendar and wage bands), the season is not a New Game start, and the
 * Irish League is founded by its data on 14 March 1890 as an AI league (as the Scottish League, SCO-1890): its eight
 * founders enter the world that day and play 1890-91 on Ireland's calendar (6 September 1890 to 25 April 1891).
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class IrishLeagueFoundingTests extends BaseTest {

    static final String IRISH = "irish-league";
    static final LocalDateTime FOUNDED = LocalDateTime.of(1890, 3, 14, 0, 0);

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
        return db.getFoundedLeagues().stream().filter(f -> IRISH.equals(f.competitionDataId())).findFirst().orElse(null);
    }

    @Test
    void theFollowOnPackGivesTheSeasonItsRulesButNoStart() {
        newGame();
        GameData data = DatabaseLoader.getInstance().getGameData();
        assertNotNull(data.get(GameData.SEASON, "1890-91"), "1890-91 is loaded");
        // SCOT-PLAY-1 made 1890-91 a start (the Scottish career); the pack still gives England its rules below
        assertTrue(data.isStartSeason("1890-91"), "1890-91 is offered at New Game since SCOT-PLAY-1 (Scottish start)");
        assertEquals(LocalDate.of(1890, 9, 6), SeasonCalendar.forSeason(1890, "england").leagueOpening(),
                "the real first League Saturday of 1890-91");
        BigDecimal top1890 = leagueTop(1890);
        BigDecimal top1889 = leagueTop(1889);
        assertTrue(top1890.compareTo(top1889) > 0, "the 1890-91 League top wage (100) is the pack's, not 1889-90's (50): "
                + top1890 + " v " + top1889);
    }

    private static BigDecimal leagueTop(int year) {
        ContractBand league = DatabaseLoader.getInstance().getContractBands(year).stream()
                .filter(b -> "league".equals(b.getStanding())).findFirst().orElse(null);
        assertNotNull(league, "a League band for " + year);
        return league.getSeasonWageMax();
    }

    @Test
    void irelandHasItsOwnCalendar() {
        newGame();
        SeasonCalendar c = SeasonCalendar.forSeason(1890, "ireland");
        assertEquals(LocalDate.of(1890, 9, 6), c.leagueOpening());
        assertEquals(LocalDate.of(1891, 4, 25), c.leagueClosing());
        assertEquals(LocalDate.of(1891, 6, 1), c.rolloverDay());
        assertEquals("1890-91", c.label());
        assertEquals(1890, LeagueFoundingDay.firstSeason(FOUNDED.toLocalDate(), "ireland"));
    }

    @Test
    void theLeagueIsFoundedOnItsDayWithItsEightClubsAndFixtures() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        DatabaseLoader db = DatabaseLoader.getInstance();
        FoundedLeague f = founded(db);
        assertNotNull(f, "the Irish League is a founded league in the data");
        assertEquals(FOUNDED, f.founded());
        assertEquals("ireland", f.countryDataId());
        assertEquals(8, f.founders().size());
        assertNull(Leagues.byDataId(g, IRISH), "not in an 1888 game");

        LeagueFoundingDay.Context ctx = new LeagueFoundingDay.Context(g, db, application.random(), null);
        g.setGameDate(FOUNDED.minusDays(1));
        assertTrue(LeagueFoundingDay.daily(ctx, g.getGameDate()).isEmpty(), "nothing the day before");
        g.setGameDate(FOUNDED);
        List<League> leagues = LeagueFoundingDay.daily(ctx, g.getGameDate());
        assertEquals(1, leagues.size(), "only the Irish League on 14 March 1890");
        League il = leagues.get(0);
        assertEquals("Irish League", il.getName());
        assertEquals("ireland", il.getCountryDataId());
        assertEquals(8, il.getLeagueClubs().size());
        for (Club c : il.getLeagueClubs()) {
            assertNotNull(g.getClubById(c.getId()), c.getName() + " entered the world");
            assertTrue(c.getPlayers().size() >= 11, c.getName() + " fields eleven");
        }
        Set<Long> fixtures = new HashSet<>();
        for (Club c : il.getLeagueClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH) {
                    fixtures.add(m.getId());
                    LocalDate d = m.getMatchDateTime().toLocalDate();
                    assertFalse(d.isBefore(LocalDate.of(1890, 9, 6)), d.toString());
                    assertFalse(d.isAfter(LocalDate.of(1891, 4, 25)), d.toString());
                    assertEquals(DayOfWeek.SATURDAY, d.getDayOfWeek(), d.toString());
                }
            }
        }
        assertEquals(56, fixtures.size(), "a double round robin of 8 clubs, 14 games each");
    }

    /** FIX-IRISH1890: founding follows the career's ticked countries, also in a game that was saved and loaded. */
    @Test
    void theLeagueIsFoundedOnlyWhereIrelandIsTicked() {
        SaveGame g = newGame().game();
        DatabaseLoader db = DatabaseLoader.getInstance();
        g.setGameDate(FOUNDED);
        assertEquals(1, LeagueFoundingDay.daily(new LeagueFoundingDay.Context(g, db, application.random(), null),
                g.getGameDate()).size(), "Ireland ticked: founded");
        SaveGame without = newGame().game();
        without.getSelectedCountries().removeIf(c -> "ireland".equals(c.getDataId()));
        without.setGameDate(FOUNDED);
        assertTrue(LeagueFoundingDay.daily(new LeagueFoundingDay.Context(without, db, application.random(), null),
                without.getGameDate()).isEmpty(), "Ireland not ticked: no Irish League");
    }

    /**
     * PACK-89 (the 1888 bot's "squad man has no engagement" on 17 March 1890): a founder short of men in mid-season
     * (Clarence has no squad in the data) engages every man it signs from the founding day, not from 1 May.
     */
    @Test
    void aFounderShortOfMenMidSeasonEngagesThemFromTheFoundingDay() {
        SaveGame g = newGame().game();
        DatabaseLoader db = DatabaseLoader.getInstance();
        LeagueFoundingDay.Context ctx = new LeagueFoundingDay.Context(g, db, application.random(), null);
        g.setGameDate(FOUNDED);
        League il = LeagueFoundingDay.daily(ctx, g.getGameDate()).get(0);
        Club clarence = il.getLeagueClubs().stream().filter(c -> "clarence".equals(c.getDataId())).findFirst()
                .orElseThrow();
        assertTrue(clarence.getPlayers().size() >= 11, "Clarence signed its men");
        for (com.rndmodgames.futtoboru.data.Player p : clarence.getPlayers()) {
            com.rndmodgames.futtoboru.data.PlayerContract k = clarence.getPlayerContracts().stream()
                    .filter(c -> c != null && Boolean.TRUE.equals(c.getIsActive()) && p.getId().equals(c.getPlayerId()))
                    .findFirst().orElse(null);
            assertNotNull(k, p.getId() + " has an engagement");
            assertFalse(k.getStartDate().isAfter(FOUNDED), p.getId() + " engaged from " + k.getStartDate());
            assertTrue(k.getEndDate().isAfter(FOUNDED), p.getId() + " engaged to " + k.getEndDate());
        }
    }

    /**
     * FIX-SOAK175 (Jenkins soak #175, save/load equality in 1890-91): a founder already in the game (Linfield) joins
     * the league as the game's own club object, not the database's copy, so the table counts the points its matches
     * score and the save (which stores clubs by id) loads back the same table.
     */
    @Test
    void aFounderAlreadyInTheGameJoinsAsTheGamesOwnClub() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        DatabaseLoader db = DatabaseLoader.getInstance();
        Club record = db.getClubByDataId("linfield");
        assertNotNull(record, "Linfield is in the data");
        // the game holds its own Linfield object, apart from the database's (as after a pack reload in a long career)
        Club inGame = shallowCopy(g.getClubById(record.getId()));
        g.getAllClubs().replaceAll(c -> c != null && record.getId().equals(c.getId()) ? inGame : c);
        assertTrue(g.getClubById(record.getId()) == inGame && inGame != record);

        g.setGameDate(FOUNDED);
        League il = LeagueFoundingDay.daily(new LeagueFoundingDay.Context(g, db, application.random(), null),
                g.getGameDate()).get(0);
        for (Club c : il.getLeagueClubs()) {
            assertTrue(g.getClubById(c.getId()) == c, c.getName() + " is listed as the game's own club object");
        }
        assertTrue(il.getLeagueClubs().contains(inGame), "Linfield is the game's Linfield");
    }

    /**
     * FIX-SOAK-LINFIELD (Windows Soak #174-178, seed 101: "1890-03-17 Irish League Linfield: played 15 of 14"): a club
     * joining a league starts a fresh row in its table. Linfield came from the Alliance with 15 games on its record and
     * the Irish League's 14-game table showed them.
     */
    @Test
    void aFounderStartsTheNewLeagueOnAFreshRow() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        DatabaseLoader db = DatabaseLoader.getInstance();
        Club linfield = g.getClubById(db.getClubByDataId("linfield").getId());
        linfield.setMatchesPlayed(15);
        linfield.setMatchesWon(8);
        linfield.setMatchesDrawn(3);
        linfield.setMatchesLost(4);
        linfield.setGoalsScored(30);
        linfield.setGoalsConceded(20);
        linfield.setPoints(19);

        g.setGameDate(FOUNDED);
        League il = LeagueFoundingDay.daily(new LeagueFoundingDay.Context(g, db, application.random(), null),
                g.getGameDate()).get(0);
        assertTrue(il.getLeagueClubs().contains(linfield));
        assertEquals(0, linfield.getMatchesPlayed(), "Linfield's old record is not its Irish League row");
        assertEquals(0, linfield.getPoints());
        assertEquals(0, linfield.getGoalsScored());
        com.rndmodgames.futtoboru.autotest.GameInvariants.tables("founding day", g); // the soak's SeasonGuards check
    }

    /** FIX-SOAK-LINFIELD, the class: any move to another league starts a fresh row; staying in one keeps the row. */
    @Test
    void joiningAnotherLeagueStartsAFreshRow() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        Club club = g.getClubById(DatabaseLoader.getInstance().getClubByDataId("linfield").getId());
        League first = testLeague("First");
        League other = testLeague("Other");
        g.getMainAuthority().getLeagues().add(first);
        g.getMainAuthority().getLeagues().add(other);
        try {
            Leagues.join(g, first, club);
            club.setMatchesPlayed(5);
            club.setMatchesWon(5);
            club.setPoints(10);
            club.setGoalsScored(12);
            Leagues.join(g, first, club);
            assertEquals(5, club.getMatchesPlayed(), "already listed: its row stays");

            Leagues.join(g, other, club);
            assertFalse(Leagues.lists(first, club));
            assertEquals(0, club.getMatchesPlayed());
            assertEquals(0, club.getMatchesWon());
            assertEquals(0, club.getPoints());
            assertEquals(0, club.getGoalsScored());
        } finally {
            g.getMainAuthority().getLeagues().remove(first);
            g.getMainAuthority().getLeagues().remove(other);
        }
    }

    private static League testLeague(String name) {
        League l = new League();
        l.setName(name);
        l.setLeagueClubs(new java.util.ArrayList<>());
        return l;
    }

    private static Club shallowCopy(Club from) {
        try {
            Club to = new Club();
            for (Class<?> k = Club.class; k != Object.class; k = k.getSuperclass()) {
                for (java.lang.reflect.Field field : k.getDeclaredFields()) {
                    if (!java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                        field.setAccessible(true);
                        field.set(to, field.get(from));
                    }
                }
            }
            return to;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
