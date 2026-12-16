package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;

/** REV-NAT66-B: a home-and-away group has no host (England v Ireland at Wembley is no neutral match). */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class Nat66BTests extends BaseTest {

    private static final GameData.Source BASE = new GameData.ClasspathSource("gamedata");

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void homeChampionshipHasNoHostButTheWorldCupDoes() {
        GameData data = GameData.load(BASE);
        assertNull(Tournament.play(data, "british-home-championship", 1966L).host(), "round-robin: each side at home on its ground");
        assertEquals("england", Tournament.play(data, "world-cup-1966", 1966L).host());
    }
}
