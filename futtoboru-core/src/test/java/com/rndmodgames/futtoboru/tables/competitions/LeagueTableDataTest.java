package com.rndmodgames.futtoboru.tables.competitions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;

/** F-14: rows, form, movement, goal average and the player's row of the League table. */
class LeagueTableDataTest {

    private static Club club(long id, String name) {
        Club c = new Club();
        c.setId(id);
        c.setName(name);
        c.setMatchesPlayed(0);
        c.setMatchesWon(0);
        c.setMatchesDrawn(0);
        c.setMatchesLost(0);
        c.setGoalsScored(0);
        c.setGoalsConceded(0);
        c.setPoints(0);
        c.setPlayedMatches(new ArrayList<>());
        return c;
    }

    /** Plays a league match on day {@code day}: updates both clubs' records (2 points a win, 1 a draw) and lists it. */
    private static void play(long matchId, int day, Club h, Club a, int hg, int ag) {
        Match m = new Match();
        m.setId(matchId);
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(h.getId());
        m.setAwayClubId(a.getId());
        m.setHomeGoals(hg);
        m.setAwayGoals(ag);
        m.setIsPlayed(true);
        m.setMatchDateTime(LocalDateTime.of(1888, 9, 8, 15, 0).plusDays(day));
        for (Club c : List.of(h, a)) {
            boolean home = c == h;
            int mine = home ? hg : ag;
            int theirs = home ? ag : hg;
            c.setMatchesPlayed(c.getMatchesPlayed() + 1);
            c.setGoalsScored(c.getGoalsScored() + mine);
            c.setGoalsConceded(c.getGoalsConceded() + theirs);
            if (mine > theirs) {
                c.setMatchesWon(c.getMatchesWon() + 1);
                c.setPoints(c.getPoints() + 2);
            } else if (mine == theirs) {
                c.setMatchesDrawn(c.getMatchesDrawn() + 1);
                c.setPoints(c.getPoints() + 1);
            } else {
                c.setMatchesLost(c.getMatchesLost() + 1);
            }
            c.getPlayedMatches().add(m);
        }
    }

    private static League league(Club... clubs) {
        League l = new League();
        l.setLeagueClubs(new ArrayList<>(List.of(clubs)));
        return l;
    }

    @Test
    void rowsFormMovementAndOwnRow() {
        Club a = club(1, "Aston");
        Club b = club(2, "Bolton");
        Club c = club(3, "Chester");
        Club d = club(4, "Derby");
        // matchday 1: Aston beat Bolton 2-0, Chester beat Derby 1-0 -> Aston 1, Chester 2, Bolton 3, Derby 4
        play(1, 0, a, b, 2, 0);
        play(2, 0, c, d, 1, 0);
        // matchday 2: Bolton beat Chester 3-0, Derby drew Aston 1-1 -> Bolton 2 pts+...
        play(3, 7, b, c, 3, 0);
        play(4, 7, d, a, 1, 1);
        List<LeagueTableData.Row> rows = LeagueTableData.rows(league(a, b, c, d), c);
        // points: Aston 3, Bolton 2, Chester 2, Derby 1; GD: Bolton +1, Chester -2
        assertEquals(List.of("Aston", "Bolton", "Chester", "Derby"),
                rows.stream().map(r -> r.club().getName()).toList());
        LeagueTableData.Row aston = rows.get(0);
        assertEquals(2, aston.played());
        assertEquals(3, aston.points());
        assertEquals(3, aston.goalsFor());
        assertEquals(1, aston.goalsAgainst());
        assertEquals(List.of('W', 'D'), aston.form());
        // before matchday 2: Aston, Chester, Derby (-1 GD), Bolton (-2 GD)
        assertEquals(0, aston.movement());
        assertEquals(2, rows.get(1).movement()); // Bolton 4th -> 2nd
        assertEquals(-1, rows.get(2).movement()); // Chester 2nd -> 3rd
        assertEquals(-1, rows.get(3).movement()); // Derby 3rd -> 4th
        assertEquals(List.of(false, false, true, false), rows.stream().map(LeagueTableData.Row::own).toList());
    }

    @Test
    void noMovementBeforeASecondMatchday() {
        Club a = club(1, "Aston");
        Club b = club(2, "Bolton");
        play(1, 0, b, a, 1, 0);
        List<LeagueTableData.Row> rows = LeagueTableData.rows(league(a, b), null);
        assertEquals("Bolton", rows.get(0).club().getName());
        assertEquals(0, rows.get(0).movement());
        assertEquals(0, rows.get(1).movement());
        assertFalse(rows.get(0).own());
    }

    @Test
    void goalAverageIsGoalsForOverAgainst() {
        assertEquals(2.5, LeagueTableData.goalAverage(5, 2), 1e-9);
        assertEquals(0.0, LeagueTableData.goalAverage(0, 3), 1e-9);
        assertTrue(Double.isNaN(LeagueTableData.goalAverage(4, 0)));
        Club a = club(1, "Aston");
        Club b = club(2, "Bolton");
        play(1, 0, a, b, 3, 1);
        assertEquals(3.0, LeagueTableData.rows(league(a, b), a).get(0).goalAverage(), 1e-9);
    }

    @Test
    void emptyLeagueGivesNoRows() {
        assertTrue(LeagueTableData.rows(null, null).isEmpty());
        assertTrue(LeagueTableData.rows(new League(), null).isEmpty());
    }
}
