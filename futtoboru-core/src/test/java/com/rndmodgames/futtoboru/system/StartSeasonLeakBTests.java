package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** TEST-LEAK-SEASON, part B: runs after {@link StartSeasonLeakATests} chose 1967 and sees the default world. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class StartSeasonLeakBTests {

    @Test
    void nextClassLoadsTheDefaultWorld() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        assertEquals(db.getGameData().getStartSeasons().get(0), db.getStartSeason());
        assertFalse("1967".equals(db.getStartSeason()));
    }
}
