package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/**
 * FIX-SAVE-HANG-a (D31): a save job runs on the save worker, not the caller's (render) thread, reports its steps for
 * the bar, freezes the world (a waiting day does not go on) until it ends, and a failed write leaves the slot's old
 * file as it was and tells why.
 */
class SaveJobTests {

    @TempDir
    Path folder;

    @Test
    void aSaveRunsOffTheCallingThreadReportsItsStepsAndHoldsTheDayUntilDone() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        List<String> steps = List.of("save_step_gathering", "save_step_clubs", SaveLoadSystem.STEP_COMPRESSING);
        File out = folder.resolve("x.json").toFile();
        SaveJob job = SaveJob.start(SaveLoadSystem.SAVE_TITLE_KEY, steps, j -> {
            j.begin("save_step_gathering");
            j.begin("save_step_clubs");
            release.await(10, TimeUnit.SECONDS);
            j.begin(SaveLoadSystem.STEP_COMPRESSING);
            return out;
        });
        // the caller is back at once: the work waits on the latch on the worker
        assertFalse(job.isDone());
        assertTrue(SaveJob.worldFrozen(), "the world is frozen while the save is written");
        for (int i = 0; i < 200 && job.begunKeys().size() < 2; i++) {
            Thread.sleep(5);
        }
        assertEquals("save_step_clubs", job.currentKey(), "the bar names the step running");
        assertEquals(1f / 3f, job.fraction(), 1e-4f);
        assertNotEquals(Thread.currentThread().getName(), job.threadName());
        assertEquals("futtoboru-save", job.threadName());

        // a day asked for now waits (the engine calls awaitIdle first)
        AtomicBoolean dayRan = new AtomicBoolean();
        Thread day = new Thread(() -> {
            SaveJob.awaitIdle(10_000);
            dayRan.set(true);
        });
        day.start();
        Thread.sleep(150);
        assertFalse(dayRan.get(), "no day advances while the save is written");

        release.countDown();
        assertTrue(job.await(10_000));
        day.join(10_000);
        assertTrue(dayRan.get(), "the day goes on once the file is written");
        assertFalse(SaveJob.worldFrozen());
        assertEquals(steps, job.begunKeys());
        assertEquals(1f, job.fraction());
        assertNull(job.currentKey());
        assertEquals(out, job.file());
        assertNull(job.error());
    }

    @Test
    void aFailedWriteLeavesTheOldSaveAndReportsTheError() throws Exception {
        File file = folder.resolve("slot.json").toFile();
        SaveLoadSystem.writeSaveFile(file, "{\"old\":true}");
        byte[] before = Files.readAllBytes(file.toPath());

        IOException boom = new IOException("disk full");
        assertThrows(IOException.class, () -> SaveLoadSystem.writeSaveFile(file, w -> {
            w.write("{\"half\":");
            throw boom;
        }));
        assertTrue(java.util.Arrays.equals(before, Files.readAllBytes(file.toPath())), "the old save is untouched");
        assertFalse(new File(file.getParentFile(), file.getName() + ".tmp").exists(), "no temp file is left");

        // on the worker: the job ends with the error (the overlay shows a message), the world is free again
        SaveJob job = SaveJob.start(SaveLoadSystem.SAVE_TITLE_KEY, SaveLoadSystem.saveStepKeys(), j -> {
            SaveLoadSystem.writeSaveFile(file, w -> {
                j.begin("save_step_gathering");
                throw new IOException("disk full");
            });
            return file;
        });
        assertTrue(job.await(10_000));
        assertNotNull(job.error());
        assertEquals("disk full", job.error().getMessage());
        assertNull(job.file());
        assertFalse(SaveJob.worldFrozen());
        assertTrue(java.util.Arrays.equals(before, Files.readAllBytes(file.toPath())), "the old save is untouched");
    }
}
