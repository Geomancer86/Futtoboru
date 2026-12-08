package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.newgame.StartDate;
import com.rndmodgames.futtoboru.system.newgame.StartProgress;

/** FIX-START-HOLIDAY: New Career's status line counts the start's days ("Day 31 of 107: 31 Jan 1965") */
class StartProgressLineTest extends BaseTest {

    @Test
    void theLineCountsTheDaysAndNamesTheDate() {
        String working = NewCareerScreen.workingLine(StartDate.OPENING, "River Plate", LocalDate.of(1965, 4, 18));
        String line = NewCareerScreen.progressLine(working, 31, 107, LocalDate.of(1965, 2, 1));
        assertTrue(line.startsWith(working), line);
        assertTrue(line.contains("31") && line.contains("107") && line.contains("Feb"), line);
        assertFalse(line.contains("{"), line);
        assertFalse(StartProgress.NONE.cancelled());
    }
}
