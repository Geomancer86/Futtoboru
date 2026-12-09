package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.rndmodgames.futtoboru.engine.regen.RegenArchives;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RG-11, headless: with an archive in the mod folder, the World step of New Career lists it as an opt-in box that fits
 * 1280x720 and 960x540, feeds the choices and greys while regens are off; without archives there is no box.
 */
class NewCareerArchiveRowsLayoutTest extends ScreenHarness {

    @TempDir
    Path mods;

    private static void layout(NewCareerScreen screen, int w, int h) {
        screen.stage().getViewport().update(w, h, true);
        screen.stage().getRoot().setSize(w, h);
        for (Actor a : screen.stage().getRoot().getChildren()) {
            if (a instanceof Layout l) {
                l.invalidateHierarchy();
                l.validate();
            }
        }
        screen.stage().act(0);
    }

    private static float right(Actor a) {
        return a.localToStageCoordinates(new Vector2(a.getWidth(), 0)).x;
    }

    private void archive(String folder, String title) throws IOException {
        String shape = "{\"speed\":2,\"heading\":-1,\"passing\":1,\"tackling\":-2,\"stamina\":0}";
        String text = "{\"format\":1,\"title\":\"" + title + "\",\"profiles\":[{\"id\":\"one\",\"label\":\"A Man\","
                + "\"era\":1880,\"country\":\"england\",\"peakR\":0.7,\"shape\":" + shape + "}]}";
        Path dir = Files.createDirectories(mods.resolve(folder));
        Files.write(dir.resolve(RegenArchives.FILE), text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void theArchiveBoxesFitAndFeedTheChoices() throws IOException {
        File before = GameData.getModsFolder();
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            screen.buildStepNow(NewCareerScreen.WORLD, false);
            assertNull(screen.stage().getRoot().findActor("regen-archives-hint"), "no archives installed: no rows");

            archive("old.lancs", "Old Lancashire, the footballers of the cotton towns before the League");
            GameData.setModsFolder(mods.toFile());
            for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
                screen.buildStepNow(NewCareerScreen.WORLD, false);
                layout(screen, size[0], size[1]);
                for (String name : new String[] { "regen-archive-old.lancs", "regen-archives-hint" }) {
                    Actor row = screen.stage().getRoot().findActor(name);
                    assertNotNull(row, size[0] + ": " + name);
                    assertTrue(right(row) <= size[0] + 0.5f, size[0] + ": " + name + " ends at " + right(row));
                }
            }
            for (String key : new String[] { "regen_archives", "regen_archive_item", "regen_archives_hint" }) {
                assertFalse(LanguageModLoader.getValue(key).equals(key), "key exists: " + key);
            }
            VisCheckBox box = screen.stage().getRoot().findActor("regen-archive-old.lancs");
            assertTrue(box.getText().toString().contains("(1 men)") || box.getText().toString().contains("1"),
                    box.getText().toString());
            assertFalse(box.isChecked(), "archives are opt-in");
            assertTrue(screen.choices().regenArchives().isEmpty());
            screen.pickRegenArchive("old.lancs", true);
            assertEquals(List.of("old.lancs"), screen.choices().regenArchives());
            assertTrue(box.isChecked());
            screen.pickRegens(false);
            assertTrue(box.isDisabled(), "greyed while regens are off");
            screen.pickRegens(true);
            assertFalse(box.isDisabled());
            screen.pickRegenArchive("old.lancs", false);
            assertTrue(screen.choices().regenArchives().isEmpty());
        } finally {
            GameData.setModsFolder(before);
            screen.dispose();
        }
    }
}
