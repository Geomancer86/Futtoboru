package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.cup.Qualification;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ARG67-25 (D85, RB3-ARG-TUC): the Tucuman clubs reach the Torneo Regional and the Nacional 1967-72 as history did, by
 * edges naming the sourced club (no league table is sourced, D17), and the game says why (the edge's story key).
 */
@org.junit.jupiter.api.Tag("slow")
class TucumanRoutesTests extends BaseTest {

    private static final String GUZMAN = "sportivo-guzman-1965";
    private static final String SAN_MARTIN = "club-atletico-san-martin-tucuman";

    private static void load() {
        new Futtoboru(1967L).prepareNewGame(1967L, "1967");
    }

    @Test
    void eachYearsEntrantIsNamedWithItsRealRoute() {
        load();
        String[][] expected = { { "1967", GUZMAN, "Sportivo Guzm" }, { "1968", SAN_MARTIN, "won group A" },
                { "1969", SAN_MARTIN, "Juventud Antoniana" }, { "1970", SAN_MARTIN, "without playing the Regional" },
                { "1971", SAN_MARTIN, "fixed place" }, { "1972", SAN_MARTIN, "direct place" } };
        for (String[] e : expected) {
            String key = "route_story_tucuman_" + e[0];
            List<String> stories = Qualification.stories(Qualification.rulesAt(Integer.parseInt(e[0])), e[1]);
            assertEquals(List.of(key), stories, e[0]);
            String text = LanguageModLoader.format(key);
            assertTrue(text.contains(e[2]), text);
            assertTrue(text.contains("In " + e[0]), text);
        }
        // the champion of 1967 did not take the 1967 Regional place, and no story is told of him
        assertTrue(Qualification.stories(Qualification.rulesAt(1967), SAN_MARTIN).isEmpty());
        assertTrue(Qualification.stories(Qualification.rulesAt(1968), GUZMAN).isEmpty());
    }

    @Test
    void guzmanPlaysTheRegionalGroupOnceAndTheGroupStaysWhole() {
        load();
        Qualification.Rule r = Qualification.rulesAt(1967).stream()
                .filter(x -> "argentine-torneo-regional".equals(x.to())).findFirst().orElseThrow();
        List<String> groupA = new ArrayList<>();
        for (Qualification.Edge e : r.edges(Qualification.INVITATION)) {
            if ("GA".equals(e.stage())) {
                groupA.addAll(e.clubs());
            }
        }
        assertEquals(groupA.size(), groupA.stream().distinct().count());
        assertTrue(groupA.contains(GUZMAN) && groupA.contains("club-atletico-central-cordoba-santiago-del-estero"));
        assertEquals("club-atletico-central-cordoba-santiago-del-estero", groupA.get(0));
    }

    @Test
    void guzmanIsInTheWorldAndTheEditions() throws Exception {
        load();
        assertNotNull(DatabaseLoader.getInstance().getClubByDataId(GUZMAN));
        for (String f : new String[] { "season-1965/seasons/1965", "season-1965/seasons/1966", "season-1967/seasons/1967" }) {
            String json = new String(getClass().getResourceAsStream("/gamedata/" + f + "/season.json").readAllBytes(),
                    StandardCharsets.UTF_8);
            int at = json.indexOf("\"id\": \"federacion-tucumana-primera-");
            assertTrue(at >= 0, f);
            String edition = json.substring(at, json.indexOf("\"sources\"", at));
            assertTrue(edition.contains(GUZMAN) && edition.contains(SAN_MARTIN) && edition.contains("club-atletico-tucuman"), f);
        }
    }

    @Test
    void championsAreHistoryAnd1966HasNone() throws Exception {
        String y66 = new String(getClass().getResourceAsStream("/gamedata/season-1965/seasons/1966/season.json")
                .readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(y66.contains("champion 1966: none"));
        String y67 = new String(getClass().getResourceAsStream("/gamedata/season-1967/seasons/1967/season.json")
                .readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(y67.contains("champion 1967 San Martín de Tucumán"));
        assertTrue(y67.contains("1968 Sportivo Guzmán"));
    }
}
