package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.cup.CupGroups;
import com.rndmodgames.futtoboru.engine.cup.Qualification;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;

/** ER66-06b: the split year's pure rules (who splits, the Nacional's sixteen, the merged table, a drawn tie). */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class SplitYearTests {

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
        primera.setDataId(com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA);
        League b = new League();
        b.setDataId("argentine-primera-b");
        assertFalse(SplitYear.splits(primera, 1966));
        assertTrue(SplitYear.splits(primera, 1967));
        assertTrue(SplitYear.splits(primera, 1970));
        assertFalse(SplitYear.splits(b, 1967));
    }

    static final String METRO = "argentine-metropolitano";
    static final String NACIONAL = "argentine-nacional";
    static final String REGIONAL = "argentine-torneo-regional";

    /** ARG67-01b: the shipped Nacional entry rows (season-1965/qualification.json), by year */
    static Map<Integer, Qualification.Rule> shippedNacionalRows() {
        Map<Integer, Qualification.Rule> out = new HashMap<>();
        try (InputStream in = SplitYearTests.class.getResourceAsStream("/gamedata/season-1965/qualification.json")) {
            for (JsonValue v = new JsonReader().parse(in).child; v != null; v = v.next) {
                Qualification.Rule r = Qualification.parse(v);
                if (NACIONAL.equals(r.to())) {
                    for (int y = r.from(); y <= r.until(); y++) {
                        out.put(y, r);
                    }
                }
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        return out;
    }

    private static Qualification.Rule rule(String edges, int count) {
        return Qualification.parse(new JsonReader().parse("{\"to\": \"" + NACIONAL + "\", \"from\": \"1967\", \"count\": "
                + count + ", \"closed\": true, \"edges\": [" + edges + "], \"fallback\": \"NONE\"}"));
    }

    private static final String SIX_A_ZONE = "{\"source\": \"LEAGUE_PLACE\", \"competition\": \"" + METRO
            + "\", \"perSection\": true, \"places\": [1,2,3,4,5,6], \"fallback\": \"NONE\"}";
    private static final String FILL = "{\"source\": \"LEAGUE_PLACE\", \"competition\": \"" + METRO
            + "\", \"places\": [1], \"fill\": true}";

    /** test club ids: "i1".."i9" are 901..909 in the world, anything else is missing */
    private static Long testClub(String dataId) {
        return dataId.matches("i\\d") ? 900L + Integer.parseInt(dataId.substring(1)) : null;
    }

    @Test
    void theNacionalTakesSixOfEachZoneThenTheNextBestToSixteen() {
        CompetitionEdition metro = new CompetitionEdition();
        metro.setSections(List.of(zone(1, 100, 11), zone(2, 200, 10)));
        List<Long> clubs = SplitYear.nacionalClubs(metro, METRO, rule(SIX_A_ZONE + "," + FILL, 16), 1967, 16,
                SplitYearTests::testClub);
        assertEquals(16, clubs.size());
        for (long i = 0; i < 6; i++) {
            assertTrue(clubs.contains(100 + i) && clubs.contains(200 + i), "the first six of each zone");
        }
        assertEquals(16, clubs.stream().distinct().count());
        assertFalse(clubs.contains(110L), "the last of zone 1 is out");
    }

    @Test
    void theMergedTableRanksBothZonesByPoints() {
        List<LeagueStandingRow> t = SplitYear.merged(List.of(zone(1, 100, 11), zone(2, 200, 10)));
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
        List<LeagueStandingRow> t = SplitYear.merged(List.of(zone(1, 100, 11), zone(2, 200, 10)));
        Match m = new Match();
        m.setHomeClubId(203L);
        m.setAwayClubId(101L);
        m.setHomeGoals(1);
        m.setAwayGoals(1);
        assertEquals(101L, SplitYear.winner(m, t));
        m.setHomeGoals(2);
        assertEquals(203L, SplitYear.winner(m, t));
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
        List<long[]> inter = SplitYear.interzonal(zones, days);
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
        assertTrue(SplitYear.interzonal(zones, days).isEmpty());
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
        SplitYear.zoneTables(new com.rndmodgames.futtoboru.system.SaveGame(), List.of(a, b), List.of(m));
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
        String four = "{\"source\": \"INVITATION\", \"clubs\": [\"i1\", \"i2\", \"i3\", \"i4\"]}";
        List<Long> clubs = SplitYear.nacionalClubs(metro, METRO, rule(SIX_A_ZONE + "," + four + "," + FILL, 16),
                1967, 16, SplitYearTests::testClub);
        assertEquals(16, clubs.size());
        assertTrue(clubs.containsAll(List.of(901L, 902L, 903L, 904L)), "the four interior clubs");
        assertEquals(12, clubs.stream().filter(c -> c < 900).count());
        // a printed interior club missing from the world: the Metropolitano's next best takes its place
        String missing = "{\"source\": \"INVITATION\", \"clubs\": [\"i1\", \"i2\", \"i3\", \"gone\"]}";
        List<Long> three = SplitYear.nacionalClubs(metro, METRO,
                rule(SIX_A_ZONE + "," + missing + "," + FILL, 16), 1967, 16, SplitYearTests::testClub);
        assertEquals(16, three.size());
        assertEquals(13, three.stream().filter(c -> c < 900).count());
    }

    /**
     * The Nacional's clubs as SplitYear computed them before ARG67-01b (the oracle): six of each zone, the
     * merged table's next best to {@code metroPlaces}, the interior clubs in the world, the next best to {@code size}.
     */
    private static List<Long> oldNacionalClubs(CompetitionEdition metro, int metroPlaces, List<Long> interior, int size) {
        List<Long> out = new ArrayList<>();
        for (CupSection s : metro.getSections()) {
            for (int i = 0; i < 6 && i < s.getRows().size(); i++) {
                out.add(s.getRows().get(i).getClubId());
            }
        }
        List<LeagueStandingRow> merged = SplitYear.merged(metro.getSections());
        for (LeagueStandingRow r : merged) {
            if (out.size() < metroPlaces && !out.contains(r.getClubId())) {
                out.add(r.getClubId());
            }
        }
        for (Long id : interior) {
            if (out.size() < size && !out.contains(id)) {
                out.add(id);
            }
        }
        for (LeagueStandingRow r : merged) {
            if (out.size() < size && !out.contains(r.getClubId())) {
                out.add(r.getClubId());
            }
        }
        return out;
    }

    /** the old SplitYear.INTERIOR lists (the Java the data replaces) */
    private static final Map<Integer, List<String>> OLD_INTERIOR = Map.of(
            1967, List.of("club-atletico-central-cordoba-santiago-del-estero", "chaco-for-ever",
                    "san-lorenzo-mar-del-plata-1965", "club-atletico-san-martin-mendoza"),
            1968, List.of("club-atletico-belgrano", "club-huracan-ingeniero-white",
                    "club-sportivo-independiente-rivadavia", "club-atletico-san-martin-tucuman"),
            1969, List.of("club-sportivo-desamparados", "san-lorenzo-mar-del-plata-1965",
                    "club-atletico-san-martin-tucuman", "club-atletico-san-martin-mendoza", "talleres-cordoba"),
            // ARG67-25: 1970 re-pinned, San Martin (Tucuman) has a FIXED edge of its own after Talleres (its route story)
            // ARG67-NAC-DATA: 1970-72 are the verified entrants (plazas fijas, then the Torneo Regional's), RP-ARG65REG2
            1970, List.of("gimnasia-y-esgrima-de-mendoza", "kimberley-mar-del-plata", "talleres-cordoba",
                    "club-atletico-san-martin-tucuman", "gimnasia-y-esgrima-de-jujuy", "club-atletico-san-martin-san-juan"),
            1971, List.of("club-atletico-belgrano", "gimnasia-y-esgrima-de-mendoza", "kimberley-mar-del-plata",
                    "club-atletico-san-martin-tucuman", "guarani-antonio-franco-posadas", "don-orione-barranqueras",
                    "club-atletico-san-martin-mendoza", "club-atletico-central-cordoba-santiago-del-estero",
                    "juventud-antoniana-salta", "huracan-comodoro-rivadavia", "club-huracan-ingeniero-white"),
            1972, List.of("club-atletico-belgrano", "san-lorenzo-mar-del-plata-1965", "club-atletico-san-martin-tucuman",
                    "club-atletico-san-martin-mendoza", "club-sportivo-desamparados", "bartolome-mitre-posadas",
                    "independiente-trelew", "gimnasia-y-esgrima-de-mendoza"));

    /** ARG67-01b: each shipped row gives the same clubs in the same order as the old Java (seeded runs keep their order) */
    @Test
    void theDataRowsGiveTheOldJavaNacionalInTheSameOrder() {
        Map<Integer, Qualification.Rule> rows = shippedNacionalRows();
        CompetitionEdition metro = new CompetitionEdition();
        // zone 2 stronger at the top so the merged order differs from the zone order (the 1969 13th place)
        List<LeagueStandingRow> a = new ArrayList<>();
        List<LeagueStandingRow> b = new ArrayList<>();
        List<Long> aIds = new ArrayList<>();
        List<Long> bIds = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            aIds.add(100L + i);
            bIds.add(200L + i);
            a.add(LeagueStandingRow.of(i + 1, 100L + i, 22, 0, 0, 0, 20 - i, 20, 30 - 3 * i));
            b.add(LeagueStandingRow.of(i + 1, 200L + i, 22, 0, 0, 0, 25 - i, 20, 40 - i));
        }
        CupSection za = new CupSection(1, aIds, 2, 2);
        za.setRows(a);
        CupSection zb = new CupSection(2, bIds, 2, 2);
        zb.setRows(b);
        metro.setSections(List.of(za, zb));
        for (int year = 1967; year <= 1969; year++) {
            List<String> old = OLD_INTERIOR.get(year);
            Qualification.Rule row = rows.get(year);
            assertTrue(row != null, "a row for " + year);
            // ARG67-05a/05b: the interim invitation is gone, the Regional's group winners enter
            assertTrue(row.edges(Qualification.INVITATION).isEmpty(), year + " has no invitation edge");
            assertEquals(REGIONAL, row.edges(Qualification.STAGE).get(0).competition());
            // 1969: four group winners, then the fifth place (Desamparados) by the play-off edge
            int[] order = year == 1969 ? new int[] { 1, 2, 3, 4, 0 } : new int[] { 0, 1, 2, 3 };
            int metroPlaces = year == 1969 ? 13 : 12;
            // every interior club in the world, then one missing (its place to the Metropolitano's next best)
            for (int missing = -1; missing < old.size(); missing += old.size()) {
                Map<String, Long> world = new HashMap<>();
                List<Long> interior = new ArrayList<>();
                for (int i : order) {
                    if (i != missing) {
                        world.put(old.get(i), 900L + i);
                        interior.add(900L + i);
                    }
                }
                List<Long> want = oldNacionalClubs(metro, metroPlaces, interior, metroPlaces + old.size());
                // 1969: the first four are the Regional's group winners, the fifth comes by the play-off edge
                List<Long> groupWinners = year == 1969 && missing != 0 ? interior.subList(0, 4) : interior;
                Map<String, List<Long>> winners = Map.of(REGIONAL, groupWinners);
                assertEquals(want, SplitYear.nacionalClubs(metro, METRO, row, year, 16, world::get, winners),
                        year + " (missing " + missing + ")");
            }
        }
        assertEquals(18, SplitYear.nacionalClubs(metro, METRO, rows.get(1969), 1969, 16, d -> 1L + d.length())
                .size(), "1969: 13 of the Metropolitano and 5 of the interior");
    }

    /** ARG67-14: 1970-72 read one Metropolitano table: places 1-12 / 17 / 18, 1970 the Petit's two (PT), then the interior */
    @Test
    void the1970To1972RowsReadOneTableAndThePetitStage() {
        Map<Integer, Qualification.Rule> rows = shippedNacionalRows();
        CompetitionEdition metro = new CompetitionEdition();
        List<Long> ids = new ArrayList<>();
        List<LeagueStandingRow> table = new ArrayList<>();
        for (int i = 0; i < 21; i++) {
            ids.add(100L + i);
            table.add(LeagueStandingRow.of(i + 1, 100L + i, 20, 0, 0, 0, 20 - i, 20, 40 - i));
        }
        CupSection one = new CupSection(1, ids, 1, 2);
        one.setRows(table);
        metro.setSections(List.of(one));
        Map<String, Long> world = new HashMap<>();
        for (int year = 1970; year <= 1972; year++) {
            List<String> old = OLD_INTERIOR.get(year);
            List<Long> interior = new ArrayList<>();
            for (int i = 0; i < old.size(); i++) {
                world.put(old.get(i), 900L + i);
                interior.add(900L + i);
            }
            List<Long> petit = year == 1970 ? List.of(113L, 112L) : List.of();
            List<Long> want = new ArrayList<>(ids.subList(0, year == 1970 ? 12 : year == 1971 ? 17 : 18));
            want.addAll(petit);
            want.addAll(interior);
            // ARG67-05b: the plazas fijas by FIXED edges, then the Regional's winners (1972: the repechaje place after them)
            int winnersEnd = year == 1970 ? 6 : year == 1971 ? 11 : 7;
            Map<String, List<Long>> winners = Map.of(REGIONAL, interior.subList(4, winnersEnd));
            Qualification.Rule row = rows.get(year);
            // ARG67-23: 1970 and 1972 take one plaza by the Liga Mendocina's Torneo de los 4 (a PLAYOFF edge), not a FIXED one
            // ARG67-25: San Martin (Tucuman) is a FIXED edge of its own (it carries its route story)
            // ARG67-28: 1970's Cordoba place is the Talleres v Belgrano tie (a PLAYOFF edge, Talleres first), not FIXED
            assertEquals(year == 1971 ? 4 : year == 1970 ? 2 : 3, row.edges(Qualification.FIXED).stream().mapToInt(x -> x.clubs().size()).sum(), year + " plazas fijas");
            assertTrue(row.edges(Qualification.INVITATION).isEmpty(), year + " has no invitation edge");
            assertEquals(year == 1971 ? 0 : 1, row.edges(Qualification.PLAYOFF).stream()
                    .filter(e -> !Qualification.miniPlayoff(e)).count(), year + " repechaje (1972) or Cordoba tie (1970) edge");
            assertEquals(year == 1971 ? 0 : 1, row.edges(Qualification.PLAYOFF).stream().filter(Qualification::miniPlayoff)
                    .count(), year + " Mendoza Torneo edge");
            List<Long> got = SplitYear.nacionalClubs(metro, METRO, row, year, 16, world::get, petit, winners);
            assertEquals(want, got.subList(0, want.size()), year + " order: table places, the Petit's two, the interior");
        }
    }

    /** ARG67-NAC-DATA: an odd Nacional (23 clubs in 1971-style, 7 small) is a full single round robin with byes */
    @Test
    void anOddNacionalIsAFullSingleRoundRobinWithByes() {
        for (int n : new int[] { 7, 23, 28, 26 }) {
            List<Long> ids = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                ids.add(1000L + i);
            }
            List<List<long[]>> days = CupGroups.matchdays(new CupSection(1, ids, 1, 1));
            java.util.Set<String> pairs = new java.util.HashSet<>();
            for (List<long[]> day : days) {
                java.util.Set<Long> today = new java.util.HashSet<>();
                for (long[] f : day) {
                    assertTrue(today.add(f[0]) && today.add(f[1]), n + " clubs: a club twice on one day");
                    assertTrue(pairs.add(Math.min(f[0], f[1]) + "-" + Math.max(f[0], f[1])), n + " clubs: a pair twice");
                }
            }
            assertEquals(n * (n - 1) / 2, pairs.size(), n + " clubs: every pair meets once");
            assertEquals(n % 2 == 1 ? n : n - 1, days.size(), n + " clubs: rounds");
        }
    }

    /** ARG67-01b: with no rule at all the Nacional is the merged table's top (QualificationTests: no row, first row) */
    @Test
    void noRuleAtAllTakesTheMergedTop() {
        CompetitionEdition metro = new CompetitionEdition();
        metro.setSections(List.of(zone(1, 100, 11), zone(2, 200, 11)));
        // no rule at all (no data): the merged table's top secondClubs
        List<Long> top = SplitYear.nacionalClubs(metro, METRO, null, 1973, 16, d -> null);
        assertEquals(16, top.size());
        assertEquals(SplitYear.merged(metro.getSections()).get(0).getClubId(), top.get(0));
    }

    @Test
    void eachYearOpensOnItsPrintedDay() {
        ForeignLeagues.Split split = ForeignLeagues.split(com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA, 1967);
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
        ForeignLeagues.Split split = ForeignLeagues.split(com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.ARGENTINA, 1971);
        assertEquals(split.secondOpening(1967).plusWeeks(14), split.secondRoundDay(1967, 14, 15), "1967 weekly");
        LocalDate last = split.secondRoundDay(1971, 14, 15);
        assertTrue(last.isBefore(LocalDate.of(1971, 12, 23)), last.toString());
        assertEquals(split.secondOpening(1971).plusDays(3), split.secondRoundDay(1971, 1, 15), "the Wednesday after");
    }

    // ------------------------------------------------------------------------------------------------ ARG67-05a

    private static Qualification.Rule regionalRow() {
        try (InputStream in = SplitYearTests.class.getResourceAsStream("/gamedata/season-1965/qualification.json")) {
            for (JsonValue v = new JsonReader().parse(in).child; v != null; v = v.next) {
                Qualification.Rule r = Qualification.parse(v);
                if (REGIONAL.equals(r.to())) {
                    return r;
                }
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        return null;
    }

    /** ARG67-05a/05b: the 1967-72 Nacional rows name the Regional by their rule (no id in Java) */
    @Test
    void theNacionalsOf1967To1972ReadTheRegionalsGroupWinners() {
        assertEquals(REGIONAL, SplitYear.regionalId(NACIONAL, 1967));
        for (int year = 1968; year <= 1972; year++) {
            assertEquals(REGIONAL, SplitYear.regionalId(NACIONAL, year), year + ": ARG67-05b, the Regional feeds it too");
        }
    }

    /** ARG67-05a: the Regional's entry rows give the sourced groups: A and C are played, B and D have one club here */
    @Test
    void theRegionalRowPutsTheSourcedClubsInTheirGroups() {
        Qualification.Rule row = regionalRow();
        assertTrue(row != null && row.closed() && row.from() == 1967 && row.until() == 1967);
        Map<String, List<String>> groups = new java.util.TreeMap<>();
        for (Qualification.Edge e : row.edges(Qualification.INVITATION)) {
            groups.put(e.stage(), e.clubs());
        }
        assertEquals(List.of("GA", "GB", "GC", "GD"), new ArrayList<>(groups.keySet()));
        // ARG67-17: the printed entrants with a sourced club record join the four first named in ARG67-05a
        assertEquals(List.of("club-atletico-central-cordoba-santiago-del-estero", "gimnasia-y-esgrima-de-jujuy",
                "club-atletico-central-norte-salta", "sportivo-guzman-1965"), groups.get("GA")); // ARG67-25: Guzman
        // ARG67-22: San Martin (Mendoza) enters by the Liga Mendocina's place (LEAGUE_PLACE, season previous), not invited
        assertEquals(List.of("atletico-de-la-juventud-alianza-san-juan", "atletico-policial-catamarca",
                "estudiantes-san-luis", "americo-tesorieri-la-rioja"), groups.get("GB")); // ARG67-27: Tesorieri (low, coin-toss contradiction)
        assertEquals(List.of("club-atletico-san-martin-mendoza"), row.edges(Qualification.LEAGUE_PLACE).get(0).clubs());
        assertEquals(List.of("chaco-for-ever", "guarani-antonio-franco-posadas", "huracan-corrientes",
                "instituto-atletico-central-cordoba", "racing-cordoba-1965", "sportivo-patria-formosa"), groups.get("GC"));
        assertEquals(List.of("san-lorenzo-mar-del-plata-1965", "all-boys-santa-rosa", "germinal-rawson", "independiente-neuquen",
                "club-atletico-olimpo", "villa-congreso-viedma"), groups.get("GD"));
    }

    /**
     * ARG67-05a: the Regional's winners are whoever won their groups: the Nacional takes them in group order, and a
     * club that lost its group (history's winner or not) is out; a group with no winner gives its place to the
     * Metropolitano's next best.
     */
    @Test
    void theNacionalTakesTheGroupWinnersWhoeverTheyAre() {
        CompetitionEdition metro = new CompetitionEdition();
        metro.setSections(List.of(zone(1, 100, 11), zone(2, 200, 11)));
        Qualification.Rule row = shippedNacionalRows().get(1967);
        // group A won by the club history did not send (a Jujuy club here), B and D by their only club, C by Chaco
        List<Long> winners = List.of(951L, 952L, 953L, 954L);
        List<Long> clubs = SplitYear.nacionalClubs(metro, METRO, row, 1967, 16, d -> null, Map.of(REGIONAL, winners));
        assertEquals(16, clubs.size());
        assertEquals(winners, clubs.subList(12, 16), "the four group winners after the twelve of the Metropolitano");
        assertFalse(clubs.contains(950L), "a club that lost its group is not in the Nacional");
        // three groups played out: the fourth place goes to the Metropolitano's next best, not to a losing finalist
        List<Long> three = SplitYear.nacionalClubs(metro, METRO, row, 1967, 16, d -> null,
                Map.of(REGIONAL, winners.subList(0, 3)));
        assertEquals(16, three.size());
        assertEquals(winners.subList(0, 3), three.subList(12, 15));
        assertTrue(three.get(15) >= 100L && three.get(15) < 300L, "the next best of the Metropolitano");
    }
}
