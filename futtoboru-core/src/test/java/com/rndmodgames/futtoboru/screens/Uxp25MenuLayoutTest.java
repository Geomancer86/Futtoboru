package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.rndmodgames.futtoboru.engine.club.RoleTitles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.system.save.SaveSummary;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-25, headless: the main menu with and without a save at 1920x1080, 2560x1440, 3840x2160 and 1280x720. With a save
 * the primary is "Continue at Preston, Sat 13 Oct 1888" with the post and the manager under it, and New career, Load
 * game, Settings and Quit are quiet; without one the primary is "Start a career". A line under the title says what the
 * game is. The role is kept in the save's summary; an older save has none, still loads and shows none.
 */
@Tag("slow")
class Uxp25MenuLayoutTest extends SaveScreenHarness {

    private static final int[][] ALL_SIZES = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };

    private static Stage stageOf(MenuScreen menu) throws ReflectiveOperationException {
        java.lang.reflect.Field field = MenuScreen.class.getDeclaredField("stage");
        field.setAccessible(true);
        return (Stage) field.get(menu);
    }

    private static void clearSaves() {
        File[] files = SaveLoadSystem.getSavesFolder().listFiles();
        if (files != null) {
            for (File f : files) {
                f.delete();
            }
        }
    }

    private static String oldSaveText() throws Exception {
        try (InputStream raw = Uxp25MenuLayoutTest.class.getClassLoader().getResourceAsStream(SAVE);
                InputStream in = new GZIPInputStream(raw)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** builds the menu at a size, draws it, and checks nothing is raw, cut off or scrolling sideways; returns its text */
    private String menuAt(int[] size, String where) throws Exception {
        UiScale.setSystemScale(size[0] >= 3840 ? 2f : 1f);
        MenuScreen menu = new MenuScreen(application);
        try {
            menu.show();
            menu.resize(size[0], size[1]);
            menu.render(1 / 60f);
            menu.render(1 / 60f);
            Stage stage = stageOf(menu);
            String all = text(stage.getRoot());
            assertFalse(all.contains("uxp25_") || all.contains("uxp21_"), where + ": a raw key\n" + all);
            Label tagline = stage.getRoot().findActor("menu-tagline");
            assertNotNull(tagline, where + ": the line under the title");
            assertTrue(tagline.getText().length() > 20, where);
            assertTrue(tagline.isVisible(), where);
            for (Actor child : stage.getRoot().getChildren()) {
                if (child instanceof ScrollPane scroll) {
                    assertEquals(0f, scroll.getMaxX(), EPS, where + ": the menu scrolls sideways");
                }
            }
            java.util.List<String> findings = new java.util.ArrayList<>();
            UxWalkerTest.check(stage, where + " menu", findings);
            findings.removeIf(x -> !x.contains("content wider than its cell"));
            assertTrue(findings.isEmpty(), String.join("\n", findings));
            return all;
        } finally {
            menu.dispose();
        }
    }

    @Test
    void withoutASaveThePrimaryStartsACareer() throws Exception {
        clearSaves();
        String start = LanguageModLoader.getValue("uxp21_load_new_career");
        try {
            for (int[] size : ALL_SIZES) {
                String where = size[0] + "x" + size[1];
                String all = menuAt(size, where);
                assertTrue(all.contains("[" + start + "]"), where + ": the primary starts a career\n" + all);
                assertFalse(all.contains("[" + LanguageModLoader.getValue("menu_new_career") + "]"), where);
                assertFalse(all.contains(LanguageModLoader.getValue("menu_continue")), where + ": nothing to continue");
                for (String quiet : new String[] { "menu_load_game", "settings", "menu_quit" }) {
                    assertTrue(all.contains("[" + LanguageModLoader.getValue(quiet) + "]"), where + ": " + quiet);
                }
            }
        } finally {
            UiScale.setSystemScale(1f);
        }
    }

    @Test
    void withASaveThePrimaryContinuesItWithTheRole() throws Exception {
        clearSaves();
        String text = SaveCodec.encode(game, "Autumn", LocalDateTime.now());
        SaveLoadSystem.writeSaveFile(SaveLoadSystem.saveFileFor("Autumn"), text);
        SaveSummary summary = SaveLoadSystem.listSaves().get(0);
        String role = RoleTitles.shown(game, game.getCurrentClub());
        assertNotNull(role);
        assertEquals(role, summary.getRole(), "the save's summary names the post");
        try {
            for (int[] size : ALL_SIZES) {
                String where = size[0] + "x" + size[1];
                String all = menuAt(size, where);
                String line = LanguageModLoader.format("uxp21_continue_club", summary.getClub());
                assertTrue(all.contains(line), where + ": the primary is '" + line + "'\n" + all);
                assertTrue(all.contains(role), where + ": the post under it: " + role + "\n" + all);
                for (String quiet : new String[] { "menu_new_career", "menu_load_game", "settings", "menu_quit" }) {
                    assertTrue(all.contains("[" + LanguageModLoader.getValue(quiet) + "]"), where + ": " + quiet);
                }
                assertFalse(all.contains("[" + LanguageModLoader.getValue("uxp21_load_new_career") + "]"), where);
            }
        } finally {
            UiScale.setSystemScale(1f);
            clearSaves();
        }
    }

    @Test
    void anOlderSaveWithoutARoleStillLoadsAndShowsNone() throws Exception {
        clearSaves();
        String old = oldSaveText();
        File file = SaveLoadSystem.saveFileFor("Older");
        SaveLoadSystem.writeSaveFile(file, old);
        try {
            SaveSummary summary = SaveLoadSystem.listSaves().get(0);
            assertNull(summary.getRole(), "no role in an older save");
            assertTrue(summary.isLoadable());
            LoadResult loaded = SaveLoadSystem.loadGame(file);
            assertTrue(loaded.isLoaded(), loaded.toString());
            SaveGame again = loaded.getGame();
            assertNotNull(again.getCurrentClub());
            String all = menuAt(ALL_SIZES[0], "old save");
            assertTrue(all.contains("Continue"), all);
            assertFalse(all.contains("null"), "no role means no word, never 'null'\n" + all);
            assertEquals(summary.getManager(), com.rndmodgames.futtoboru.dialogs.LoadGameDialog.managerAndRole(summary));
            // saving it again writes the role; the save version does not move
            String rewritten = SaveCodec.encode(again, "Older", LocalDateTime.now());
            assertNotNull(SaveLoadSystem.readSummary(file, rewritten).getRole(), "a new save names the post");
            assertTrue(rewritten.contains("\"saveVersion\":" + SaveCodec.SAVE_VERSION)
                    || rewritten.contains("\"saveVersion\": " + SaveCodec.SAVE_VERSION));
        } finally {
            clearSaves();
        }
    }
}
