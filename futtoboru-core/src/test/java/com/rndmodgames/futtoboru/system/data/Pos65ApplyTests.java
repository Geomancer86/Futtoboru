package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/** POS-65-APPLY (D107): sourced printed positions replace the placeholders in the 1967 and 1965-66 squads. */
class Pos65ApplyTests {

    private static JsonValue position(String path, String club, String person) {
        JsonValue squads = new JsonReader().parse(new GameData.ClasspathSource("gamedata").read(path));
        for (JsonValue s = squads.child; s != null; s = s.next) {
            if (club.equals(s.getString("club"))) {
                JsonValue p = s.get("positions").get(person);
                assertNotNull(p, person);
                return p;
            }
        }
        throw new AssertionError("no squad " + club);
    }

    @Test
    void santoroOfIndependienteIsAGoalkeeperFromTheAfaPrintedLineUps() {
        JsonValue p = position("season-1967/seasons/1967/squads.json", "club-atletico-independiente",
                "miguel-angel-santoro-club-atletico-independiente-1967");
        assertEquals("goalkeeper", p.getString("position"));
        assertTrue(p.getString("source").startsWith("https://"), p.getString("source"));
    }

    @Test
    void ronYeatsOfLiverpoolIsACentreHalfWithALinkedSource() {
        JsonValue p = position("season-1965-66/seasons/1965-66/squads.json", "liverpool", "ron-yeats-1937");
        assertEquals("centre-half", p.getString("position"));
        assertTrue(p.getString("source").startsWith("https://"), p.getString("source"));
    }

    @Test
    void gordonWestOfEvertonIsAGoalkeeperFromTheLfcHistoryXis() {
        JsonValue p = position("season-1965-66/seasons/1965-66/squads.json", "everton", "gordon-west-1943");
        assertEquals("goalkeeper", p.getString("position"));
        assertTrue(p.getString("source").contains("lfchistory.net"), p.getString("source"));
    }
}
