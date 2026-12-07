package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.engine.cup.CupGroups;
import com.rndmodgames.futtoboru.engine.cup.TieResolver.Played;

/**
 * C2-14 (D73, COMPETITIONS_V2 §2.1): the last link kinds of {@link PyramidSeason} on test data: Spain's 1965-66
 * {@code promocion}, a Regionalliga promotion {@code round}, a {@code closed} link and relegation by
 * {@code averages}. Pure functions: the player's club and the AI's go through the same calls (D31).
 */
class PyramidLinkKindsTests {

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

    /**
     * Spain 1965-66 (test data, places placeholder D30): Primera 16 clubs, Segunda two groups of 16; each group's
     * champion up and the bottom two down automatically; Primera's 13th and 14th play the groups' runners-up over two
     * legs.
     */
    private static final String SPAIN = "{from: \"1965-66\", upper: 1, lower: 2,"
            + " up: [{kind: auto, perGroup: 1}, {kind: promocion, upperPlaces: [13, 14], lowerPlaces: [2], legs: 2,"
            + " tie: [AGGREGATE, REPLAY:NEUTRAL]}],"
            + " down: [{kind: auto, count: 2}]}";

    @Test
    void spainsPromocionPairsPrimerasThirteenthAndFourteenthWithTheRunnersUp() {
        PyramidSeason.Link l = link(SPAIN);
        PyramidSeason.Mechanism p = l.up("promocion");
        assertEquals(List.of(13, 14), p.upperPlaces());
        assertEquals(List.of(2), p.lowerPlaces());
        assertTrue(p.playsMatches());
        assertTrue(p.blocks());
        assertTrue(l.moves());
        assertTrue(l.blocks());
        assertEquals(2, p.tieRules(TestMatches.FALLBACK_TIE).legs());

        List<String> primera = table("p", 16);
        List<List<String>> segunda = List.of(table("n", 16), table("s", 16));
        // the automatic moves first: the two champions for the bottom two
        List<PyramidSeason.Swap<String>> auto = PyramidSeason.autoMoves(l, primera, segunda, null);
        assertEquals(2, auto.size());
        assertEquals("p16", auto.get(0).down());
        assertEquals("p15", auto.get(1).down());
        assertEquals(List.of("n1", "s1"), List.of(auto.get(0).up(), auto.get(1).up()));

        List<PyramidSeason.Tie<String>> ties = PyramidSeason.promocionTies(p, primera, segunda);
        assertEquals(2, ties.size());
        assertEquals("p13", ties.get(0).upper());
        assertEquals("n2", ties.get(0).lower());
        assertEquals("p14", ties.get(1).upper());
        assertEquals("s2", ties.get(1).lower());
    }

    @Test
    void spainsPromocionRunsBothLegsAndOnlyAWinnerFromBelowMoves() {
        PyramidSeason.Mechanism p = link(SPAIN).up("promocion");
        List<String> primera = table("p", 16);
        List<List<String>> segunda = List.of(table("n", 16), table("s", 16));
        Map<String, List<Played>> played = new HashMap<>();
        // p13 v n2: 2-0 at home, 1-2 away: p13 stays on aggregate (3-2)
        played.put("p13", List.of(new Played(1, true, 2, 0, false), new Played(2, false, 1, 2, false)));
        // p14 v s2: 0-1 at home, 1-1 away: s2 up (2-1)
        played.put("p14", List.of(new Played(3, true, 0, 1, false), new Played(4, false, 1, 1, false)));

        List<PyramidSeason.Swap<String>> moves = PyramidSeason.promocionSwaps(p, primera, segunda,
                t -> PyramidSeason.tieWinner(p, t, played.get(t.upper()), true, 1965, TestMatches.FALLBACK_TIE));
        assertEquals(1, moves.size());
        assertEquals("p14", moves.get(0).down());
        assertEquals("s2", moves.get(0).up());
        assertEquals(1, moves.get(0).group(), "p14 goes down into the south group s2 left");

        // after the first legs only: nothing is decided, nobody moves yet
        Map<String, List<Played>> firstLegs = Map.of("p13", played.get("p13").subList(0, 1), "p14",
                played.get("p14").subList(0, 1));
        assertTrue(PyramidSeason.promocionSwaps(p, primera, segunda, t -> PyramidSeason.tieWinner(p, t,
                firstLegs.get(t.upper()), true, 1965, TestMatches.FALLBACK_TIE)).isEmpty());
    }

