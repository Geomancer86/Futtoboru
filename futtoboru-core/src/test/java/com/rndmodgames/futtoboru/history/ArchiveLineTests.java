package com.rndmodgames.futtoboru.history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/** U-20b: the main menu's "From the archive" line. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class ArchiveLineTests {

    private static GameData DATA = GameData.loadDefault();

    @Test
    void everyLineIsDatedBeforeTheGameAndShort() {
        List<ArchiveLine> all = ArchiveLine.candidates(DATA, "en");
        assertFalse(all.isEmpty());
        for (ArchiveLine line : all) {
            assertTrue(line.year > 0 && line.year <= ArchiveLine.LAST_YEAR, line.text);
            assertTrue(line.text.length() <= ArchiveLine.MAX_LENGTH, line.text);
            assertTrue(line.text.contains(String.valueOf(line.year)), line.text);
            assertNotNull(line.club);
        }
    }

    @Test
    void theSamePickGivesTheSameLine() {
        ArchiveLine a = ArchiveLine.pick(DATA, "en", 42);
        ArchiveLine b = ArchiveLine.pick(DATA, "en", 42);
        assertEquals(a.text, b.text);
        assertNotNull(ArchiveLine.pick(DATA, "en", -7)); // any number picks a line
        assertNull(ArchiveLine.pick(null, "en", 1));
    }

    @Test
    void laterYearsAndThePlayedSeasonAreNotHistory() {
        assertEquals(1878, ArchiveLine.yearOf("Accrington Football Club was formed in 1878 at a meeting."));
        assertEquals(0, ArchiveLine.yearOf("Their best finish, sixth, came in 1889-90."));
        assertEquals(0, ArchiveLine.yearOf("They opened the 1888-89 season at home."));
        assertEquals(0, ArchiveLine.yearOf("No year here."));
        // how the first League season went is the game's to play
        assertEquals(0, ArchiveLine.yearOf("By 1888 they were one of the twelve founders, and they finished third in "
                + "its first season."));
    }
}
