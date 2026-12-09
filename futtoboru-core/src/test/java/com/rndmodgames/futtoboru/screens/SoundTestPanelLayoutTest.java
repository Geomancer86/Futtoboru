package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.ui.UiScale;

/** CRAM-AUDIO-TEST (D46): the Sound test panel builds in the Match tab at 1280x720 and 2560x1440; no audio is played. */
@Tag("slow")
class SoundTestPanelLayoutTest extends BaseTest {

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
    void thePanelBuildsAndAMissingSampleDisablesItsButton() {
        for (float[] size : SIZES) {
            UiScale.setSetting(size[0]);
            UiScale.setSystemScale(size[1]);
            int w = (int) size[2];
            int h = (int) size[3];
            graphics.set(w, h);
            SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
            try {
                settings.resize(w, h);
                settings.showTabNow(settings.tabIndex(SettingsScreen.TAB_MATCH));
                settings.resize(w, h);
                settings.render(1 / 60f);
                SoundTestPanel panel = find(settings.stage().getRoot());
                assertNotNull(panel, w + "x" + h + ": a Sound test panel in the Match tab");
                assertEquals(SoundTestPanel.Cue.values().length, panel.buttons().size());
                for (int i = 0; i < panel.buttons().size(); i++) {
                    boolean has = SoundTestPanel.sampleFile(SoundTestPanel.Cue.values()[i]) != null;
                    assertEquals(!has, panel.buttons().get(i).isDisabled(), "button " + i + " follows its sample file");
                }
                assertTrue(panel.buttons().stream().anyMatch(b -> b.isDisabled()),
                        "no samples are committed, so some button is disabled");
                // the animation runs without a device (headless: no Gdx.audio) and ends by itself
                panel.play(SoundTestPanel.Cue.GOAL_ROAR);
                assertEquals(SoundTestPanel.Anim.GOAL, panel.running());
                assertFalse(panel.getWidth() > settings.stage().getWidth(), "panel fits the stage width");
                noSideways(settings.stage().getRoot(), w + "x" + h);
            } finally {
                settings.dispose();
            }
        }
    }

    private static SoundTestPanel find(Actor actor) {
        if (actor instanceof SoundTestPanel panel) {
            return panel;
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                SoundTestPanel found = find(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void noSideways(Actor actor, String where) {
        if (actor instanceof ScrollPane pane && pane.getActor() != null) {
            assertEquals(0f, pane.getMaxX(), 1f, where + ": scrolls sideways");
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                noSideways(child, where);
            }
        }
    }
}
