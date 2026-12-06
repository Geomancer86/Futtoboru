package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.engine.cup.CupStructure.Stage;
import com.rndmodgames.futtoboru.engine.random.RandomSource;

/**
 * C2-12: a cup's {@code groups} stage. The 1965-66 Scottish League Cup (reference results, D17: read here in test code
 * only, {@code docs/data/leaguecup_1965-66.csv}) is the test edition: nine sections (eight of four, one of five playing
 * one leg), section winners to a supplementary round and two-legged quarter-finals, one-match semi-finals and final.
 */
class CupGroupsTests {

    private static final String SLC = "scottish-league-cup";
    private static final String BLOCKS = "[{\"from\": \"1946-47\", \"stages\": ["
            + "{\"rounds\": \"G\", \"kind\": \"groups\", \"draw\": \"fixed\", \"groupSize\": 4, \"legs\": 2,"
            + " \"maxMatches\": 6, \"qualify\": 1, \"points\": [2, 1, 0], \"order\": [\"POINTS\", \"GOAL_AVERAGE\"],"
            + " \"then\": \"QF\"},"
            + "{\"rounds\": \"1-F\", \"draw\": \"open\"}]}]";

    /** One reference row. */
    record Row(String round, String home, String away, int hg, int ag) {
    }

    @AfterEach
    void clear() {
        CupStructure.testBlocks(null, null);
    }

    static List<Row> csv() throws IOException {
        List<Row> rows = new ArrayList<>();
        List<String> lines = Files.readAllLines(Path.of("..", "docs", "data", "leaguecup_1965-66.csv"),
                StandardCharsets.UTF_8);
        for (String line : lines.subList(1, lines.size())) {
            String[] f = line.split(",", -1);
            if (f.length < 6 || f[4].isEmpty()) {
                continue;
            }
            rows.add(new Row(f[0], f[2], f[3], Integer.parseInt(f[4]), Integer.parseInt(f[5])));
        }
        return rows;
    }

    /** The reference edition: club ids by first appearance, section order as the data has it. */
    static final class Edition {
        final Map<String, Long> ids = new LinkedHashMap<>();
        final Map<Long, String> names = new HashMap<>();
        final Map<String, List<Long>> sections = new LinkedHashMap<>();
        final Map<String, int[]> scores = new HashMap<>(); // "round|home|away" -> goals (first match only)
        final List<Long> realWinners = new ArrayList<>();

        Edition(List<Row> rows) {
            for (Row r : rows) {
                long h = id(r.home());
                long a = id(r.away());
                if (r.round().startsWith("Group")) {
                    List<Long> s = sections.computeIfAbsent(r.round(), k -> new ArrayList<>());
                    if (!s.contains(h)) {
                        s.add(h);
                    }
                    if (!s.contains(a)) {
                        s.add(a);
                    }
                    scores.putIfAbsent("G|" + h + "|" + a, new int[] { r.hg(), r.ag() });
                } else {
                    scores.putIfAbsent(r.round() + "|" + h + "|" + a, new int[] { r.hg(), r.ag() });
                    if (r.round().equals("supplementary round") || r.round().equals("QF")) {
                        for (long c : new long[] { h, a }) {
                            if (!realWinners.contains(c)) {
                                realWinners.add(c);
                            }
                        }
                    }
                }
            }
        }

        long id(String dataId) {
            return ids.computeIfAbsent(dataId, k -> {
                long id = ids.size() + 1L;
                names.put(id, k);
                return id;
            });
        }

        List<Long> entrants() {
            List<Long> out = new ArrayList<>();
            sections.values().forEach(out::addAll);
            return out;
        }

        /** Real scores where the data has the match (either way round in a section), else a seeded score. */
        CupGroups.Play play(long seed) {
            return (home, away, round, neutral, extraTime) -> {
                String key = "G".equals(round) ? "G" : "1".equals(round) ? "supplementary round" : round;
                int[] s = extraTime ? null : scores.get(key + "|" + home + "|" + away);
                if (s != null) {
                    return s.clone();
                }
                int[] r = !extraTime && "G".equals(round) ? scores.get("G|" + away + "|" + home) : null;
                if (r != null) {
                    return new int[] { r[1], r[0] };
                }
                RandomSource rng = RandomSource.seeded(seed).fork("m:" + round + ":" + home + ":" + away + ":"
                        + extraTime + ":" + neutral);
                int cap = extraTime ? 2 : 4;
                return new int[] { rng.nextInt(cap), rng.nextInt(cap) };
            };
        }
    }

