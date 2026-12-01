package com.rndmodgames.futtoboru.ui.shell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.Color;
import com.rndmodgames.PreferencesManager;

/** U-20a: the front-end themes as data (headless: no GL), the saved choice and the motion timing. */
class ShellThemeTest {

    @AfterEach
    void reset() {
        ShellOptions.reset();
    }

    private static String json(String id) {
        return ShellTheme.read(ShellTheme.DIR + id + ".json");
    }

    @Test
    void everyShippedThemeParsesWithItsOwnId() {
        for (String id : ShellTheme.IDS) {
            ShellTheme theme = ShellTheme.parse(json(id));
            assertEquals(id, theme.id);
            assertSame(ShellTheme.byId(id), ShellTheme.byId(id)); // read once
        }
        assertTrue(ShellTheme.IDS.contains(ShellTheme.DEFAULT_ID));
        assertTrue(ShellTheme.byId(ShellTheme.CLASSIC_ID).isStock());
        assertFalse(ShellTheme.byId("classic").ownFonts());
        assertTrue(ShellTheme.byId("pavilion").ownFonts());
    }

    @Test
    void palettesAreTheApprovedOnes() {
        ShellTheme pavilion = ShellTheme.byId("pavilion");
        assertEquals(Color.valueOf("14251bff"), pavilion.background);
        assertEquals(Color.valueOf("c8a85aff"), pavilion.accent);
        assertEquals(0.90f, pavilion.panelAlpha, 1e-6);
        assertEquals(0.45f, pavilion.glow.a, 1e-6);
        assertEquals(15, pavilion.bodySize);
        assertEquals(0.15f, pavilion.motionFast, 1e-6);

        ShellTheme broadsheet = ShellTheme.byId("broadsheet");
        assertEquals(Color.valueOf("efe7d2ff"), broadsheet.background);
        assertEquals(Color.valueOf("8b1a1aff"), broadsheet.accent);

        ShellTheme ledger = ShellTheme.byId("ledger");
        assertEquals(Color.valueOf("15203aff"), ledger.background);
        assertEquals(Color.valueOf("d9b56bff"), ledger.accent);

        assertEquals(0f, ShellTheme.byId("classic").motionFast, 1e-6);
    }

    @Test
    void schemaViolationsThrow() {
        String ok = json("pavilion");
        assertInvalid(ok, ok.replace("\"radius\": 2,", "\"radius\": 2, \"extra\": 1,"));
        assertInvalid(ok, ok.replace("\"danger\": \"#e08a76\"", "\"warning\": \"#e08a76\""));
        assertInvalid(ok, ok.replace("\"#14251b\"", "\"#14251g\""));
        assertInvalid(ok, ok.replace("\"FLAT\"", "\"IRON\""));
        assertInvalid(ok, ok.replace("\"panelAlpha\": 0.90", "\"panelAlpha\": 1.5"));
        assertInvalid(ok, ok.replace("\"bodySize\": 15", "\"bodySize\": \"15\""));
        assertInvalid(ok, ok.replace("\"motion\": { \"fast\": 0.15, \"normal\": 0.28 }", "\"motion\": { \"fast\": 0.15 }"));
        assertThrows(IllegalArgumentException.class, () -> ShellTheme.parse("{ \"id\": "));
        assertThrows(IllegalArgumentException.class, () -> ShellTheme.parse("[1]"));
    }

    private static void assertInvalid(String ok, String json) {
        assertFalse(json.equals(ok), "test edit did not apply");
        assertThrows(IllegalArgumentException.class, () -> ShellTheme.parse(json));
    }

    @Test
    void theChosenThemeIsSavedAndUnknownIdsGiveTheDefault() {
        Map<String, String> store = new HashMap<>();
        Preferences p = (Preferences) Proxy.newProxyInstance(Preferences.class.getClassLoader(),
                new Class<?>[] { Preferences.class }, (proxy, m, a) -> {
                    switch (m.getName()) {
                    case "putString": store.put((String) a[0], (String) a[1]); return proxy;
                    case "getString": return store.getOrDefault(a[0], a.length > 1 ? (String) a[1] : "");
                    default: return null;
                    }
                });
        PreferencesManager prefs = new PreferencesManager(p);
        assertEquals(ShellTheme.DEFAULT_ID, prefs.getUiTheme());
        assertFalse(prefs.getReducedMotion());

        prefs.updateUiTheme("ledger");
        prefs.updateReducedMotion(true);
        assertEquals("ledger", store.get(PreferencesManager.UI_THEME_PREF));
        assertEquals("ledger", ShellOptions.themeId());
        assertTrue(ShellOptions.reducedMotion());

        ShellOptions.reset();
        ShellOptions.load(prefs);
        assertEquals("ledger", ShellOptions.themeId());
        assertTrue(ShellOptions.reducedMotion());

        store.put(PreferencesManager.UI_THEME_PREF, "iron");
        assertEquals(ShellTheme.DEFAULT_ID, prefs.getUiTheme());
        assertEquals(ShellTheme.DEFAULT_ID, ShellOptions.normalize(null));
    }

    @Test
    void motionIsCappedAndOffWhenReduced() {
        assertEquals(0.15f, Motion.duration(0.15f, Motion.SCREEN_MAX, false), 1e-6);
        assertEquals(Motion.DIALOG_MAX, Motion.duration(0.15f, Motion.DIALOG_MAX, false), 1e-6);
        assertEquals(0f, Motion.duration(0.15f, Motion.SCREEN_MAX, true), 1e-6);
        assertEquals(0f, Motion.duration(0f, Motion.SCREEN_MAX, false), 1e-6);
        assertEquals(0.5f, Motion.eased(0.5f, 1f), 1e-6);
        assertEquals(1f, Motion.eased(3f, 0f), 1e-6);
    }

    @Test
    void theFadeBlocksPressesOnlyWhileItRuns() {
        ScreenFade fade = new ScreenFade();
        com.badlogic.gdx.InputAdapter screen = new com.badlogic.gdx.InputAdapter();
        fade.start(ScreenFade.seconds(0.15f, false));
        assertTrue(fade.active());
        assertEquals(1f, fade.alpha(), 1e-6);
        com.badlogic.gdx.InputProcessor blocker = fade.input(screen);
        assertTrue(ScreenFade.isBlocker(blocker));
        assertTrue(blocker.keyDown(com.badlogic.gdx.Input.Keys.ENTER)); // eaten
        assertSame(screen, ScreenFade.unwrap(blocker));
        for (int i = 0; i < 20; i++) {
            fade.advance(1f / 60f);
        }
        assertFalse(fade.active());
        assertEquals(0f, fade.alpha(), 1e-6);
        assertSame(screen, fade.input(blocker)); // the screen's own processor comes back
        fade.start(ScreenFade.seconds(0.15f, true)); // reduced motion: no veil
        assertFalse(fade.active());
    }
}
