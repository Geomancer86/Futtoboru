package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * ARG-PLAY-6 (D71): the Argentina 1893 pack declares its level in {@code pack.json} (L2, with sources), loads with no
 * data error, and every club of its season has a squad of 16 or more men (real men first, then D65 generated fillers).
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class ArgentinaPackL2Tests {

    private static final String SEASON = "1893";
    private static final int MIN_SQUAD = 16;

    @Test
    void manifestDeclaresLevelSeasonsAndSources() {
        String text = new GameData.ClasspathSource("gamedata").read("season-1893/pack.json");
        assertNotNull(text, "pack.json is there");
        JsonValue m = new JsonReader().parse(text);
        assertEquals("season-1893", m.getString("id"));
        assertEquals("L2", m.getString("level"));
        assertEquals(SEASON, m.get("seasons").get(0).asString());
        assertEquals(SEASON, m.get("startSeasons").get(0).asString());
        assertTrue(m.get("sources").size >= 1, "the manifest names its sources");
    }

    @Test
    void everyClubHasSixteenMenAndTheFillersAreLabelled() {
        GameData data = GameData.loadDefault();
        assertFalse(data.getReport().hasErrors(), data.getReport().errorsText());
        assertTrue(data.startableSeasons().contains(SEASON), "the pack is offered as a start season");

        List<DataRecord> squads = data.records("squad", SEASON);
        assertEquals(5, squads.size(), "five clubs in the Argentine league of 1893");
        int real = 0;
        for (DataRecord sq : squads) {
            List<String> men = sq.strs("players");
            assertTrue(men.size() >= MIN_SQUAD, sq.str("club") + " has " + men.size() + " men");
            int generated = 0;
            for (String id : men) {
                DataRecord p = data.get("person", id);
                assertNotNull(p, id + " is a person");
                if (p.bool("generated", false)) {
                    generated++;
                    assertEquals("placeholder", p.str("confidence"), id + " generated men stay placeholder");
                }
            }
            real += men.size() - generated;
        }
        assertTrue(real >= 30, "the league keeps its staged real men: " + real);
    }
}