    static Function<String, TieRules> slcTies() {
        return round -> "1".equals(round) || "QF".equals(round)
                ? TieRules.of(2, Integer.MAX_VALUE, "REPLAY:NEUTRAL*")
                : TieRules.of(1, Integer.MAX_VALUE, "EXTRA_TIME", "REPLAY:NEUTRAL*");
    }

    @Test
    void theGroupsStageIsReadFromTheStructureBlockAndKnockoutStagesStayAsTheyWere() {
        CupStructure.testBlocks(SLC, BLOCKS);
        CupStructure s = CupStructure.at(1965, SLC);
        Stage g = s.groupsStage();
        assertNotNull(g);
        assertTrue(g.groups());
        assertEquals(4, g.groupSize());
        assertEquals(2, g.legs());
        assertEquals(6, g.maxMatches());
        assertEquals(1, g.qualify());
        assertEquals("QF", g.then());
        assertEquals(List.of("POINTS", "GOAL_AVERAGE"), g.order());
        assertEquals(CupStructure.OPEN, s.drawFor("QF"), "the groups stage names no knockout round's draw");
        assertFalse(s.stages().get(1).groups());

        CupStructure.testBlocks("fa-cup-test", "[{\"from\": \"1927-28\", \"stages\": [{\"rounds\": \"1-F\","
                + " \"draw\": \"open\"}]}]");
        assertNull(CupStructure.at(1965, "fa-cup-test").groupsStage(), "a knockout-only cup has no groups stage");
    }

    @Test
    void thirtySevenClubsMakeEightSectionsOfFourAndOneOfFiveThatPlaysOneLeg() {
        CupStructure.testBlocks(SLC, BLOCKS);
        Stage g = CupStructure.at(1965, SLC).groupsStage();
        List<Long> clubs = new ArrayList<>();
        for (long i = 1; i <= 37; i++) {
            clubs.add(i);
        }
        List<CupSection> sections = CupGroups.sections(g, clubs);
        assertEquals(9, sections.size());
        for (int i = 0; i < 8; i++) {
            assertEquals(4, sections.get(i).getClubIds().size());
            assertEquals(2, sections.get(i).getLegs());
            assertEquals(12, CupGroups.fixtures(sections.get(i)).size());
        }
        assertEquals(5, sections.get(8).getClubIds().size());
        assertEquals(1, sections.get(8).getLegs(), "two legs would be eight matches a club, over maxMatches 6");
        List<long[]> five = CupGroups.fixtures(sections.get(8));
        assertEquals(10, five.size());
        Set<String> pairs = new HashSet<>();
        for (long[] f : five) {
            assertTrue(pairs.add(Math.min(f[0], f[1]) + "-" + Math.max(f[0], f[1])), "each pair meets once");
        }
    }

    @Test
    void theTablesOfTheRealResultsPickTheRealSectionWinners() throws IOException {
        Edition e = new Edition(csv());
        assertEquals(9, e.sections.size());
        List<Long> winners = new ArrayList<>();
        for (Map.Entry<String, List<Long>> s : e.sections.entrySet()) {
            List<CupGroups.Result> results = new ArrayList<>();
            for (Map.Entry<String, int[]> m : e.scores.entrySet()) {
                String[] k = m.getKey().split("\\|");
                long h = Long.parseLong(k[1]);
                long a = Long.parseLong(k[2]);
                if ("G".equals(k[0]) && s.getValue().contains(h)) {
                    results.add(new CupGroups.Result(h, a, m.getValue()[0], m.getValue()[1]));
                }
            }
            List<LeagueStandingRow> table = CupGroups.table(s.getValue(), results, new int[] { 2, 1, 0 },
                    List.of(TieBreaker.POINTS, TieBreaker.GOAL_AVERAGE, TieBreaker.ALPHABETICAL), e.names::get);
            winners.add(table.get(0).getClubId());
        }
        assertEquals(new HashSet<>(e.realWinners), new HashSet<>(winners), "names: " + names(e, winners));
    }

