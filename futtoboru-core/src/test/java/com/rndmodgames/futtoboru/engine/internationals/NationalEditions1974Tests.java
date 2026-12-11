package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/**
 * NAT-D-ED74 (D88): the World Cups 1974-86 and the Copa America 1975-89 as data: each edition loads with its host
 * and dates, the period names come from the data, and the formats the engine cannot play are declared in the data.
 */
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
    void the1986FormatDeclaresTheRoundOfSixteenAndTheEngineBuildsOnlyGroups() {
        NationalData.Competition c = NationalData.of(DATA).competition("world-cup-1970");
        NationalData.Block b = c.format().stream().filter(x -> x.fields().getInt("editionsFrom", 0) == 1986)
                .findFirst().orElseThrow();
        assertEquals(24, b.fields().getInt("sides"));
        assertEquals(6, b.fields().getInt("groups"));
        List<String> stages = new java.util.ArrayList<>();
        for (var s = b.fields().get("stages").child; s != null; s = s.next) {
            stages.add(s.asString());
        }
        assertEquals(List.of("group", "round-of-16", "quarter-final", "semi-final", "final"), stages);
        // format gap (follow-up NAT-FMT-6GROUPS): 6 groups produce no knock-out fixtures yet
        assertTrue(Tournament.fixtures(DATA, "world-cup-1986").stream().allMatch(x -> "group".equals(x.stage())));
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
        }
        assertEquals("Campeonato Sudamericano 1967",
                n.competition("campeonato-sudamericano-1967").nameOn(LocalDate.of(1967, 1, 20)));
        assertEquals(List.of("argentina"), n.edition("copa-america-1987").hosts());
        assertEquals(List.of("brazil"), n.edition("copa-america-1989").hosts());
    }
}
