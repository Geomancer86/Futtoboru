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
