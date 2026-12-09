package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.newgame.StartDate;

/** FIX-START-REENTRY: one start at a time, and the status line names what runs (club, day), not "the close season" */
class StartReentryTest extends BaseTest {

    @Test
    void secondPressIsIgnoredUntilTheStartFails() {
        StartGuard guard = new StartGuard();
        assertTrue(guard.tryBegin());
        for (int i = 0; i < 19; i++) {
            assertFalse(guard.tryBegin());
        }
        guard.finish();
        assertTrue(guard.tryBegin());
    }

    @Test
    void statusLineNamesClubAndDay() {
        String line = NewCareerScreen.workingLine(StartDate.OPENING, "River Plate", LocalDate.of(1965, 4, 4));
        assertTrue(line.contains("River Plate"), line);
        assertTrue(line.contains("Apr") && line.contains("1965"), line);
        assertFalse(line.contains("close season"), line);
        assertFalse(NewCareerScreen.workingLine(StartDate.OPENING, null, LocalDate.of(1965, 4, 4)).contains("{"));
    }

    @Test
    void targetComesFromTheCalendar() {
        LocalDateTime start = LocalDateTime.of(1888, 4, 1, 9, 0);
        assertEquals(StartDate.openingDay(start, null), StartDate.OPENING.target(start, null));
        assertEquals(StartDate.AUGUST.deskDay(start), StartDate.AUGUST.target(start, null));
    }
}
