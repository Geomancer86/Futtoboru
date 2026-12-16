package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * START65-07 (START_1965): the season-1965-66 pack loads with no data error, declares 1965-66 as a start season but
 * hides it from New Game (Q4 A), and holds the 129 clubs of England's four divisions and Scotland's two with 20 or more
 * men, a manager, a chairman, a ground and a balance in pounds each. The FA Cup format cites its C2-18R source.
 */
@Tag("slow") // D111: 10 s, over the 2 s of a per-merge test
class England1965StartPackLoadTests {

    private static final String SEASON = "1965-66";
    private static final String[] LEAGUES = { "football-league-1965-66", "football-league-second-1965-66",
            "football-league-third-1965-66", "football-league-fourth-1965-66", "scottish-league-1965-66",
            "scottish-league-second-1965-66" };
    private static final int[] SIZES = { 22, 22, 24, 24, 18, 19 };

    @Test
    void manifestDeclaredAndStartable() {
        JsonValue m = new JsonReader().parse(new GameData.ClasspathSource("gamedata").read("season-1965-66/pack.json"));
        assertEquals("season-1965-66", m.getString("id"));
        assertEquals(SEASON, m.get("startSeasons").get(0).asString());
        assertEquals("L1", m.getString("level"));
        assertEquals(20, m.getInt("squadTarget"));
        assertFalse(m.getBoolean("hiddenStart", false), "START65-UNHIDE: the start is listed");
        GameData data = GameData.loadDefault();
        assertFalse(data.getReport().hasErrors(), data.getReport().errorsText());
        assertTrue(data.getStartSeasons().contains(SEASON), "declared as a start season");
        assertTrue(data.startableSeasons().contains(SEASON), "START65-UNHIDE: New Game lists 1965-66");
        assertTrue(data.startableSeasons().contains("1965"), "Argentina 1965 is listed since ARG65-09");
        assertEquals("1888-89", data.startSeason());
        JsonValue tiers = data.get("season", SEASON).raw("countryTiers");
        assertEquals("T1", tiers.getString("england"));
        assertEquals("T1", tiers.getString("scotland"));
        assertEquals(1, data.get("season", SEASON).raw("countryCalendars").size); // START65-10: Scotland's own; England's is the default
    }

    @Test
    void facupFormatCitesItsSource() {
        JsonValue editions = new JsonReader()
                .parse(new GameData.ClasspathSource("gamedata").read("season-1965-66/seasons/1965-66/season.json"))
                .get("editions");
        for (JsonValue ed = editions.child; ed != null; ed = ed.next) {
            if (!"fa-cup-1965-66".equals(ed.getString("id"))) {
                continue;
            }
            JsonValue f = ed.get("format");
            assertEquals(4, f.getInt("qualifyingRounds"));
            assertFalse(f.getString("notes").contains("assumption"), f.getString("notes"));
            assertTrue(f.get("sources").toString().contains("formats_C2-18R.json"));
            return;
        }
        throw new AssertionError("no fa-cup-1965-66 edition");
    }

    @Test
    void clubsHaveMenManagerChairmanGroundAndPounds() {
        GameData data = GameData.loadDefault();
        Map<String, DataRecord> squads = new HashMap<>();
        for (DataRecord sq : data.records("squad", SEASON)) {
            squads.put(sq.str("club"), sq);
        }
        Set<String> clubs = new HashSet<>();
        Set<String> managers = new HashSet<>();
        for (int i = 0; i < LEAGUES.length; i++) {
            DataRecord ed = data.get("edition", LEAGUES[i]);
            assertNotNull(ed, LEAGUES[i]);
            assertEquals(SIZES[i], ed.refs("participants").size(), LEAGUES[i]);
            for (String club : ed.refs("participants")) {
                clubs.add(club);
                DataRecord sq = squads.get(club);
                assertNotNull(sq, club + " has a 1965-66 squad");
                assertTrue(sq.strs("players").size() >= 20, club + " has " + sq.strs("players").size() + " men");
                if ("secretary".equals(sq.str("managerPost", null))) {
                    // CLUB-NOMGR (6aba26319): a sourced secretary-run club (Queen's Park, East Stirlingshire 1965) has
                    // no manager man; the data flag, not a club id, says so
                    assertNull(sq.ref("manager"), club + " is secretary-run: no manager man");
                } else {
                    assertNotNull(data.get("person", sq.str("manager")), club + " has a manager");
                    assertTrue(managers.add(sq.str("manager")), "one manager, one club: " + sq.str("manager"));
                }
                assertNotNull(data.get("person", sq.str("president")), club + " has a chairman");
                assertNotNull(sq.ref("ground"), club + " has a ground");
                assertTrue(sq.decimal("balance").signum() > 0, club + " has a balance in pounds");
                assertTrue(sq.decimal("wageBill").signum() > 0, club + " has a wage bill");
            }
        }
        assertEquals(129, clubs.size(), "4 + 2 divisions");
    }

    @Test
    void otherStartsUnchanged() {
        GameData data = GameData.loadDefault();
        assertEquals(5, data.records("squad", "1893").size());
        assertEquals(5, data.records("squad", "1891").size());
        assertTrue(data.records("squad", "1888-89").size() >= 12);
        // ARG65-07b: + the two 1966 Primera D affiliates; ER66-06c (1542f834e): + the 12 Nacional interior clubs (94);
        // ARG67-NAC-DATA (9b56e0b49) 102; ARG67-19 (7f5cf7b5b) 123; ARG67-17 (d15862bc0) 166; ARG67-27 (6a2e244a6,
        // aaba2a989) 173, the same pin as Argentina1967PackLoadTests
        assertEquals(174, data.records("squad", "1965").size()); // ARG67-28: + Sol de Mayo (Viedma), landed beside FIX-ENG65LOAD
    }
}
