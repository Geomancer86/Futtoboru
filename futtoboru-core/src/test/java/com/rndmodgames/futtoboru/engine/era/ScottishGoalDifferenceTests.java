package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager;

/**
 * ER66-06: the Scottish League parts clubs level on points by goal average through at least 1975-76 and by goal difference
 * from a placeholder 1976-77 (RP-SCO72/72b: Berwick above Raith 1973-74 Div Two, Falkirk above Airdrie 1975-76 Div One) (event {@code sfl-1971-goal-difference}, the era-led table blocks of both divisions).
 */
class ScottishGoalDifferenceTests {

    private final LeagueStandingsManager manager = new LeagueStandingsManager();

    @Test
    void theRuleChangesWithThe1971Season() {
        for (String comp : new String[] { "scottish-league", "scottish-league-second" }) {
            assertEquals(TieBreaker.GOAL_AVERAGE, slot(LocalDate.of(1966, 9, 1), comp), comp + " 1966-67");
            assertEquals(TieBreaker.GOAL_AVERAGE, slot(LocalDate.of(1970, 9, 1), comp), comp + " 1970-71");
            assertEquals(TieBreaker.GOAL_AVERAGE, slot(LocalDate.of(1971, 4, 30), comp), comp + " April 1971");
            assertEquals(TieBreaker.GOAL_AVERAGE, slot(LocalDate.of(1971, 9, 1), comp), comp + " 1971-72");
            assertEquals(TieBreaker.GOAL_AVERAGE, slot(LocalDate.of(1973, 9, 1), comp), comp + " 1973-74");
            assertEquals(TieBreaker.GOAL_AVERAGE, slot(LocalDate.of(1974, 4, 30), comp), comp + " April 1974");
            assertEquals(TieBreaker.GOAL_AVERAGE, slot(LocalDate.of(1975, 9, 1), comp), comp + " 1975-76");
            assertEquals(TieBreaker.GOAL_AVERAGE, slot(LocalDate.of(1976, 4, 30), comp), comp + " April 1976");
            assertEquals(TieBreaker.GOAL_DIFFERENCE, slot(LocalDate.of(1976, 9, 1), comp), comp + " 1976-77 (placeholder)");
        }
        TableRules t = TableRules.at(LocalDate.of(1976, 9, 1), "scottish-league");
        assertEquals(List.of(TieBreaker.POINTS, TieBreaker.GOAL_DIFFERENCE, TieBreaker.GOALS_SCORED,
                TieBreaker.ALPHABETICAL), t.order());
        assertEquals(2, t.points()[0], "still two points a win");
    }

    @Test
    void aContrivedTieSortsByTheSeasonsRule() {
        // A 30-10 (average 3.0, difference +20), B 60-35 (average 1.71, difference +25), level on 40 points
        assertEquals(List.of("A", "B"), sortedOn(LocalDate.of(1970, 9, 1)), "1970-71: goal average puts A first");
        assertEquals(List.of("A", "B"), sortedOn(LocalDate.of(1973, 9, 1)), "1973-74: goal average puts A first");
        assertEquals(List.of("A", "B"), sortedOn(LocalDate.of(1975, 9, 1)), "1975-76: goal average puts A first");
        assertEquals(List.of("B", "A"), sortedOn(LocalDate.of(1976, 9, 1)), "1976-77: goal difference puts B first (placeholder)");
    }

    @Test
    void theSeasonRolloverTakesTheNewRule() {
        League scots = new League();
        scots.setDataId("scottish-league");
        scots.setRules(CompetitionRules.createHistoricalRules());
        TableRules.refresh(scots, LocalDate.of(1970, 9, 1));
        assertEquals(TieBreaker.GOAL_AVERAGE, scots.getRules().getTieBreakingOrder().get(1));
        TableRules.refresh(scots, LocalDate.of(1976, 9, 1));
        assertEquals(TieBreaker.GOAL_DIFFERENCE, scots.getRules().getTieBreakingOrder().get(1));
    }

    private static TieBreaker slot(LocalDate day, String comp) {
        TableRules t = TableRules.at(day, comp);
        assertNotNull(t, comp + " " + day);
        return t.order().get(1);
    }

    private List<String> sortedOn(LocalDate day) {
        League league = new League();
        league.setRules(TableRules.at(day, "scottish-league").toCompetitionRules());
        league.setLeagueClubs(new ArrayList<>(List.of(club(1, "A", 40, 30, 10), club(2, "B", 40, 60, 35))));
        List<String> out = new ArrayList<>();
        for (Club c : manager.calculateStandings(league)) {
            out.add(c.getName());
        }
        return out;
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
}
