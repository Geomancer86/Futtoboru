package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.tables.authority.AuthorityOverview;

/**
 * W65-04 (D73, WORLD_1965 4.2): the national associations, FIFA and the confederations are era bodies with dated
 * parent edges (from countries.json memberships), and the AAFL carries the AFA's names by date.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class WorldBodiesTests {

    private static LivingHistoryData data;

    @BeforeAll
    static void load() {
        GameData g = GameData.loadDefault();
        assertEquals("", g.getReport().errorsText());
        data = g.livingHistory();
        assertNotNull(data);
    }

    private static Body body(String id) {
        Body b = data.body(id);
        assertNotNull(b, id);
        return b;
    }

    @Test
    void associationsLoadWithParents() {
        for (String id : List.of("fa", "sfa", "faw", "ifa", "fai", "aafl", "figc", "rfef", "fff", "dfb", "dfb-1950",
                "knvb", "fpf", "fifa", "conmebol", "uefa", "concacaf")) {
            body(id);
        }
        assertEquals("world", body("fifa").kind());
        assertEquals("confederation", body("uefa").kind());
        LocalDate season = LocalDate.of(1965, 8, 21);
        assertEquals(List.of("ifab", "fifa", "uefa"), body("fa").parentsOn(season));
        assertEquals(List.of("fifa", "uefa"), body("figc").parentsOn(season));
        assertEquals(List.of("fifa", "conmebol"), body("aafl").parentsOn(season));
        assertEquals(List.of("conmebol"), body("cbd").parentsOn(season));
        assertEquals(List.of("concacaf"), body("fmf").parentsOn(season));
        assertEquals(List.of("fifa"), body("uefa").parentsOn(season));
        assertEquals("ifab", body("fa").parentOn(season), "the first parent stays the IFAB");
    }

    @Test
    void datedEdges() {
        assertEquals(List.of("ifab"), body("fa").parentsOn(LocalDate.of(1935, 6, 1)), "out of FIFA 1928-1946");
        assertEquals(List.of(), body("aafl").parentsOn(LocalDate.of(1912, 6, 30)));
        assertEquals(List.of("fifa"), body("aafl").parentsOn(LocalDate.of(1912, 7, 1)));
        assertTrue(body("dfb").alive(LocalDate.of(1939, 12, 31)));
        assertFalse(body("dfb").alive(LocalDate.of(1945, 1, 1)));
        assertEquals(List.of(), body("dfb-1950").parentsOn(LocalDate.of(1950, 6, 25)), "missed the 1950 World Cup");
        assertEquals(List.of("fifa", "uefa"), body("dfb-1950").parentsOn(LocalDate.of(1965, 8, 21)));
        assertEquals("west-germany", body("dfb-1950").country());
        assertEquals(List.of("fifa"), body("fff").parentsOn(LocalDate.of(1930, 7, 13)));
        // FIFA's seats mirror the edges
        assertTrue(body("fifa").membersOn(LocalDate.of(1965, 8, 21)).stream().anyMatch(m -> m.id().equals("knvb")));
        assertFalse(body("fifa").membersOn(LocalDate.of(1935, 6, 1)).stream().anyMatch(m -> m.id().equals("fa")));
    }

    @Test
    void noPowersAbroadAndNoMeetings() {
        LocalDate season = LocalDate.of(1965, 8, 21);
        // FIX-RED506: foreign associations hold no routable powers until their countries play (they took English events)
        assertTrue(body("figc").powersOn(season).isEmpty());
        assertTrue(body("fifa").powersOn(season).isEmpty());
        assertTrue(body("fai").powersOn(season).isEmpty());
        for (String id : List.of("fifa", "uefa", "conmebol", "figc", "dfb-1950", "fai")) {
            assertFalse(body(id).meets(), id);
        }
    }

    @Test
    void afaNamesByDate() {
        assertEquals("Argentine Association Football League", data.nameOn("aafl", LocalDate.of(1893, 2, 21)));
        assertEquals("Argentine Football Association", data.nameOn("aafl", LocalDate.of(1905, 6, 1)));
        assertEquals("Asociacion Argentina de Football", data.nameOn("aafl", LocalDate.of(1920, 1, 1)));
        assertEquals("Asociacion Amateur Argentina de Football", data.nameOn("aafl", LocalDate.of(1928, 1, 1)));
        assertEquals("Asociacion de Football Amateur y Profesionales", data.nameOn("aafl", LocalDate.of(1934, 11, 2)));
        assertEquals("Asociación del Fútbol Argentino", data.nameOn("aafl", LocalDate.of(1934, 11, 3)));
        assertEquals("Asociación del Fútbol Argentino", data.nameOn("aafl", LocalDate.of(1965, 4, 1)));
        assertEquals("Federazione Italiana del Football", data.nameOn("figc", LocalDate.of(1900, 1, 1)));
        assertEquals("The Football Association", data.nameOn("fa", LocalDate.of(1965, 1, 1)), "no history: its name");
        assertNull(data.nameOn("atlantis", LocalDate.of(1965, 1, 1)));
    }

    @Test
    void authorityScreenUnchanged() {
        assertEquals(List.of("aafl"), AuthorityOverview.bodiesFor(data, "argentina"));
        assertEquals(List.of("sfa", "scottish-league"), AuthorityOverview.bodiesFor(data, "scotland"));
        assertEquals(AuthorityOverview.bodies(), AuthorityOverview.bodiesFor(data, "england"));
        assertNull(AuthorityOverview.countryOf(data, body("fifa")));
    }
}
