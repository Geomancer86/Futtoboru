package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * ARG65-04 (START_1965): the season-1965 pack loads with no data error, is offered as a start season, holds the 80
 * clubs of the AFA's four divisions (A 18, B 23, C 18, D 21) with 20 or more men each, a director tecnico and a
 * comision president that are people of the data, and a balance in m$n (ars-mn). England 1888 and the Argentine
 * 1891/1893 starts keep their squads.
 */
@Tag("slow") // D111: 13 s, over the 2 s of a per-merge test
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
        assertTrue(data.startableSeasons().contains(SEASON), "ARG65-09: New Game lists 1965 (Argentina)");
        assertFalse(m.getBoolean("hiddenStart", false), "ARG65-09: the start is listed");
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
        assertEquals(174, squads.size(), "Primera A + B + C + D, the two 1966 Primera D entrants (ARG65-07b) and the Nacional's 20 interior clubs (ER66-06c, ARG67-NAC-DATA) and the 21 invited 1969-70 Copa Argentina clubs (ARG67-19), the Torneo Regional 1967-72 entrants (ARG67-17, ARG67-27, ARG67-28; SAME-MAN-B re-pin, red on develop since)");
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
        assertEquals(174, clubs.size());
        assertTrue(clubs.containsAll(List.of("club-atletico-defensores-unidos", "pilar-1965")), "the 1966 entrants are in the world from the start");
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
    void the1966SeasonCarriesItsCalendarAndEditions() {
        GameData data = GameData.loadDefault();
        DataRecord s66 = data.get("season", "1966");
        assertNotNull(s66, "ARG65-07b: the pack carries the second season's rules");
        assertEquals("03-06", s66.raw("countryCalendars").get(0).get("league").get("opens").getString("onOrAfter"));
        DataRecord d = data.get("edition", "argentine-primera-d-1966");
        assertNotNull(d);
        assertEquals(22, d.refs("participants").size());
        assertTrue(d.refs("participants").containsAll(List.of("club-atletico-defensores-unidos", "pilar-1965")));
        assertTrue(data.records("squad", "1966").isEmpty(), "no 1966 squads: a later start state is never read");
    }

    @Test
    void theOtherStartsKeepTheirSquads() {
        GameData data = GameData.loadDefault();
        assertEquals(5, data.records("squad", "1893").size());
        assertEquals(5, data.records("squad", "1891").size());
        assertTrue(data.records("squad", "1888-89").size() >= 12);
    }
}