    /**
     * A Regionalliga promotion round (test data, D30): five regional leagues, the top two of each, two groups of
     * five, home and away; each group's winner goes up; the Bundesliga's bottom two go down.
     */
    private static final String REGIONALLIGA = "{from: \"1965-66\", upper: 1, lower: 2,"
            + " up: [{kind: round, qualify: 2, groupSize: 5, legs: 2, count: 2}],"
            + " down: [{kind: auto, count: 2}]}";

    @Test
    void aRegionalligaRoundPlaysToItsTwoWinners() {
        PyramidSeason.Link l = link(REGIONALLIGA);
        PyramidSeason.Mechanism r = l.up("round");
        assertTrue(r.playsMatches());
        assertTrue(l.moves());
        assertTrue(l.blocks());
        assertEquals(5, r.groupSize());
        assertEquals(2, r.qualify());

        // five leagues of club ids: league g's club at place k is (g+1)*100 + k
        List<List<Long>> leagues = new ArrayList<>();
        for (int g = 1; g <= 5; g++) {
            List<Long> t = new ArrayList<>();
            for (int k = 1; k <= 18; k++) {
                t.add(g * 100L + k);
            }
            leagues.add(t);
        }
        List<int[]> at = PyramidSeason.roundEntrants(r, leagues);
        assertEquals(10, at.size());
        List<Long> entrants = new ArrayList<>();
        for (int[] a : at) {
            entrants.add(leagues.get(a[0]).get(a[1]));
        }
        assertEquals(List.of(101L, 201L, 301L, 401L, 501L, 102L, 202L, 302L, 402L, 502L), entrants);

        List<List<Long>> groups = PyramidSeason.roundGroups(r, entrants);
        assertEquals(2, groups.size());
        assertEquals(List.of(101L, 301L, 501L, 202L, 402L), groups.get(0));
        assertEquals(List.of(201L, 401L, 102L, 302L, 502L), groups.get(1));

        // play every group: the club with the lower id wins each match (the champions of the earlier leagues)
        List<List<Long>> finals = new ArrayList<>();
        for (List<Long> g : groups) {
            List<PyramidSeason.Tie<Long>> fixtures = PyramidSeason.roundFixtures(r, g);
            assertEquals(20, fixtures.size(), "five clubs home and away: 20 matches");
            List<CupGroups.Result> results = new ArrayList<>();
            for (PyramidSeason.Tie<Long> f : fixtures) {
                boolean homeWins = f.upper() < f.lower();
                results.add(new CupGroups.Result(f.upper(), f.lower(), homeWins ? 2 : 0, homeWins ? 0 : 1));
            }
            List<Long> order = new ArrayList<>();
            for (LeagueStandingRow row : CupGroups.table(g, results, new int[] { 2, 1, 0 },
                    List.of(TieBreaker.GOAL_DIFFERENCE), null)) {
                order.add(row.getClubId());
            }
            finals.add(order);
        }
        List<Long> promoted = PyramidSeason.roundPromoted(r, finals);
        assertEquals(List.of(101L, 102L), promoted);

        List<Long> bundesliga = new ArrayList<>();
        for (long k = 1; k <= 18; k++) {
            bundesliga.add(k);
        }
        List<PyramidSeason.Swap<Long>> swaps = PyramidSeason.upSwaps(bundesliga, promoted, List.of(0, 0));
        assertEquals(2, swaps.size());
        assertEquals(18L, swaps.get(0).down());
        assertEquals(101L, swaps.get(0).up());
        assertEquals(17L, swaps.get(1).down());
        assertEquals(102L, swaps.get(1).up());
        assertTrue(PyramidSeason.autoMoves(l, bundesliga, leagues, null).isEmpty(),
                "no automatic promotion: the round decides who goes up");
    }

