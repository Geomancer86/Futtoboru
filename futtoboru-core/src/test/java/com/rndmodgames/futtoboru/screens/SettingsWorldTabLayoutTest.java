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
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Difficulty;
import com.rndmodgames.futtoboru.system.newgame.DifficultyOptions;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/** CRAM-MATCH-UI (D46): the Settings Match tab builds headless at 1280x720 and 2560x1440 and fits. */
@Tag("slow")
class SettingsWorldTabLayoutTest extends BaseTest {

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
    void theWorldTabFitsFrontEndAndInGame() {
        SaveGame before = application.getCurrentGame();
        try {
            application.setCurrentGame(null);
            checkTab("settings_world_none", false);
            SaveGame game = new SaveGame();
            game.setGameStartDate(LocalDateTime.of(1888, 4, 1, 0, 0));
            WorldOptions.record(game, seasonOf(1890), "ecs");
            game.setSeed(42L); // NG-WORLD: a typed seed shows as typed
            WorldOptions.recordSeed(game, true);
            application.setCurrentGame(game);
            checkTab("settings_world_intro", true);
        } finally {
            application.setCurrentGame(before);
        }
    }

    /** DIFF-01: the difficulty mirror: level, rows in words, "Make it easier" (enabled above Easy), fits both sizes */
    @Test
    void theWorldTabMirrorsTheDifficultyAndOffersMakeItEasier() {
        SaveGame before = application.getCurrentGame();
        try {
            SaveGame game = new SaveGame();
            game.setGameStartDate(LocalDateTime.of(1888, 4, 1, 0, 0));
            WorldOptions.record(game, seasonOf(1888), "ecs");
            DifficultyOptions.record(game, Difficulty.HARD, null);
            application.setCurrentGame(game);
            for (float[] size : SIZES) {
                UiScale.setSetting(size[0]);
                UiScale.setSystemScale(size[1]);
                int w = (int) size[2];
                int h = (int) size[3];
                graphics.set(w, h);
                SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
                try {
                    settings.resize(w, h);
                    settings.showTabNow(settings.tabIndex(SettingsScreen.TAB_WORLD));
                    settings.resize(w, h);
                    settings.render(1 / 60f);
                    Set<String> texts = new HashSet<>();
                    check(settings.stage().getRoot(), w + "x" + h, texts);
                    assertTrue(texts.contains(LanguageModLoader.getValue("difficulty")), "the Difficulty row");
                    assertTrue(texts.stream().anyMatch(t -> t.startsWith(LanguageModLoader.getValue("difficulty_hard"))
                            && t.contains(LanguageModLoader.getValue("difficulty_hard_sub"))), "Hard, with its subtitle");
                    assertTrue(texts.stream().anyMatch(t -> t.endsWith("(" + LanguageModLoader.getValue(
                            "difficulty_label_burden") + ")")), "a row labelled Game burden");
                    Actor ease = settings.stage().getRoot().findActor("difficulty-easier");
                    assertTrue(ease instanceof com.kotcrab.vis.ui.widget.VisTextButton, "Make it easier");
                    assertFalse(((com.kotcrab.vis.ui.widget.VisTextButton) ease).isDisabled(), "Hard can be lowered");
                } finally {
                    settings.dispose();
                }
            }
            // at Easy nothing is lower: the button is off
            DifficultyOptions.lowerTo(game, Difficulty.EASY);
            graphics.set(1280, 720);
            SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
            try {
                settings.resize(1280, 720);
                settings.showTabNow(settings.tabIndex(SettingsScreen.TAB_WORLD));
                settings.resize(1280, 720);
                settings.render(1 / 60f);
                Actor ease = settings.stage().getRoot().findActor("difficulty-easier");
                assertTrue(((com.kotcrab.vis.ui.widget.VisTextButton) ease).isDisabled(), "Easy cannot go lower");
            } finally {
                settings.dispose();
            }
        } finally {
            application.setCurrentGame(before);
        }
    }

    /** DIFF-03: a Custom career's rows in Settings: the summary, an Easier button per row that only eases, both sizes */
    @Test
    void theWorldTabOffersEasierPerCustomRowAndNeverBelowTheEasiestValue() {
        SaveGame before = application.getCurrentGame();
        try {
            SaveGame game = new SaveGame();
            game.setGameStartDate(LocalDateTime.of(1888, 4, 1, 0, 0));
            WorldOptions.record(game, seasonOf(1888), "ecs");
            java.util.Map<String, Double> picks = new java.util.TreeMap<>();
            DifficultyOptions.pick(picks, "learn.rate", 2); // x0.8
            DifficultyOptions.pick(picks, "desk.slips", 0); // at its easiest already
            DifficultyOptions.record(game, Difficulty.CUSTOM, picks);
            application.setCurrentGame(game);
            for (float[] size : SIZES) {
                UiScale.setSetting(size[0]);
                UiScale.setSystemScale(size[1]);
                int w = (int) size[2];
                int h = (int) size[3];
                graphics.set(w, h);
                SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
                try {
                    settings.resize(w, h);
                    settings.showTabNow(settings.tabIndex(SettingsScreen.TAB_WORLD));
                    settings.resize(w, h);
                    settings.render(1 / 60f);
                    check(settings.stage().getRoot(), w + "x" + h, new HashSet<>());
                    Label sum = settings.stage().getRoot().findActor("difficulty-summary");
                    assertEquals("Custom: easier than Normal in 1 ways and harder in 1.", sum.getText().toString());
                    com.kotcrab.vis.ui.widget.VisTextButton rate = settings.stage().getRoot()
                            .findActor("difficulty-row-easier-learn.rate");
                    com.kotcrab.vis.ui.widget.VisTextButton slips = settings.stage().getRoot()
                            .findActor("difficulty-row-easier-desk.slips");
                    assertFalse(rate.isDisabled(), "a hard row can be eased");
                    assertTrue(slips.isDisabled(), "a row at its Easy value cannot go lower");
                } finally {
                    settings.dispose();
                }
            }
            assertTrue(DifficultyOptions.easeRow(game, "learn.rate"));
            assertFalse(DifficultyOptions.easeRow(game, "desk.slips"));
            assertTrue(DifficultyOptions.madeEasier(game));
        } finally {
            application.setCurrentGame(before);
        }
    }

