package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.engine.cup.TieResolver;
import com.rndmodgames.futtoboru.engine.cup.TieResolver.Played;

/**
 * C2-08 (D73, COMPETITIONS_V2 §2.1): the match link kinds of {@link PyramidSeason} on test data: a data-defined
 * {@code playoff} (entrants by place, a bracket, ties through C2-10's resolver), {@code testMatches} with
 * {@code pairing: cross}, the {@code blocking} flag, and England's level 1/2 links read from {@code pyramids.json}.
 */
class PyramidMatchLinkTests {

    private static PyramidSeason.Link link(String json) {
        return PyramidSeason.Link.parse(new JsonReader().parse(json));
    }

    private static List<String> table(String prefix, int size) {
        List<String> out = new ArrayList<>();
        for (int i = 1; i <= size; i++) {
            out.add(prefix + i);
        }
        return out;
    }

    /** A later-England play-off: 3rd to 6th of the lower level, a two-legged bracket, the final one match. */
    private static final String PLAYOFF = "{from: \"1987-88\", upper: 1, lower: 2,"
            + " up: [{kind: auto, count: 2}, {kind: playoff, places: [3, 4, 5, 6], format: bracket, count: 1,"
            + " legs: 2, tie: [AGGREGATE, EXTRA_TIME, PENALTIES]}],"
            + " down: [{kind: auto, count: 3}]}";

    @Test
    void aDataDefinedPlayoffParsesWithItsEntrantsShapeAndTieRules() {
        PyramidSeason.Link l = link(PLAYOFF);
        PyramidSeason.Mechanism p = l.up("playoff");
        assertNotNull(p);
        assertEquals(List.of(3, 4, 5, 6), p.places());
        assertEquals("bracket", p.format());
        assertEquals(2, p.legs());
        assertEquals(1, PyramidSeason.playoffWinners(p));
        assertTrue(p.playsMatches());
        assertTrue(p.blocks(), "a match mechanism blocks by default");
        assertTrue(l.moves());
        assertTrue(l.blocks());
        assertEquals(2, p.tieRules(TestMatches.FALLBACK_TIE).legs(), "the data's legs, not the fallback's");
    }

    @Test
    void thePlayoffSeedsBestAgainstWorstAndTheResolverDecidesEachTie() {
        PyramidSeason.Mechanism p = link(PLAYOFF).up("playoff");
        List<String> entrants = PyramidSeason.playoffEntrants(p, table("a", 22), table("b", 24));
        assertEquals(List.of("b3", "b4", "b5", "b6"), entrants);
        List<PyramidSeason.Tie<String>> semis = PyramidSeason.bracketRound(entrants);
        assertEquals(2, semis.size());
        assertEquals("b3", semis.get(0).upper());
        assertEquals("b6", semis.get(0).lower());
        assertEquals("b4", semis.get(1).upper());
        assertEquals("b5", semis.get(1).lower());

        // semi 1: 1-0 away, then 1-1 at home: b3 through on aggregate
        List<Played> s1 = List.of(new Played(1, false, 1, 0, false), new Played(2, true, 1, 1, false));
        assertEquals("b3", PyramidSeason.tieWinner(p, semis.get(0), s1, false, 1987, TestMatches.FALLBACK_TIE));
        // semi 2 after one leg: the second leg is still to come
        List<Played> s2 = List.of(new Played(3, false, 0, 2, false));
        assertNull(PyramidSeason.tieWinner(p, semis.get(1), s2, false, 1987, TestMatches.FALLBACK_TIE));
        assertEquals(TieResolver.Kind.NEXT_LEG,
                PyramidSeason.decide(p, semis.get(1), s2, false, 1987, TestMatches.FALLBACK_TIE).kind);
        // level on aggregate after both legs without extra time: extra time is next
        List<Played> s2b = List.of(new Played(3, false, 0, 2, false), new Played(4, true, 2, 0, false));
        assertEquals(TieResolver.Kind.EXTRA_TIME,
                PyramidSeason.decide(p, semis.get(1), s2b, false, 1987, TestMatches.FALLBACK_TIE).kind);
        List<Played> s2c = List.of(new Played(3, false, 0, 2, false), new Played(4, true, 3, 0, true));
        assertEquals("b4", PyramidSeason.tieWinner(p, semis.get(1), s2c, false, 1987, TestMatches.FALLBACK_TIE),
                "won in extra time");
    }

    @Test
    void anOddSeedGoesThroughAloneAndUpperPlacesSeedFirst() {
        PyramidSeason.Mechanism p = link("{from: \"1900-01\", upper: 1, lower: 2, up: [{kind: playoff,"
                + " upperPlaces: [15], places: [2, 3], format: bracket}]}").up("playoff");
        List<String> entrants = PyramidSeason.playoffEntrants(p, table("a", 16), table("b", 16));
        assertEquals(List.of("a15", "b2", "b3"), entrants);
        List<PyramidSeason.Tie<String>> round = PyramidSeason.bracketRound(entrants);
        assertEquals("a15", round.get(0).upper());
        assertEquals("b3", round.get(0).lower());
        assertNull(round.get(1).lower());
        assertEquals("b2", PyramidSeason.tieWinner(p, round.get(1), List.of(), false, 1900, TestMatches.FALLBACK_TIE));
        assertEquals(1, PyramidSeason.playoffWinners(p), "one up by default");
    }

