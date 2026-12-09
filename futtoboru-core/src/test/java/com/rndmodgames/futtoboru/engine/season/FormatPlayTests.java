package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.era.FormatProposal;
import com.rndmodgames.futtoboru.engine.era.PoliticsState;
import com.rndmodgames.futtoboru.engine.temporal.LeagueFixtureGenerator;
import com.rndmodgames.futtoboru.tables.competitions.LeagueTableData;

/**
 * ASM-17b: a passed format row reaches play: its sections build two zone tables for the next season and its up/down
 * places set the pyramid link's counts; with no row everything is as the data has it.
 */
class FormatPlayTests extends BaseTest {

    private static final String COMP = "test-primera";
    private static final LocalDateTime START = LocalDateTime.of(1892, 9, 3, 0, 0);

    private EngineTestWorld world() {
        EngineTestWorld w = new EngineTestWorld(application, 8);
        w.league.setDataId(COMP);
        for (int i = 0; i < 8; i++) {
            w.club(i).setDataId("c" + i);
        }
        CompetitionEdition e = new CompetitionEdition();
        e.setId(w.game.getIdAllocator().nextId());
        e.setName("Test Primera 1892-93");
        e.setStartDate(START);
        e.setEndDate(START.plusMonths(8));
        w.league.getEditions().add(e);
        return w;
    }

    @Test
    void aPassedRowOfTwoSectionsBuildsTwoZoneTables() {
        EngineTestWorld w = world();
        PoliticsState.of(w.game).formats().put(COMP + "/1892",
                new FormatProposal.Proposal("assoc", COMP, 1892, 8, 2, 0, 3, 3, null).encode());
        List<Match> fixtures = new LeagueFixtureGenerator(w.game).generateLeagueFixtures(w.league, START,
                START.plusMonths(8));
        assertEquals(2 * 4 * 3, fixtures.size(), "home and away inside each zone only");
        w.game.setGameDate(START.plusDays(1));
        List<LeagueTableData.Section> tables = LeagueTableData.sections(w.league, null, w.game.getGameDate());
        assertEquals(2, tables.size(), "two zone tables");
        assertEquals(4, tables.get(0).rows().size());
        assertEquals(4, tables.get(1).rows().size());
    }

    @Test
    void withoutARowTheLeagueStaysOneTable() {
        EngineTestWorld w = world();
        List<Match> fixtures = new LeagueFixtureGenerator(w.game).generateLeagueFixtures(w.league, START,
                START.plusMonths(8));
        assertEquals(8 * 7, fixtures.size(), "one double round robin");
        assertTrue(LeagueSections.sections(w.league, START.plusDays(1)).isEmpty());
    }

    @Test
    void aPassedRowSetsThePlacesUpAndDown() {
        PyramidSeason.Link data = new PyramidSeason.Link(1892, 1900, 1, 2,
                List.of(new PyramidSeason.Mechanism("auto", 1, null, null)),
                List.of(new PyramidSeason.Mechanism("auto", 1, null, null)));
        FormatProposal.Proposal row = new FormatProposal.Proposal("assoc", COMP, 1892, 10, 2, 0, 3, 3, null);
        Map<Integer, List<String>> tables = new LinkedHashMap<>();
        tables.put(1, names("a", 10));
        tables.put(2, names("b", 10));
        Map<Integer, List<String>> next = PyramidRollover.next(List.of(PyramidRollCall.withRow(data, row)), 1892,
                tables);
        assertEquals(List.of("b0", "b1", "b2"), new ArrayList<>(next.get(1).subList(7, 10)), "three come up");
        assertTrue(next.get(2).containsAll(List.of("a7", "a8", "a9")), "three go down");
        Map<Integer, List<String>> same = PyramidRollover.next(List.of(data), 1892, tables);
        assertEquals(List.of("b0"), new ArrayList<>(same.get(1).subList(9, 10)), "no row: the data's one place");
    }

    private static List<String> names(String prefix, int n) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(prefix + i);
        }
        return out;
    }
}
