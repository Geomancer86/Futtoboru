package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-SPILL (D31): the three tables whose content was wider than the cell they got (the match result's header card and
 * facts beside the ground's picture, the main menu's "From the archive" block, the tactics sheet's detail card) fit
 * their cells at 960x540, 1280x720 and 2560x1440: UxWalker's "content wider than its cell" finds nothing on them.
 */
@Tag("slow")
class SpillLayoutTest extends SaveScreenHarness {

    private static final int[][] SPILL_SIZES = { { 960, 540 }, { 1280, 720 }, { 2560, 1440 } };
    private static final String SPILL = "content wider than its cell";

    @TempDir
    Path folder;

    @Test
    void theResultAndTacticsTablesFitTheirCells() {
        List<String> findings = new ArrayList<>();
        int opened = 0;
        for (int[] size : SPILL_SIZES) {
            for (ScreenSweepTest.Target target : ScreenSweepTest.targets(game)) {
                if (!target.name().equals("MATCH_RESULT") && !target.name().equals("TACTICS")
                        && !target.name().equals("match result with ticker")) {
                    continue;
                }
                openScreen(size[0], size[1]);
                target.open().accept(screen.menuManager);
                frame();
                opened++;
                UxWalkerTest.check(stage(), size[0] + "x" + size[1] + " " + target.name(), findings);
                UiDialogs.closeOpen();
            }
        }
        assertTrue(opened == 3 * SPILL_SIZES.length, "opened " + opened + " views");
        // the game shell's top bar (MainGameMenuTable) is the shell's own business: it is wider than 960 (reported)
        findings.removeIf(f -> !f.contains(SPILL) || f.contains("MainGameMenuTable"));
        assertTrue(findings.isEmpty(), String.join("\n", findings));
    }

    @Test
    void theMainMenuBlocksFitTheirColumn() throws IOException {
        String text;
        try (InputStream raw = getClass().getClassLoader().getResourceAsStream(SAVE)) {
            assertNotNull(raw, SAVE);
            try (InputStream in = new GZIPInputStream(raw)) {
                text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        SaveLoadSystem.setGameFolder(folder.toFile());
        try {
            File f = SaveLoadSystem.saveFileFor("autumn");
            SaveLoadSystem.writeSaveFile(f, text);
            List<String> findings = new ArrayList<>();
            for (int[] size : SPILL_SIZES) {
                MenuScreen menu = new MenuScreen(application);
                try {
                    menu.show();
                    menu.resize(size[0], size[1]);
                    menu.render(1 / 60f);
                    menu.render(1 / 60f);
                    Stage stage = stageOf(menu);
                    String all = text(stage.getRoot());
                    assertTrue(all.contains(LanguageModLoader.getValue("menu_last_career"))
                            && all.contains(LanguageModLoader.getValue("menu_archive")), "both blocks shown: " + all);
                    UxWalkerTest.check(stage, size[0] + "x" + size[1] + " main menu", findings);
                } finally {
                    menu.dispose();
                }
            }
            findings.removeIf(f2 -> !f2.contains(SPILL));
            assertTrue(findings.isEmpty(), String.join("\n", findings));
        } finally {
            SaveLoadSystem.setGameFolder(null);
        }
    }

    private static Stage stageOf(Object screen) throws IOException {
        try {
            Field f = screen.getClass().getDeclaredField("stage");
            f.setAccessible(true);
            return (Stage) f.get(screen);
        } catch (ReflectiveOperationException e) {
            throw new IOException(e);
        }
    }
}