    @Test
    void theBlockingFlagComesFromTheData() {
        PyramidSeason.Link open = link("{from: \"1900-01\", upper: 1, lower: 2,"
                + " up: [{kind: playoff, places: [2, 3], blocking: false}]}");
        assertFalse(open.up("playoff").blocks());
        assertFalse(open.blocks(), "nothing on the link blocks");
        PyramidSeason.Link votes = link("{from: \"1900-01\", upper: 1, lower: 2, up: [{kind: expand, targetSize: 18}]}");
        assertFalse(votes.moves(), "an expand link moves nobody by itself");
        assertFalse(votes.blocks());
    }

    @Test
    void crossTiesPairTheUpperBottomWithTheLowerTop() {
        List<PyramidSeason.Tie<String>> ties = PyramidSeason.crossTies(table("a", 16), table("b", 12), 3);
        assertEquals(3, ties.size());
        assertEquals("a16", ties.get(0).upper());
        assertEquals("b1", ties.get(0).lower());
        assertEquals("a14", ties.get(2).upper());
        assertEquals("b3", ties.get(2).lower());
    }

    @Test
    void testMatchTiesFollowTheDataWordsThenTheUpperClubStays() {
        PyramidSeason.Mechanism tm = link("{from: \"1892-93\", until: \"1897-98\", upper: 1, lower: 2,"
                + " up: [{kind: testMatches, pairs: 3, pairing: cross, legs: 1,"
                + " tie: [REPLAY:NEUTRAL, REPLAY:NEUTRAL, UPPER_STAYS]}]}").up("testMatches");
        PyramidSeason.Tie<String> tie = new PyramidSeason.Tie<>("a16", "b1");
        assertEquals("b1", PyramidSeason.tieWinner(tm, tie, List.of(new Played(1, true, 0, 2, false)), true, 1892,
                TestMatches.FALLBACK_TIE));
        List<Played> drawn = List.of(new Played(1, true, 1, 1, false));
        assertEquals(TieResolver.Kind.REPLAY, PyramidSeason.decide(tm, tie, drawn, true, 1892, null).kind);
        List<Played> twice = List.of(new Played(1, true, 1, 1, false), new Played(2, false, 0, 0, false));
        assertEquals(TieResolver.Kind.REPLAY, PyramidSeason.decide(tm, tie, twice, true, 1892, null).kind,
                "a second replay");
        List<Played> thrice = List.of(new Played(1, true, 1, 1, false), new Played(2, false, 0, 0, false),
                new Played(3, true, 2, 2, false));
        TieResolver.Decision d = PyramidSeason.decide(tm, tie, thrice, true, 1892, null);
        assertEquals("UPPER_STAYS", d.how);
        assertTrue(d.aWins, "the First Division club stays");
    }

    @Test
    void theFallbackTieIsTheRuleBeforeC208() {
        PyramidSeason.Tie<String> tie = new PyramidSeason.Tie<>("a16", "b1");
        List<Played> thrice = List.of(new Played(1, true, 1, 1, false), new Played(2, false, 0, 0, false),
                new Played(3, true, 2, 2, false));
        assertEquals(TestMatches.MAX_REPLAYS + 1, thrice.size());
        assertEquals("a16", PyramidSeason.tieWinner(null, tie, thrice, true, 1892, TestMatches.FALLBACK_TIE));
    }

    @Test
    void englandsLevelOneTwoLinksComeFromTheData() {
        PyramidSeason.Link tm = TestMatches.link(TestMatches.TEST_MATCHES, 1895);
        assertNotNull(tm);
        assertEquals(1892, tm.from());
        assertEquals(1897, tm.until());
        PyramidSeason.Mechanism m = tm.up("testMatches");
        assertEquals(3, m.pairs());
        assertEquals("cross", m.pairing());
        assertEquals(List.of("REPLAY:NEUTRAL", "REPLAY:NEUTRAL", "UPPER_STAYS"), m.tie());
        assertTrue(tm.blocks());
        assertEquals("league.testMatchPairs", m.eraKey());

        PyramidSeason.Link auto = TestMatches.link(TestMatches.AUTO, 1898);
        assertNotNull(auto);
        assertEquals(1898, auto.from());
        assertEquals(2, auto.up("auto").count());
        assertEquals("league.automaticPlaces", auto.up("auto").eraKey());
        assertTrue(auto.blocks(), "auto moves wait for both final tables, as before");

        // an era moved by the schedule asks for a kind outside its dated years: the nearest link of that kind
        assertSame(tm, TestMatches.link(TestMatches.TEST_MATCHES, 1899));
        assertSame(auto, TestMatches.link(TestMatches.AUTO, 1895));
        assertSame(tm, PyramidSeason.moveLink(Leagues.ENGLAND_FL, 1, 2, 1893, null), "by date alone");
        assertNull(PyramidSeason.moveLink(Leagues.ENGLAND_FL, 1, 2, 1890, null), "one division: no move link");
    }
}
