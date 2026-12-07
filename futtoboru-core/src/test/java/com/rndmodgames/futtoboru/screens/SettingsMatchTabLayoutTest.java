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
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.MatchGraphics;
import com.rndmodgames.futtoboru.ui.gfx.QualityPick;
import com.rndmodgames.localization.LanguageModLoader;

/** CRAM-MATCH-UI (D46): the Settings Match tab builds headless at 1280x720 and 2560x1440 and fits. */
@Tag("slow")
class SettingsMatchTabLayoutTest extends BaseTest {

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
    void theMatchTabFitsAndShowsItsRows() {
        for (float[] size : SIZES) {
            UiScale.setSetting(size[0]);
            UiScale.setSystemScale(size[1]);
            int w = (int) size[2];
            int h = (int) size[3];
            graphics.set(w, h);
            SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
            try {
                settings.resize(w, h);
                int tab = settings.tabIndex(SettingsScreen.TAB_MATCH);
                assertTrue(tab >= 0, "a Match tab");
                settings.showTabNow(tab);
                settings.resize(w, h);
                settings.render(1 / 60f);
                String where = w + "x" + h;
                Set<String> texts = new HashSet<>();
                check(settings.stage().getRoot(), where, texts);
                for (String key : new String[] { "match_engine", "settings_match_quality", "settings_match_gfx_crowd",
                        "settings_match_gfx_shake", "settings_match_gfx_light", "settings_match_camera",
                        "settings_match_pixel" }) {
                    assertTrue(texts.contains(LanguageModLoader.getValue(key)), where + ": row " + key);
                }
            } finally {
                settings.dispose();
            }
        }
    }

    /** GFX-FALLBACK: at Low the reduced effects say so, with the why on hover; at High nothing is marked. */
    @Test
    void reducedEffectsAreMarkedWithTheirWhy() {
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
                String where = w + "x" + h;
                String reduced = LanguageModLoader.getValue("settings_match_reduced");

                settings.pick(MatchGraphics.QUALITY, GraphicsQuality.LOW);
                settings.resize(w, h);
                settings.render(1 / 60f);
                check(settings.stage().getRoot(), where, new HashSet<>());
                for (String id : new String[] { MatchGraphics.CROWD, MatchGraphics.WEATHER, MatchGraphics.MARKS,
                        MatchGraphics.BALL_AIDS }) {
                    assertEquals(reduced, settings.reducedText(id), where + ": " + id + " at Low");
                    assertTrue(settings.reducedWhy(id).contains(LanguageModLoader.getValue("settings_match_low")),
                            where + ": the why names the level: " + settings.reducedWhy(id));
                }
                assertEquals("", settings.reducedText(MatchGraphics.SHAKE), where + ": shake has no level");
                assertEquals(reduced, settings.reducedText("gfx_light"), where + ": no light map at Low");

                settings.pick(MatchGraphics.CROWD, MatchGraphics.FALSE);
                assertEquals("", settings.reducedText(MatchGraphics.CROWD), where + ": off is a choice, not reduced");

                settings.pick(MatchGraphics.QUALITY, GraphicsQuality.HIGH);
                settings.render(1 / 60f);
                for (String id : MatchGraphics.SWITCHES) {
                    assertEquals("", settings.reducedText(id), where + ": " + id + " at High");
                }
                assertEquals(LanguageModLoader.getValue("settings_match_full"), settings.reducedText("gfx_light"));
                assertEquals(LanguageModLoader.getValue("settings_match_full_tip"), settings.reducedWhy("gfx_light"));
            } finally {
                settings.dispose();
            }
        }
    }

    /** VIEW-QPICK: the measured suggestion shows on the Match tab, "Measure again" clears it, and it all fits. */
    @Test
    void theSuggestionShowsAndCanBeMeasuredAgain() {
        for (float[] size : SIZES) {
            UiScale.setSetting(size[0]);
            UiScale.setSystemScale(size[1]);
            int w = (int) size[2];
            int h = (int) size[3];
            graphics.set(w, h);
            application.preferences.updateMatchSetting(QualityPick.SUGGESTED, "");
            SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
            try {
                String where = w + "x" + h;
                settings.resize(w, h);
                settings.showTabNow(settings.tabIndex(SettingsScreen.TAB_MATCH));
                settings.resize(w, h);
                settings.render(1 / 60f);
                assertEquals(LanguageModLoader.getValue("settings_match_suggested_none"), settings.suggestedText(), where);
                check(settings.stage().getRoot(), where, new HashSet<>());
            } finally {
                settings.dispose();
            }

            application.preferences.updateMatchSetting(QualityPick.SUGGESTED, GraphicsQuality.HIGH);
            settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
            try {
                String where = w + "x" + h;
                settings.resize(w, h);
                settings.showTabNow(settings.tabIndex(SettingsScreen.TAB_MATCH));
                settings.resize(w, h);
                settings.render(1 / 60f);
                assertEquals("Suggested: High (measured on this machine)", settings.suggestedText(), where);
                Set<String> texts = new HashSet<>();
                check(settings.stage().getRoot(), where, texts);
                assertTrue(texts.contains(LanguageModLoader.getValue("settings_match_measure_again")), where);

                settings.measureAgain();
                settings.render(1 / 60f);
                assertEquals(LanguageModLoader.getValue("settings_match_suggested_none"), settings.suggestedText(), where);
                assertEquals("", application.preferences.getMatchSetting(QualityPick.SUGGESTED), where);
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