    @Test
    void roundFixturesWithOneLegPlayEachPairOnce() {
        PyramidSeason.Mechanism r = link("{upper: 1, lower: 2, up: [{kind: round, groupSize: 4, count: 1, legs: 1}]}")
                .up("round");
        List<PyramidSeason.Tie<String>> f = PyramidSeason.roundFixtures(r, List.of("a", "b", "c", "d"));
        assertEquals(6, f.size());
        assertEquals(List.of("x"), PyramidSeason.roundPromoted(r, List.of(List.of("x", "y"))));
    }

    @Test
    void aClosedLinkMovesNobody() {
        // Argentina 1965-66 shape (D30): no relegation from the Primera
        PyramidSeason.Link l = link("{from: \"1965-66\", until: \"1965-66\", upper: 1, lower: 2,"
                + " up: [{kind: closed}], down: [{kind: closed}]}");
        assertTrue(l.closed());
        assertFalse(l.moves());
        assertFalse(l.blocks());
        assertNull(PyramidSeason.autoLink(List.of(l), 1, 2, 1965), "no automatic moves on a closed link");
        assertNull(PyramidSeason.moveLink(List.of(l), 1, 2, 1965, null));
        // even a closed link that lists auto moves nobody
        PyramidSeason.Link both = link("{upper: 1, lower: 2, up: [{kind: closed}, {kind: auto, count: 2}],"
                + " down: [{kind: auto, count: 2}]}");
        assertTrue(PyramidSeason.autoMoves(both, table("a", 20), List.of(table("b", 20)), null).isEmpty());
        assertFalse(link("{upper: 1, lower: 2, up: [{kind: auto, count: 2}], down: [{kind: auto, count: 2}]}")
                .closed());
    }

    @Test
    void averagesRelegateTheLowestPointsPerGameOverThreeSeasons() {
        PyramidSeason.Link l = link("{from: \"1983-84\", upper: 1, lower: 2,"
                + " up: [{kind: auto, count: 2}], down: [{kind: averages, seasons: 3, minSeasons: 1, count: 2}]}");
        PyramidSeason.Mechanism m = l.down("averages");
        assertEquals(3, m.seasons());
        assertEquals(1, m.minSeasons());
        assertTrue(m.moves());
        assertTrue(m.blocks());
        assertTrue(l.moves());

        List<String> table = List.of("a", "b", "c", "d", "e", "f");
        Map<String, List<PyramidSeason.SeasonRecord>> h = new HashMap<>();
        // the current season first; 38 games a season
        h.put("a", recs(60, 70, 65));
        h.put("b", recs(50, 20, 20, 90)); // a fourth season back does not count
        h.put("c", recs(48, 52, 50));
        h.put("d", recs(45, 60, 61));
        h.put("e", recs(40, 70, 70)); // last this season, saved by its past
        h.put("f", recs(41)); // just promoted: averaged over its one season (41/38)
        List<String> down = PyramidSeason.averagesRelegated(m, table, h::get, null);
        assertEquals(List.of("b", "f"), down, "b 90/114, then f 41/38");

        assertEquals(90.0 / 114, PyramidSeason.pointsAverage(h.get("b"), 3), 1e-9);
        assertEquals(0.0, PyramidSeason.pointsAverage(List.of(), 3));
        assertEquals(5, PyramidSeason.averageSeasons(m, 5), "the era's league.averageSeasons wins");
        assertEquals(3, PyramidSeason.averageSeasons(null, null));
    }

    @Test
    void anEqualAverageSendsDownTheClubLowerInTheTable() {
        PyramidSeason.Mechanism m = link("{upper: 1, lower: 2, down: [{kind: averages, seasons: 2, count: 1}]}")
                .down("averages");
        Map<String, List<PyramidSeason.SeasonRecord>> h = Map.of("a", recs(50, 50), "b", recs(30, 30), "c",
                recs(40, 20), "d", recs(20, 40));
        assertEquals(List.of("d"), PyramidSeason.averagesRelegated(m, List.of("a", "b", "c", "d"), h::get, null));
    }

    private static List<PyramidSeason.SeasonRecord> recs(int... points) {
        List<PyramidSeason.SeasonRecord> out = new ArrayList<>();
        for (int p : points) {
            out.add(new PyramidSeason.SeasonRecord(p, 38));
        }
        return out;
    }
}
