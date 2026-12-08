package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.cup.CupGroups;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;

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

    // ------------------------------------------------------------------------------------------------ ER66-06c

    private static List<Long> ids(long first, int n) {
        List<Long> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(first + i);
        }
        return out;
    }

    @Test
    void twoZonesOfElevenPlayOneInterzonalARoundHomeAndAwayAgainstTheSameClub() {
        List<List<Long>> zones = List.of(ids(100, 11), ids(200, 11));
        List<List<List<long[]>>> days = new ArrayList<>();
        for (int z = 0; z < 2; z++) {
            days.add(CupGroups.matchdays(new CupSection(z + 1, zones.get(z), 2, 2)));
        }
        List<long[]> inter = ArgentineSplitYear.interzonal(zones, days);
        assertEquals(22, inter.size(), "one a round, 22 rounds (RSSSF arg67)");
        Map<Long, Integer> count = new HashMap<>();
        Map<Long, Long> partner = new HashMap<>();
        for (long[] f : inter) {
            assertTrue((f[0] < 200) != (f[1] < 200), "one club of each zone");
            for (long c : new long[] { f[0], f[1] }) {
                count.merge(c, 1, Integer::sum);
            }
            Long before = partner.put(f[0], f[1]);
            assertTrue(before == null || before == f[1], "the same pair both legs");
            partner.put(f[1], f[0]);
            for (long[] zoneMatch : days.get(f[0] < 200 ? 0 : 1).get((int) f[2])) {
                assertTrue(zoneMatch[0] != f[0] && zoneMatch[1] != f[0], "the interzonal club rests in its zone");
            }
        }
        assertEquals(22, count.size());
        assertTrue(count.values().stream().allMatch(n -> n == 2), "each club two interzonal matches");
        for (long[] f : inter) {
            assertTrue(inter.stream().anyMatch(g -> g[0] == f[1] && g[1] == f[0]), "home and away");
        }
    }

    @Test
    void zonesOfUnequalSizePlayNoInterzonal() {
        List<List<Long>> zones = List.of(ids(100, 11), ids(200, 10));
        List<List<List<long[]>>> days = new ArrayList<>();
        for (int z = 0; z < 2; z++) {
            days.add(CupGroups.matchdays(new CupSection(z + 1, zones.get(z), 2, 2)));
        }
        assertTrue(ArgentineSplitYear.interzonal(zones, days).isEmpty());
    }

    @Test
    void anInterzonalMatchCountsInBothZoneTables() {
        CupSection a = new CupSection(1, ids(100, 3), 2, 2);
        CupSection b = new CupSection(2, ids(200, 3), 2, 2);
        Match m = new Match();
        m.setId(1L);
        m.setHomeClubId(100L);
        m.setAwayClubId(200L);
        m.setHomeGoals(0);
        m.setAwayGoals(2);
        m.setIsPlayed(true);
        ArgentineSplitYear.zoneTables(new com.rndmodgames.futtoboru.system.SaveGame(), List.of(a, b), List.of(m));
        assertEquals(3, a.getRows().size());
        assertEquals(3, b.getRows().size());
        LeagueStandingRow top = b.getRows().get(0);
        assertEquals(200L, top.getClubId());
        assertEquals(1, top.getPlayed());
        assertEquals(2, top.getPoints());
        LeagueStandingRow loser = a.getRows().get(2);
        assertEquals(100L, loser.getClubId());
        assertEquals(1, loser.getPlayed());
        assertEquals(1, b.getRows().get(0).getPosition());
    }

    @Test
    void theNacionalTakesTheInteriorClubsAfterTwelveOfTheMetropolitano() {
        CompetitionEdition metro = new CompetitionEdition();
        metro.setSections(List.of(zone(1, 100, 11), zone(2, 200, 11)));
        List<Long> interior = List.of(901L, 902L, 903L, 904L);
        List<Long> clubs = ArgentineSplitYear.nacionalClubs(metro, 12, interior, 16);
        assertEquals(16, clubs.size());
        assertTrue(clubs.containsAll(interior), "the four interior clubs");
        assertEquals(12, clubs.stream().filter(c -> c < 900).count());
        // a printed interior club missing from the world: the Metropolitano's next best takes its place
        List<Long> three = ArgentineSplitYear.nacionalClubs(metro, 12, List.of(901L, 902L, 903L), 16);
        assertEquals(16, three.size());
        assertEquals(13, three.stream().filter(c -> c < 900).count());
        // 1969: 13 of the Metropolitano and 5 of the interior (es Wikipedia)
        assertEquals(18, ArgentineSplitYear.nacionalClubs(metro, ArgentineSplitYear.METRO_PLACES.get(1969),
                List.of(901L, 902L, 903L, 904L, 905L), 18).size());
    }

    @Test
    void theInteriorListsFollowTheYearsPages() {
        assertEquals(List.of("club-atletico-central-cordoba-santiago-del-estero", "chaco-for-ever",
                "san-lorenzo-mar-del-plata-1965", "club-atletico-san-martin-mendoza"), ArgentineSplitYear.INTERIOR.get(1967));
        assertEquals(5, ArgentineSplitYear.INTERIOR.get(1969).size());
        for (int y = 1967; y <= 1972; y++) {
            assertTrue(ArgentineSplitYear.INTERIOR.containsKey(y), "interior clubs of " + y);
        }
    }

    @Test
    void eachYearOpensOnItsPrintedDay() {
        ForeignLeagues.Split split = ForeignLeagues.split(ArgentineSplitYear.PRIMERA, 1967);
        assertEquals(LocalDate.of(1967, 3, 5), split.firstOpening(1967)); // Friday 3 March -> Sunday
        assertEquals(LocalDate.of(1968, 3, 3), split.firstOpening(1968)); // 1 March 1968
        assertEquals(LocalDate.of(1969, 2, 23), split.firstOpening(1969)); // 21 February 1969
        assertEquals(LocalDate.of(1970, 3, 22), split.firstOpening(1970)); // 20 March 1970
        assertEquals(LocalDate.of(1971, 3, 7), split.firstOpening(1971)); // 5 March 1971
        assertEquals(LocalDate.of(1972, 2, 27), split.firstOpening(1972)); // 25 February 1972
        assertEquals(LocalDate.of(1967, 9, 10), split.secondOpening(1967));
        assertEquals(LocalDate.of(1968, 9, 8), split.secondOpening(1968));
        assertEquals(LocalDate.of(1969, 9, 7), split.secondOpening(1969));
        assertEquals(LocalDate.of(1970, 9, 6), split.secondOpening(1970));
        assertEquals(LocalDate.of(1971, 10, 10), split.secondOpening(1971));
        assertEquals(LocalDate.of(1972, 10, 15), split.secondOpening(1972));
        assertEquals(LocalDate.of(1973, 3, 4), split.firstOpening(1973), "a later year reuses 3 March (placeholder)");
    }

    @Test
    void anOctoberNacionalPlaysTwiceAWeekToEndBeforeChristmas() {
        ForeignLeagues.Split split = ForeignLeagues.split(ArgentineSplitYear.PRIMERA, 1971);
        assertEquals(split.secondOpening(1967).plusWeeks(14), split.secondRoundDay(1967, 14, 15), "1967 weekly");
        LocalDate last = split.secondRoundDay(1971, 14, 15);
        assertTrue(last.isBefore(LocalDate.of(1971, 12, 23)), last.toString());
        assertEquals(split.secondOpening(1971).plusDays(3), split.secondRoundDay(1971, 1, 15), "the Wednesday after");
    }
}
