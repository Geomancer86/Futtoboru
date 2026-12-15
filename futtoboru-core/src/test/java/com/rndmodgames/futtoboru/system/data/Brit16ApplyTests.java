package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/** BRIT-16-APPLY (FUT-06, D107): real men of the BRIT-16 research stand in the 1965-66 start squads, not generated fillers. */
class Brit16ApplyTests {

    private static JsonValue read(String path) {
        return new JsonReader().parse(new GameData.ClasspathSource("gamedata").read(path));
    }

    private static Set<String> generated() {
        Set<String> out = new HashSet<>();
        for (JsonValue p = read("season-1965-66/people.json").child; p != null; p = p.next) {
            if (p.getBoolean("generated", false)) {
                out.add(p.getString("id"));
            }
        }
        return out;
    }

    private static JsonValue squad(String club) {
        for (JsonValue s = read("season-1965-66/seasons/1965-66/squads.json").child; s != null; s = s.next) {
            if (club.equals(s.getString("club"))) {
                return s;
            }
        }
        throw new AssertionError("no squad " + club);
    }

    private static int realMen(String club) {
        Set<String> gen = generated();
        int n = 0;
        for (JsonValue id = squad(club).get("players").child; id != null; id = id.next) {
            if (!gen.contains(id.asString())) {
                n++;
            }
        }
        return n;
    }

    @Test
    void clubsThatHadTwoOrElevenRealMenNowHaveAtLeastSixteen() {
        assertTrue(realMen("clapton-orient") >= 16, "Clapton Orient " + realMen("clapton-orient"));
        assertTrue(realMen("aberdeen") >= 16, "Aberdeen " + realMen("aberdeen"));
    }

    @Test
    void pointerIsInBurysSquad() {
        boolean found = false;
        for (JsonValue id = squad("bury").get("players").child; id != null; id = id.next) {
            found |= "ray-pointer-1936".equals(id.asString());
        }
        assertTrue(found);
    }

    @Test
    void squadsKeepThePackTarget() {
        assertEquals(20, squad("clapton-orient").get("players").size);
        assertEquals(20, squad("aberdeen").get("players").size);
    }
}
