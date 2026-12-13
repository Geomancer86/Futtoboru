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
 * PT1-13b, LOAD-H1: a save loaded from inside a game. The worker reads, parses, rebuilds the database and builds the
 * game while the render thread keeps drawing the loading view (its step and count each frame), never waiting on the
 * load; the old game's screen is held meanwhile (not drawn), so it never meets a database being rebuilt.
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

        drawOldScreen(old, renderThread); // a frame of the old game's screen, before Load is pressed

        ExecutorService worker = Executors.newSingleThreadExecutor();
        SaveLoading<LoadResult> loading = new SaveLoading<>(worker);
        AtomicReference<LoadResult> loaded = new AtomicReference<>();
        AtomicReference<Throwable> failed = new AtomicReference<>();
        LoadGameDialog.LoadPhase phase = new LoadGameDialog.LoadPhase();
        java.util.Set<String> steps = new java.util.LinkedHashSet<>();
        int frames = 0;
        long longestPoll = 0;
        try {
            assertTrue(LoadGameDialog.loadOffThread(loading, autumn, 0, phase, loaded::set, failed::set));
            long deadline = System.currentTimeMillis() + 60_000;
            while (loading.loading()) {
                // LOAD-H1: a frame of the loading view (the old screen is held: never drawn while the worker builds)
                assertTrue(phase.fraction() >= 0f && phase.fraction() <= 1f);
                steps.add(phase.currentKey());
                phase.progressCount();
                frames++;
                long start = System.nanoTime();
                loading.poll();
                longestPoll = Math.max(longestPoll, (System.nanoTime() - start) / 1_000_000L);
                assertTrue(System.currentTimeMillis() < deadline, "the load finished");
                Thread.yield();
            }
        } finally {
            worker.shutdownNow();
        }
        assertNull(failed.get(), String.valueOf(failed.get()));
        assertNotNull(loaded.get());
        assertTrue(loaded.get().isLoaded(), String.valueOf(loaded.get().getStatus()));
        assertTrue(frames > 1, "the window was drawn while the worker loaded: " + frames + " frames");
        assertTrue(steps.contains(LoadGameDialog.LoadPhase.STEP_READ), steps.toString());
        assertTrue(longestPoll < 250, "a frame waited " + longestPoll + " ms on the load");
        assertFalse(renderThread.equals(DatabaseLoader.builtOnThread()), "the database was rebuilt on the worker");
        assertFalse(DatabaseLoader.isRebuilding());
        drawOldScreen(loaded.get().getGame(), DatabaseLoader.builtOnThread()); // the new game's screen
    }

    /** What a screen's draw reads: never while the database is being rebuilt. */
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
