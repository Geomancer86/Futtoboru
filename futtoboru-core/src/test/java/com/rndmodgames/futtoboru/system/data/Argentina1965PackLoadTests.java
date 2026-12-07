package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * ARG65-04 (START_1965): the season-1965 pack loads with no data error, is offered as a start season, holds the 80
 * clubs of the AFA's four divisions (A 18, B 23, C 18, D 21) with 20 or more men each, a director tecnico and a
 * comision president that are people of the data, and a balance in m$n (ars-mn). England 1888 and the Argentine
 * 1891/1893 starts keep their squads.
 */
class Argentina1965PackLoadTests {

    private static final String SEASON = "1965";

    @Test
    void manifestAndStartSeason() {
        String text = new GameData.ClasspathSource("gamedata").read("season-1965/pack.json");
        assertNotNull(text, "pack.json is there");
        JsonValue m = new JsonReader().parse(text);
        assertEquals("season-1965", m.getString("id"));
        assertEquals(SEASON, m.get("seasons").get(0).asString());
        assertEquals(SEASON, m.get("startSeasons").get(0).asString());
        assertEquals(20, m.getInt("squadTarget"));
        assertTrue(m.get("sources").size >= 1, "the manifest names its sources");
        GameData data = GameData.loadDefault();
        assertFalse(data.getReport().hasErrors(), data.getReport().errorsText());
        assertTrue(data.getStartSeasons().contains(SEASON), "declared as a start season");
        assertFalse(data.startableSeasons().contains(SEASON), "Q4 A: New Game does not offer 1965 (Argentina) yet");
        assertTrue(m.getBoolean("hiddenStart", false), "the manifest hides the start");
        assertEquals("1888-89", data.startSeason(), "the default start stays 1888-89");
        DataRecord season = data.get("season", SEASON);
        assertEquals("1965 (Argentina)", season.str("name"));
        JsonValue tiers = season.raw("countryTiers");
        assertEquals("T1", tiers.getString("argentina"));
        assertEquals(1, season.raw("countryCalendars").size, "Argentina's calendar only");
        assertEquals("argentina", season.raw("countryCalendars").get(0).getString("country"));
    }

    @Test
    void eightyClubsTwentyMenADtAndAPresidentWithMoneyInPesos() {
        GameData data = GameData.loadDefault();
        List<DataRecord> squads = data.records("squad", SEASON);
        assertEquals(80, squads.size(), "Primera A + B + C + D");
        Set<String> clubs = new HashSet<>();
        Set<String> managers = new HashSet<>();
        for (DataRecord sq : squads) {
            clubs.add(sq.str("club"));
            List<String> men = sq.strs("players");
            assertTrue(men.size() >= 20, sq.str("club") + " has " + men.size() + " men");
            for (String id : men) {
                assertNotNull(data.get("person", id), id + " is a person");
            }
            assertNotNull(data.get("person", sq.str("manager")), sq.str("club") + " has a director tecnico");
            assertNotNull(data.get("person", sq.str("president")), sq.str("club") + " has a president");
            assertTrue(managers.add(sq.str("manager")), "one DT, one club: " + sq.str("manager"));
            assertEquals("ars-mn", sq.str("currency"), sq.str("club") + " keeps its books in m$n");
            assertTrue(sq.decimal("balance").signum() > 0, sq.str("club") + " has a balance");
            assertTrue(sq.decimal("wageBill").signum() > 0 && sq.integer("socios") > 0, sq.str("club"));
            assertNotNull(sq.ref("ground"), sq.str("club") + " has a ground");
        }
        assertEquals(80, clubs.size());
        int[] sizes = { 18, 23, 18, 21 };
        String[] editions = { "argentine-primera-division-1965", "argentine-primera-b-1965", "argentine-primera-c-1965",
                "argentine-primera-d-1965" };
        for (int i = 0; i < editions.length; i++) {
            DataRecord ed = data.get("edition", editions[i]);
            assertNotNull(ed, editions[i]);
            assertEquals(sizes[i], ed.refs("participants").size(), editions[i]);
            assertTrue(clubs.containsAll(ed.refs("participants")), editions[i] + " clubs have a 1965 squad");
        }
    }

    @Test
    void theOtherStartsKeepTheirSquads() {
        GameData data = GameData.loadDefault();
        assertEquals(5, data.records("squad", "1893").size());
        assertEquals(5, data.records("squad", "1891").size());
        assertTrue(data.records("squad", "1888-89").size() >= 12);
    }
}
