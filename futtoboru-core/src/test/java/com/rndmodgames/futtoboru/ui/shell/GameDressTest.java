package com.rndmodgames.futtoboru.ui.shell;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** U-20h: the in-game walker's plain rules (font roles, number columns, row bands); headless. */
class GameDressTest {

    @Test
    void uiThemeFontScalesMapToTheirRoles() {
        assertEquals(GameDress.DISPLAY, GameDress.role(1.5f));
        assertEquals(GameDress.TITLE, GameDress.role(1.3f));
        assertEquals(GameDress.HEADING, GameDress.role(1.2f));
        assertEquals(GameDress.SUBHEADING, GameDress.role(1.1f));
        assertEquals(GameDress.SUBHEADING, GameDress.role(1.05f));
        assertEquals(GameDress.BODY, GameDress.role(1f));
        assertEquals(GameDress.SMALL, GameDress.role(0.9f));
    }

    @Test
    void numbersAreToldFromWords() {
        for (String n : new String[] { "12", "-3", "+2", "1,250", "0.85", "£120", "45%", " 7 " }) {
            assertTrue(GameDress.isNumeric(n), n);
        }
        for (String w : new String[] { "Preston North End", "W", "3-1", "", "Pts", "12 Sep" }) {
            assertFalse(GameDress.isNumeric(w), w);
        }
        assertTrue(GameDress.isBlank("-"));
        assertTrue(GameDress.isBlank(" "));
        assertFalse(GameDress.isBlank("0"));
    }

    @Test
    void rowBandsMeetHalfwayAndSkipEmptyRows() {
        // rows from the top: [80..100], [50..70], none, [20..40]
        float nan = Float.NaN;
        float[] bands = GameDress.bands(new float[] { 80, 50, nan, 20 }, new float[] { 100, 70, nan, 40 });
        assertArrayEquals(new float[] { 100, 75, 75, 45, nan, nan, 45, 20 }, bands, 0.001f);
    }

    @Test
    void inGameSizesAreDenserThanTheFrontEnd() {
        ShellTheme pavilion = ShellTheme.byId("pavilion");
        int[] sizes = UiFonts.gameSizes(pavilion);
        assertTrue(sizes[0] < pavilion.bodySize);
        assertTrue(sizes[1] < sizes[0]);
        assertTrue(sizes[2] > sizes[0]);
        assertTrue(sizes[3] < sizes[4] && sizes[4] < sizes[5]);
    }
    @Test
    void aVisUiSeparatorTakesTheHairlineStyle() {
        // U-20 polish: VisUI's separator is 4 px thick and has no setStyle; the walker sets the 1 px hairline
        com.kotcrab.vis.ui.widget.Separator.SeparatorStyle thick =
                new com.kotcrab.vis.ui.widget.Separator.SeparatorStyle(null, 4);
        com.kotcrab.vis.ui.widget.Separator.SeparatorStyle hairline =
                new com.kotcrab.vis.ui.widget.Separator.SeparatorStyle(null, 1);
        com.kotcrab.vis.ui.widget.Separator separator = new com.kotcrab.vis.ui.widget.Separator(thick);
        assertTrue(GameDress.restyle(separator, hairline));
        assertEquals(hairline, separator.getStyle());
        assertEquals(1f, separator.getPrefHeight(), 0.001f);
    }
}