    /** W-12: a Living History career shows its three options as read-only rows in words; Historical shows none */
    @Test
    void theWorldTabShowsTheLivingHistoryOptionsReadOnly() {
        SaveGame before = application.getCurrentGame();
        try {
            for (com.rndmodgames.futtoboru.system.newgame.WorldMode mode : new com.rndmodgames.futtoboru.system.newgame.WorldMode[] {
                    com.rndmodgames.futtoboru.system.newgame.WorldMode.LIVING_HISTORY,
                    com.rndmodgames.futtoboru.system.newgame.WorldMode.HISTORICAL }) {
                SaveGame game = new SaveGame();
                game.setGameStartDate(LocalDateTime.of(1888, 4, 1, 0, 0));
                WorldOptions.record(game, seasonOf(1888), "ecs");
                WorldOptions.recordWorldMode(game, mode);
                application.setCurrentGame(game);
                boolean living = mode == com.rndmodgames.futtoboru.system.newgame.WorldMode.LIVING_HISTORY;
                for (float[] size : SIZES) {
                    UiScale.setSetting(size[0]);
                    UiScale.setSystemScale(size[1]);
                    int w = (int) size[2];
                    int h = (int) size[3];
                    graphics.set(w, h);
                    SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
                    try {
                        settings.resize(w, h);
                        settings.showTabNow(settings.tabIndex(SettingsScreen.TAB_WORLD));
                        settings.resize(w, h);
                        settings.render(1 / 60f);
                        Set<String> texts = new HashSet<>();
                        check(settings.stage().getRoot(), w + "x" + h, texts);
                        for (String key : new String[] { "settings_lh_speed", "settings_lh_margins",
                                "settings_lh_leeway" }) {
                            assertEquals(living, texts.contains(LanguageModLoader.getValue(key)), key);
                        }
                        if (living) {
                            assertTrue(texts.stream().anyMatch(t -> t.startsWith("A motion forms after 3 months")), texts.toString());
                            assertTrue(texts.stream().anyMatch(t -> t.contains("up to 8 seasons before")), texts.toString());
                            // read only: the tab has no model rows for them and no input beside the labels
                            Actor tab = settings.stage().getRoot();
                            assertFalse(hasInput(tab), "the World tab has no inputs");
                        }
                    } finally {
                        settings.dispose();
                    }
                }
            }
        } finally {
            application.setCurrentGame(before);
        }
    }

    private static boolean hasInput(Actor actor) {
        if (!actor.isVisible()) {
            return false;
        }
        if (actor instanceof com.kotcrab.vis.ui.widget.VisTextField
                || actor instanceof com.kotcrab.vis.ui.widget.VisCheckBox
                || actor instanceof com.kotcrab.vis.ui.widget.VisSelectBox
                || actor instanceof com.kotcrab.vis.ui.widget.VisSlider) {
            return true;
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                if (hasInput(child)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Season seasonOf(int year) {
        Season season = new Season();
        season.setStartDate(LocalDateTime.of(year, 4, 1, 0, 0));
        return season;
    }

    private void checkTab(String expectedKey, boolean rows) {
        for (float[] size : SIZES) {
            UiScale.setSetting(size[0]);
            UiScale.setSystemScale(size[1]);
            int w = (int) size[2];
            int h = (int) size[3];
            graphics.set(w, h);
            SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
            try {
                settings.resize(w, h);
                int tab = settings.tabIndex(SettingsScreen.TAB_WORLD);
                assertTrue(tab >= 0, "a World tab");
                settings.showTabNow(tab);
                settings.resize(w, h);
                settings.render(1 / 60f);
                String where = w + "x" + h;
                Set<String> texts = new HashSet<>();
                check(settings.stage().getRoot(), where, texts);
                assertTrue(texts.contains(LanguageModLoader.getValue(expectedKey)), where + ": " + expectedKey);
                if (rows) {
                    for (String key : new String[] { "newcareer_sum_season", "match_engine", "settings_world_seed" }) {
                        assertTrue(texts.contains(LanguageModLoader.getValue(key)), where + ": row " + key);
                    }
                    assertTrue(texts.contains("1890-91"), where + ": the start season");
                    assertTrue(texts.contains(LanguageModLoader.format("settings_world_seed_typed", "42")),
                            where + ": the typed seed");
                    assertTrue(texts.contains(LanguageModLoader.getValue("match_engine_new")), where + ": engine");
                    // LD-02: no league detail in the save reads as the historical world
                    assertTrue(texts.contains(LanguageModLoader.getValue("league_detail_label")), where + ": detail row");
                    assertTrue(texts.contains(LanguageModLoader.getValue("league_detail_preset_tiers")),
                            where + ": Historical world");
                    assertTrue(texts.contains(LanguageModLoader.format("settings_world_set", "1 April 1888"))
                            || texts.stream().anyMatch(t -> t.startsWith("Set when the career began")),
                            where + ": set-when line");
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
