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
 * ARG67-08 (D85, ARGENTINA_1967): the season-1967 pack loads with no data error, is offered as a start season ("1967
 * (Argentina)"), holds the AFA's four divisions of 1967 (A 22, B 21, C 17, D 22) with 20 or more men each, a director
 * tecnico and a comision president that are people of the data, a balance in m$n (ars-mn), and the Metropolitano's
 * printed opening day (3 March 1967). The 1965 start keeps its own squads.
 */
@Tag("slow") // D111: 13 s, over the 2 s of a per-merge test
class Argentina1967PackLoadTests {

    private static final String SEASON = "1967";

    @Test
    void manifestAndStartSeason() {
        String text = new GameData.ClasspathSource("gamedata").read("season-1967/pack.json");
        assertNotNull(text, "pack.json is there");
        JsonValue m = new JsonReader().parse(text);
        assertEquals("season-1967", m.getString("id"));
        assertEquals(SEASON, m.get("startSeasons").get(0).asString());
        assertEquals(20, m.getInt("squadTarget"));
        GameData data = GameData.loadDefault();
        assertFalse(data.getReport().hasErrors(), data.getReport().errorsText());
        assertTrue(data.startableSeasons().contains(SEASON), "New Game lists 1967 (Argentina)");
        assertTrue(data.startableSeasons().contains("1965"), "the 1965 card stays");
        assertEquals("1888-89", data.startSeason(), "the default start stays 1888-89");
        DataRecord season = data.get("season", SEASON);
        assertEquals("1967 (Argentina)", season.str("name"));
        assertEquals("T1", season.raw("countryTiers").getString("argentina"));
        assertEquals(1, season.raw("countryCalendars").size, "Argentina's calendar only");
        JsonValue cal = season.raw("countryCalendars").get(0);
        assertEquals("03-03", cal.get("league").get("opens").getString("onOrAfter"), "the Metropolitano's printed opening");
    }

    @Test
    void theFourDivisionsHaveTwentyMenADtAPresidentAndMoneyInPesos() {
        GameData data = GameData.loadDefault();
        List<DataRecord> squads = data.records("squad", SEASON);
        assertEquals(202, squads.size(), "the 82 clubs of the four divisions plus the 41 world clubs (Nacional interior, invited cup clubs) plus 7 regional-league members, plus the 41 Regional entrants of ARG67-17, plus the 7 Liga Mendocina clubs new to the world (ARG67-21), plus the 6 interior clubs of ARG67-27, plus Sol de Mayo (Viedma) of ARG67-28, plus Talleres (Perico) and Gorriti of ARG68-04r, plus three Catamarca clubs of ARG68-04s, plus Pringles, Riojano and San Lorenzo de Vargas of ARG68-04t, plus eight clubs of Chaco, Parana and Santiago del Estero of ARG68-04u, plus Las Palmas (Cordoba) of ARG67R-01");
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
            assertNotNull(sq.ref("ground"), sq.str("club") + " has a ground");
        }
        int[] sizes = { 22, 21, 17, 22 };
        String[] editions = { "argentine-primera-division-1967", "argentine-primera-b-1967", "argentine-primera-c-1967",
                "argentine-primera-d-1967" };
        for (int i = 0; i < editions.length; i++) {
            DataRecord ed = data.get("edition", editions[i]);
            assertNotNull(ed, editions[i]);
            assertEquals(sizes[i], ed.refs("participants").size(), editions[i]);
            assertTrue(clubs.containsAll(ed.refs("participants")), editions[i] + " clubs have a 1967 squad");
        }
        assertNotNull(data.get("edition", "liga-cordobesa-primera-1967"), "the regional leagues are names-only editions");
    }

    @Test
    void the1965StartKeepsItsSquads() {
        GameData data = GameData.loadDefault();
        assertEquals(174, data.records("squad", "1965").size()); // ARG67-17: 123 + the 43 Regional entrants; ARG67-27: + 7; ARG67-28: + Sol de Mayo
        assertEquals(5, data.records("squad", "1893").size());
    }

    /** ARG67-PRES-A (D85, D89): the printed presidents of the 1967 season are real, sourced men, never generated (so never
     *  tied to corruption: only a generated office holder is tempted); 26 clubs have one, the rest keep a generated man. */
    @Test
    void theSourcedPresidentsOfBocaRiverAndRacingAreRealMenAndNotTemptable() {
        GameData data = GameData.loadDefault();
        assertFalse(data.getReport().hasErrors(), data.getReport().errorsText());
        java.util.Map<String, DataRecord> byClub = new java.util.HashMap<>();
        int sourced = 0;
        for (DataRecord sq : data.records("squad", SEASON)) {
            byClub.put(sq.str("club"), sq);
            DataRecord man = data.get("person", sq.str("president"));
            sourced += man.bool("generated", false) ? 0 : 1;
        }
        assertEquals(26, sourced, "26 sourced presidents (RP-PR67, RB3-ARG-CLUBGOV), 158 generated");
        String[][] want = { { "boca-juniors", "Armando" }, { "river-plate-buenos-aires", "Llaur" },
                { "racing-club-avellaneda", "Saccol" } };
        for (String[] w : want) {
            DataRecord man = data.get("person", byClub.get(w[0]).str("president"));
            assertTrue(man.str("lastName").startsWith(w[1]), w[0] + " president is " + man.str("lastName"));
            assertFalse(man.bool("generated", false), w[0] + ": a sourced man is never offered a corrupt option");
            assertFalse(man.str("id").contains("cabillon"), "not the generated placeholder");
            assertTrue(man.strs("sources").size() > 0, "a source per man");
        }
    }
}
