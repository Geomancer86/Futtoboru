package com.rndmodgames.futtoboru.system.generators;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/** SUCC-12 (D83 Q-1): women's first names per country and decade; the men's draws do not move. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class FemaleNamePoolTests {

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

    private static Set<String> femaleNames(String country, int decade) {
        Set<String> out = new java.util.HashSet<>();
        for (JsonValue d = RECORDS.get(country).raw("female").child; d != null; d = d.next) {
            if (d.getInt("decade") == decade) {
                for (JsonValue n = d.get("firstNames").child; n != null; n = n.next) {
                    out.add(n.name);
                }
            }
        }
        return out;
    }

    @Test
    void argentine1960sAndEnglish1890sWomenDrawTheirOwnLists() {
        Set<String> arg = femaleNames("argentina", 1960);
        Set<String> eng = femaleNames("england", 1890);
        assertTrue(arg.contains("Susana") && eng.contains("Florence"));
        for (int i = 0; i < 100; i++) {
            String[] a = POOLS.get("argentina").drawFemale(1965, RandomSource.seeded(i));
            String[] e = POOLS.get("england").drawFemale(1893, RandomSource.seeded(i));
            assertTrue(arg.contains(a[0]), a[0]);
            assertTrue(eng.contains(e[0]), e[0]);
            assertTrue(!a[1].isEmpty() && !e[1].isEmpty());
        }
        assertEquals(1960, POOLS.get("argentina").femaleDecades().get(11));
    }

    @Test
    void everyFemaleRowHasASourceAndAnUnlistedDecadeIsPlaceholder() {
        for (DataRecord r : RECORDS.values()) {
            for (JsonValue d = r.raw("female") == null ? null : r.raw("female").child; d != null; d = d.next) {
                assertTrue(!d.getString("source").isEmpty());
                String c = d.getString("confidence");
                if (c.equals("verified")) { // NAMESF-DATA: England and Wales 1900s-1960s, read from the ONS list
                    assertTrue(d.getString("source").startsWith("ONS"));
                    assertTrue(d.getString("notes").startsWith("ONS single-year sample: 19"));
                    continue;
                }
                assertEquals("placeholder", c);
                assertTrue(d.getString("source").startsWith("compiled from general knowledge"));
            }
        }
        // Argentina lists no 1850s: it borrows the 1860s and says so
        JsonValue first = RECORDS.get("argentina").raw("female").child;
        assertEquals(1850, first.getInt("decade"));
        assertEquals("placeholder", first.getString("confidence"));
    }

    /** The men's draws with other women's rows in the pool are the same, whoever joins or leaves the lists. */
    @Test
    void menDrawsDoNotReadTheWomensRows() {
        for (String country : new String[] { "england", "scotland", "argentina" }) {
            NamePool other = NamePool.of(RECORDS.get(country));
            for (int decade = 1840; decade <= 1970; decade += 10) {
                other.addFemaleDecade(decade, Map.of("Nobody", 1));
            }
            assertEquals("Nobody", other.drawFemale(1941, RandomSource.seeded(1))[0], "the rows were changed");
            for (int year : new int[] { 1860, 1865, 1941 }) {
                for (int i = 0; i < 50; i++) {
                    assertEquals(String.join(" ", POOLS.get(country).draw(year, RandomSource.seeded(i))),
                            String.join(" ", other.draw(year, RandomSource.seeded(i))), country + " " + year + " " + i);
                }
            }
        }
    }
}
