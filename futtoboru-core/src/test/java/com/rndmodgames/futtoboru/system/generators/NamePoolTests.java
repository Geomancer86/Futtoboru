package com.rndmodgames.futtoboru.system.generators;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.AiSquad;
import com.rndmodgames.futtoboru.data.AiSquadMan;
import com.rndmodgames.futtoboru.engine.foreign.AiSquads;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * RG-1b (D75, REGENS.md §6.1, §11): generated names come from the country's pool for the man's birth decade
 * ({@code core/names/<country>.json}), weighted, never a sourced man's barred full name, and deterministically.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class NamePoolTests {

    private static final Map<String, NamePool> POOLS = new HashMap<>();
    private static final Map<String, DataRecord> RECORDS = new HashMap<>();

    @BeforeAll
    static void load() {
        GameData data = GameData.load(new GameData.ClasspathSource("gamedata"));
        for (DataRecord r : data.records("name_pool", null)) {
            POOLS.put(r.ref("country"), NamePool.of(r));
            RECORDS.put(r.ref("country"), r);
        }
    }

    /** All names of the decade a pool record holds for {@code decade}. */
    private static Set<String> names(String country, int decade, String field) {
        Set<String> out = new HashSet<>();
        for (JsonValue d = RECORDS.get(country).raw("decades").child; d != null; d = d.next) {
            if (d.getInt("decade") == decade) {
                for (JsonValue n = d.get(field).child; n != null; n = n.next) {
                    out.add(n.name);
                }
            }
        }
        return out;
    }

    private static String plain(String s) {
        return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
    }

    @Test
    void argentineManOf1965GetsSpanishNames() {
        NamePool arg = POOLS.get("argentina");
        int born = 1965 - 24;
        assertEquals(1940, arg.decadeFor(born));
        Set<String> firsts = names("argentina", 1940, "firstNames");
        Set<String> lasts = names("argentina", 1940, "lastNames");
        // the rebuilt pool holds the surnames without accents; compare accent-free (FIX-JUJ-B)
        Set<String> spanish = Set.of("Gonzalez", "Rodriguez", "Gomez", "Fernandez", "Lopez", "Diaz", "Martinez",
                "Perez", "Garcia", "Sanchez", "Romero", "Sosa", "Alvarez", "Torres", "Ruiz", "Ramirez", "Flores");
        int hits = 0;
        for (int i = 0; i < 200; i++) {
            String[] n = arg.draw(born, RandomSource.seeded(i));
            assertTrue(firsts.contains(n[0]), n[0]);
            assertTrue(lasts.contains(n[1]), n[1]);
            hits += spanish.contains(plain(n[1])) ? 1 : 0;
        }
        assertTrue(hits >= 10, "common Spanish surnames drawn " + hits + " times in 200");
    }

    @Test
    void scottishManDrawsTheScottishPool() {
        NamePool sco = POOLS.get("scotland");
        assertEquals("scotland", sco.getCountry());
        int decade = sco.decadeFor(1865);
        assertEquals(1860, decade);
        Set<String> lasts = names("scotland", decade, "lastNames");
        Set<String> englandOnly = new HashSet<>(names("england", 1860, "lastNames"));
        englandOnly.removeAll(lasts);
        for (int i = 0; i < 100; i++) {
            String[] n = sco.draw(1865, RandomSource.seeded(i));
            assertTrue(lasts.contains(n[1]), n[1]);
            assertFalse(englandOnly.contains(n[1]), n[1]);
        }
    }

    @Test
    void thinDecadeLendsToNearestWellFilledOne() {
        NamePool p = new NamePool("x")
                .addDecade(1850, 3, Map.of("Old", 1), Map.of("Timer", 1))
                .addDecade(1860, 40, Map.of("John", 1), Map.of("Smith", 1))
                .addDecade(1900, 40, Map.of("Fred", 1), Map.of("Ward", 1));
        assertEquals(1860, p.decadeFor(1852));
        assertEquals(1860, p.decadeFor(1881)); // tie 20/20: the earlier
        assertEquals(1900, p.decadeFor(1990));
        NamePool thin = new NamePool("y").addDecade(1850, 3, Map.of("A", 1), Map.of("B", 1))
                .addDecade(1870, 5, Map.of("C", 1), Map.of("D", 1));
        assertEquals(1870, thin.decadeFor(1700)); // none well filled: the largest
    }

    @Test
    void barredNameIsRedrawnAndOtherwiseKept() {
        Map<String, Integer> first = new LinkedHashMap<>();
        first.put("John", 3);
        first.put("Ian", 1);
        Map<String, Integer> last = new LinkedHashMap<>();
        last.put("Smith", 3);
        last.put("Ross", 1);
        NamePool p = new NamePool("x").addDecade(1860, 50, first, last).bar("john  SMITH");
        assertTrue(p.isBarred("John", "Smith"));
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 300; i++) {
            String[] n = p.draw(1865, RandomSource.seeded(i));
            seen.add(n[0] + " " + n[1]);
        }
        assertFalse(seen.contains("John Smith"), seen.toString());
        assertTrue(seen.contains("John Ross") && seen.contains("Ian Smith"), seen.toString());
        // the shipped pools never draw a barred name either
        NamePool eng = POOLS.get("england");
        for (int i = 0; i < 500; i++) {
            String[] n = eng.draw(1863, RandomSource.seeded(i));
            assertFalse(eng.isBarred(n[0], n[1]), n[0] + " " + n[1]);
        }
    }

    /** POL-BAR (D89): a generated official never carries a real president's or office-holder's full name. */
    @Test
    void realPresidentsAndOfficeHoldersAreBarredForGeneratedOfficials() {
        NamePool arg = POOLS.get("argentina");
        String[][] real = { { "Santiago", "Saccol" }, { "Alberto", "Armando" }, { "Raúl", "Colombo" } };
        for (String[] r : real) {
            assertTrue(arg.isBarred(r[0], r[1]), r[0] + " " + r[1] + " is a real president or AFA office-holder");
        }
        // draw() is the one door every generated official passes (OfficeHolders, ExecSeat, ClubBoardElection, Advisors)
        for (int decade = 1900; decade <= 1930; decade += 10) {
            for (int i = 0; i < 1500; i++) {
                String[] n = arg.draw(decade + 5, RandomSource.seeded(i));
                assertFalse(arg.isBarred(n[0], n[1]), n[0] + " " + n[1]);
            }
        }
    }

    @Test
    void drawIsDeterministicAndTakesTwoNumbers() {
        NamePool arg = POOLS.get("argentina");
        RandomSource a = RandomSource.seeded(1965);
        RandomSource b = RandomSource.seeded(1965);
        assertArrayEquals(arg.draw(1940, a), arg.draw(1940, b));
        assertEquals(a.nextLong(), b.nextLong());
        // two numbers, whatever the pool or a re-draw: the stream after a draw is the stream after two nextInt
        NamePool barredAll = new NamePool("x").addDecade(1860, 50, Map.of("John", 1), Map.of("Smith", 1))
                .bar("John Smith");
        RandomSource c = RandomSource.seeded(7);
        RandomSource d = RandomSource.seeded(7);
        barredAll.draw(1865, c); // every re-draw is barred too: the last is kept, re-draws come from forks
        new NamePool("y").addDecade(1860, 50, Map.of("John", 1), Map.of("Smith", 1)).draw(1865, d);
        assertEquals(d.nextLong(), c.nextLong());
        List<String> one = new ArrayList<>();
        List<String> two = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            one.add(String.join(" ", arg.draw(1940, RandomSource.seeded(i))));
            two.add(String.join(" ", arg.draw(1940, RandomSource.seeded(i))));
        }
        assertEquals(one, two);
    }

    @Test
    void aiSquadOfAnArgentineClubTakesThePool() {
        NamePool arg = POOLS.get("argentina");
        AiSquads.Names names = AiSquads.Names.of(arg);
        Set<String> lasts = new HashSet<>();
        for (int dec : arg.decades()) {
            lasts.addAll(names("argentina", dec, "lastNames"));
        }
        AiSquad squad = AiSquads.generate(RandomSource.seeded(1965), "argentine-primera", "1965",
                "boca-juniors", List.of(), names);
        AiSquad again = AiSquads.generate(RandomSource.seeded(1965), "argentine-primera", "1965",
                "boca-juniors", List.of(), names);
        assertEquals(AiSquads.SQUAD_SIZE, squad.getMen().size());
        for (int i = 0; i < squad.getMen().size(); i++) {
            AiSquadMan m = squad.getMen().get(i);
            assertTrue(lasts.contains(m.getLastName()), m.getLastName());
            assertEquals(m.getLastName(), again.getMen().get(i).getLastName());
            assertFalse(arg.isBarred(m.getFirstName(), m.getLastName()));
        }
    }
}
