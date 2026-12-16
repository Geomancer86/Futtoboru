package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter.OutputType;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * C2-11: a cup's dated structure ({@link CupStructure}): the shipped FA Cup block (League clubs exempt by level from
 * 1927-28, none before), the bracket each club enters at its round ({@link CupBracketGenerator#generateStructuredBracket}),
 * the regional and seeded draws and an opt-in cup's decliners.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class CupStructureTests {

    private static String faCup;

    @BeforeAll
    static void readData() {
        GameData data = GameData.loadDefault();
        for (String e : data.getReport().getErrors()) {
            assertFalse(e.contains("structure"), "the GameData spec refuses a structure block: " + e);
        }
        DataRecord rec = data.get(GameData.COMPETITION, "fa-cup");
        assertNotNull(rec);
        JsonValue s = rec.raw("structure");
        assertNotNull(s, "the FA Cup keeps its structure block through the GameData spec");
        faCup = s.toJson(OutputType.json);
    }

    @AfterEach
    void clear() {
        CupStructure.testBlocks(null, null);
    }

    @Test
    void faCupHasNoStructureBefore1927SoTheOldPathStays() {
        CupStructure.testBlocks("fa-cup", faCup);
        assertNull(CupStructure.at(1888, "fa-cup"));
        assertNull(CupStructure.at(1926, "fa-cup"));
        assertNotNull(CupStructure.at(1927, "fa-cup"));
        assertNull(CupStructure.at(1965, "no-such-cup"));
        assertNull(CupStructure.of(null, null, 1965), "a legacy save (none) never reads a structure");
    }

    @Test
    void faCup1965LeagueClubsExemptToTheThirdRoundByLevel() {
        CupStructure.testBlocks("fa-cup", faCup);
        CupStructure s = CupStructure.at(1965, "fa-cup");
        assertNotNull(s);
        assertEquals("3", s.entryToken(1, "football-league", false));
        assertEquals("3", s.entryToken(2, null, false));
        assertEquals("1", s.entryToken(3, null, false));
        assertEquals("1", s.entryToken(4, null, false));
        assertNull(s.entryToken(null, null, false), "a non-League club enters at the first round");
        assertEquals("3", s.entryToken(null, null, true), "the holders, whoever they are, at the third round");

        // 22 + 22 + 24 + 24 League clubs and 40 others (ids by level band)
        Map<Long, String> tokens = new LinkedHashMap<>();
        Map<Long, Integer> level = new HashMap<>();
        long id = 1;
        int[] sizes = { 22, 22, 24, 24, 40 };
        for (int l = 0; l < sizes.length; l++) {
            for (int i = 0; i < sizes[l]; i++, id++) {
                Integer lv = l < 4 ? l + 1 : null;
                level.put(id, lv);
                tokens.put(id, s.entryToken(lv, null, false));
            }
        }
        CupEntry.Entry entry = s.entry(tokens);
        assertEquals(132, entry.entrants().size());
        assertEquals(4, entry.qualifyingRounds(), "40 clubs fill the four qualifying rounds");
        assertEquals(92, entry.exempt().size(), "every League club skips the qualifying rounds");

        Map<Long, Integer> rounds = new LinkedHashMap<>();
        for (Long c : entry.entrants()) {
            rounds.put(c, CupStructure.bracketRound(tokens.get(c), entry.qualifyingRounds()));
        }
        assertEquals(7, rounds.get(1L), "First Division: bracket round 7 = third round proper (after Q1-Q4)");
        assertEquals(5, rounds.get(50L), "Third Division: first round proper");
        assertEquals(1, rounds.get(130L), "non-League: the first qualifying round");

        List<Match> bracket = generate(rounds, 1965L);
        checkBracket(bracket, rounds.keySet());
        for (Match m : bracket) {
            for (Long c : new Long[] { m.getHomeClubId(), m.getAwayClubId() }) {
                if (c != null && level.get(c) != null && level.get(c) <= 2) {
                    assertTrue(m.getRound() >= 7, "a First or Second Division club is placed no earlier than the"
                            + " third round proper: " + m.getBracketPath());
                }
                if (c != null && level.get(c) != null && level.get(c) >= 3) {
                    assertTrue(m.getRound() >= 5, "a Third or Fourth Division club enters at the first round proper");
                }
            }
        }
        assertEquals("Q2", CupStructure.token(2, 13, 4));
        assertEquals("3", CupStructure.token(7, 13, 4));
        assertEquals("QF", CupStructure.token(11, 13, 4));
        assertEquals("F", CupStructure.token(13, 13, 4));
        assertEquals("regional", s.drawFor("Q2"), "qualifying rounds drawn by region");
        assertEquals("open", s.drawFor("3"));
    }

    @Test
    void anyEntryShapeGivesOneSoundBracket() {
        int[][] shapes = { { 12 }, { 5, 0, 1 }, { 3, 0, 44 }, { 1, 1, 1, 1, 1 }, { 0, 0, 6, 0, 9 }, { 40, 0, 0, 0, 48, 0, 44 },
                { 2, 3 }, { 7, 7, 7 } };
        long seed = 1;
        for (int[] shape : shapes) {
            Map<Long, Integer> rounds = new LinkedHashMap<>();
            long id = 1;
            for (int r = 0; r < shape.length; r++) {
                for (int i = 0; i < shape[r]; i++) {
                    rounds.put(id++, r + 1);
                }
            }
            checkBracket(generate(rounds, seed++), rounds.keySet());
        }
    }

    @Test
    void regionalDrawPairsNorthWithNorthAndSouthWithSouth() {
        Map<Long, Double> lat = new HashMap<>();
        List<Long> clubs = new ArrayList<>();
        for (long i = 1; i <= 10; i++) {
            lat.put(i, i <= 6 ? 53.5 + i * 0.1 : 51.0 + i * 0.05); // six northern towns, four southern
            clubs.add(i);
        }
        CupStructure.testBlocks("county-cup", "[{\"from\":\"1930-31\",\"stages\":[{\"rounds\":\"1-2\",\"draw\":\"regional\"}]}]");
        CupStructure s = CupStructure.at(1931, "county-cup");
        assertEquals(CupStructure.REGIONAL, s.drawFor("1"));
        for (long seed = 1; seed <= 20; seed++) {
            List<Long> paired = CupStructure.pair(s.drawFor("1"), clubs, lat::get, c -> 0,
                    RandomSource.seeded(seed));
            assertEquals(new HashSet<>(clubs), new HashSet<>(paired));
            for (int i = 0; i < paired.size(); i += 2) {
                boolean northA = lat.get(paired.get(i)) > 53;
                boolean northB = lat.get(paired.get(i + 1)) > 53;
                assertEquals(northA, northB, "a tie stays in its half: " + paired);
            }
        }
        // ten clubs, halves of six and four (even): the open draw would cross
        List<Long> open = CupStructure.pair(CupStructure.OPEN, clubs, lat::get, c -> 0, RandomSource.seeded(1));
        assertEquals(clubs, open, "the open draw keeps the drawn order");
    }

    @Test
    void seededDrawPutsOneStrongClubInEveryTie() {
        List<Long> clubs = List.of(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L);
        List<Long> paired = CupStructure.pair(CupStructure.SEEDED, clubs, c -> Double.NaN, c -> c <= 4 ? 1 : 2,
                RandomSource.seeded(7));
        for (int i = 0; i < paired.size(); i += 2) {
            assertTrue((paired.get(i) <= 4) != (paired.get(i + 1) <= 4), "one seed a tie: " + paired);
        }
    }

    @Test
    void anOptInClubDeclinesByPrestigeButThePlayersClubEnters() {
        CupStructure.testBlocks("league-cup", "[{\"from\":\"1960-61\",\"optIn\":{\"levels\":[1],\"decline\":2}}]");
        CupStructure s = CupStructure.at(1960, "league-cup");
        assertTrue(s.optIn());
        SaveGame game = new SaveGame();
        List<Club> clubs = new ArrayList<>();
        Map<Long, Integer> level = new HashMap<>();
        double[] stature = { 90, 80, 70, 60, 95 };
        int[] levels = { 1, 1, 1, 1, 2 };
        for (int i = 0; i < stature.length; i++) {
            Club c = new Club("Club " + i);
            c.setId(game.getIdAllocator().nextId());
            c.setStature(stature[i]);
            level.put(c.getId(), levels[i]);
            clubs.add(c);
        }
        Long player = clubs.get(0).getId(); // the grandest First Division club is the player's

        List<Long> out = s.decliners(clubs, player, c -> level.get(c.getId()));

        assertEquals(List.of(clubs.get(1).getId(), clubs.get(2).getId()), out,
                "the two grandest AI clubs of the First Division stay out");
        assertFalse(out.contains(player), "the player's club is never declined for him");
        assertFalse(out.contains(clubs.get(4).getId()), "a Second Division club may not decline");

        CupStructure.testBlocks("open-cup", "[{\"from\":\"1960-61\"}]");
        assertTrue(CupStructure.at(1960, "open-cup").decliners(clubs, null, c -> 1).isEmpty(),
                "a cup that is not opt-in: everyone enters");
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static List<Match> generate(Map<Long, Integer> rounds, long seed) {
        CupBracketGenerator g = new CupBracketGenerator(new SaveGame().getIdAllocator(), RandomSource.seeded(seed));
        return g.generateStructuredBracket(rounds, 1L, 2L, n -> {
            List<LocalDateTime> dates = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                dates.add(LocalDateTime.of(1965, 9, 1, 15, 0).plusWeeks(2L * i));
            }
            return dates;
        }, null);
    }

    /** One tie fewer than clubs, one final, every club placed once, every winner into the very next round. */
    private static void checkBracket(List<Match> bracket, Set<Long> clubs) {
        assertEquals(clubs.size() - 1, bracket.size(), "a knockout of n clubs has n - 1 ties");
        Map<Long, Match> byId = new HashMap<>();
        int lastRound = 0;
        for (Match m : bracket) {
            byId.put(m.getId(), m);
            lastRound = Math.max(lastRound, m.getRound());
        }
        Set<Long> placed = new HashSet<>();
        Set<Long> parents = new HashSet<>();
        int finals = 0;
        for (Match m : bracket) {
            finals += m.getRound() == lastRound ? 1 : 0;
            int slots = 0;
            for (Long c : new Long[] { m.getHomeClubId(), m.getAwayClubId() }) {
                if (c != null) {
                    assertTrue(placed.add(c), "club " + c + " placed twice");
                    slots++;
                }
            }
            for (Long p : new Long[] { m.getParentMatch1Id(), m.getParentMatch2Id() }) {
                if (p != null) {
                    assertTrue(parents.add(p), "a tie feeds one slot");
                    assertEquals(m.getRound() - 1, byId.get(p).getRound(), "winners never skip a round (no bye)");
                    slots++;
                }
            }
            assertEquals(2, slots, m.getBracketPath() + " has two slots");
        }
        assertEquals(1, finals, "one final");
        assertEquals(clubs, placed, "every entrant has a place");
    }
}
