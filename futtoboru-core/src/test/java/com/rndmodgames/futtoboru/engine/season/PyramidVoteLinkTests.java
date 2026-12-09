package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;

/**
 * C2-09 (D73, COMPETITIONS_V2 §2.1): the vote link kinds of {@link PyramidSeason} on test data: a data-defined
 * {@code election} (ballot winners, then {@code fillFrom: reElection}), a {@code reElection} exit that becomes a
 * {@link ReElectionRule}, {@code expand}, {@code formedBy: vote} and a lapsing league; and England's 1892 records read
 * from {@code pyramids.json} (the Second Division's adapter values).
 */
class PyramidVoteLinkTests {

    private static PyramidSeason.Link link(String json) {
        return PyramidSeason.Link.parse(new JsonReader().parse(json));
    }

    /** An invented body whose second level is elected: bottom three seek re-election, ten chairs by election. */
    private static final String VOTES = "{from: \"1900-01\", until: \"1909-10\", lower: 2,"
            + " exit: [{kind: reElection, count: 3, body: x-league, chairs: 10},"
            + " {kind: election, body: x-league, chairs: 10, fillFrom: [reElection]},"
            + " {kind: expand, targetSize: 14, fillFrom: [election]}]}";

    @Test
    void aDataDefinedElectionLinkParsesItsExitVotes() {
        PyramidSeason.Link l = link(VOTES);
        PyramidSeason.Mechanism e = l.exit("election");
        assertNotNull(e);
        assertEquals("x-league", e.body());
        assertEquals(10, e.chairs());
        assertTrue(e.fillsFrom("reElection"));
        assertFalse(l.moves(), "a vote moves no club between levels by the table");
        assertFalse(l.blocks());
        assertEquals(3, l.exit("reElection").count());
        assertNull(l.exit("auto"));
        List<PyramidSeason.Link> links = List.of(l);
        assertEquals(l, PyramidSeason.exitLink(links, 2, 1905, "election"));
        assertNull(PyramidSeason.exitLink(links, 2, 1910, "election"), "outside the link's seasons");
        assertNull(PyramidSeason.exitLink(links, 1, 1905, "election"), "another level");
    }

    @Test
    void anElectionTakesTheWinnersThenFillsEmptyChairsFromTheRetiring() {
        PyramidSeason.Mechanism e = link(VOTES).exit("election");
        Set<String> inTheUpperLevel = Set.of("U");
        List<String> members = PyramidSeason.electionMembers(e, List.of("A", "B", "U", "A"),
                List.of("R1", "R2", "R3"), 4, c -> !inTheUpperLevel.contains(c));
        assertEquals(List.of("A", "B", "R1", "R2"), members, "winners first (one each), then retiring in order");
        assertEquals(List.of("A", "B", "C"), PyramidSeason.electionMembers(e, List.of("A", "B", "C"),
                List.of("R1"), 2, c -> true), "every winner sits, even over the chairs");
        PyramidSeason.Mechanism strict = link("{from: \"1900-01\", lower: 2,"
                + " exit: [{kind: election, body: x-league}]}").exit("election");
        assertEquals(List.of("A"), PyramidSeason.electionMembers(strict, List.of("A"), List.of("R1"), 4, c -> true),
                "no fillFrom: only the ballot's winners");
        assertEquals(List.of("A", "R1"), PyramidSeason.electionMembers(null, List.of("A"), List.of("R1"), 4,
                c -> true), "no data: the 1892 rule (fill from the retiring)");
    }

    @Test
    void aReElectionExitBecomesTheMeetingsRule() {
        PyramidSeason.Link l = link(VOTES);
        ReElectionRule rule = ReElectionRule.of(l.exit("reElection"), l);
        assertEquals(3, rule.getPlaces());
        assertEquals(10, rule.getChairs());
        assertTrue(rule.appliesTo(1900));
        assertTrue(rule.appliesTo(1909));
        assertFalse(rule.appliesTo(1910));
        assertFalse(rule.appliesTo(1899));
        assertEquals(7, rule.getMeetingAfterDays());
    }

    @Test
    void expandSizesTheLevelFromTheDataUnlessTheEraSaysSo() {
        List<PyramidSeason.Link> links = List.of(link(VOTES), link("{from: \"1900-01\", upper: 1, lower: 2,"
                + " up: [{kind: expand, targetSize: 18, fillFrom: [election]}]}"));
        assertEquals(14, PyramidSeason.expandTarget(links, 2, 1905, null), "the exit's expand sizes level 2");
        assertEquals(18, PyramidSeason.expandTarget(links, 1, 1905, null), "an up expand sizes the upper level");
        assertEquals(20, PyramidSeason.expandTarget(links, 1, 1905, 20), "the era's value wins");
        assertNull(PyramidSeason.expandTarget(links, 3, 1905, null), "no expand: no rule");
    }

    @Test
    void aFormationByVoteNeedsItsMinimum() {
        PyramidSeason.Formation f = PyramidSeason.Formation.parse(
                new JsonReader().parse("{kind: vote, minimumClubs: 10}"));
        assertTrue(f.byVote());
        assertEquals(10, PyramidSeason.minimumClubs(f, 8, 8), "the data wins over the rule file");
        assertEquals(8, PyramidSeason.minimumClubs(null, 8, 6));
        assertEquals(6, PyramidSeason.minimumClubs(null, null, 6));
        assertFalse(PyramidSeason.forms(9, 10), "too few: it waits a year");
        assertTrue(PyramidSeason.forms(10, 10));
        assertNull(PyramidSeason.Formation.parse(null));
    }

    @Test
    void aLeagueLapsesBelowItsMinimumInTheEntrysSeasons() {
        PyramidSeason.Lapse l = PyramidSeason.Lapse.parse(new JsonReader().parse(
                "{division: x-alliance, minimumClubs: 5, from: \"1895-96\", until: \"1899-1900\"}"));
        assertEquals("x-alliance", l.division());
        assertTrue(l.holdsIn(1895));
        assertTrue(l.holdsIn(1899));
        assertFalse(l.holdsIn(1900));
        int min = PyramidSeason.lapseMinimum(l, 6, 6);
        assertEquals(5, min, "the data wins over the rule file");
        assertTrue(PyramidSeason.lapses(4, min));
        assertFalse(PyramidSeason.lapses(5, min), "exactly the minimum goes on");
        assertEquals(6, PyramidSeason.lapseMinimum(null, null, 6));
    }

    @Test
    void englandsDataHoldsThe1892MeetingAsVotes() {
        PyramidSeason.Formation f = Pyramids.formation("football-league-second");
        assertNotNull(f, "pyramids.json: the Second Division is formedBy vote");
        assertTrue(f.byVote());
        assertEquals(8, SecondDivision.minimumClubs());
        PyramidSeason.Lapse alliance = Pyramids.lapse(FoundingRule.ALLIANCE, 1892);
        assertNotNull(alliance, "the Alliance lapses into the Second Division");
        assertNull(Pyramids.lapse(FoundingRule.ALLIANCE, 1891), "not before the Second Division");
        assertEquals(6, SecondDivision.allianceMinimumClubs(1892));
        PyramidSeason.Mechanism e = SecondDivision.election(1892);
        assertNotNull(e, "the second ballot is the level-2 exit's election");
        assertEquals("football-league", e.body());
        assertTrue(e.fillsFrom("reElection"));
        assertNull(SecondDivision.election(1891));
        assertNull(ReElectionManager.expandFromPyramid("football-league-third-north", 1925),
                "England's third level has no expand: its size stays");
    }
}
