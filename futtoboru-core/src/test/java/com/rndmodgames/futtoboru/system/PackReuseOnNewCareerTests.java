package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.File;
import java.nio.file.Files;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/** FIX-NEWCAREER-LOAD: a New Career rebuilds the world from the packs already read; only a changed pack set reads again. */
@Tag("slow") // D111: 8 s, over the 2 s of a per-merge test
class PackReuseOnNewCareerTests {

    @Test
    void secondNewCareerWithTheSamePacksDoesNotReadThemAgain() throws Exception {
        DatabaseLoader.resetDatabaseLoaderInstance();
        DatabaseLoader.getInstance();
        int afterStartup = DatabaseLoader.packReadCount();
        GameData held = DatabaseLoader.getInstance().getGameData();

        DatabaseLoader.loadSteps().runAll(); // New Career 1
        DatabaseLoader.loadSteps().runAll(); // New Career 2

        assertEquals(afterStartup, DatabaseLoader.packReadCount(), "no pack read on New Career");
        assertSame(held, DatabaseLoader.getInstance().getGameData());

        File tmp = Files.createTempDirectory("mods-data").toFile();
        File old = GameData.getModsFolder();
        try {
            GameData.setModsFolder(tmp); // the pack set changed: read once more
            DatabaseLoader.loadSteps().runAll();
            assertEquals(afterStartup + 1, DatabaseLoader.packReadCount());
            DatabaseLoader.loadSteps().runAll();
            assertEquals(afterStartup + 1, DatabaseLoader.packReadCount());
        } finally {
            GameData.setModsFolder(old);
            tmp.delete();
            DatabaseLoader.resetDatabaseLoaderInstance();
        }
    }
}
