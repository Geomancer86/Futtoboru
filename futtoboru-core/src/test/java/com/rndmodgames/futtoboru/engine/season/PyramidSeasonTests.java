package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * C2-07 (D73): the generic {@link PyramidSeason} step on test data: {@code auto} by count and per group, {@code assign}
 * by latitude (north to north) and by data, the link that holds in a season, and England's level 2/3 link read from
 * {@code pyramids.json}.
 */
class PyramidSeasonTests {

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

    @Test
    void autoByCountSwapsTheBottomOfTheUpperWithTheTopOfTheLower() {
        PyramidSeason.Link l = link("{from: \"1898-99\", upper: 1, lower: 2, up: [{kind: auto, count: 2}],"
                + " down: [{kind: auto, count: 2}]}");
        List<PyramidSeason.Swap<String>> swaps = PyramidSeason.autoMoves(l, table("a", 18), List.of(table("b", 18)),
                null);
        assertEquals(2, swaps.size());
        assertEquals("a18", swaps.get(0).down(), "the bottom club first");
        assertEquals("b1", swaps.get(0).up());
        assertEquals("a17", swaps.get(1).down());
        assertEquals("b2", swaps.get(1).up());
        assertEquals(0, swaps.get(1).group());
    }

    @Test
    void autoPerGroupTakesEachGroupsChampionAndAssignByLatitudeSendsNorthToNorth() {
        PyramidSeason.Link l = link("{from: \"1920-21\", upper: 2, lower: 3, up: [{kind: auto, perGroup: 1}],"
                + " down: [{kind: auto, perGroup: 1}, {kind: assign, by: latitude}]}");
        // groups: south (index 0), north (index 1); the bottom club northern, the one above southern
        Map<String, Double> lat = Map.of("a22", 53.8, "a21", 51.4, "s1", 51.5, "s2", 51.5, "n1", 53.9, "n2", 53.9);
        List<PyramidSeason.Swap<String>> swaps = PyramidSeason.autoMoves(l, table("a", 22),
                List.of(table("s", 2), table("n", 2)), r -> lat.getOrDefault(r, Double.NaN));
        assertEquals(2, swaps.size());
        assertEquals("a22", swaps.get(0).down());
        assertEquals(1, swaps.get(0).group(), "the northern club into the northern group");
        assertEquals("n1", swaps.get(0).up(), "it swaps with that group's champion");
        assertEquals("a21", swaps.get(1).down());
        assertEquals(0, swaps.get(1).group());
        assertEquals("s1", swaps.get(1).up());
    }

    @Test
    void oneGroupPerGroupMovesOneEachWay() {
        PyramidSeason.Link l = PyramidSeason.THIRD_DIVISION_DEFAULT;
        List<PyramidSeason.Swap<String>> swaps = PyramidSeason.autoMoves(l, table("a", 22), List.of(table("t", 22)),
                r -> Double.NaN);
        assertEquals(1, swaps.size());
        assertEquals("a22", swaps.get(0).down());
        assertEquals("t1", swaps.get(0).up());
    }

    @Test
    void neverMoreThanHalfTheUpperTableAndNothingWithoutAuto() {
        PyramidSeason.Link l = link("{upper: 1, lower: 2, up: [{kind: auto, count: 4}], down: [{kind: auto, count: 4}]}");
        assertEquals(2, PyramidSeason.autoMoves(l, table("a", 4), List.of(table("b", 8)), null).size());
        PyramidSeason.Link vote = link("{upper: 1, lower: 2, up: [{kind: expand, targetSize: 16}]}");
        assertTrue(PyramidSeason.autoMoves(vote, table("a", 16), List.of(table("b", 16)), null).isEmpty());
    }

    @Test
    void theLinkThatHoldsInASeason() {
        List<PyramidSeason.Link> links = List.of(
                link("{from: \"1892-93\", until: \"1897-98\", upper: 1, lower: 2, up: [{kind: testMatches, pairs: 3}]}"),
                link("{from: \"1898-99\", upper: 1, lower: 2, up: [{kind: auto, count: 2}], down: [{kind: auto, count: 2}]}"));
        assertNull(PyramidSeason.autoLink(links, 1, 2, 1895), "test matches, not auto");
        assertSame(links.get(1), PyramidSeason.autoLink(links, 1, 2, 1898));
        assertSame(links.get(1), PyramidSeason.autoLink(links, 1, 2, 1930));
        assertNull(PyramidSeason.autoLink(links, 2, 3, 1930));
        assertEquals(1920, PyramidSeason.seasonYear("1920-21", 0));
    }

    @Test
    void englandsDataHoldsTheThirdDivisionLink() {
        PyramidSeason.Link l = PyramidSeason.autoLink(Leagues.ENGLAND_FL, 2, 3, 1921);
        assertNotNull(l, "pyramids.json links level 2 and 3 from 1920-21");
        assertEquals(Integer.valueOf(1), l.up("auto").perGroup());
        assertEquals("latitude", l.down("assign").by());
        assertNull(PyramidSeason.autoLink(Leagues.ENGLAND_FL, 2, 3, 1919), "no Third Division before 1920-21");
        assertNotNull(PyramidSeason.autoLink(Leagues.ENGLAND_FL, 1, 2, 1898));
    }

    @Test
    void assignByDataPlacesTheListedClubsUnderTheOneLeagueRule() {
        SaveGame game = new SaveGame();
        game.setMainAuthority(new Authority());
        Club a = new Club("A");
        a.setId(1L);
        Club b = new Club("B");
        b.setId(2L);
        game.getAllClubs().add(a);
        game.getAllClubs().add(b);
        League old = new League();
        old.setId(10L);
        old.setLeagueClubs(new ArrayList<>(List.of(a)));
        League third = new League();
        third.setId(11L);
        game.getMainAuthority().getLeagues().add(old);
        game.getMainAuthority().getLeagues().add(third);
        PyramidSeason.assignByData(game, third, List.of(a, b));
        assertEquals(List.of(a, b), third.getLeagueClubs());
        assertTrue(old.getLeagueClubs().isEmpty(), "a club plays in one league");
        assertSame(third, Leagues.of(game, b));
    }
}
