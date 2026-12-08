package com.rndmodgames.futtoboru.tables.main;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.FinancialSnapshot;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * HOME-WIDGETS (2026-12-03 playtest): the four enriched home-screen cards, read from a small hand-built game with no
 * GL and no database. The VisUI widgets need a texture atlas and so cannot be built head-less; following the home
 * dashboard's own split (the data here, {@link HomeScreenTable} only lays it out), the widgets are proven through the
 * data that drives them: the opponent view (stars), the league slice and its expand cue, the balance cues and the
 * last-result context. The slice is bounded so it fits the card at any window (1280x720 up to 2560x1440). The star
 * mapping itself is covered by {@code PerceptionStarsTest} and {@code MatchPreviewDataTest}.
 */
class HomeWidgetsTests {

    private static final LocalDateTime TODAY = LocalDateTime.of(1888, 9, 8, 9, 0);

    private SaveGame game;
    private Person owner;
    private Club preston;
    private Club bolton;
    private League league;

    @BeforeEach
    void setUp() {
        game = new SaveGame();
        game.setGameDate(TODAY);

        owner = new Person();
        owner.setId(1_000_001L);
        owner.setName("William");
        owner.setLastname("Sudell");
        owner.setCurrentClubId(1L);
        game.setOwner(owner);

        preston = club(1L, "Preston North End", 5, 13, new BigDecimal("125.50"));
        bolton = club(2L, "Bolton Wanderers", 5, 4, BigDecimal.ZERO);
        game.getAllClubs().addAll(List.of(preston, bolton));

        league = new League();
        league.setId(10L);
        league.setName("Football League");
        league.setLeagueClubs(new ArrayList<>(List.of(bolton, preston)));
        preston.setCurrentLeague(league);
        bolton.setCurrentLeague(league);
        com.rndmodgames.futtoboru.data.Authority authority = new com.rndmodgames.futtoboru.data.Authority();
        authority.setLeagues(new ArrayList<>(List.of(league))); // so a league fixture resolves its name
        game.setMainAuthority(authority);



        Competition cup = new Competition();
        cup.setId(20L);
        cup.setName("FA Cup");
        game.getAllCups().add(cup);
    }

    private static Club club(long id, String name, int played, int points, BigDecimal balance) {
        Club club = new Club(name);
        club.setId(id);
        club.setMatchesPlayed(played);
        club.setPoints(points);
        club.setClubBalance(balance);
        club.setScheduledMatches(new ArrayList<>());
        club.setPlayedMatches(new ArrayList<>());
        return club;
    }

    private static Match match(long id, Club home, Club away, LocalDateTime date, int type, Long competitionId) {
        Match match = new Match();
        match.setId(id);
        match.setHomeClubId(home != null ? home.getId() : null);
        match.setAwayClubId(away != null ? away.getId() : null);
        match.setMatchDateTime(date);
        match.setMatchType(type);
        match.setCompetitionId(competitionId);
        match.setIsPlayed(false);
        return match;
    }

    // ------------------------------------------------------------- next fixture: opponent view (words + stars)

    @Test
    void opponentViewIsOurClubsReadOfTheNextOpponent() {
        preston.getScheduledMatches().add(match(1, preston, bolton, TODAY.plusDays(7), Match.LEAGUE_MATCH, 10L));
        HomeDashboard.OpponentView view = HomeDashboard.opponentView(game, RandomSource.seeded(1L), preston, TODAY);
        assertNotNull(view, "a scheduled fixture with a known opponent has a view");
        assertNotNull(view.rating());
        // Bolton has no squad here, so nobody has been seen: an honest "no opinion", no stars
        assertEquals("perceive_no_opinion", view.wordKey());
        assertSame(PerceptionStars.NONE, view.rating());
        assertFalse(view.rating().seen());
    }

    @Test
    void opponentViewIsNullWithNoFixture() {
        assertNull(HomeDashboard.opponentView(game, RandomSource.seeded(1L), preston, TODAY));
    }

    @Test
    void opponentViewSurvivesANullRandom() {
        preston.getScheduledMatches().add(match(1, preston, bolton, TODAY.plusDays(7), Match.LEAGUE_MATCH, 10L));
        HomeDashboard.OpponentView view = HomeDashboard.opponentView(game, null, preston, TODAY);
        assertNotNull(view);
        assertEquals("perceive_no_opinion", view.wordKey());
    }

    // ------------------------------------------------------------- league slice + expand cue

    @Test
    void leagueSliceIsAFewRowsEitherSideAndMarksOurRow() {
        // seven clubs, distinct points, our club fourth
        League big = new League();
        big.setId(30L);
        big.setName("Football League");
        List<Club> clubs = new ArrayList<>();
        Club mine = null;
        for (int i = 0; i < 7; i++) {
            Club c = club(100 + i, "Club " + (char) ('A' + i), 10, 70 - i * 10, BigDecimal.ZERO);
            c.setCurrentLeague(big);
            clubs.add(c);
            if (i == 3) {
                mine = c;
            }
        }
        big.setLeagueClubs(new ArrayList<>(clubs));

        HomeDashboard.LeagueSlice slice = HomeDashboard.leagueSlice(game, mine);
        assertNotNull(slice);
        assertEquals(7, slice.totalClubs());
        assertTrue(slice.truncated(), "seven clubs do not all fit the slice: expand control shown");
        assertTrue(slice.rows().size() <= 2 * HomeDashboard.SLICE_RADIUS + 1, "slice is bounded so it fits the card");
        assertEquals(5, slice.rows().size());
        // the rows run positions 2..6, our club fourth, picked out
        assertEquals(2, slice.rows().get(0).position());
        HomeDashboard.TableRow ours = slice.rows().stream().filter(HomeDashboard.TableRow::mine).findFirst().orElse(null);
        assertNotNull(ours);
        assertEquals(4, ours.position());
        assertEquals(40, ours.points());
    }

