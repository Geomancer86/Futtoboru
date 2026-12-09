package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisSlider;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.audio.GameAudio;
import com.rndmodgames.futtoboru.audio.Bus;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SND-10 (D46): the Look &amp; sound tab shows Mute, Master, Crowd, Effects, Interface and Mute when unfocused at
 * 1280x720 and 960x540, every row inside the window (no sideways scroll, no row over another), the keys exist in all
 * bundles, and a slider step is heard on the mixer at once while staying pending.
 */
@Tag("slow")
class SoundSettingsLayoutTest extends BaseTest {

    private static final int[][] SIZES = { { 1280, 720 }, { 960, 540 } };
    private static final String[] ROW_KEYS = { "settings_sound_mute", "settings_sound_master", "settings_sound_crowd",
            "settings_sound_effects", "settings_sound_interface", "settings_sound_mute_unfocused" };
    private static final String[] SLIDERS = { SettingsScreen.SOUND_MASTER, SettingsScreen.SOUND_CROWD,
            SettingsScreen.SOUND_EFFECTS, SettingsScreen.SOUND_INTERFACE };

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

    @AfterEach
    void forgetMixer() {
        GameAudio.stop();
    }

    @Test
    void theKeysExistInAllBundles() throws IOException {
        for (String key : ROW_KEYS) {
            LanguageBundleKeysTest.assertKeyInAllBundles(key);
            LanguageBundleKeysTest.assertKeyInAllBundles(key + "_help");
        }
        LanguageBundleKeysTest.assertKeyInAllBundles("settings_sound_level_value");
    }

    @Test
    void theSoundRowsFitAt1280x720And960x540() {
        for (int[] size : SIZES) {
            UiScale.setSetting(UiScale.AUTO);
            UiScale.setSystemScale(1f);
            int w = size[0];
            int h = size[1];
            graphics.set(w, h);
            SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
            try {
                settings.resize(w, h);
                settings.showTabNow(settings.tabIndex(SettingsScreen.TAB_LOOK));
                settings.resize(w, h);
                settings.render(1 / 60f);
                String where = w + "x" + h;
                float stageW = settings.stage().getWidth();

                Map<String, Label> labels = new HashMap<>();
                Map<String, VisSlider> sliders = new HashMap<>();
                // below the D18 1280x720 minimum the whole window sits in the overflow scroll by design; the rows
                // must still fit the tab's own pane, which never scrolls sideways
                collect(settings.stage().getRoot(), labels, sliders, w >= UiScale.MIN_WIDTH ? where : null);
                ScrollPane tabPane = paneOf(labels.get(LanguageModLoader.getValue(ROW_KEYS[1])));
                assertNotNull(tabPane, where + ": the rows sit in the tab's scroll pane");
                assertEquals(0f, tabPane.getMaxX(), 1f, where + ": the tab scrolls sideways");
                Rectangle paneBox = bounds(tabPane);
                float left = Math.max(0f, paneBox.x);
                float right = Math.min(stageW, paneBox.x + paneBox.width);

                List<Rectangle> rows = new ArrayList<>();
                for (String key : ROW_KEYS) {
                    Label label = labels.get(LanguageModLoader.getValue(key));
                    assertNotNull(label, where + ": a row " + key);
                    Rectangle r = bounds(label);
                    assertTrue(r.x >= left - 1f && r.x + r.width <= right + 1f, where + ": " + key + " clipped " + r);
                    assertTrue(r.width > 0 && r.height > 0, where + ": " + key + " has a size");
                    for (Rectangle other : rows) {
                        assertFalse(overlaps(r, other), where + ": " + key + " overlaps another row");
                    }
                    rows.add(r);
                    assertNotNull(labels.get(LanguageModLoader.getValue(key + "_help")), where + ": help " + key);
                }
                for (String id : SLIDERS) {
                    VisSlider slider = sliders.get("sound-slider-" + id);
                    assertNotNull(slider, where + ": a slider " + id);
                    Rectangle r = bounds(slider);
                    assertTrue(r.x >= left - 1f && r.x + r.width <= right + 1f, where + ": slider " + id + " clipped " + r);
                    assertTrue(r.width > 40f, where + ": slider " + id + " has room to drag");
                }
            } finally {
                settings.dispose();
            }
        }
    }

    @Test
    void aSliderStepIsHeardAtOnceAndStaysPending() {
        UiScale.setSetting(UiScale.AUTO);
        graphics.set(1280, 720);
        SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
        try {
            settings.showTabNow(settings.tabIndex(SettingsScreen.TAB_LOOK));
            com.rndmodgames.futtoboru.audio.SoundLevels before = application.preferences.getSoundLevels();
            settings.pick(SettingsScreen.SOUND_MASTER, "25");
            settings.pick(SettingsScreen.SOUND_CROWD, "5");
            settings.pick(SettingsScreen.SOUND_MUTE, "true");
            assertEquals(25f, GameAudio.mixer().getMaster(), "previewed on the mixer");
            assertEquals(5f, GameAudio.mixer().getLevel(Bus.CROWD));
            assertTrue(GameAudio.mixer().isMuted());
            assertEquals(25, settings.pendingSound().master());
            assertEquals(before, application.preferences.getSoundLevels(), "nothing saved before Apply");
        } finally {
            settings.dispose();
        }
    }

    private static void collect(Actor actor, Map<String, Label> labels, Map<String, VisSlider> sliders, String where) {
        if (!actor.isVisible()) {
            return;
        }
        if (actor instanceof Label label) {
            labels.putIfAbsent(label.getText().toString(), label);
        }
        if (actor instanceof VisSlider slider && slider.getName() != null) {
            sliders.put(slider.getName(), slider);
        }
        if (where != null && actor instanceof ScrollPane pane && pane.getActor() != null) {
            assertEquals(0f, pane.getMaxX(), 1f, where + ": scrolls sideways");
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                collect(child, labels, sliders, where);
            }
        }
    }

    private static ScrollPane paneOf(Actor actor) {
        for (Actor a = actor; a != null; a = a.getParent()) {
            if (a instanceof ScrollPane pane) {
                return pane;
            }
        }
        return null;
    }

    private static Rectangle bounds(Actor actor) {
        Vector2 p = actor.localToStageCoordinates(new Vector2(0, 0));
        return new Rectangle(p.x, p.y, actor.getWidth(), actor.getHeight());
    }

    /** overlapping by more than a pixel (touching edges is fine) */
    private static boolean overlaps(Rectangle a, Rectangle b) {
        return a.x + 1f < b.x + b.width && b.x + 1f < a.x + a.width && a.y + 1f < b.y + b.height
                && b.y + 1f < a.y + a.height;
    }
}
