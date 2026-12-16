package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.RouteGoalState;
import com.rndmodgames.futtoboru.engine.cup.Qualification;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARG67-10: the board's route objective (text from the row, qualified and missed), the same for an AI club's board
 * (D31), words and stars (D46), no country or year in the rows used here.
 */
@Tag("slow") // D111: 18 s, over the 2 s of a per-merge test
class RouteGoalsTests extends BaseTest {

    private SaveGame game;
    private Club mine;
    private Club ai;
    private String leagueId;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        for (int i = 0; i < 120 && CommitteeManager.leagueOf(game, game.getCurrentClub()) == null; i++) {
            game.setGameDate(game.getGameDate().plusDays(1));
            application.getScriptsManager().checkGameScripts(); // the League is formed by the season's scripts
        }
        final League found = CommitteeManager.leagueOf(game, game.getCurrentClub());
        if (found.getDataId() == null) {
            found.setDataId("test-league"); // a generic id: the rows name no country
        }
        leagueId = found.getDataId();
        List<Club> members = found.getLeagueClubs();
        mine = members.get(0);
        ai = members.get(1);
        for (Club c : List.of(mine, ai)) {
            CommitteeManager.ensure(game, c, Futtoboru.randomOf(application));
        }
    }

    private List<Qualification.Rule> rows() {
        return List.of(Qualification.parse(new JsonReader().parse("{\"to\": \"top-cup\", \"from\": \"2001\","
                + " \"closed\": true, \"edges\": [ {\"source\": \"LEAGUE_PLACE\", \"competition\": \"" + leagueId
                + "\", \"places\": [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20]} ]}")));
    }

    @Test
    void theBoardHoldsTheObjectiveFromTheRowAndSaysWhy() {
        ClubCommittee c = mine.getCommittee();
        RouteGoals.assign(game, mine, c, 2001, rows());
        RouteGoalState s = c.getRoute();
        assertNotNull(s, "league " + leagueId + " target " + c.getTargetPosition() + " club " + mine.getDataId() + " rows " + rows().get(0).edges().get(0));
        assertEquals("top-cup", s.target);
        assertEquals(leagueId, s.via);
        List<String> lines = RouteGoals.lines(game, c);
        assertEquals(2, lines.size(), "the objective and its why");
        assertTrue(lines.get(0).startsWith("Reach the top-cup"), lines.get(0));
        assertTrue(lines.get(1).startsWith("Why:"), lines.get(1));
    }

    @Test
    void qualifiedAndMissedAreJudgedWithAWordAndStarsAndAnAiBoardHoldsTheSameObjective() {
        ClubCommittee mc = mine.getCommittee();
        ClubCommittee ac = ai.getCommittee();
        RouteGoals.assign(game, mine, mc, 2001, rows());
        RouteGoals.assign(game, ai, ac, 2001, rows());
        assertNotNull(ac.getRoute(), "an AI club's board reads the same row");
        assertEquals(mc.getRoute().target, ac.getRoute().target);
        assertEquals(RouteGoals.lines(game, mc), RouteGoals.lines(game, ac));

        int mineBefore = mc.getConfidence();
        int aiBefore = ac.getConfidence();
        Map<Long, Qualification.Edge> picks = new LinkedHashMap<>();
        picks.put(mine.getId(), new Qualification.Edge(Qualification.LEAGUE_PLACE, leagueId, null, null, false,
                List.of(1), false, null, null, null, null, null, null));
        game.setGameDate(game.getGameDate().withHour(9));
        RouteGoals.settle(game, "top-cup", 2001, picks, game.getGameDate());
        assertEquals(RouteGoals.QUALIFIED, mc.getRoute().result);
        assertEquals(RouteGoals.MISSED, ac.getRoute().result);

        RouteGoals.daily(game, mine, mc, game.getGameDate(), false, null);
        RouteGoals.daily(game, ai, ac, game.getGameDate(), false, null);
        RouteGoals.daily(game, ai, ac, game.getGameDate(), false, null); // once only
        assertEquals(Math.min(100, mineBefore + RouteGoals.QUALIFIED_DELTA), mc.getConfidence());
        assertEquals(Math.max(0, aiBefore + RouteGoals.MISSED_DELTA), ac.getConfidence());
        String won = RouteGoals.lines(game, mc).get(2);
        String lost = RouteGoals.lines(game, ac).get(2);
        assertTrue(won.contains("★".repeat(5)) && won.startsWith("Delighted"), won);
        assertTrue(lost.contains("★★☆☆☆") && lost.startsWith("Disappointed"), lost);

        LocalDate day = game.getGameDate().toLocalDate();
        List<String> news = RouteGoals.weekLines(game, day, day.plusDays(1),
                k -> k.equals("paper_route_qualified") ? "{0} qualified {1}" : "{0} missed {1}");
        assertEquals(2, news.size());
        assertTrue(news.stream().anyMatch(n -> n.contains("qualified")) && news.stream().anyMatch(n -> n.contains("missed")));
    }

    /** ARG67-10b: a cup-style target (not any Nacional) is settled by the common entry point, the rule's own target */
    @Test
    void anObjectiveForAnyTargetIsSettledWhenItsEntryResolves() {
        Qualification.Rule row = rows().get(0);
        RouteGoals.assign(game, mine, mine.getCommittee(), 2001, rows());
        RouteGoals.assign(game, ai, ai.getCommittee(), 2001, rows());
        Map<Long, Qualification.Edge> picks = new LinkedHashMap<>();
        picks.put(mine.getId(), row.edges().get(0));
        RouteGoals.settle(game, row, 2001, picks);
        assertEquals(RouteGoals.QUALIFIED, mine.getCommittee().getRoute().result);
        assertEquals(RouteGoals.MISSED, ai.getCommittee().getRoute().result);
        assertNotNull(mine.getCommittee().getRoute().resultOn);
    }

    @Test
    void anObjectiveStillUnsettledWhenTheSeasonTurnsIsMissed() {
        ClubCommittee c = mine.getCommittee();
        RouteGoals.assign(game, mine, c, 2001, rows());
        java.time.LocalDateTime day = game.getGameDate();
        RouteGoals.closeSeason(game, mine, c, 2001, day, false, null);
        assertNull(c.getRoute().result, "same season: still open");
        RouteGoals.closeSeason(game, mine, c, 2002, day, false, null);
        assertEquals(RouteGoals.MISSED, c.getRoute().result);
        assertTrue(c.getRoute().announced, "the board reacted once");
    }

    @Test
    void noRowNamingTheClubSetsNoObjective() {
        ClubCommittee c = mine.getCommittee();
        RouteGoals.assign(game, mine, c, 2001, List.of());
        assertNull(c.getRoute());
    }
}

