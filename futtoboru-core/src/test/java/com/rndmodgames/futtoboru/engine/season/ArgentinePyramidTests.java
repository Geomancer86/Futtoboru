package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.temporal.CalendarRulesTestAccess;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * C2-18c (D73): the Argentine pyramid of the shipped data (Primera, B, C, D from 1965) and its calendar-year rollover
 * with the sourced moves: promotion with no relegation in 1965 and 1966 (the Primera 18 clubs to 20).
 */
class ArgentinePyramidTests {

    private static Pyramids.Pyramid afa;

    @BeforeAll
    static void load() {
        GameData data = GameData.loadDefault();
        afa = Pyramids.read(data.all(GameData.PYRAMID)).get("argentina-afa");
    }

    private static List<String> table(String prefix, int size) {
        List<String> out = new ArrayList<>();
        for (int i = 1; i <= size; i++) {
            out.add(prefix + i);
        }
        return out;
    }

    @Test
    void autoExchangesComeFromThePyramidData() {
        // DC-05b: the game moves the AFA's relegation links itself because its record says so, no list in the code
        assertTrue(afa.autoExchanges());
        GameData data = GameData.loadDefault();
        for (Pyramids.Pyramid p : Pyramids.read(data.all(GameData.PYRAMID)).values()) {
            if (!p.id().equals("argentina-afa")) {
                assertTrue(!p.autoExchanges(), p.id());
            }
        }
    }

    @Test
    void fourLevelsFrom1965() {
        assertNotNull(afa);
        assertEquals(1, afa.levels().get("argentine-primera-division"));
        assertEquals(2, afa.levels().get("argentine-primera-b"));
        assertEquals(3, afa.levels().get("argentine-primera-c"));
        assertEquals(4, afa.levels().get("argentine-primera-d"));
        assertEquals(List.of("argentine-primera-division"), afa.tops());
    }

    @Test
    void the1965LinksPromoteWithoutRelegating() {
        PyramidSeason.Link top = PyramidSeason.autoLink(afa.links(), 1, 2, 1965);
        assertNotNull(top);
        assertEquals(2, PyramidSeason.count(top.up("auto"), 1)); // Colon and Quilmes
        assertNull(top.down("auto")); // no relegation from the Primera Division
        assertNull(PyramidSeason.autoLink(afa.links(), 1, 2, 1964), "the 1965 moves hold from 1965");
        assertEquals(1, PyramidSeason.count(PyramidSeason.autoLink(afa.links(), 2, 3, 1965).up("auto"), 1));
        assertEquals(1, PyramidSeason.count(PyramidSeason.autoLink(afa.links(), 3, 4, 1966).up("auto"), 1));
    }

    @Test
    void theAfaReElectionPlaceholderStopsBefore1965() {
        PyramidSeason.Link first = afa.links().get(0);
        assertTrue(first.holdsIn(1964));
        assertTrue(!first.holdsIn(1965), "1965-66: no club leaves the Primera Division");
    }

    @Test
    void the1965RolloverGrowsThePrimeraFrom18To20() {
        Map<Integer, List<String>> tables = new LinkedHashMap<>();
        tables.put(1, table("p", 18));
        tables.put(2, table("b", 23));
        tables.put(3, table("c", 18));
        tables.put(4, table("d", 21));
        Map<Integer, List<String>> next = PyramidRollover.next(afa.links(), 1965, tables);
        assertEquals(20, next.get(1).size());
        assertEquals(List.of("p1", "p2", "p3", "p4", "p5", "p6", "p7", "p8", "p9", "p10", "p11", "p12", "p13", "p14",
                "p15", "p16", "p17", "p18", "b1", "b2"), next.get(1));
        // B: -2 up, +1 from C (Almirante Brown): 22 as the 1966 edition
        assertEquals(22, next.get(2).size());
        assertEquals("c1", next.get(2).get(21));
        assertEquals(18, next.get(3).size()); // -1 up, +1 from D
        assertEquals("d1", next.get(3).get(17));
        assertEquals(20, next.get(4).size()); // -1 up; new affiliates are entrants, not moves
    }

    @Test
    void the1966RolloverMovesTwoUpToThePrimeraAndOneClubPerLowerLink() {
        Map<Integer, List<String>> tables = new LinkedHashMap<>();
        tables.put(1, table("p", 20));
        tables.put(2, table("b", 22));
        tables.put(3, table("c", 18));
        tables.put(4, table("d", 22));
        Map<Integer, List<String>> next = PyramidRollover.next(afa.links(), 1966, tables);
        // ER66-06c: Union and Deportivo Espanol went up (the 1967 Metropolitano's 22 clubs)
        assertEquals(22, next.get(1).size());
        assertEquals(List.of("b1", "b2"), next.get(1).subList(20, 22));
        assertEquals(21, next.get(2).size());
        assertEquals(18, next.get(3).size());
        assertEquals(21, next.get(4).size());
    }

