package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.graphics.Color;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.ui.UiTheme;

/** FIX-SUBBOARD: the board's man and position labels (board.ink, board.ink.2, board.ink.3) read on the pop-out's ground (WCAG 4.5:1). */
class SubstituteBoardContrastTest extends BaseTest {

    private static double lin(float c) {
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static double lum(Color c) {
        return 0.2126 * lin(c.r) + 0.7152 * lin(c.g) + 0.0722 * lin(c.b);
    }

    static double ratio(Color a, Color b) {
        double x = lum(a);
        double y = lum(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    @Test
    void boardLabelsReadOnThePopOutGround() {
        Color ground = UiTheme.color(SubstituteBoard.GROUND);
        for (String ink : new String[] { "board.ink", "board.ink.2", "board.ink.3" }) {
            double r = ratio(UiTheme.color(ink), ground);
            assertTrue(r >= 4.5, ink + " on " + SubstituteBoard.GROUND + " is only " + r + ":1");
        }
    }
}
