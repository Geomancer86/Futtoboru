package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;

/** ER66-06b: the split year's pure rules (who splits, the Nacional's sixteen, the merged table, a drawn tie). */
class ArgentineSplitYearTests {

    private static CupSection zone(int number, long firstId, int clubs) {
        List<Long> ids = new ArrayList<>();
        List<LeagueStandingRow> rows = new ArrayList<>();
        for (int i = 0; i < clubs; i++) {
            ids.add(firstId + i);
            rows.add(LeagueStandingRow.of(i + 1, firstId + i, 20, 0, 0, 0, 30 - i, 20, 30 - 2 * i));
        }
        CupSection s = new CupSection(number, ids, 2, 2);
        s.setRows(rows);
        return s;
    }

    @Test
    void onlyThePrimeraSplitsAndOnlyFrom1967() {
        League primera = new League();
        primera.setDataId(ArgentineSplitYear.PRIMERA);
        League b = new League();
        b.setDataId("argentine-primera-b");
        assertFalse(ArgentineSplitYear.splits(primera, 1966));
        assertTrue(ArgentineSplitYear.splits(primera, 1967));
        assertTrue(ArgentineSplitYear.splits(primera, 1970));
        assertFalse(ArgentineSplitYear.splits(b, 1967));
    }

    @Test
    void theNacionalTakesSixOfEachZoneThenTheNextBestToSixteen() {
        CompetitionEdition metro = new CompetitionEdition();
        metro.setSections(List.of(zone(1, 100, 11), zone(2, 200, 10)));
        List<Long> clubs = ArgentineSplitYear.nacionalClubs(metro);
        assertEquals(16, clubs.size());
        for (long i = 0; i < 6; i++) {
            assertTrue(clubs.contains(100 + i) && clubs.contains(200 + i), "the first six of each zone");
        }
        assertEquals(16, clubs.stream().distinct().count());
        assertFalse(clubs.contains(110L), "the last of zone 1 is out");
    }

    @Test
    void theMergedTableRanksBothZonesByPoints() {
        List<LeagueStandingRow> t = ArgentineSplitYear.merged(List.of(zone(1, 100, 11), zone(2, 200, 10)));
        assertEquals(21, t.size());
        assertEquals(1, t.get(0).getPosition());
        assertEquals(30, t.get(0).getPoints());
        for (int i = 1; i < t.size(); i++) {
            assertTrue(t.get(i - 1).getPoints() >= t.get(i).getPoints());
            assertEquals(i + 1, t.get(i).getPosition());
        }
    }

    @Test
    void aDrawnTieGoesToTheClubHigherInTheTable() {
        List<LeagueStandingRow> t = ArgentineSplitYear.merged(List.of(zone(1, 100, 11), zone(2, 200, 10)));
        Match m = new Match();
        m.setHomeClubId(203L);
        m.setAwayClubId(101L);
        m.setHomeGoals(1);
        m.setAwayGoals(1);
        assertEquals(101L, ArgentineSplitYear.winner(m, t));
        m.setHomeGoals(2);
        assertEquals(203L, ArgentineSplitYear.winner(m, t));
    }
}