    /** ER66-06c: the printed counts after each Metropolitano (es Wikipedia, Campeonato Metropolitano 1967-72) */
    @Test
    void theMetropolitanoYearsMoveThePrintedCounts() {
        int[][] counts = { { 1967, 22, 2, 2 }, { 1968, 22, 2, 2 }, { 1969, 22, 1, 0 }, { 1970, 21, 3, 1 },
                { 1971, 19, 2, 1 }, { 1972, 18, 2, 1 } };
        for (int[] c : counts) {
            Map<Integer, List<String>> tables = new LinkedHashMap<>();
            tables.put(1, table("p", c[1]));
            tables.put(2, table("b", 20));
            Map<Integer, List<String>> next = PyramidRollover.next(afa.links(), c[0], tables);
            assertEquals(c[1] - c[2] + c[3], next.get(1).size(), c[0] + " Primera");
            assertTrue(!next.get(1).contains("p" + c[1]), c[0] + ": the last goes down");
            assertEquals(c[3] > 0, next.get(1).contains("b1"), c[0] + ": B's first goes up when one goes up");
            assertEquals(20 - c[3] + c[2], next.get(2).size(), c[0] + " Primera B");
        }
    }

    @Test
    void anExchangeLinkSwapsAsManyUpAsDown() {
        PyramidSeason.Link swap = PyramidSeason.Link.parse(new com.badlogic.gdx.utils.JsonReader()
                .parse("{from: \"1965\", upper: 1, lower: 2, up: [{kind: auto, count: 2}], down: [{kind: auto, count: 2}]}"));
        Map<Integer, List<String>> tables = new LinkedHashMap<>();
        tables.put(1, table("p", 6));
        tables.put(2, table("b", 6));
        Map<Integer, List<String>> next = PyramidRollover.next(List.of(swap), 1965, tables);
        assertEquals(List.of("p1", "p2", "p3", "p4", "b1", "b2"), next.get(1));
        assertEquals(List.of("b3", "b4", "b5", "b6", "p6", "p5"), next.get(2));
    }

    @Test
    void argentinaRollsOverOnItsCalendarYear() {
        // the country calendar is installed by the database load; a pure test installs Argentina's own (C2-18d)
        Map<Integer, com.rndmodgames.futtoboru.engine.temporal.CalendarRules> before = CalendarRulesTestAccess.installed();
        Map<String, Map<Integer, com.rndmodgames.futtoboru.engine.temporal.CalendarRules>> beforeCountries =
                CalendarRulesTestAccess.installedCountries();
        try {
            com.rndmodgames.futtoboru.engine.temporal.CalendarRules argentina = com.rndmodgames.futtoboru.engine.temporal.CalendarRules
                    .read(new com.badlogic.gdx.utils.JsonReader().parse("{\"country\":\"argentina\",\"inverted\":true,"
                            + "\"rollover\":\"01-01\",\"league\":{\"opens\":{\"onOrAfter\":\"04-23\",\"weekday\":\"sunday\"},"
                            + "\"closes\":{\"onOrBefore\":\"08-20\",\"weekday\":\"sunday\"},\"founding\":\"02-21\",\"sources\":[]}}"),
                            i -> null);
            com.rndmodgames.futtoboru.engine.temporal.CalendarRules.install(Map.of(), Map.of("argentina", Map.of(1893, argentina)));
            assertEquals("1966", PyramidRollover.nextSeasonLabel(1965, "argentina"));
            assertEquals("1967", PyramidRollover.nextSeasonLabel(1966, "argentina"));
            assertEquals("1966-67", PyramidRollover.nextSeasonLabel(1965, "england"));
        } finally {
            com.rndmodgames.futtoboru.engine.temporal.CalendarRules.install(before, beforeCountries);
        }
    }

    /** ARG65-07: the year-end moves are the game's own only where the links promote without relegating */
    @Test
    void onlyThePromotionOnlyPyramidIsGovernedByTheRollCall() {
        assertEquals(3, PyramidRollCall.governing("argentina-afa", 1965).size()); // A-B, B-C, C-D
        assertNull(PyramidRollCall.governing("argentina-afa", 1964));
        assertNull(PyramidRollCall.governing("england-fl", 1965), "England keeps its votes");
        // ER66-06c: Argentina's relegation links (1967 on) and the down-only 1969 link are moved here too
        assertEquals(1, PyramidRollCall.governing("argentina-afa", 1967).size());
        assertEquals(1, PyramidRollCall.governing("argentina-afa", 1969).size());
        assertNull(PyramidRollCall.governing(null, 1965));
    }
}