    @Test
    void fullTableButtonTargetsTheClubsOwnLeagueDetail() {
        // FIX-HOME-TABLE: the widget's league is what the button opens, on the league detail, not the divisions list
        assertSame(league, HomeDashboard.ownLeague(game, preston));
        List<Object> seen = new ArrayList<>();
        com.rndmodgames.futtoboru.tables.widgets.EntityLink.openLeague(seen::add, seen::add,
                HomeDashboard.ownLeague(game, preston));
        assertEquals(List.of(league, com.rndmodgames.futtoboru.menu.GameScreenId.LEAGUE_DETAIL), seen);
    }

    @Test
    void leagueSliceShowsEveryRowAndNoExpandWhenSmall() {
        HomeDashboard.LeagueSlice slice = HomeDashboard.leagueSlice(game, preston);
        assertNotNull(slice);
        assertEquals(2, slice.totalClubs());
        assertEquals(2, slice.rows().size());
        assertFalse(slice.truncated(), "the whole table already fits: no expand needed");
        assertTrue(slice.rows().get(0).mine(), "Preston lead on points");
    }

    @Test
    void noLeagueSliceWithoutALeague() {
        preston.setCurrentLeague(null);
        bolton.setCurrentLeague(null);
        league.setLeagueClubs(new ArrayList<>());
        assertNull(HomeDashboard.leagueSlice(game, preston));
    }

    // ------------------------------------------------------------- balance cues

    @Test
    void balanceCueReadsTheLastBookPeriodUpAndWagesWithin() {
        preston.addFinancialSnapshot(snapshot("100", "60", "30", "10"));
        HomeDashboard.BalanceCue cue = HomeDashboard.balanceCue(preston);
        assertNotNull(cue);
        assertEquals("dashboard_trend_up", cue.trendKey());
        assertEquals(1, cue.trendSign());
        assertEquals(new BigDecimal("40"), cue.periodNet());
        assertEquals("dashboard_wages_within", cue.wageKey());
    }

    @Test
    void balanceCueFallingAndWagesOver() {
        preston.addFinancialSnapshot(snapshot("50", "80", "55", "10"));
        HomeDashboard.BalanceCue cue = HomeDashboard.balanceCue(preston);
        assertNotNull(cue);
        assertEquals("dashboard_trend_down", cue.trendKey());
        assertEquals(-1, cue.trendSign());
        assertEquals("dashboard_wages_over", cue.wageKey());
    }

    @Test
    void noBalanceCueBeforeAnyBookPeriod() {
        assertNull(HomeDashboard.balanceCue(preston));
    }

    private static FinancialSnapshot snapshot(String income, String expenditure, String playerWages, String staffWages) {
        FinancialSnapshot s = new FinancialSnapshot(1L, TODAY, new BigDecimal("125.50"));
        s.setIncome(new BigDecimal(income));
        s.setExpenditure(new BigDecimal(expenditure));
        s.setPlayerWages(new BigDecimal(playerWages));
        s.setStaffWages(new BigDecimal(staffWages));
        return s;
    }

    // ------------------------------------------------------------- last result: scoreline context

    @Test
    void lastResultCarriesTheCompetition() {
        Match played = match(9, preston, bolton, TODAY.minusDays(7), Match.LEAGUE_MATCH, 10L);
        played.setIsPlayed(true);
        played.setHomeGoals(3);
        played.setAwayGoals(1);
        preston.getPlayedMatches().add(played);

        HomeDashboard.Result result = HomeDashboard.of(game).getLastResult();
        assertNotNull(result);
        assertEquals("Football League", result.competition());
        assertTrue(result.home());
        assertEquals(3, result.goalsFor());
    }

    // ------------------------------------------------------------- the enriched dashboard builds as one

    @Test
    void theEmployedDashboardCarriesEveryWidget() {
        preston.getScheduledMatches().add(match(1, preston, bolton, TODAY.plusDays(7), Match.LEAGUE_MATCH, 10L));
        Match played = match(9, bolton, preston, TODAY.minusDays(7), Match.LEAGUE_MATCH, 10L);
        played.setIsPlayed(true);
        played.setHomeGoals(0);
        played.setAwayGoals(2);
        preston.getPlayedMatches().add(played);
        preston.addFinancialSnapshot(snapshot("100", "60", "30", "10"));

        HomeDashboard dashboard = HomeDashboard.of(game);
        assertTrue(dashboard.hasClub());
        assertNotNull(dashboard.getNextFixture());
        assertNotNull(dashboard.getLeagueSlice());
        assertNotNull(dashboard.getBalanceCue());
        assertNotNull(dashboard.getLastResult());
        assertEquals("Football League", dashboard.getLastResult().competition());
    }
}
