package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * TEST-LEAK-SEASON, part A: chooses 1967 and leaves it set. Part B ({@link StartSeasonLeakBTests}, alphabetically next:
 * run with {@code -Dsurefire.runOrder=alphabetical}) must still load the default world, because FreshDatabaseExtension
 * drops the choice after each class.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class StartSeasonLeakATests {

    @Test
    void choosesA1967World() {
        DatabaseLoader.resetDatabaseLoaderInstance();
        DatabaseLoader.chooseStartSeason("1967");
        assertEquals("1967", DatabaseLoader.getInstance().getStartSeason());
    }

    @Test
    void resetDropsAChoiceAndReportsIt() {
        DatabaseLoader.chooseStartSeason("1967");
        assertTrue(DatabaseLoader.resetStartSeasonChoice());
        assertFalse(DatabaseLoader.resetStartSeasonChoice());
        assertNull(DatabaseLoader.loadedOrNull());
        DatabaseLoader.chooseStartSeason("1967"); // left set on purpose: the extension must clear it after this class
    }
}
