package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SET-QOL (D46): the Display tab (VSync, frame limit) and the Gameplay tab (autosave) build headless at 1280x720 and
 * 2560x1440, show the new rows in words (no raw keys) and never scroll sideways.
 */
@Tag("slow")
class SettingsQolTabsLayoutTest extends BaseTest {

    private static final float[][] SIZES = { { UiScale.AUTO, 1f, 1280, 720 }, { 1f, 1f, 2560, 1440 } };

    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void headless() {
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
    static void restore() {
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
    void theDisplayTabShowsVSyncAndTheFrameLimit() {
        checkTab(SettingsScreen.TAB_DISPLAY, "settings_vsync", "settings_frame_limit", "settings_frame_limit_unlimited",
                "ui_scale", "window_mode_borderless", "window_mode_windowed");
    }

    @Test
    void theGameplayTabShowsAutosave() {
        checkTab(SettingsScreen.TAB_GAMEPLAY, "settings_autosave", "autosave_mode_off", "autosave_mode_monthly",
                "autosave_mode_weekly");
    }

    private void checkTab(String name, String... keys) {
        for (float[] size : SIZES) {
            UiScale.setSetting(size[0]);
            UiScale.setSystemScale(size[1]);
            int w = (int) size[2];
            int h = (int) size[3];
            graphics.set(w, h);
            SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
            try {
                settings.resize(w, h);
                int tab = settings.tabIndex(name);
                assertTrue(tab >= 0, "a tab " + name);
                settings.showTabNow(tab);
                settings.resize(w, h);
                settings.render(1 / 60f);
                String where = name + " " + w + "x" + h;
                Set<String> texts = new HashSet<>();
                check(settings.stage().getRoot(), where, texts);
                for (String key : keys) {
                    assertTrue(texts.contains(LanguageModLoader.getValue(key)), where + ": shows " + key);
                }
            } finally {
                settings.dispose();
            }
        }
    }

    private static void check(Actor actor, String where, Set<String> texts) {
        if (!actor.isVisible()) {
            return;
        }
        if (actor instanceof Label label) {
            texts.add(label.getText().toString());
            assertFalse(label.getText().toString().matches("[a-z][a-z0-9]*(_[a-z0-9]+)+"),
                    where + ": raw key " + label.getText());
        }
        if (actor instanceof ScrollPane pane && pane.getActor() != null) {
            assertEquals(0f, pane.getMaxX(), 1f, where + ": scrolls sideways");
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                check(child, where, texts);
            }
        }
    }
}
