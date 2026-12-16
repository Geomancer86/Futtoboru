package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonWriter.OutputType;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * C2-18a (D73, D68): England 1965-66 as the follow-on pack {@code season-1965-66}: the Football League's four
 * divisions, the FA Cup (exempt by level), the League Cup (opt-in, 83 entrants, byes by last season's place) and the
 * Charity Shield (champions v cup winners). Not a New Game start. The cup engine opens neither new cup before 1965-66
 * and never the test matches.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class England1965PackTests {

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

    private static void useStructure(String competition) {
        CupStructure.testBlocks(competition,
                data.get(GameData.COMPETITION, competition).raw("structure").toJson(OutputType.json));
    }

    @Test
    void thePackLoadsCleanAsAFollowOnSeason() {
        assertEquals("", data.getReport().errorsText(), "the shipped data with the 1965-66 pack is valid");
        assertNotNull(data.get(GameData.SEASON, "1965-66"), "1965-66 is loaded");
        assertTrue(data.startableSeasons().contains("1965-66"), "offered at New Game (START65-UNHIDE, Q4 A gate met)");
        for (String c : List.of("football-league-fourth", "football-league-cup", "fa-charity-shield")) {
            assertNotNull(data.get(GameData.COMPETITION, c), c);
        }
    }

    @Test
    void theFourDivisionsHold22_22_24_24Clubs() {
        assertEquals(22, participants("football-league-1965-66").size());
        assertEquals(22, participants("football-league-second-1965-66").size());
        assertEquals(24, participants("football-league-third-1965-66").size());
        assertEquals(24, participants("football-league-fourth-1965-66").size());
        Set<String> all = new HashSet<>();
        for (String d : List.of("", "-second", "-third", "-fourth")) {
            all.addAll(participants("football-league" + d + "-1965-66"));
        }
        assertEquals(92, all.size(), "92 different League clubs");
        assertTrue(all.contains("liverpool") && all.contains("doncaster-rovers"));
    }

    @Test
    void faCupExemptsTheFirstTwoDivisionsToRoundThreeAndTheLowerTwoToRoundOne() {
        useStructure("fa-cup");
        CupStructure s = CupStructure.at(1965, "fa-cup");
        assertNotNull(s);
        assertEquals("3", s.entryToken(1, "football-league", false));
        assertEquals("3", s.entryToken(2, "football-league-second", false));
        assertEquals("1", s.entryToken(3, "football-league-third", false));
        assertEquals("1", s.entryToken(4, "football-league-fourth", false));
        assertNull(s.entryToken(null, null, false), "a non-League club starts in the qualifying rounds");
        assertEquals(4, s.qualifyingRounds());
        List<String> fa = participants("fa-cup-1965-66");
        // FA-QUAL65: 124 -> 252, the 128 generated non-League clubs of the qualifying rounds joined the edition
        assertEquals(252, fa.size(), "44 + 48 League clubs, 33 staged non-League clubs (Cambridge United enters at Q1) and 127 generated qualifiers");
        assertEquals(127, fa.stream().filter(c -> c.startsWith("nl65-")).count());
        assertTrue(fa.contains("cambridge-united"), "PROMO-CAMB-HER: the 1970 re-election pins Cambridge United by id");
        assertTrue(fa.contains("new-brompton"), "Gillingham is the League's new-brompton");
    }

    @Test
    void leagueCupHas83EntrantsAndByesByLevelAndLastSeasonsPlace() {
        List<String> lc = participants("football-league-cup-1965-66");
        assertEquals(83, lc.size());
        for (String out : List.of("royal-arsenal", "chelsea", "everton", "liverpool", "newton-heath",
                "nottingham-forest", "sheffield-wednesday", "tottenham-hotspur", "wolverhampton-wanderers")) {
            assertFalse(lc.contains(out), out + " declined the 1965-66 League Cup");
        }
        useStructure("football-league-cup");
        CupStructure s = CupStructure.at(1965, "football-league-cup");
        assertNotNull(s);
        assertNull(CupStructure.at(1964, "football-league-cup"), "no format staged before 1965-66");
        assertTrue(s.optIn());
        assertEquals("2", s.entryToken(1, null, false));
        assertEquals("2", s.entryToken(2, null, false));
        assertNull(s.entryToken(3, null, false), "the Third Division's place decides (qualification edge)");
        assertNull(s.entryToken(4, null, false));

        Qualification.Rule rule = Qualification.at("football-league-cup", 1965);
        assertNotNull(rule);
        assertTrue(rule.closed(), "League clubs only");
        List<Qualification.Edge> edges = rule.edges(Qualification.LEAGUE_PLACE);
        assertEquals(5, edges.size());
        assertEquals(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10), edges.get(2).places());
        assertEquals("2", edges.get(2).round(), "the Third Division's first ten: a bye");
        assertNull(edges.get(3).round(), "11th-24th: round 1");

        // 1965-66: 38 in round 1 (Third Division 11th-24th + the Fourth), 45 byes: 19 ties make a 64-club round 2
        Map<Long, String> tokens = new LinkedHashMap<>();
        for (long id = 1; id <= 83; id++) {
            tokens.put(id, id <= 45 ? "2" : null);
        }
        CupEntry.Entry entry = s.entry(tokens);
        assertEquals(83, entry.entrants().size());
        assertEquals(45, entry.exempt().size());
        assertEquals(0, entry.qualifyingRounds());

        // START65-12: 1965-66 is sourced, the nine real decliners stay out (never the player's club: Liverpool here)
        List<String> division = participants("football-league-1965-66");
        List<Club> firsts = new ArrayList<>();
        for (long id = 1; id <= 22; id++) {
            Club c = new Club();
            c.setId(id);
            c.setDataId(division.get((int) id - 1));
            c.setStature(100.0 - id);
            firsts.add(c);
        }
        assertEquals("liverpool", firsts.get(0).getDataId());
        List<Long> out = s.decliners(firsts, 1L, c -> 1);
        assertEquals(7, out.size(), "the sourced First Division decliners but the player's club: " + out);
        assertFalse(out.contains(1L), "never the player's club");
        assertEquals(8, s.decliners(firsts, null, c -> 1).size(), "eight sourced decliners in the First Division (Wolves, the ninth, were in the Second)");
        // later seasons: the placeholder rule, the nine First Division clubs of highest stature
        CupStructure later = CupStructure.at(1966, "football-league-cup");
        List<Long> placeholder = later.decliners(firsts, 1L, c -> 1);
        assertEquals(9, placeholder.size(), "nine First Division clubs stay out (placeholder by stature)");
        assertFalse(placeholder.contains(1L), "never the player's club");
        assertTrue(later.decliners(firsts, null, c -> 2).isEmpty(), "only First Division clubs decline");
    }

    @Test
    void charityShieldPairsTheChampionsWithTheCupWinners() {
        assertEquals(List.of("newton-heath", "liverpool"), participants("fa-charity-shield-1965-66"),
                "1964-65 champions Manchester United v cup winners Liverpool");
        Qualification.Rule rule = Qualification.at("fa-charity-shield", 1965);
        assertNotNull(rule);
        assertTrue(rule.closed());
        assertEquals(2, rule.count());
        assertEquals(List.of(Qualification.LEAGUE_PLACE, Qualification.CUP_WINNER),
                rule.edges().stream().map(Qualification.Edge::source).toList());
        assertEquals(List.of(1), rule.edges().get(0).places());
        assertEquals(1, rule.edges().get(0).level());
        assertEquals("fa-cup", rule.edges().get(1).competition());
        assertNull(Qualification.at("fa-charity-shield", 1964));
        useStructure("fa-charity-shield");
        CupStructure s = CupStructure.at(1965, "fa-charity-shield");
        Map<Long, String> tokens = new LinkedHashMap<>();
        tokens.put(1L, null);
        tokens.put(2L, null);
        CupEntry.Entry entry = s.entry(tokens);
        assertEquals(2, entry.entrants().size());
        assertEquals(0, entry.qualifyingRounds(), "one match");
    }

    @Test
    void theCupEngineOpensTheNewCupsFrom1965AndNeverTheTestMatches() {
        DatabaseLoader.load(data, RandomSource.seeded(1888L));
        assertFalse(NationalCups.opens(cup("football-league-cup"), 1964));
        assertTrue(NationalCups.opens(cup("football-league-cup"), 1965));
        assertFalse(NationalCups.opens(cup("fa-charity-shield"), 1888));
        assertTrue(NationalCups.opens(cup("fa-charity-shield"), 1965));
        assertFalse(NationalCups.opens(cup("football-league-test-matches"), 1889), "played by the pyramid");
        assertFalse(NationalCups.opens(cup("football-league-test-matches"), 1894));
        assertTrue(NationalCups.opens(cup("fa-cup"), 1888));
        assertTrue(NationalCups.opens(cup("scottish-cup"), 1890));
    }

    private static Competition cup(String dataId) {
        Competition c = new Competition();
        c.setDataId(dataId);
        return c;
    }
}
