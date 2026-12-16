package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * W65-03 (D73, WORLD_1965 §4.2): FIFA and the confederations are authorities with sourced founding days, and a
 * country's dated memberships answer "was it in on that day" (the British spells, Argentina 1912/1916, the two
 * Germanys).
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class BodiesTests {

    private static GameData data;
    private static Bodies.Table table;

    @BeforeAll
    static void load() {
        data = GameData.loadDefault();
        table = Bodies.table(data);
    }

    @Test
    void theBodiesLoadClean() {
        assertEquals("", data.getReport().errorsText());
        for (String id : List.of("fifa", "conmebol", "uefa", "afc", "caf", "concacaf", "ofc")) {
            assertNotNull(authority(id), id);
        }
        assertEquals("1904-05-21T00:00:00", authority("fifa").str("founded"));
        assertEquals("1916-07-09T00:00:00", authority("conmebol").str("founded"));
        assertEquals("1954-06-15T00:00:00", authority("uefa").str("founded"));
        assertEquals("fifa", authority("uefa").str("parent"));
    }

    private static DataRecord authority(String id) {
        for (DataRecord r : data.records("authority", null)) {
            if (id.equals(r.str("id"))) {
                return r;
            }
        }
        return null;
    }

    @Test
    void englandsFifaSpells() {
        assertFalse(table.memberOn("england", "fifa", LocalDate.of(1904, 5, 21)), "not a founder");
        assertTrue(table.memberOn("england", "fifa", LocalDate.of(1905, 4, 14)));
        assertTrue(table.memberOn("england", "fifa", LocalDate.of(1920, 12, 31)), "a year `until` covers the year");
        assertFalse(table.memberOn("england", "fifa", LocalDate.of(1922, 6, 1)), "out over the Central Powers");
        assertTrue(table.memberOn("england", "fifa", LocalDate.of(1925, 6, 1)), "back 1924-1928");
        assertFalse(table.memberOn("england", "fifa", LocalDate.of(1930, 7, 13)), "out over broken time");
        assertTrue(table.memberOn("england", "fifa", LocalDate.of(1950, 6, 25)));
        assertTrue(table.memberOn("scotland", "uefa", LocalDate.of(1965, 8, 21)));
        assertFalse(table.memberOn("england", "uefa", LocalDate.of(1954, 6, 14)));
    }

    @Test
    void argentinaAndTheGermanys() {
        assertFalse(table.memberOn("argentina", "fifa", LocalDate.of(1912, 6, 30)));
        assertTrue(table.memberOn("argentina", "fifa", LocalDate.of(1912, 7, 1)));
        assertTrue(table.memberOn("argentina", "conmebol", LocalDate.of(1916, 7, 9)));
        assertFalse(table.memberOn("argentina", "uefa", LocalDate.of(1965, 1, 1)));
        assertFalse(table.memberOn("west-germany", "fifa", LocalDate.of(1950, 6, 25)), "missed the 1950 World Cup");
        assertTrue(table.memberOn("west-germany", "fifa", LocalDate.of(1950, 9, 22)));
        assertTrue(table.memberOn("germany", "fifa", LocalDate.of(1934, 5, 27)));
        assertFalse(table.memberOn("germany", "fifa", LocalDate.of(1965, 1, 1)), "West Germany's spell then");
        assertEquals(List.of("fifa", "uefa"), table.bodiesOn("italy", LocalDate.of(1965, 8, 21)));
    }

    @Test
    void noRowNoData() {
        assertFalse(table.memberOn("afghanistan", "fifa", LocalDate.of(1965, 1, 1)));
        assertFalse(table.memberOn("england", "fifa", (LocalDate) null));
        assertTrue(table.spells("atlantis").isEmpty());
        assertFalse(Bodies.table(null).memberOn("england", "fifa", LocalDate.of(1950, 1, 1)));
    }
}
