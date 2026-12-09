package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;

/** ARG67-10: the objective a club's route holds in the graph, and how it ended (generic ids, no country or year). */
class RouteGoalTests {

    private static final String ROW = "{\"to\": \"top-cup\", \"from\": \"2001\", \"until\": \"2001\", \"closed\": true,"
            + " \"edges\": [ {\"source\": \"LEAGUE_PLACE\", \"competition\": \"big-league\", \"perSection\": true,"
            + " \"places\": [1, 2, 3]},"
            + " {\"source\": \"STAGE\", \"competition\": \"side-cup\", \"stage\": \"GW\", \"count\": 2},"
            + " {\"source\": \"PLAYOFF\", \"clubs\": [\"club-7\"], \"count\": 1},"
            + " {\"source\": \"FIXED\", \"clubs\": [\"club-8\"]},"
            + " {\"source\": \"LEAGUE_PLACE\", \"competition\": \"big-league\", \"places\": [1], \"fill\": true} ]}";
    private static final String FEED = "{\"to\": \"side-cup\", \"from\": \"2001\", \"until\": \"2001\", \"closed\": true,"
            + " \"edges\": [ {\"source\": \"INVITATION\", \"clubs\": [\"club-5\", \"club-6\"]} ]}";

    private static List<Qualification.Rule> rules() {
        return List.of(Qualification.parse(new JsonReader().parse(ROW)), Qualification.parse(new JsonReader().parse(FEED)));
    }

    /** the side cup's two group winners are club 5 and club 9 */
    private static final class World extends QualificationTests.Fake {
        @Override
        public List<Long> reached(String competition, String stage, LocalDate by) {
            return "side-cup".equals(competition) && Qualification.GROUP_WINNERS.equals(stage) ? List.of(5L, 9L)
                    : List.of();
        }
    }

    @Test
    void aClubOfTheLeagueReadsItsPlaceEdgeAndNeedsThePlaceItsTargetCanReach() {
        RouteGoal.Goal g = RouteGoal.pick(rules(), "club-1", "big-league", Set.of(), 2);
        assertNotNull(g);
        assertEquals("top-cup", g.target());
        assertEquals(Qualification.LEAGUE_PLACE, g.source());
        assertEquals("big-league", g.via());
        assertEquals(3, g.place());
        assertTrue(g.perSection());
        assertNull(RouteGoal.pick(rules(), "club-1", "big-league", Set.of(), 9), "a club aiming at ninth does not aim at the cup");
    }

    @Test
    void anInvitedClubOfTheSideCupReadsTheGroupWinnerEdge() {
        Set<String> entered = RouteGoal.enteredBy(rules(), "club-5");
        assertEquals(Set.of("side-cup"), entered);
        RouteGoal.Goal g = RouteGoal.pick(rules(), "club-5", null, entered, null);
        assertNotNull(g);
        assertEquals("top-cup", g.target());
        assertEquals(Qualification.STAGE, g.source());
        assertEquals("side-cup", g.via());
        assertEquals(Qualification.GROUP_WINNERS, g.stage());
    }

    @Test
    void aNamedPlayoffClubHasTheObjectiveAndAFixedPlaceHasNone() {
        assertEquals(Qualification.PLAYOFF, RouteGoal.pick(rules(), "club-7", null, Set.of(), null).source());
        assertNull(RouteGoal.pick(rules(), "club-8", null, Set.of(), null), "a place by right is no objective");
    }

    @Test
    void qualifiedByTheGroupWinnerEdgeAndMissed() {
        Qualification.Rule row = rules().get(0);
        RouteGoal.Outcome in = RouteGoal.judge(row, new World(), 2001, 5L);
        assertTrue(in.qualified());
        assertEquals(Qualification.STAGE, in.edge().source());
        assertEquals(Qualification.GROUP_WINNERS, in.edge().stage());
        RouteGoal.Outcome out = RouteGoal.judge(row, new World(), 2001, 6L);
        assertFalse(out.qualified());
        assertNull(out.edge());
    }
}