    @Test
    void aNineteenSixtyFiveScottishLeagueCupPlaysToAWinner() throws IOException {
        CupStructure.testBlocks(SLC, BLOCKS);
        Stage g = CupStructure.at(1965, SLC).groupsStage();
        Edition e = new Edition(csv());

        CompetitionEdition edition = new CompetitionEdition();
        edition.setParticipantClubsIds(e.entrants());
        CupGroups.Outcome o = CupGroups.playEdition(g, edition, null, slcTies(), e.play(1965L), 1965, e.names::get,
                null, RandomSource.seeded(1965L));

        assertEquals(9, edition.getSections().size(), "the sections are kept on the edition");
        assertEquals(new HashSet<>(e.realWinners), new HashSet<>(o.qualifiers()), "the real section winners go on");
        assertEquals(8, o.ties().size(), "one supplementary tie, four quarter-finals, two semi-finals, the final");
        assertEquals("1", o.ties().get(0).round());
        assertEquals("QF", o.ties().get(1).round());
        assertEquals("F", o.ties().get(7).round());
        assertTrue(o.ties().subList(1, 5).stream().allMatch(t -> t.matches() >= 2), "quarter-finals over two legs");
        assertNotNull(o.champion());
        assertNotNull(o.runnerUp());
        assertNotEquals(o.champion(), o.runnerUp());
        assertTrue(o.qualifiers().contains(o.champion()));
        assertEquals(o.champion(), edition.getChampionsId());
        assertEquals(o.runnerUp(), edition.getRunnersUpId());
        for (CupSection s : edition.getSections()) {
            int matches = s.getRows().stream().mapToInt(LeagueStandingRow::getPlayed).sum() / 2;
            assertEquals(s.getClubIds().size() == 4 ? 12 : 10, matches, "section " + s.getNumber());
        }

        CompetitionEdition again = new CompetitionEdition();
        again.setParticipantClubsIds(e.entrants());
        CupGroups.Outcome o2 = CupGroups.playEdition(g, again, null, slcTies(), e.play(1965L), 1965, e.names::get,
                null, RandomSource.seeded(1965L));
        assertEquals(o.champion(), o2.champion(), "the same seed plays the same edition");
    }

    @Test
    void anOpenDrawAndALevelDrawFillEverySectionOnce() {
        Stage open = new Stage("G", CupStructure.OPEN, CupStructure.GROUPS, 4, 2, 0, null, null, 2, "SF");
        Stage level = new Stage("G", CupStructure.LEVEL, CupStructure.GROUPS, 4, 2, 0, null, null, 2, "SF");
        List<Long> clubs = new ArrayList<>();
        for (long i = 1; i <= 16; i++) {
            clubs.add(i);
        }
        for (Stage s : new Stage[] { open, level }) {
            List<CupSection> sections = CupGroups.draw(s, clubs, id -> id <= 8 ? 1 : 2, RandomSource.seeded(3));
            Set<Long> seen = new HashSet<>();
            sections.forEach(x -> seen.addAll(x.getClubIds()));
            assertEquals(16, seen.size());
            assertEquals(4, sections.size());
        }
        List<CupSection> byLevel = CupGroups.draw(level, clubs, id -> id <= 8 ? 1 : 2, RandomSource.seeded(3));
        assertTrue(byLevel.get(0).getClubIds().stream().allMatch(id -> id <= 8), "the top level fills the first");
        assertTrue(byLevel.get(3).getClubIds().stream().allMatch(id -> id > 8));
        // two of each of four sections: eight to the semi-finals' slots (4) -> four preliminary ties first
        assertEquals(8, CupGroups.qualifiers(byLevel, 2).size());
    }

    private static List<String> names(Edition e, List<Long> ids) {
        List<String> out = new ArrayList<>();
        ids.forEach(id -> out.add(e.names.get(id)));
        return out;
    }
}
