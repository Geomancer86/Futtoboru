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
            LoadResult result = SaveLoadSystem.loadGame(f);
            long ms = (System.nanoTime() - start) / 1_000_000L;
            assertTrue(result.isLoaded(), f + ": " + result.getStatus());
            report.append(' ').append(f.getName()).append(" (").append(f.length() / 1024).append(" KB) ")
                    .append(ms).append(" ms;");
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
