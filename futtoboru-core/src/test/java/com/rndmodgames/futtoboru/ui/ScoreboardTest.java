package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.graphics.Color;

/** MD-02a: the scoreboard strip's text and colours, headless. */
class ScoreboardTest {

    @BeforeAll
    static void theme() throws IOException {
        UiTheme.install(UiTheme.parse(resource(UiTheme.THEME_PATH), resource(UiTheme.SKIN_PATH)));
    }

    @AfterAll
    static void noTheme() {
        UiTheme.install(null);
    }

    static String resource(String path) throws IOException {
        try (InputStream in = ScoreboardTest.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void scoreReadsHomeFirst() {
        assertEquals("2 - 1", Scoreboard.scoreText(2, 1));
        assertEquals("0 - 0", Scoreboard.scoreText(0, 0));
    }

    @Test
    void clockNamesTheHalfAndTheMinute() {
        assertEquals("1st half, 12 min", Scoreboard.clockText(12, false, false));
        assertEquals("2nd half, 63 min", Scoreboard.clockText(63, true, false));
        assertEquals("1st half, 1 min", Scoreboard.clockText(0, false, false)); // before the first tick
        assertEquals("Full time", Scoreboard.clockText(90, true, true));
    }

    @Test
    void chipTakesTheShirtColourOrTheNeutralGrey() {
        Color claret = new Color(0.5f, 0.1f, 0.2f, 1f);
        Color chip = Scoreboard.chipColour(claret);
        assertEquals(claret, chip);
        assertNotSame(claret, chip); // a copy: tinting the chip never touches the cached kit colour
        assertEquals(UiTheme.color(Scoreboard.NO_KIT), Scoreboard.chipColour(null));
    }

    @Test
    void stripUsesTheTickerPaperAndInk() {
        Color paper = UiTheme.color(Scoreboard.PAPER);
        Color ink = UiTheme.color(Scoreboard.INK);
        double contrast = Math.abs(luma(paper) - luma(ink));
        assertTrue(contrast > 0.4, "ink must read on the paper: " + contrast);
    }

    private static double luma(Color c) {
        return 0.299 * c.r + 0.587 * c.g + 0.114 * c.b;
    }
}
