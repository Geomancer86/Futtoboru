package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;

/** REV65-16: head-to-head and a seeded lot as tie-break steps a competition's rules can list. */
class TieBreakHeadToHeadTests {

    private final LeagueStandingsManager manager = new LeagueStandingsManager();

    @Test
    void headToHeadDecidesTwoLevelClubs() {
        // A is better on overall goal difference, but B won the game between them
        Club a = club(1, "A"), b = club(2, "B");
        a.setGoalsScored(30);
        b.setGoalsScored(20);
        play(a, b, 0, 1);
        League l = league(a, b);
        l.setRules(rules(TieBreaker.POINTS, TieBreaker.GOAL_DIFFERENCE, TieBreaker.HEAD_TO_HEAD));
        assertEquals(List.of("A", "B"), names(manager.calculateStandings(l)));
        l.setRules(rules(TieBreaker.POINTS, TieBreaker.HEAD_TO_HEAD, TieBreaker.GOAL_DIFFERENCE));
        assertEquals(List.of("B", "A"), names(manager.calculateStandings(l)));
        assertEquals(TieBreaker.HEAD_TO_HEAD, manager.decidingSteps(l).get(2L));
    }

    @Test
    void threeWayUsesOnlyTheGamesAmongTheThree() {
        Club a = club(1, "A"), b = club(2, "B"), c = club(3, "C");
        play(a, b, 1, 0);
        play(b, c, 2, 0);
        play(c, a, 1, 0); // a ring, level on points; goal difference among them: A +0, B +1, C -1
        League l = league(a, b, c);
        l.setRules(rules(TieBreaker.POINTS, TieBreaker.HEAD_TO_HEAD));
        assertEquals(List.of("B", "A", "C"), names(manager.calculateStandings(l)));
    }

    @Test
    void aLotIsStableForTheSameSeedAndKeepsEveryClub() {
        League l = league(club(1, "A"), club(2, "B"), club(3, "C"), club(4, "D"));
        l.setDataId("some-league");
        l.setRules(rules(TieBreaker.POINTS, TieBreaker.LOTS));
        List<String> first = names(manager.calculateStandings(l));
        for (int i = 0; i < 3; i++) {
            assertEquals(first, names(manager.calculateStandings(l)));
        }
        assertEquals(4, first.size());
        assertEquals(4, manager.decidingSteps(l).size());
        // another league's draw need not match; the order is a function of the stream name only
        League other = league(club(1, "A"), club(2, "B"), club(3, "C"), club(4, "D"));
        other.setDataId("some-league");
        other.setRules(rules(TieBreaker.POINTS, TieBreaker.LOTS));
        assertEquals(first, names(manager.calculateStandings(other)));
    }

    @Test
    void onlyTheSortedLeaguesGameDecides() {
        // A and B meet in two competitions in one season: B wins the league game (id 7), A the other (id 8)
        Club a = club(1, "A"), b = club(2, "B");
        play(a, b, 0, 1).setCompetitionId(7L);
        play(a, b, 3, 0).setCompetitionId(8L);
        League l = league(a, b);
        l.setRules(rules(TieBreaker.POINTS, TieBreaker.HEAD_TO_HEAD));
        assertEquals(List.of("B", "A"), names(new LeagueStandingsManager(7L).calculateStandings(l)));
        assertEquals(List.of("A", "B"), names(new LeagueStandingsManager(8L).calculateStandings(l)));
        // no id given: the id most games carry; a second league game of id 7 makes it the league's
        play(a, b, 1, 2).setCompetitionId(7L);
        assertEquals(List.of("B", "A"), names(new LeagueStandingsManager().calculateStandings(l)));
    }

    @Test
    void withoutTheRuleTheOrderIsUnchanged() {
        Club a = club(1, "A"), b = club(2, "B");
        play(a, b, 0, 1);
        League l = league(b, a);
        l.setRules(rules(TieBreaker.POINTS, TieBreaker.ALPHABETICAL));
        assertEquals(List.of("A", "B"), names(manager.calculateStandings(l)));
        assertTrue(manager.decidingSteps(l).isEmpty());
        assertFalse(names(manager.calculateStandings(new League())).contains("x"));
    }

    private static CompetitionRules rules(TieBreaker... steps) {
        CompetitionRules r = new CompetitionRules();
        r.getTieBreakingOrder().clear();
        r.getTieBreakingOrder().addAll(List.of(steps));
        r.getTieBreakingOrder().add(TieBreaker.ALPHABETICAL);
        return r;
    }

    private static League league(Club... clubs) {
        League l = new League();
        l.setLeagueClubs(new ArrayList<>(List.of(clubs)));
        return l;
    }

    private static Club club(long id, String name) {
        Club c = new Club();
        c.setId(id);
        c.setName(name);
        c.setPoints(10);
        c.setGoalsScored(10);
        c.setGoalsConceded(10);
        c.setMatchesPlayed(5);
        c.setMatchesWon(0);
        return c;
    }

    private static Match play(Club home, Club away, int hg, int ag) {
        Match m = new Match();
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setHomeGoals(hg);
        m.setAwayGoals(ag);
        m.setIsPlayed(true);
        home.getPlayedMatches().add(m);
        away.getPlayedMatches().add(m);
        return m;
    }

    private static List<String> names(List<Club> table) {
        List<String> out = new ArrayList<>();
        for (Club c : table) {
            out.add(c.getName());
        }
        return out;
    }
}
