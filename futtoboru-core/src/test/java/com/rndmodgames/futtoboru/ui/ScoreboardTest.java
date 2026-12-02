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

    /** MD-01f: two like shirts, or two unknown (grey) ones, still give two distinct chips; unlike ones are kept */
    @Test
    void chipsAreAlwaysToldApart() {
        Color[] grey = Scoreboard.distinctChips(null, null);
        assertTrue(far(grey[0], grey[1]), grey[0] + " / " + grey[1]);
        Color red = new Color(0.8f, 0.1f, 0.1f, 1f);
        Color[] reds = Scoreboard.distinctChips(red, new Color(0.78f, 0.12f, 0.1f, 1f));
        assertEquals(red, reds[0], "the home side keeps its colour");
        assertTrue(far(reds[0], reds[1]), reds[0] + " / " + reds[1]);
        Color blue = new Color(0.1f, 0.2f, 0.8f, 1f);
        Color[] apart = Scoreboard.distinctChips(red, blue);
        assertEquals(blue, apart[1], "unlike colours stay as they are");
    }

    /** MD-01f: a strip fitted to a narrower card is no wider than the card */
    @Test
    void stripFitsANarrowCard() {
        float card = 610f;
        float name = Scoreboard.nameWidthFor(card);
        assertTrue(Scoreboard.preferredWidth(name) <= card + 0.5f, "strip " + Scoreboard.preferredWidth(name));
        assertEquals(UiTheme.size("scoreboard.name.w"), Scoreboard.nameWidthFor(5000f), 0f);
        assertEquals(Scoreboard.preferredWidth(), Scoreboard.preferredWidth(UiTheme.size("scoreboard.name.w")), 0.01f);
    }

    private static boolean far(Color a, Color b) {
        return com.rndmodgames.futtoboru.match.ecs.view.KitColours.distance(Color.rgb888(a),
                Color.rgb888(b)) >= com.rndmodgames.futtoboru.match.ecs.view.KitColours.CLASH_DISTANCE;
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
