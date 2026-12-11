package com.rndmodgames.futtoboru.menu.topmenu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** PT1-13: the top bar's busy state (presses refused while busy, the indicator after 150 ms, off-thread work). */
class BusyWorkTest {

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final BusyWork busy = new BusyWork(worker);

    @AfterEach
    void stop() {
        worker.shutdownNow();
    }

    @Test
    void aPressWhileBusyIsIgnoredAndTheIndicatorClears() {
        assertFalse(busy.busy());
        assertTrue(busy.begin(1_000));
        assertFalse(busy.begin(1_010), "a second press while busy is refused, never queued");
        assertFalse(busy.begin(5_000));
        assertFalse(busy.indicatorShown(1_000 + BusyWork.INDICATOR_AFTER_MS - 1), "a quick day shows nothing");
        assertTrue(busy.indicatorShown(1_000 + BusyWork.INDICATOR_AFTER_MS), "Working... after 150 ms");
        busy.end();
        assertFalse(busy.busy());
        assertFalse(busy.indicatorShown(10_000), "the indicator clears when the Continue is over");
        assertTrue(busy.begin(10_000), "the next press is accepted");
        assertFalse(busy.indicatorShown(10_100), "the indicator counts from the new press");
    }

    @Test
    void theContinueListenerIgnoresClicksWhileBusy() {
        List<String> started = new ArrayList<>();
        MainGameMenuTable.ContinueClickListener listener = new MainGameMenuTable.ContinueClickListener(busy::busy,
                () -> {
                    if (busy.begin(0)) {
                        started.add("day");
                    }
                });
        listener.clicked(null, 0, 0);
        listener.clicked(null, 0, 0); // a later press while the day is processed
        assertEquals(List.of("day"), started);
        busy.end();
        listener.clicked(null, 0, 0);
        assertEquals(List.of("day", "day"), started);
    }

    @Test
    void offThreadWorkIsHandedBackOnlyByPoll() throws Exception {
        assertTrue(busy.begin(0));
        CountDownLatch release = new CountDownLatch(1);
        AtomicReference<String> workerThread = new AtomicReference<>();
        AtomicReference<String> thenThread = new AtomicReference<>();
        AtomicReference<Integer> result = new AtomicReference<>();
        busy.offThread(() -> {
            workerThread.set(Thread.currentThread().getName());
            release.await(5, TimeUnit.SECONDS);
            return 42;
        }, r -> {
            thenThread.set(Thread.currentThread().getName());
            result.set(r);
        }, e -> {
            throw new AssertionError(e);
        });
        assertTrue(busy.working());
        assertFalse(busy.poll(), "nothing to hand back while the worker runs");
        assertNull(result.get());
        release.countDown();
        long deadline = System.currentTimeMillis() + 5_000;
        while (!busy.poll()) {
            assertTrue(System.currentTimeMillis() < deadline, "the work finished");
            Thread.onSpinWait();
        }
        assertEquals(42, result.get());
        assertEquals(Thread.currentThread().getName(), thenThread.get(), "the continuation runs on the polling thread");
        assertFalse(Thread.currentThread().getName().equals(workerThread.get()), "the work ran on the worker");
        assertFalse(busy.working());
        assertTrue(busy.busy(), "still busy until the Continue ends");
        assertFalse(busy.poll(), "handed back once");
    }

    /** FIX-HOME65-TABLE: a disposed bar stops its worker: a running step is interrupted and no thread lives on */
    @Test
    void shutdownStopsTheWorker() throws Exception {
        assertTrue(busy.begin(0));
        CountDownLatch started = new CountDownLatch(1);
        busy.offThread(() -> {
            started.countDown();
            Thread.sleep(60_000);
            return 1;
        }, r -> {
        }, e -> {
        });
        assertTrue(started.await(5, TimeUnit.SECONDS));
        busy.shutdown();
        assertTrue(worker.awaitTermination(5, TimeUnit.SECONDS), "the worker thread is gone");
        assertFalse(busy.busy());
        assertFalse(busy.working());
    }

    @Test
    void aFailureReachesTheErrorHandler() {
        assertTrue(busy.begin(0));
        AtomicReference<Throwable> error = new AtomicReference<>();
        busy.offThread(() -> {
            throw new IllegalStateException("boom");
        }, r -> {
            throw new AssertionError("no result expected");
        }, error::set);
        long deadline = System.currentTimeMillis() + 5_000;
        while (!busy.poll()) {
            assertTrue(System.currentTimeMillis() < deadline, "the work finished");
            Thread.onSpinWait();
        }
        assertTrue(error.get() instanceof IllegalStateException, String.valueOf(error.get()));
        busy.end();
        assertFalse(busy.working());
        assertFalse(busy.busy());
    }
}
