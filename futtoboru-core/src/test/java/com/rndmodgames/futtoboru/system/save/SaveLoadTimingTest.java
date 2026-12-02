package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/**
 * PT1-13b: how long the main menu's Continue / Load game takes to read and decode the fixture saves (the part the
 * game now runs off the render thread behind "Loading..."), logged; each must still load.
 */
@Tag("slow")
class SaveLoadTimingTest {

    @TempDir
    static Path folder;

    @BeforeAll
    static void preload() {
        SaveLoadSystem.setGameFolder(folder.toFile());
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(new Futtoboru(1888L), config);
        BaseTest.awaitHeadlessCreate();
    }

    @AfterAll
    static void restore() {
        SaveLoadSystem.setGameFolder(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theFixtureSavesLoadAndTheirTimeIsLogged() throws IOException {
        File autumn = unpack("saves/v0.6.1_1888-89_autumn.json.gz", "autumn.json");
        File fresh = unpack("saves/v1_1888-89_new_game.json", "new_game.json");
        SaveLoadSystem.loadGame(fresh); // warm-up: class loading and the first database build
        StringBuilder report = new StringBuilder("PT1-13b save loads:");
        for (File f : new File[] { fresh, autumn }) {
            long start = System.nanoTime();
            SaveLoadSystem.PendingLoad pending = SaveLoadSystem.readSave(f); // the worker's part
            long read = System.nanoTime();
            DatabaseLoader.rebuild(); // alone, to see its share of the render thread's part
            long rebuilt = System.nanoTime();
            LoadResult result = SaveLoadSystem.finishLoad(pending); // the render thread's part (rebuilds again)
            long done = System.nanoTime();
            assertTrue(result.isLoaded(), f + ": " + result.getStatus());
            report.append(' ').append(f.getName()).append(" (").append(f.length() / 1024).append(" KB): worker ")
                    .append((read - start) / 1_000_000L).append(" ms, render thread ")
                    .append((done - rebuilt) / 1_000_000L).append(" ms of which database rebuild ")
                    .append((rebuilt - read) / 1_000_000L).append(" ms;");
        }
        Log.info(Log.SYSTEM_INIT, "SaveLoadTimingTest", report.toString());
    }

    private File unpack(String resource, String name) throws IOException {
        try (InputStream raw = getClass().getClassLoader().getResourceAsStream(resource)) {
            assertNotNull(raw, resource);
            InputStream in = resource.endsWith(".gz") ? new GZIPInputStream(raw) : raw;
            File out = folder.resolve(name).toFile();
            Files.write(out.toPath(), in.readAllBytes());
            return out;
        }
    }
}
