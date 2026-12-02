package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.shell.AccessOptions;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CRAM-ACC, headless: the Accessibility tab of Settings builds at 1280x720 and 2560x1440 (D46) with its four rows and
 * no missing label, and the options change the colours and font sizes they promise.
 */
@Tag("slow")
class AccessibilityTabLayoutTest {

    private static final float[][] SIZES = { { UiScale.AUTO, 1f, 1280, 720 }, { 1f, 1f, 2560, 1440 } };

    private static Futtoboru application;
    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void setUp() {
        application = new Futtoboru();
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
        GdxNativesLoader.load();
        previousGl = Gdx.gl;
        previousGraphics = Gdx.graphics;
        GL20 gl = HeadlessGl.fineGl();
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        Gdx.graphics = graphics;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void tearDown() {
        AccessOptions.reset();
        if (loadedVisUi) {
            VisUI.dispose();
        }
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    @Test
    void theTabBuildsAtBothSizesWithItsRows() {
        for (float[] size : SIZES) {
            int width = (int) size[2];
            int height = (int) size[3];
            UiScale.setSetting(size[0]);
            UiScale.setSystemScale(size[1]);
            graphics.set(width, height);
            SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
            try {
                int tab = tabIndex(settings);
                settings.resize(width, height);
                settings.showTabNow(tab);
                settings.resize(width, height);
                settings.render(1 / 60f);
                List<String> texts = new ArrayList<>();
                collect(settings.stage().getRoot(), texts);
                String where = width + "x" + height;
                for (String key : new String[] { "settings_tab_accessibility", "text_size", "text_size_small",
                        "text_size_normal", "text_size_large", "high_contrast", "colour_blind_safe", "reduce_motion" }) {
                    String label = LanguageModLoader.getValue(key);
                    assertTrue(!label.isEmpty() && !label.contains(key), where + ": " + key + " has no label");
                    assertTrue(texts.contains(label), where + ": the tab does not show " + label + " in " + texts);
                }
                Stage stage = settings.stage();
                for (String text : texts) {
                    assertTrue(!text.startsWith("???"), where + ": a missing label " + text);
                }
                assertTrue(stage.getWidth() > 0 && stage.getHeight() > 0);
            } finally {
                settings.dispose();
            }
        }
    }

    @Test
    void colourBlindSafeStarsAreBlueAndHighContrastTextIsPlain() {
        try {
            AccessOptions.reset();
            com.badlogic.gdx.graphics.Color gold = AccessOptions.adjust("state.winner", null);
            assertEquals(null, gold, "off: the theme keeps its star colour");
            AccessOptions.setColourBlindSafe(true);
            com.badlogic.gdx.graphics.Color star = AccessOptions.adjust("state.winner", null);
            com.badlogic.gdx.graphics.Color poor = AccessOptions.adjust("rating.poor", null);
            assertTrue(star.b > star.r, "good is blue");
            assertTrue(poor.r > poor.b, "poor is orange");
            assertEquals(null, AccessOptions.adjust("rating.average", null), "the middle band keeps its colour");
            AccessOptions.setHighContrast(true);
            com.badlogic.gdx.graphics.Color text = AccessOptions.adjust("text.muted", null);
            assertTrue(text.r == text.g && text.g == text.b && (text.r == 0f || text.r == 1f), "plain white or black");
            assertNotEquals("normal", AccessOptions.skinKey());
        } finally {
            AccessOptions.reset();
        }
    }

    @Test
    void textSizeScalesTheFactorAndFallsBackToNormal() {
        try {
            AccessOptions.setTextSize("large");
            assertTrue(AccessOptions.textFactor() > 1f);
            AccessOptions.setTextSize("small");
            assertTrue(AccessOptions.textFactor() < 1f);
            AccessOptions.setTextSize("huge");
            assertEquals(1f, AccessOptions.textFactor());
        } finally {
            AccessOptions.reset();
        }
    }

    private static int tabIndex(SettingsScreen settings) {
        // select the Accessibility tab by key, not position (the Match tab sits before it)
        assertTrue(settings.tabCount() >= 5);
        int index = settings.tabIndex(SettingsScreen.TAB_ACCESS);
        assertTrue(index >= 0, "Accessibility tab is present");
        return index;
    }

    private static void collect(Actor actor, List<String> texts) {
        if (actor instanceof Label) {
            texts.add(((Label) actor).getText().toString());
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                collect(child, texts);
            }
        }
    }
}
