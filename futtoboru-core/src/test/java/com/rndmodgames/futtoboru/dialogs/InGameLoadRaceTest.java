package com.rndmodgames.futtoboru.dialogs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.LoadResult;

/**
 * PT1-13b: a save loaded from inside a game. While the worker reads and parses the file, the old game's screen keeps
 * drawing (here: its render path, the database's clubs and the old game's clubs read on every poll). It must never
 * meet a database being rebuilt: the rebuild happens only on the polling (render) thread, after the worker is done.
 */
@Tag("slow")
class InGameLoadRaceTest {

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
    void theOldScreenNeverSeesTheDatabaseHalfBuilt() throws IOException {
        File fresh = unpack("saves/v1_1888-89_new_game.json", "new_game.json");
        File autumn = unpack("saves/v0.6.1_1888-89_autumn.json.gz", "autumn.json");
        LoadResult first = SaveLoadSystem.loadGame(fresh); // the game being played when Load game is pressed
        assertTrue(first.isLoaded());
        SaveGame old = first.getGame();
        String renderThread = Thread.currentThread().getName();

        ExecutorService worker = Executors.newSingleThreadExecutor();
        SaveLoading<SaveLoadSystem.PendingLoad> loading = new SaveLoading<>(worker);
        AtomicReference<LoadResult> loaded = new AtomicReference<>();
        AtomicReference<Throwable> failed = new AtomicReference<>();
        int frames = 0;
        try {
            assertTrue(LoadGameDialog.loadOffThread(loading, autumn, 0, loaded::set, failed::set));
            long deadline = System.currentTimeMillis() + 60_000;
            while (loading.loading()) {
                drawOldScreen(old, renderThread); // a frame of the old game's screen
                frames++;
                loading.poll();
                assertTrue(System.currentTimeMillis() < deadline, "the load finished");
            }
        } finally {
            worker.shutdownNow();
        }
        assertNull(failed.get(), String.valueOf(failed.get()));
        assertNotNull(loaded.get());
        assertTrue(loaded.get().isLoaded(), String.valueOf(loaded.get().getStatus()));
        assertTrue(frames > 1, "the old screen was drawn while the worker read the file: " + frames + " frames");
        assertEquals(renderThread, DatabaseLoader.builtOnThread(), "the database was rebuilt on the render thread");
        assertFalse(DatabaseLoader.isRebuilding());
    }

    /** What a screen's draw reads: never while the database is being rebuilt, and never rebuilt off this thread. */
    private static void drawOldScreen(SaveGame old, String renderThread) {
        assertFalse(DatabaseLoader.isRebuilding(), "a frame met the database half built");
        assertEquals(renderThread, DatabaseLoader.builtOnThread(), "the database was rebuilt off the render thread");
        int n = 0;
        for (Club c : DatabaseLoader.getInstance().getClubs()) {
            n += c.getName() != null ? 1 : 0;
        }
        for (Club c : old.getAllClubs()) {
            n += c.getPlayers().size();
        }
        assertTrue(n > 0);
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
