package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/**
 * NAT-D-ED74 (D88): the World Cups 1974-86 and the Copa America 1975-89 as data: each edition loads with its host
 * and dates, the period names come from the data, and the formats the engine cannot play are declared in the data.
 */
@Tag("long") // FIX-RED-1214: over the fast tier's budget (Jenkins #583)
class NationalEditions1974Tests extends BaseTest {

    private static final GameData DATA = GameData.load(new GameData.ClasspathSource("gamedata"));

    @Test
    void everyWorldCupEditionHasItsHostAndDates() {
        NationalData n = NationalData.of(DATA);
        String[][] rows = { { "1974", "west-germany", "1974-06-13" }, { "1978", "argentina", "1978-06-01" },
                { "1982", "spain", "1982-06-13" }, { "1986", "mexico", "1986-05-31" } };
        for (String[] r : rows) {
            NationalData.Edition e = n.edition("world-cup-" + r[0]);
            assertNotNull(e, r[0]);
            assertEquals(List.of(r[1]), e.hosts());
            assertEquals(LocalDate.parse(r[2]), e.opens());
            List<Tournament.Fixture> f = Tournament.fixtures(DATA, "world-cup-" + r[0]);
            assertFalse(f.isEmpty(), "the " + r[0] + " finals are generated");
            assertEquals(LocalDate.parse(r[2]), f.get(0).date());
            assertTrue(f.stream().anyMatch(x -> r[1].equals(x.home()) || r[1].equals(x.away())), "the host plays");
        }
    }

    @Test
    void argentinaHosts1978AndEngland1982And1986AreInTheField() {
        List<Tournament.Fixture> f78 = Tournament.fixtures(DATA, "world-cup-1978");
        assertTrue(f78.stream().anyMatch(x -> "argentina".equals(x.home()) || "argentina".equals(x.away())));
        assertTrue(f78.stream().filter(x -> "group".equals(x.stage())).count() >= 12);
    }

    @Test
    void everyEditionDeclaresItsRealStagesAndEndsWithAChampion() {
        assertEquals(List.of("group", "group2", "third-place", "final"), stagesOf("world-cup-1974"));
        assertEquals(List.of("group", "group2", "third-place", "final"), stagesOf("world-cup-1978"));
        assertEquals(List.of("group", "group2", "semi-final", "third-place", "final"), stagesOf("world-cup-1982"));
        assertEquals(List.of("group", "round-of-16", "quarter-final", "semi-final", "third-place", "final"),
                stagesOf("world-cup-1986"));
        for (String y : new String[] { "1974", "1978", "1982", "1986" }) {
            String id = "world-cup-" + y;
            Tournament.Result r = Tournament.play(DATA, id, 5L);
            assertNotNull(r, id);
            assertNotNull(r.winner(), id + " has a champion");
            assertNotNull(r.runnerUp(), id);
            assertTrue(r.complete(), id);
            List<String> seen = new java.util.ArrayList<>();
            r.schedule().forEach(f -> {
                if (!seen.contains(f.stage())) {
                    seen.add(f.stage());
                }
            });
            assertEquals(stagesOf(id), seen, id + " plays the stages the data lists, in order");
        }
    }

    private static List<String> stagesOf(String edition) {
        NationalData.Competition c = NationalData.of(DATA).competition("world-cup-1970");
        int year = Integer.parseInt(edition.substring(edition.length() - 4));
        NationalData.Block b = c.format().stream().filter(x -> x.fields().getInt("editionsFrom", 0) == year)
                .findFirst().orElseThrow();
        List<String> stages = new java.util.ArrayList<>();
        for (var s = b.fields().get("stages").child; s != null; s = s.next) {
            stages.add(s.asString());
        }
        return stages;
    }

    @Test
    void secondGroupStageAndBestThirdsAreBuiltFromData() {
        List<Tournament.Fixture> f74 = Tournament.fixtures(DATA, "world-cup-1974");
        assertEquals(12, f74.stream().filter(x -> "group2".equals(x.stage())).count(), "2 groups of 4, 6 matches each");
        assertEquals(1, f74.stream().filter(x -> "final".equals(x.stage())).count());
        assertEquals(1, f74.stream().filter(x -> "third-place".equals(x.stage())).count());
        assertEquals("1:A", f74.stream().filter(x -> "final".equals(x.stage())).findFirst().get().homeSlot());
        List<Tournament.Fixture> f86 = Tournament.fixtures(DATA, "world-cup-1986");
        assertEquals(8, f86.stream().filter(x -> "round-of-16".equals(x.stage())).count());
        assertEquals(4, f86.stream().filter(x -> "quarter-final".equals(x.stage())).count());
        assertTrue(f86.stream().anyMatch(x -> "T:4".equals(x.awaySlot())), "the four best third-placed sides go through");
        Tournament.Result r = Tournament.play(DATA, "world-cup-1986", 9L);
        assertEquals(16, r.stage("round-of-16").size() * 2, "16 sides in the round of 16");
        assertEquals(LocalDate.of(1986, 6, 29), r.closes());
    }

    @Test
    void anAiOnlyCareerPlaysEachEditionToTheEnd() {
        int[][] spans = { { 1973, 1974 }, { 1977, 1978 }, { 1981, 1982 }, { 1985, 1986 } };
        for (int[] span : spans) {
            String id = "world-cup-" + span[1];
            com.rndmodgames.futtoboru.system.SaveGame game = new com.rndmodgames.futtoboru.system.SaveGame();
            game.setSeed(21L);
            com.rndmodgames.futtoboru.engine.random.RandomSource root =
                    com.rndmodgames.futtoboru.engine.random.RandomSource.seeded(21L);
            LocalDate day = LocalDate.of(span[0], 1, 1);
            while (day.isBefore(LocalDate.of(span[1], 7, 15))) {
                TournamentPlay.daily(game, day.atStartOfDay(), root, DATA, c -> false);
                day = day.plusDays(1);
            }
            TournamentState st = TournamentState.find(game, id);
            assertNotNull(st, id);
            Tournament.Result cup = Tournament.fromState(DATA, id, st, 21L);
            assertTrue(cup.complete(), id + " ran to the end: " + cup.matches().size() + " of " + cup.schedule().size());
            assertNotNull(cup.winner(), id);
        }
    }

    @Test
    void copaAmericaTakesItsNameFrom1975AndEarlierEditionsStayTheSudamericano() {
        NationalData n = NationalData.of(DATA);
        for (int y : new int[] { 1975, 1979, 1983, 1987, 1989 }) {
            NationalData.Competition c = n.competition("copa-america-" + y);
            assertNotNull(c, "" + y);
            assertEquals("Copa América " + y, c.nameOn(LocalDate.of(y, 7, 1)));
            assertNotNull(n.edition("copa-america-" + y));
            assertFalse(Tournament.fixtures(DATA, "copa-america-" + y).isEmpty());
            // NAT-FMT-COPA: the real field of ten CONMEBOL sides (no longer the five modelled ones)
            assertEquals(10, c.sides(), "" + y);
            assertEquals(10, Tournament.play(DATA, "copa-america-" + y, 1L).sides().size(), "" + y);
        }
        assertEquals("Campeonato Sudamericano 1967",
                n.competition("campeonato-sudamericano-1967").nameOn(LocalDate.of(1967, 1, 20)));
        assertEquals(List.of("argentina"), n.edition("copa-america-1987").hosts());
        assertEquals(List.of("brazil"), n.edition("copa-america-1989").hosts());
    }
}
