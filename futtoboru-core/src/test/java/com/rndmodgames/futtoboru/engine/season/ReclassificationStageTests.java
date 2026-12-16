package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * FIX-NAC67-E (D85, RSSSF arg67/arg68): the Reclasificatorio as data: the 1967 and 1968 Primera/B links name the
 * stage, its entrants are the 9th to 11th of each Metropolitano zone and Primera B's first four, and its first six
 * play the Primera next season (the clubs it sends up and down become the link's plain moves).
 */
@Tag("slow") // D111: 32 s, over the 2 s of a per-merge test
class ReclassificationStageTests {

    private static List<LeagueStandingRow> rows(long first, int n) {
        List<LeagueStandingRow> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(LeagueStandingRow.of(i + 1, first + i, 20, 0, 0, 0, 0, 0, 40 - i));
        }
        return out;
    }

    private static CupSection zone(int number, long first, int n) {
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ids.add(first + i);
        }
        CupSection s = new CupSection(number, ids, 2, 2);
        s.setRows(rows(first, n));
        return s;
    }

    private static PyramidSeason.Link link(int year) {
        Pyramids.Pyramid afa = Pyramids.read(GameData.loadDefault().all(GameData.PYRAMID)).get("argentina-afa");
        for (PyramidSeason.Link l : afa.links()) {
            if (l.holdsIn(year) && l.upper() != null && l.upper() == 1 && l.lower() != null && l.lower() == 2) {
                return l;
            }
        }
        return null;
    }

    @Test
    void the1967And1968LinksAreTheSourcedReclasificatorio() {
        for (int year : List.of(1967, 1968)) {
            PyramidSeason.Mechanism m = ReclassificationStage.of(link(year));
            assertNotNull(m, year + ": the Primera and B exchange through the stage");
            assertEquals("argentine-reclasificatorio", m.competition());
            assertEquals(List.of(9, 10, 11), m.upperPlaces(), "the 9th to 11th of each zone");
            assertEquals(year == 1967 ? List.of(1, 2) : List.of(1, 2, 3, 4), m.lowerPlaces(),
                    year == 1967 ? "Primera B's first two of each zone" : "Primera B's first four");
            assertEquals(6, m.count(), "its first six play the Primera");
            assertTrue(m.playsMatches() && link(year).blocks(), "the next editions wait for it");
        }
        assertEquals(null, ReclassificationStage.of(link(1969)), "1969 is another format (not modelled)");
    }

    @Test
    void nac6720TheStagesSourcedDaysAreData() {
        GameData data = GameData.loadDefault();
        List<String> stageErrors = data.getReport().getErrors().stream()
                .filter(e -> e.contains("argentine-reclasificatorio") || e.contains(".stages")).toList();
        assertTrue(stageErrors.isEmpty(), "the stages blocks load clean: " + stageErrors);
        ReclassificationStage.Window w67 = ReclassificationStage.window(data, "argentine-reclasificatorio", 1967);
        assertEquals(java.time.LocalDate.of(1967, 8, 13), w67.opens(), "RSSSF arg67: round 1 on 13 August");
        assertEquals(java.time.LocalDate.of(1967, 12, 23), w67.closes(), "round 18 on 23 December");
        ReclassificationStage.Window w68 = ReclassificationStage.window(data, "argentine-reclasificatorio", 1968);
        assertEquals(java.time.LocalDate.of(1968, 8, 2), w68.opens());
        assertEquals(java.time.LocalDate.of(1968, 12, 7), w68.closes());
        assertEquals(null, ReclassificationStage.window(data, "argentine-reclasificatorio", 1969).opens());
    }

    @Test
    void theEntrantsAreTheZonesNinthToEleventhAndTheLowerTablesFirstFour() {
        CompetitionEdition metro = new CompetitionEdition();
        metro.setSections(List.of(zone(1, 100, 11), zone(2, 200, 11)));
        metro.setFinalStandings(rows(100, 22)); // never read: the zones are
        CompetitionEdition b = new CompetitionEdition();
        b.setFinalStandings(rows(300, 21));
        b.setSections(List.of(zone(1, 300, 10), zone(2, 400, 11))); // FIX-NAC67-H: 1967's Primera B is two zones
        List<Long> entrants = ReclassificationStage.entrants(metro, b, ReclassificationStage.of(link(1967)));
        assertEquals(List.of(108L, 109L, 110L, 208L, 209L, 210L, 300L, 301L, 400L, 401L), entrants);
        CompetitionEdition b68 = new CompetitionEdition();
        b68.setFinalStandings(rows(300, 19));
        assertEquals(List.of(108L, 109L, 110L, 208L, 209L, 210L, 300L, 301L, 302L, 303L),
                ReclassificationStage.entrants(metro, b68, ReclassificationStage.of(link(1968))), "1968: one table");
    }

    @Test
    void theFirstSixPlayTheUpperLevelAndTheMovesFollow() {
        CompetitionEdition metro = new CompetitionEdition();
        metro.setSections(List.of(zone(1, 100, 11), zone(2, 200, 11)));
        metro.setFinalStandings(rows(100, 11));
        metro.getFinalStandings().addAll(rows(200, 11));
        for (LeagueStandingRow r : metro.getFinalStandings()) {
            metro.getParticipantClubsIds().add(r.getClubId());
        }
        CompetitionEdition b = new CompetitionEdition();
        b.setFinalStandings(rows(300, 21));
        // the stage's table: two of B's in the first six (301 first, 303 sixth), two Primera clubs below it
        long[] order = { 301, 108, 109, 110, 208, 303, 209, 300, 210, 302 };
        List<LeagueStandingRow> table = new ArrayList<>();
        for (int i = 0; i < order.length; i++) {
            table.add(LeagueStandingRow.of(i + 1, order[i], 18, 0, 0, 0, 0, 0, 30 - i));
        }
        CompetitionEdition stage = new CompetitionEdition();
        stage.setFinalStandings(table);
        ReclassificationStage.Outcome o = ReclassificationStage.outcome(stage,
                new ReclassificationStage.Levels(null, null, metro, b), ReclassificationStage.of(link(1967)));
        assertEquals(List.of(301L, 303L), o.up());
        assertEquals(List.of(209L, 210L), o.down());

        // the roll: the stage's moves as plain moves of the link (the Primera stays 22)
        List<Long> upper = new ArrayList<>();
        for (LeagueStandingRow r : metro.getFinalStandings()) {
            upper.add(r.getClubId());
        }
        List<Long> lower = new ArrayList<>();
        for (LeagueStandingRow r : b.getFinalStandings()) {
            lower.add(r.getClubId());
        }
        Map<Integer, List<Long>> tables = new LinkedHashMap<>();
        tables.put(1, upper);
        tables.put(2, lower);
        PyramidSeason.Link plain = ReclassificationStage.moves(link(1967), o, tables);
        Map<Integer, List<Long>> next = PyramidRollover.next(List.of(plain), 1967, tables);
        assertEquals(22, next.get(1).size());
        assertTrue(next.get(1).containsAll(List.of(301L, 303L)), "up through the stage");
        assertTrue(!next.get(1).contains(209L) && !next.get(1).contains(210L), "down through the stage");
        assertTrue(next.get(1).contains(110L) && !next.get(1).contains(300L), "the rest as the stage said");
        assertTrue(next.get(2).containsAll(List.of(209L, 210L, 300L, 302L)));
        assertEquals(21, next.get(2).size());
    }
}
