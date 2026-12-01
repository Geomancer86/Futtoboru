package com.rndmodgames.futtoboru.ui.shell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.graphics.Color;

/** U-20h: the semantic colours per front-end theme stay readable (headless: no GL). */
class ThemeTokensTest {

    private static final List<String> FLAT = List.of("pavilion", "broadsheet", "ledger");

    @AfterEach
    void reset() {
        ShellOptions.reset();
    }

    @Test
    void everyTextTokenReadsOnThePanelAndTheBackdropOfEveryTheme() {
        for (String id : FLAT) {
            ShellTheme theme = ShellTheme.byId(id);
            Color panel = ThemeTokens.panelOf(theme);
            Color ground = new Color(theme.background.r, theme.background.g, theme.background.b, 1f);
            Map<String, Color> tokens = ThemeTokens.of(theme);
            assertTrue(tokens.size() > 30, id + ": " + tokens.keySet());
            for (Map.Entry<String, Color> e : tokens.entrySet()) {
                if (e.getKey().equals(ThemeTokens.ROW_OWN)) {
                    continue; // a fill, checked below
                }
                float onPanel = ThemeTokens.contrast(e.getValue(), panel);
                float onGround = ThemeTokens.contrast(e.getValue(), ground);
                assertTrue(onPanel >= ThemeTokens.MIN_CONTRAST, id + " " + e.getKey() + " on the panel: " + onPanel);
                assertTrue(onGround >= ThemeTokens.MIN_CONTRAST, id + " " + e.getKey() + " on the backdrop: " + onGround);
            }
            // the text stays readable on the player's club row
            Color own = tokens.get(ThemeTokens.ROW_OWN);
            assertTrue(ThemeTokens.contrast(tokens.get("text.primary"), own) >= ThemeTokens.MIN_CONTRAST, id);
        }
    }

    @Test
    void theLightThemeGetsDarkShadesAndTheDarkThemesLightOnes() {
        Map<String, Color> broadsheet = ThemeTokens.of(ShellTheme.byId("broadsheet"));
        Map<String, Color> pavilion = ThemeTokens.of(ShellTheme.byId("pavilion"));
        for (String token : List.of("text.primary", "state.positive", "rating.exceptional", "category.league")) {
            assertTrue(ThemeTokens.luminance(broadsheet.get(token)) < 0.2f, "broadsheet " + token);
            assertTrue(ThemeTokens.luminance(pavilion.get(token)) > 0.2f, "pavilion " + token);
        }
    }

    @Test
    void meaningsStayApart() {
        for (String id : FLAT) {
            Map<String, Color> t = ThemeTokens.of(ShellTheme.byId(id));
            // good is green, bad is red
            Color good = t.get("state.positive");
            Color bad = t.get("state.negative");
            assertTrue(good.g > good.r, id + " positive is green: " + good);
            assertTrue(bad.r > bad.g, id + " negative is red: " + bad);
            // the rating bands are all different colours
            List<String> bands = List.of("rating.exceptional", "rating.excellent", "rating.good", "rating.average",
                    "rating.below", "rating.poor");
            for (int i = 0; i < bands.size(); i++) {
                for (int j = i + 1; j < bands.size(); j++) {
                    assertNotEquals(t.get(bands.get(i)), t.get(bands.get(j)), id + " " + bands.get(i) + " vs " + bands.get(j));
                }
            }
            assertEquals(t.get("text.primary"), t.get("rating.average"), id);
        }
    }

    @Test
    void classicKeepsTheOldColoursAndTheTickerIsNeverTouched() {
        assertTrue(ThemeTokens.of(ShellTheme.byId("classic")).isEmpty());
        for (String id : FLAT) {
            Map<String, Color> t = ThemeTokens.of(ShellTheme.byId(id));
            assertNull(t.get("ticker.ink"), id);
            assertNull(t.get("pitch.grass"), id);
            assertNull(t.get("bg.screen"), id);
        }
    }

    @Test
    void currentFollowsTheChosenTheme() {
        ShellOptions.setThemeId("broadsheet");
        Color broadsheet = ThemeTokens.current("text.primary");
        assertNotNull(broadsheet);
        ShellOptions.setThemeId("classic");
        assertNull(ThemeTokens.current("text.primary"));
    }

    @Test
    void contrastMaths() {
        assertEquals(21f, ThemeTokens.contrast(Color.BLACK, Color.WHITE), 0.01f);
        assertEquals(1f, ThemeTokens.contrast(Color.WHITE, Color.WHITE), 0.001f);
        Color fixed = ThemeTokens.ensureContrast(new Color(0.9f, 0.9f, 0.85f, 1f), true, 4.5f, Color.WHITE);
        assertTrue(ThemeTokens.contrast(fixed, Color.WHITE) >= 4.5f);
    }
}
