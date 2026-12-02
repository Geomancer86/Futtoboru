package com.rndmodgames.futtoboru.dialogs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** PT1-13b: the save-load busy state (one load at a time, "Loading..." after 150 ms, result back on the poller). */
class SaveLoadingTest {

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final SaveLoading<String> loading = new SaveLoading<>(worker);

    @AfterEach
    void stop() {
        worker.shutdownNow();
    }

    private static void pollUntilDone(SaveLoading<?> l) {
        long deadline = System.currentTimeMillis() + 5_000;
        while (!l.poll()) {
            assertTrue(System.currentTimeMillis() < deadline, "the load finished");
            Thread.onSpinWait();
        }
    }

    @Test
    void aSecondPressWhileLoadingIsRefusedAndTheStateClears() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        AtomicReference<String> got = new AtomicReference<>();
        AtomicReference<String> thenThread = new AtomicReference<>();
        AtomicReference<String> workThread = new AtomicReference<>();
        assertTrue(loading.start(1_000, () -> {
            workThread.set(Thread.currentThread().getName());
            release.await(5, TimeUnit.SECONDS);
            return "game";
        }, r -> {
            got.set(r);
            thenThread.set(Thread.currentThread().getName());
        }, e -> {
            throw new AssertionError(e);
        }));
        assertTrue(loading.loading());
        assertFalse(loading.start(1_010, () -> "twice", r -> got.set(r), e -> { }), "a double press loads once");
        assertFalse(loading.indicatorShown(1_000 + SaveLoading.INDICATOR_AFTER_MS - 1), "a quick load shows nothing");
        assertTrue(loading.indicatorShown(1_000 + SaveLoading.INDICATOR_AFTER_MS), "Loading... after 150 ms");
        assertFalse(loading.poll(), "nothing handed back while the file is read");
        assertNull(got.get());
        release.countDown();
        pollUntilDone(loading);
        assertEquals("game", got.get());
        assertEquals(Thread.currentThread().getName(), thenThread.get(), "the game is built on the polling thread");
        assertFalse(Thread.currentThread().getName().equals(workThread.get()), "the read ran on the worker");
        assertFalse(loading.loading());
        assertFalse(loading.indicatorShown(99_999), "the indicator clears");
        assertFalse(loading.poll(), "handed back once");
        assertTrue(loading.start(5_000, () -> "next", r -> { }, e -> { }), "the next load is accepted");
        pollUntilDone(loading);
    }

    @Test
    void aFailedLoadReachesTheErrorHandlerAndClears() {
        AtomicReference<Throwable> error = new AtomicReference<>();
        assertTrue(loading.start(0, () -> {
            throw new IllegalStateException("bad file");
        }, r -> {
            throw new AssertionError("no game expected");
        }, error::set));
        pollUntilDone(loading);
        assertTrue(error.get() instanceof IllegalStateException, String.valueOf(error.get()));
        assertFalse(loading.loading());
    }
}
