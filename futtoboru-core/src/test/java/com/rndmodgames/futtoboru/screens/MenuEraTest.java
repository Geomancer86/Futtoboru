package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveSummary;
import com.rndmodgames.localization.LanguageModLoader;

/** MENU-ERA (D31): the main menu's picture and caption follow the Continue save's era, else the newest start. */
@Tag("slow")
class MenuEraTest extends SaveScreenHarness {

    @TempDir
    Path folder;

    private static SaveSummary save(String season, LocalDateTime date) {
        return new SaveSummary(new File("x.json"), 1, "x", "m", "c", date, date, LoadResult.Status.OK, null, null,
                null, null, null, season);
    }

    @Test
    void aLaterSaveGetsTheLaterLookAndNoSaveGetsTheNewest() {
        MenuEra.Look early = MenuEra.looks().get(0);
        MenuEra.Look newest = MenuEra.newest();
        assertNotEquals(early, newest, "two eras in the data");
        assertEquals(newest, MenuEra.forSave(save(newest.from().getYear() + "-66", null)));
        assertEquals(early, MenuEra.forSave(save(early.from().getYear() + "-89", null)));
        assertEquals(newest, MenuEra.forSave(save(null, newest.from().plusDays(40).atStartOfDay())));
        assertEquals(newest, MenuEra.forSave(null));
        assertEquals(newest, MenuEra.forNewestStart(null));
        assertEquals(newest, MenuEra.forNewestStart(newest.from().plusDays(200).atStartOfDay()));
        assertEquals(early, MenuEra.forDate(early.from().plusDays(1)));
    }

    @Test
    void aCorruptHeaderFallsBackWithoutACrash() {
        MenuEra.Look newest = MenuEra.newest();
        assertEquals(newest, MenuEra.forSave(save("??", null)));
        assertEquals(newest, MenuEra.forSave(save("", null)));
        assertEquals(newest, MenuEra.forSave(save("19x5-66", null)));
        assertNotNull(MenuEra.parse("{not json").get(0).ground());
        assertNotNull(MenuEra.parse("").get(0).caption());
        assertEquals(LocalDate.MIN, MenuEra.parse("{\"looks\":[]}").get(0).from());
    }

    @Test
    void everyLookHasItsPictureAndCaption() {
        for (MenuEra.Look look : MenuEra.looks()) {
            assertNotNull(getClass().getResource("/art/grounds/" + look.ground() + ".png"), look.ground());
            assertNotEquals(look.caption(), LanguageModLoader.getValue(look.caption()), look.caption());
        }
    }

    @Test
    void theMenuShowsTheCaptionOfTheSavesEraAtTwoSizes() throws IOException {
        String text;
        try (InputStream raw = getClass().getClassLoader().getResourceAsStream(SAVE)) {
            assertNotNull(raw, SAVE);
            try (InputStream in = new GZIPInputStream(raw)) {
                text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        SaveLoadSystem.setGameFolder(folder.toFile());
        try {
            List<String> findings = new ArrayList<>();
            for (MenuEra.Look look : MenuEra.looks()) {
                File f = SaveLoadSystem.saveFileFor("era");
                SaveLoadSystem.writeSaveFile(f, text.replaceFirst("(\"season\"\\s*:\\s*\")[^\"]*(\")",
                        "$1" + look.from().getYear() + "-90$2"));
                assertEquals(look.from().getYear() + "-90", SaveLoadSystem.listSaves().get(0).getSeason());
                for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                    MenuScreen menu = new MenuScreen(application);
                    try {
                        menu.show();
                        menu.resize(size[0], size[1]);
                        menu.render(1 / 60f);
                        menu.render(1 / 60f);
                        java.lang.reflect.Field field = MenuScreen.class.getDeclaredField("stage");
                        field.setAccessible(true);
                        Stage stage = (Stage) field.get(menu);
                        String all = text(stage.getRoot());
                        assertTrue(all.contains(LanguageModLoader.getValue(look.caption())),
                                look.caption() + " shown: " + all);
                        for (MenuEra.Look other : MenuEra.looks()) {
                            if (!other.caption().equals(look.caption())) {
                                assertTrue(!all.contains(LanguageModLoader.getValue(other.caption())), all);
                            }
                        }
                        UxWalkerTest.check(stage, size[0] + "x" + size[1] + " menu " + look.ground(), findings);
                    } finally {
                        menu.dispose();
                    }
                }
                f.delete();
            }
            findings.removeIf(x -> !x.contains("content wider than its cell"));
            assertTrue(findings.isEmpty(), String.join("\n", findings));
        } catch (ReflectiveOperationException e) {
            throw new IOException(e);
        } finally {
            SaveLoadSystem.setGameFolder(null);
        }
    }
}
