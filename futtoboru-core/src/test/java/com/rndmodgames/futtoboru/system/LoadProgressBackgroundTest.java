package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

/** FIX-SPLASH-ASYNC: a background step never blocks the frame, and the steps still run in order. */
class LoadProgressBackgroundTest {

    @Test
    void aBackgroundStepLetsTheFrameDrawAndTheNextStepWaitsForIt() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        List<String> order = new ArrayList<>();
        LoadProgress p = new LoadProgress()
                .addBackground("read", () -> {
                    try {
                        release.await(5, TimeUnit.SECONDS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    synchronized (order) {
                        order.add("read");
                    }
                })
                .add("build", () -> {
                    synchronized (order) {
                        order.add("build");
                    }
                });
        // the render thread's frame budget returns at once while the read runs (the old code froze here)
        long t0 = System.nanoTime();
        assertFalse(p.runFor(50_000_000L));
        assertFalse(p.runFor(50_000_000L));
        assertTrue(System.nanoTime() - t0 < 2_000_000_000L);
        assertTrue(p.waiting());
        assertEquals(0, p.done());
        assertEquals("read", p.currentKey());
        release.countDown();
        for (int i = 0; i < 500 && !p.finished(); i++) {
            p.runFor(10_000_000L);
            Thread.sleep(5);
        }
        assertTrue(p.finished());
        assertEquals(List.of("read", "build"), order);
    }

    @Test
    void aFailureIsThrownOnTheCallingThreadAndRunAllWaits() {
        LoadProgress ok = new LoadProgress().addBackground("a", () -> { }).add("b", () -> { });
        ok.runAll();
        assertTrue(ok.finished());
        LoadProgress bad = new LoadProgress().addBackground("a", () -> {
            throw new IllegalStateException("broken pack");
        });
        assertThrows(IllegalStateException.class, bad::runAll);
    }
}
