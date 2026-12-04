package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * VH-2a (D46): the Gameplay tab of the Settings screen shows the content setting "Vices: shown / softened" in words
 * (no raw keys), builds headless at 1280x720 and 2560x1440 and never scrolls sideways.
 */
@Tag("slow")
class SettingsViceLayoutTest extends BaseTest {

    private static final float[][] SIZES = { { UiScale.AUTO, 1f, 1280, 720 }, { 1f, 1f, 2560, 1440 } };

    @Test
    void theGameplayTabShowsTheVicesSetting() {
        NoGl.install();
        boolean loadedVisUi = false;
        HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
        try {
            GL20 gl = HeadlessGl.fineGl();
            Gdx.gl = gl;
            Gdx.gl20 = gl;
            Gdx.graphics = graphics;
            if (!VisUI.isLoaded()) {
                VisUI.load(Gdx.files.internal("skin/tixel.json"));
                loadedVisUi = true;
            }
            for (float[] size : SIZES) {
                UiScale.setSetting(size[0]);
                UiScale.setSystemScale(size[1]);
                int w = (int) size[2];
                int h = (int) size[3];
                graphics.set(w, h);
                SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
                try {
                    settings.resize(w, h);
                    int tab = settings.tabIndex(SettingsScreen.TAB_GAMEPLAY);
                    assertTrue(tab >= 0, "a Gameplay tab");
                    settings.showTabNow(tab);
                    settings.resize(w, h);
                    settings.render(1 / 60f);
                    String where = "gameplay " + w + "x" + h;
                    Set<String> texts = new HashSet<>();
                    check(settings.stage().getRoot(), where, texts);
                    for (String key : new String[] { "settings_vices", "vice_mode_shown", "vice_mode_softened" }) {
                        assertTrue(texts.contains(LanguageModLoader.getValue(key)), where + ": shows " + key);
                    }
                } finally {
                    settings.dispose();
                }
            }
        } finally {
            if (loadedVisUi) {
                VisUI.dispose();
            }
            UiScale.setSetting(UiScale.AUTO);
            UiScale.setSystemScale(1f);
            NoGl.uninstall();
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
