package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager;

/** RUL-02: the Football League parts level clubs by goal average through 1975-76, goal difference from 1976-77. */
class EnglishGoalDifferenceTests {

    private final LeagueStandingsManager manager = new LeagueStandingsManager();

    @Test
    void theSlotFollowsTheSeason() {
        for (String comp : new String[] { "football-league", "football-league-second", "football-league-third",
                "football-league-fourth" }) {
            assertEquals(TieBreaker.GOAL_AVERAGE, slot(LocalDate.of(1975, 9, 1), comp), comp + " 1975-76");
            assertEquals(TieBreaker.GOAL_AVERAGE, slot(LocalDate.of(1976, 4, 30), comp), comp + " April 1976");
            assertEquals(TieBreaker.GOAL_DIFFERENCE, slot(LocalDate.of(1976, 9, 1), comp), comp + " 1976-77");
        }
    }

    @Test
    void aContrivedTieSortsByTheSeasonsRule() {
        // A 30-10 (average 3.0, difference +20), B 60-35 (average 1.71, difference +25), level on 40 points
        assertEquals(List.of("A", "B"), sortedOn(LocalDate.of(1975, 9, 1)), "1975-76: goal average");
        assertEquals(List.of("B", "A"), sortedOn(LocalDate.of(1976, 9, 1)), "1976-77: goal difference");
    }

    private static TieBreaker slot(LocalDate day, String comp) {
        TableRules t = TableRules.at(day, comp);
        assertNotNull(t, comp + " " + day);
        return t.order().get(1);
    }

    private List<String> sortedOn(LocalDate day) {
        League league = new League();
        league.setRules(TableRules.at(day, "football-league").toCompetitionRules());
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
