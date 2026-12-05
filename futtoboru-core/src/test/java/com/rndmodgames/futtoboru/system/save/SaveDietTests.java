package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/**
 * SAVE-DIET: a save file is its JSON text gzipped, a fraction of the text's size; a save written before (plain JSON
 * text) still lists and loads. The multi-season budget is {@link SaveSizeProbeTests} (slow tier).
 */
class SaveDietTests {

    @TempDir
    Path folder;

    @BeforeAll
    static void preload() {
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(new Futtoboru(SeasonMemo.SEED), config);
        BaseTest.awaitHeadlessCreate();
    }

    @BeforeEach
    void useTheTestFolder() {
        SaveLoadSystem.setGameFolder(folder.toFile());
    }

    @AfterEach
    void restore() {
        SaveLoadSystem.setGameFolder(null);
    }

    private static String fixtureText() throws Exception {
        try (InputStream in = SaveDietTests.class.getClassLoader().getResourceAsStream(SaveGameTests.FIXTURE)) {
            assertNotNull(in, SaveGameTests.FIXTURE);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void theTextGoesThroughTheFileBytesUnchanged() throws Exception {
        String text = "{\"saveVersion\": 7, \"name\": \"Preston North End £ 1888\"}";
        byte[] bytes = SaveLoadSystem.saveBytes(text);
        assertEquals(0x1f, bytes[0] & 0xff, "gzip magic");
        assertEquals(0x8b, bytes[1] & 0xff, "gzip magic");
        assertEquals(text, SaveLoadSystem.saveText(bytes));
        assertEquals(text, SaveLoadSystem.saveText(text.getBytes(StandardCharsets.UTF_8)), "plain text read as is");
        assertEquals("", SaveLoadSystem.saveText(new byte[0]));
    }

    @Test
    void aSavedGameIsAFractionOfItsTextAndLoadsBack() throws Exception {
        LoadResult r = SaveCodec.decode(fixtureText());
        assertTrue(r.isLoaded(), r.toString());
        SaveGame game = r.getGame();
        File file = SaveLoadSystem.saveGame(game, "Diet");
        String text = SaveLoadSystem.readSaveText(file);
        long textBytes = text.getBytes(StandardCharsets.UTF_8).length;
        assertTrue(file.length() * 5 < textBytes, "the file " + file.length() + " bytes against its text " + textBytes);

        SaveSummary row = SaveLoadSystem.readSummary(file, text);
        assertTrue(row.isLoadable());
        assertEquals("Diet", row.getName());
        LoadResult back = SaveLoadSystem.loadGame(file);
        assertTrue(back.isLoaded(), back.toString());
        assertEquals(game.getGameDate(), back.getGame().getGameDate());
        assertEquals(game.getCurrentClub().getDataId(), back.getGame().getCurrentClub().getDataId());
    }

    @Test
    void anOldPlainJsonSaveStillListsAndLoads() throws Exception {
        String text = fixtureText(); // a v1 save as every version before SAVE-DIET wrote it: plain JSON text
        File old = SaveLoadSystem.saveFileFor("Old plain save");
        Files.createDirectories(old.getParentFile().toPath());
        Files.write(old.toPath(), text.getBytes(StandardCharsets.UTF_8));

        List<SaveSummary> rows = SaveLoadSystem.listSaves();
        assertEquals(1, rows.size());
        assertTrue(rows.get(0).isLoadable(), rows.get(0).toString());
        LoadResult r = SaveLoadSystem.loadGame(old);
        assertTrue(r.isLoaded(), r.toString());
        assertNotNull(r.getGame().getCurrentClub());

        // saved again, it is written in the new form and reads the same
        File again = SaveLoadSystem.saveGame(r.getGame(), "Old plain save");
        assertEquals(old.getCanonicalPath(), again.getCanonicalPath());
        byte[] head = Files.readAllBytes(again.toPath());
        assertEquals(0x1f, head[0] & 0xff, "re-saved gzipped");
        assertTrue(SaveLoadSystem.loadGame(again).isLoaded());
    }
}
