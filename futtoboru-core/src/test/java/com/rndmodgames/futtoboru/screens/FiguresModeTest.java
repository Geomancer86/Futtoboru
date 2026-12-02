package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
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
import com.rndmodgames.PreferencesManager;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.GameOptions.FiguresMode;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/** CRAM-FIGURES (D46): the figures dial: enum, preference migration, stars per mode, Gameplay tab layout. */
@Tag("slow")
class FiguresModeTest extends BaseTest {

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

    @AfterEach
    void resetOptions() {
        GameOptions.reset();
    }

    @Test
    void theDialDefaultsToWordsAndStarsAndKeepsTheBooleanView() {
        assertEquals(FiguresMode.WORDS_STARS, GameOptions.DEFAULT_FIGURES_MODE);
        assertEquals(FiguresMode.WORDS_STARS, GameOptions.figuresMode());
        assertEquals(FiguresMode.WORDS_STARS, FiguresMode.parse(null));
        assertEquals(FiguresMode.WORDS_STARS, FiguresMode.parse("nonsense"));
        assertEquals(FiguresMode.WORDS, FiguresMode.parse(" words "));
        assertEquals("figures_mode_words_stars", FiguresMode.WORDS_STARS.labelKey());
        GameOptions.setFiguresMode(FiguresMode.WORDS);
        assertFalse(GameOptions.showFigures());
        assertFalse(GameOptions.showStars());
        GameOptions.setFiguresMode(FiguresMode.WORDS_STARS);
        assertFalse(GameOptions.showFigures());
        assertTrue(GameOptions.showStars());
        GameOptions.setFiguresMode(FiguresMode.FIGURES);
        assertTrue(GameOptions.showFigures());
        assertFalse(GameOptions.showStars(), "CRAM-POLISH: figures show the number, not the stars");
        GameOptions.setShowFigures(true);
        assertEquals(FiguresMode.FIGURES, GameOptions.figuresMode());
        GameOptions.setShowFigures(false);
        assertEquals(FiguresMode.WORDS_STARS, GameOptions.figuresMode());
    }

    @Test
    void theOldOnOffPreferenceMigrates() {
        PreferencesManager prefs = application.preferences;
        prefs.prefs.remove(PreferencesManager.GAME_FIGURES_MODE_PREF);
        prefs.prefs.remove(PreferencesManager.GAME_SHOW_FIGURES_PREF);
        assertEquals(FiguresMode.WORDS_STARS, prefs.getFiguresMode(), "unset");
        prefs.prefs.putString(PreferencesManager.GAME_SHOW_FIGURES_PREF, PreferencesManager.DISABLED);
        assertEquals(FiguresMode.WORDS_STARS, prefs.getFiguresMode(), "old off");
        prefs.prefs.putString(PreferencesManager.GAME_SHOW_FIGURES_PREF, PreferencesManager.ENABLED);
        assertEquals(FiguresMode.FIGURES, prefs.getFiguresMode(), "old on");
        prefs.updateFiguresMode(FiguresMode.WORDS);
        assertEquals(FiguresMode.WORDS, prefs.getFiguresMode(), "the new key wins");
        assertEquals(FiguresMode.WORDS, GameOptions.figuresMode());
        GameOptions.reset();
        GameOptions.load(prefs);
        assertEquals(FiguresMode.WORDS, GameOptions.figuresMode(), "loaded");
        prefs.prefs.remove(PreferencesManager.GAME_FIGURES_MODE_PREF);
        prefs.prefs.remove(PreferencesManager.GAME_SHOW_FIGURES_PREF);
    }

    @Test
    void eachModeDrawsTheStarsOrNot() {
        PerceptionStars.Rating rating = PerceptionStars.exact(3.0f);
        GameOptions.setFiguresMode(FiguresMode.WORDS);
        assertEquals(0f, new StarRating(rating).getPrefWidth(), "words only: no stars, no room");
        assertEquals(rating, new StarRating(rating).rating(), "the spread is untouched");
        GameOptions.setFiguresMode(FiguresMode.WORDS_STARS);
        assertTrue(new StarRating(rating).getPrefWidth() > 0f, "words and stars");
        GameOptions.setFiguresMode(FiguresMode.FIGURES);
        assertEquals(0f, new StarRating(rating).getPrefWidth(), "figures: the number, no stars");
        com.badlogic.gdx.scenes.scene2d.ui.Table verdict = com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard
                .verdict("good", rating, "3.0", false);
        Set<String> texts = new HashSet<>();
        check(verdict, "figures verdict", texts);
        assertTrue(texts.stream().anyMatch(t -> t.contains("3.0") && t.contains("good")), "word and figure: " + texts);
        GameOptions.setFiguresMode(FiguresMode.WORDS_STARS);
        texts.clear();
        check(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict("good", rating, "3.0", false),
                "stars verdict", texts);
        assertTrue(texts.stream().noneMatch(t -> t.contains("3.0")), "the figure shows only in figures mode");
    }

    @Test
    void theGameplayTabHasTheThreeWayDial() {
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
                String where = w + "x" + h;
                Set<String> texts = new HashSet<>();
                check(settings.stage().getRoot(), where, texts);
                for (String key : new String[] { "settings_show_figures", "figures_mode_words",
                        "figures_mode_words_stars", "figures_mode_figures" }) {
                    assertTrue(texts.contains(LanguageModLoader.getValue(key)), where + ": " + key);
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
