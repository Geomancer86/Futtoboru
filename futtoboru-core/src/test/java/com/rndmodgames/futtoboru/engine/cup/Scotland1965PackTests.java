package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonWriter.OutputType;

import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.engine.cup.CupStructure.Stage;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.Pyramids;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * C2-18b (D73, D68): Scotland 1965-66 in the follow-on pack {@code season-1965-66}: the Scottish League's two divisions
 * (18 and 19 clubs, two up and two down), the Scottish Cup and the Scottish League Cup with its sections (the C2-12
 * groups stage: nine sections filled by level, the winners to a supplementary round and two-legged quarter-finals).
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class Scotland1965PackTests {

    private static final String SLC = "scottish-league-cup";
    private static GameData data;

    @BeforeAll
    static void load() {
        data = GameData.loadDefault();
        List<Qualification.Rule> rules = new ArrayList<>();
        for (DataRecord rec : data.records("qualification", null)) {
            rules.add(Qualification.parse(rec::raw));
        }
        Qualification.testRules = rules;
    }

    @AfterAll
    static void restore() {
        Qualification.testRules = null;
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @AfterEach
    void clear() {
        CupStructure.testBlocks(null, null);
    }

    private static List<String> participants(String edition) {
        DataRecord e = data.get(GameData.EDITION, edition);
        assertNotNull(e, edition);
        return e.refs("participants");
    }

    private static CupStructure slc() {
        CupStructure.testBlocks(SLC, data.get(GameData.COMPETITION, SLC).raw("structure").toJson(OutputType.json));
        return CupStructure.at(1965, SLC);
    }

    @Test
    void theScottishEditionsLoadWithTheirSizes() {
        assertEquals("", data.getReport().errorsText(), "the shipped data with Scotland 1965-66 is valid");
        assertTrue(data.isStartSeason("1965-66"), "a New Game start since START-89 (START65)");
        assertTrue(data.startableSeasons().contains("1965-66"), "listed at New Game (START65-UNHIDE, Q4 A gate met)");
        assertNotNull(data.get(GameData.COMPETITION, "scottish-league-second"));
        assertNotNull(data.get(GameData.COMPETITION, SLC));
        List<String> first = participants("scottish-league-1965-66");
        List<String> second = participants("scottish-league-second-1965-66");
        assertEquals(18, first.size());
        assertEquals(19, second.size());
        Set<String> league = new HashSet<>(first);
        league.addAll(second);
        assertEquals(37, league.size(), "37 different League clubs");
        assertTrue(first.contains("celtic") && second.contains("ayr-united"));
        assertEquals(league, new HashSet<>(participants("scottish-league-cup-1965-66")), "every League club enters");
        List<String> cup = participants("scottish-cup-1965-66");
        assertEquals(45, cup.size());
        assertTrue(cup.containsAll(List.of("selkirk-1965", "glasgow-university-1965", "ross-county")),
                "the non-League clubs of the preliminary rounds");
    }

    @Test
    void theRealResultsAreInResultsJsonExceptTheUndatedTie() {
        Map<String, Integer> count = new HashMap<>();
        for (DataRecord r : data.records("result", "1965-66")) {
            count.merge(r.str("edition"), 1, Integer::sum);
        }
        assertEquals(306, count.get("scottish-league-1965-66"), "18 clubs, 34 games each");
        assertEquals(342, count.get("scottish-league-second-1965-66"), "19 clubs, 36 games each");
        assertEquals(57, count.get("scottish-cup-1965-66"), "58 staged rows, one without a date");
        assertEquals(120, count.get("scottish-league-cup-1965-66"));
    }

    @Test
    void theSecondDivisionIsLevelTwoOfTheScottishPyramidWithTwoUpAndTwoDown() {
        DatabaseLoader.load(data, RandomSource.seeded(1965L));
        assertEquals("scotland-sl", Pyramids.ofDivision("scottish-league-second"));
        assertEquals(Integer.valueOf(2), Pyramids.levelOf("scotland-sl", "scottish-league-second"));
        assertEquals(Integer.valueOf(1), Pyramids.levelOf("scotland-sl", "scottish-league"));
        DataRecord p = data.get(GameData.PYRAMID, "scotland-sl");
        assertEquals(2, p.raw("levels").size);
        assertEquals("1965-66", p.raw("levels").child.next.getString("from"));
        assertEquals("1964-65", p.raw("links").child.getString("until"), "the re-election link ends");
        com.badlogic.gdx.utils.JsonValue link = p.raw("links").child.next;
        assertEquals(1, link.getInt("upper"));
        assertEquals(2, link.getInt("lower"));
        assertEquals(2, link.get("up").child.getInt("count"));
        assertEquals(2, link.get("down").child.getInt("count"));
    }

    @Test
    void theLeagueCupHasNineSectionsByLevelAndItsWinnersGoOn() {
        CupStructure s = slc();
        assertNotNull(s);
        assertNull(CupStructure.at(1964, SLC), "no format staged before 1965-66");
        Stage g = s.groupsStage();
        assertNotNull(g);
        assertEquals(CupStructure.LEVEL, g.draw());
        assertEquals(4, g.groupSize());
        assertEquals(2, g.legs());
        assertEquals(6, g.maxMatches());
        assertEquals(1, g.qualify(), "the section winners");
        assertEquals("QF", g.then());

        // 18 First Division clubs (ids 1-18) and 19 Second (19-37): the first four sections are all First Division
        List<Long> clubs = new ArrayList<>();
        for (long id = 1; id <= 37; id++) {
            clubs.add(id);
        }
        List<CupSection> sections = CupGroups.draw(g, clubs, id -> id <= 18 ? 1 : 2, RandomSource.seeded(1965L));
        assertEquals(9, sections.size());
        for (int i = 0; i < 4; i++) {
            assertTrue(sections.get(i).getClubIds().stream().allMatch(id -> id <= 18), "section " + (i + 1));
        }
        assertEquals(5, sections.get(8).getClubIds().size(), "a section of five");
        assertEquals(1, sections.get(8).getLegs(), "which plays one leg");

        Qualification.Rule rule = Qualification.at(SLC, 1965);
        assertNotNull(rule);
        assertTrue(rule.closed(), "League clubs only");
        List<Qualification.Edge> edges = rule.edges(Qualification.LEAGUE_PLACE);
        assertEquals(2, edges.size());
        assertEquals(Integer.valueOf(1), edges.get(0).level());
        assertEquals(Integer.valueOf(2), edges.get(1).level());
        assertNull(Qualification.at(SLC, 1964));
    }

    @Test
    void theShippedLeagueCupPlaysToAWinnerWithTwoLeggedQuarterFinals() {
        DatabaseLoader.load(data, RandomSource.seeded(1965L));
        LocalDate day = LocalDate.of(1965, 9, 15);
        assertEquals(2, TieRules.at(day, SLC, "QF").legs());
        assertEquals(2, TieRules.at(day, SLC, "1").legs(), "the supplementary round");
        assertEquals(1, TieRules.at(day, SLC, "SF").legs());
        assertFalse(NationalCups.opens(cup(SLC), 1964));
        assertTrue(NationalCups.opens(cup(SLC), 1965));

        Stage g = slc().groupsStage();
        List<Long> clubs = new ArrayList<>();
        for (long id = 1; id <= 37; id++) {
            clubs.add(id);
        }
        CompetitionEdition edition = new CompetitionEdition();
        edition.setParticipantClubsIds(clubs);
        CupGroups.Play play = (home, away, round, neutral, extraTime) -> {
            RandomSource rng = RandomSource.seeded(66L).fork(round + ":" + home + ":" + away + ":" + extraTime);
            return new int[] { rng.nextInt(4), rng.nextInt(4) };
        };
        CupGroups.Outcome o = CupGroups.playEdition(g, edition, null, r -> TieRules.at(day, SLC, r), play, 1965,
                id -> "club " + id, id -> id <= 18 ? 1 : 2, RandomSource.seeded(1965L));
        assertEquals(9, o.qualifiers().size());
        assertEquals("1", o.ties().get(0).round(), "two winners meet in the supplementary round");
        assertEquals("QF", o.ties().get(1).round());
        assertTrue(o.ties().subList(1, 5).stream().allMatch(t -> t.matches() >= 2), "quarter-finals over two legs");
        assertEquals("F", o.ties().get(o.ties().size() - 1).round());
        assertNotNull(o.champion());
    }

    private static Competition cup(String dataId) {
        Competition c = new Competition();
        c.setDataId(dataId);
        return c;
    }
}
