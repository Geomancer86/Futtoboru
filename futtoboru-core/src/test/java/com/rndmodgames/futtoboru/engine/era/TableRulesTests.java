package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * C2-06: league table rules from the dated {@code table} block through the scoped era read; every tie-break of the
 * order sorts as its word says; the Football League divisions read exactly what {@link CompetitionRules#fromEra} gave.
 */
class TableRulesTests {

    private static final String[] ENGLAND = { "football-league", "football-league-second", "football-league-third",
            "football-league-third-north", "football-league-third-south" };

    private final LeagueStandingsManager manager = new LeagueStandingsManager();

    @AfterEach
    void restore() {
        EraRules.testLoaded = null;
        TableRules.testBlocks = null;
    }

    // ---- the Football League stays identical ----

    @Test
    void footballLeagueDivisionsReadWhatTheEraGave() {
        for (String comp : ENGLAND) {
            for (int year = 1888; year <= 1980; year++) {
                LocalDate day = LocalDate.of(year, 9, 1);
                TableRules t = TableRules.at(day, comp);
                if (t == null) {
                    continue;
                }
                CompetitionRules era = CompetitionRules.fromEra(EraRules.at(day, comp));
                CompetitionRules table = t.toCompetitionRules();
                String where = comp + " " + year;
                assertEquals(era.getPointsForWin(), table.getPointsForWin(), where);
                assertEquals(era.getPointsForDraw(), table.getPointsForDraw(), where);
                assertEquals(era.getPointsForLoss(), table.getPointsForLoss(), where);
                assertEquals(era.getTieBreakingOrder(), table.getTieBreakingOrder(), where);
            }
        }
        TableRules fl = TableRules.at(LocalDate.of(1888, 9, 8), "football-league");
        assertNotNull(fl);
        assertEquals("1888-89", fl.from());
        assertArrayEquals(new int[] { 2, 1, 0 }, fl.points());
        assertEquals(List.of(TieBreaker.POINTS, TieBreaker.GOAL_AVERAGE, TieBreaker.GOALS_SCORED,
                TieBreaker.ALPHABETICAL), fl.order());
        assertFalse(fl.decider(TableRules.Zone.TITLE), "1888: the order decides a title tie");
    }

    @Test
    void blocksStartWithTheirSeason() {
        assertNull(TableRules.at(LocalDate.of(1919, 9, 1), "football-league-third"), "the Third Division from 1920-21");
        assertNotNull(TableRules.at(LocalDate.of(1920, 9, 1), "football-league-third"));
        assertNotNull(TableRules.at(LocalDate.of(1921, 2, 1), "football-league-third"), "February: still 1920-21");
        assertNull(TableRules.at(LocalDate.of(1890, 9, 1), "scottish-league"), "no block: no table rules");
        assertNull(TableRules.at(LocalDate.of(1890, 9, 1), null));
    }

    @Test
    void leagueRulesFallBackAndKeepTheModernDefaults() {
        CompetitionRules fallback = CompetitionRules.createHistoricalRules();
        assertSame(fallback, TableRules.leagueRules(LocalDate.of(1890, 9, 1), "scottish-league", fallback));
        CompetitionRules modern = TableRules.leagueRules(LocalDate.of(2026, 7, 1), "football-league", fallback);
        assertEquals(3, modern.getPointsForWin());
        assertEquals(TieBreaker.GOAL_DIFFERENCE, modern.getTieBreakingOrder().get(1));
    }

    // ---- goal difference under a test era override ----

    @Test
    void goalDifferenceUnderAnEraOverride() throws IOException {
        EraRules.testLoaded = withEvent("1976-07-01", "{\"param\":\"league.tieBreak\",\"op\":\"set\","
                + "\"value\":\"GOAL_DIFFERENCE\"}");
        assertEquals(TieBreaker.GOAL_AVERAGE,
                TableRules.at(LocalDate.of(1975, 9, 1), "football-league").order().get(1), "1975-76: goal average");
        TableRules after = TableRules.at(LocalDate.of(1976, 9, 1), "football-league");
        assertEquals(List.of(TieBreaker.POINTS, TieBreaker.GOAL_DIFFERENCE, TieBreaker.GOALS_SCORED,
                TieBreaker.ALPHABETICAL), after.order());
        assertEquals(TieBreaker.GOAL_DIFFERENCE,
                TableRules.at(LocalDate.of(1976, 9, 1), "football-league-second").order().get(1), "the family too");

        // the same two clubs swap places: A 30-10 (average 3.0, difference 20), B 60-35 (1.71, 25)
        League league = league(after.toCompetitionRules(), club(1, "A", 40, 30, 10), club(2, "B", 40, 60, 35));
        assertEquals("B", manager.calculateStandings(league).get(0).getName(), "goal difference: B first");
        league.setRules(TableRules.at(LocalDate.of(1975, 9, 1), "football-league").toCompetitionRules());
        assertEquals("A", manager.calculateStandings(league).get(0).getName(), "goal average: A first");
    }

    @Test
    void eraPointsLeadTheBlock() throws IOException {
        EraRules.testLoaded = withEvent("1981-07-01", "{\"param\":\"league.pointsWin\",\"op\":\"set\",\"value\":3}");
        assertArrayEquals(new int[] { 3, 1, 0 }, TableRules.at(LocalDate.of(1981, 9, 1), "football-league").points());
        assertArrayEquals(new int[] { 2, 1, 0 }, TableRules.at(LocalDate.of(1980, 9, 1), "football-league").points());
    }

    // ---- a block of its own (no eraKey): its points, order and tableTie ----

    @Test
    void ownBlockKeepsItsPointsOrderAndDates() {
        TableRules.testBlocks("test-league", "[{\"from\":\"1888-89\",\"until\":\"1890-91\",\"points\":[2,1,0],"
                + "\"order\":[\"POINTS\",\"GOAL_AVERAGE\"]},{\"from\":\"1891-92\",\"points\":[3,1,0],"
                + "\"order\":[\"POINTS\",\"WINS\",\"GOAL_DIFFERENCE\",\"LOTS\"],"
                + "\"tableTie\":{\"title\":\"PLAYOFF_NEUTRAL\",\"relegation\":\"PLAYOFF_TWO_LEGS\"},\"deductions\":true}]");
        TableRules early = TableRules.at(LocalDate.of(1890, 9, 1), "test-league");
        assertArrayEquals(new int[] { 2, 1, 0 }, early.points());
        assertEquals(List.of(TieBreaker.POINTS, TieBreaker.GOAL_AVERAGE, TieBreaker.ALPHABETICAL), early.order());
        assertFalse(early.deductions());

        TableRules late = TableRules.at(LocalDate.of(1891, 9, 1), "test-league");
        assertArrayEquals(new int[] { 3, 1, 0 }, late.points());
        assertEquals(List.of(TieBreaker.POINTS, TieBreaker.WINS, TieBreaker.GOAL_DIFFERENCE, TieBreaker.LOTS,
                TieBreaker.ALPHABETICAL), late.order());
        assertEquals(TableRules.TableTie.PLAYOFF_NEUTRAL, late.tableTie(TableRules.Zone.TITLE));
        assertEquals(TableRules.TableTie.PLAYOFF_TWO_LEGS, late.tableTie(TableRules.Zone.RELEGATION));
        assertEquals(TableRules.TableTie.ORDER, late.tableTie(TableRules.Zone.PROMOTION));
        assertTrue(late.deductions());
    }

    @Test
    void tableTieHookNamesTheClubsLevelAtTheLine() {
        TableRules.testBlocks("test-league", "[{\"from\":\"1888-89\",\"points\":[2,1,0],"
                + "\"order\":[\"POINTS\",\"GOAL_AVERAGE\"],\"tableTie\":{\"title\":\"PLAYOFF_NEUTRAL\"}}]");
        TableRules rules = TableRules.at(LocalDate.of(1897, 9, 1), "test-league");
        League league = league(rules.toCompetitionRules(), club(1, "A", 30, 50, 20), club(2, "B", 30, 40, 30),
                club(3, "C", 20, 30, 30), club(4, "D", 20, 10, 40));
        List<Club> table = manager.calculateStandings(league);
        List<Club> title = manager.tableTie(table, 1, rules, TableRules.Zone.TITLE);
        assertEquals(List.of("A", "B"), names(title), "level on points at the top: a decider");
        assertTrue(manager.tableTie(table, 3, rules, TableRules.Zone.RELEGATION).isEmpty(),
                "the order decides the relegation line here");
        assertTrue(manager.tableTie(table, 2, rules, TableRules.Zone.TITLE).isEmpty(), "B and C differ on points");
        assertTrue(manager.tableTie(table, 4, rules, TableRules.Zone.TITLE).isEmpty(), "no club below the line");
    }

    @Test
    void eraTitleTiePlayoffAsksADecider() throws IOException {
        EraRules.testLoaded = withEvent("1960-07-01", "{\"param\":\"league.titleTie\",\"op\":\"set\","
                + "\"value\":\"PLAYOFF\"}");
        assertFalse(TableRules.at(LocalDate.of(1959, 9, 1), "football-league").decider(TableRules.Zone.TITLE));
        TableRules t = TableRules.at(LocalDate.of(1960, 9, 1), "football-league");
        assertEquals(TableRules.TableTie.PLAYOFF_NEUTRAL, t.tableTie(TableRules.Zone.TITLE));
        assertEquals(TableRules.TableTie.PLAYOFF_NEUTRAL, t.tableTie(TableRules.Zone.RELEGATION));
        assertEquals(TableRules.TableTie.ORDER, t.tableTie(TableRules.Zone.PROMOTION));
    }

    @Test
    void refreshTakesTheBlockAndLeavesOthersAlone() {
        League fl = new League();
        fl.setDataId("football-league");
        fl.setRules(CompetitionRules.createDefaultRules());
        TableRules.refresh(fl, LocalDate.of(1889, 9, 1));
        assertEquals(2, fl.getRules().getPointsForWin());
        League scots = new League();
        scots.setDataId("scottish-league");
        CompetitionRules own = CompetitionRules.createHistoricalRules();
        scots.setRules(own);
        TableRules.refresh(scots, LocalDate.of(1891, 9, 1));
        assertSame(own, scots.getRules());
    }

    // ---- one test per tie-break ----

    @Test
    void pointsFirst() {
        assertEquals(List.of("B", "A"), sorted(List.of(TieBreaker.POINTS), club(1, "A", 10, 50, 0),
                club(2, "B", 12, 0, 50)));
    }

    @Test
    void goalAverage() {
        assertEquals(List.of("A", "B"), sorted(List.of(TieBreaker.POINTS, TieBreaker.GOAL_AVERAGE),
                club(1, "A", 10, 30, 10), club(2, "B", 10, 60, 35)));
        assertEquals(List.of("B", "A"), sorted(List.of(TieBreaker.POINTS, TieBreaker.GOAL_AVERAGE),
                club(1, "A", 10, 30, 10), club(2, "B", 10, 5, 0)), "nothing conceded beats any average");
    }

    @Test
    void goalDifference() {
        assertEquals(List.of("B", "A"), sorted(List.of(TieBreaker.POINTS, TieBreaker.GOAL_DIFFERENCE),
                club(1, "A", 10, 30, 10), club(2, "B", 10, 60, 35)));
    }

    @Test
    void goalsScored() {
        assertEquals(List.of("B", "A"), sorted(List.of(TieBreaker.POINTS, TieBreaker.GOALS_SCORED),
                club(1, "A", 10, 30, 10), club(2, "B", 10, 31, 40)));
    }

    @Test
    void goalsConceded() {
        assertEquals(List.of("A", "B"), sorted(List.of(TieBreaker.POINTS, TieBreaker.GOALS_CONCEDED),
                club(1, "A", 10, 30, 10), club(2, "B", 10, 31, 11)));
    }

    @Test
    void wins() {
        Club a = club(1, "A", 10, 20, 20);
        a.setMatchesWon(3);
        Club b = club(2, "B", 10, 20, 20);
        b.setMatchesWon(5);
        assertEquals(List.of("B", "A"), sorted(List.of(TieBreaker.POINTS, TieBreaker.WINS), a, b));
    }

    @Test
    void lotsInAFixedOrder() {
        assertEquals(List.of("Z", "A"), sorted(List.of(TieBreaker.POINTS, TieBreaker.LOTS), club(1, "Z", 10, 0, 0),
                club(2, "A", 10, 0, 0)));
    }

    @Test
    void alphabeticalLast() {
        assertEquals(List.of("A", "Z"), sorted(List.of(TieBreaker.POINTS, TieBreaker.ALPHABETICAL),
                club(1, "Z", 10, 0, 0), club(2, "A", 10, 0, 0)));
    }

    // ---- helpers ----

    private List<String> sorted(List<TieBreaker> order, Club... clubs) {
        CompetitionRules rules = new CompetitionRules();
        rules.getTieBreakingOrder().clear();
        rules.getTieBreakingOrder().addAll(order);
        return names(manager.calculateStandings(league(rules, clubs)));
    }

    private static League league(CompetitionRules rules, Club... clubs) {
        League league = new League();
        league.setRules(rules);
        league.setLeagueClubs(new ArrayList<>(List.of(clubs)));
        return league;
    }

    private static Club club(long id, String name, int points, int scored, int conceded) {
        Club c = new Club();
        c.setId(id);
        c.setName(name);
        c.setPoints(points);
        c.setGoalsScored(scored);
        c.setGoalsConceded(conceded);
        c.setMatchesWon(0);
        return c;
    }

    private static List<String> names(List<Club> clubs) {
        List<String> out = new ArrayList<>();
        for (Club c : clubs) {
            out.add(c.getName());
        }
        return out;
    }

    private static EraProfile withEvent(String effective, String effect) throws IOException {
        String base = read("gamedata/core/era/baseline.json");
        String events = read("gamedata/core/era/events.json");
        String extra = "[{\"id\":\"test-c2-06\",\"kind\":\"rule\",\"authority\":\"test\",\"announced\":\""
                + effective + "\",\"effective\":\"" + effective + "\",\"effects\":[" + effect + "],"
                + "\"message\":{\"key\":\"era.test-c2-06\"}}]";
        return EraProfile.parse(base, List.of(events, extra));
    }

    private static String read(String path) throws IOException {
        try (InputStream in = TableRulesTests.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
