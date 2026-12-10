package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;

/** CT-01: the Continue progress sink: counters, the estimate, the feed, posts from many threads. */
class ContinueProgressTest {

    @Test
    void theEstimateIsDaysDoneOverTheTargetPlusTheShareOfTheDayInProgress() {
        ContinueProgress p = new ContinueProgress();
        p.beginRun(4);
        assertEquals(0.0, p.snapshot().estimate(), 1e-9);
        p.dayStarted(LocalDate.of(1888, 9, 8));
        p.fixturesPlanned("First Division", 4);
        p.fixtureDone("First Division", "A", "B", 1, 0);
        p.fixtureDone("First Division", "C", "D", 2, 2);
        ContinueProgress.Snapshot s = p.snapshot();
        assertEquals(4, s.planned());
        assertEquals(2, s.done());
        assertEquals(0.5, s.fixturesFraction(), 1e-9);
        assertEquals(0.125, s.estimate(), 1e-9, "(0 days + half a day) over 4");
        assertEquals("First Division", s.competition());
        assertEquals(4, s.competitionPlanned());
        assertEquals(2, s.competitionDone());
        p.dayEnded();
        assertEquals(0.25, p.snapshot().daysFraction(), 1e-9);
        p.endRun();
        assertFalse(p.snapshot().running());
    }

    @Test
    void aRunWithNoKnownTargetHasNoEstimate() {
        ContinueProgress p = new ContinueProgress();
        p.beginRun(0);
        p.dayStarted(LocalDate.of(1888, 9, 8));
        assertEquals(-1.0, p.snapshot().estimate(), 1e-9);
        assertEquals(-1.0, p.snapshot().daysFraction(), 1e-9);
    }

    @Test
    void theFeedKeepsOrderAndDrainsAfterASequenceNumber() {
        ContinueProgress p = new ContinueProgress();
        p.beginRun(1);
        p.dayStarted(LocalDate.of(1888, 9, 8));
        p.fixturesPlanned("Cup", 1);
        long mark = p.snapshot().seq();
        p.fixtureDone("Cup", "A", "B", 3, 1);
        p.event(ContinueProgress.Kind.MESSAGES, 2, "");
        p.event(ContinueProgress.Kind.INJURY, 0, "nobody"); // nothing happened: nothing posted
        List<ContinueProgress.Entry> news = p.snapshot().since(mark);
        assertEquals(2, news.size());
        assertEquals(ContinueProgress.Kind.RESULT, news.get(0).kind());
        assertEquals(3, news.get(0).homeGoals());
        assertEquals(ContinueProgress.Kind.MESSAGES, news.get(1).kind());
        assertEquals(2, news.get(1).count());
    }

    @Test
    void theFeedIsBoundedButTheCountersAreNot() {
        ContinueProgress p = new ContinueProgress();
        p.beginRun(1);
        p.dayStarted(LocalDate.of(1888, 9, 8));
        int n = ContinueProgress.FEED_CAP + 50;
        p.fixturesPlanned("L", n);
        for (int i = 0; i < n; i++) {
            p.fixtureDone("L", "H", "A", 0, 0);
        }
        ContinueProgress.Snapshot s = p.snapshot();
        assertEquals(ContinueProgress.FEED_CAP, s.feed().size());
        assertEquals(n, s.done());
    }

    @Test
    void noneIgnoresEveryPost() {
        ContinueProgress none = ContinueProgress.NONE;
        none.beginRun(3);
        none.dayStarted(LocalDate.of(1888, 9, 8));
        none.fixturesPlanned("L", 2);
        none.fixtureDone("L", "H", "A", 1, 1);
        none.dayEnded();
        ContinueProgress.Snapshot s = none.snapshot();
        assertEquals(0, s.seq());
        assertEquals(0, s.done());
        assertEquals(0, s.daysDone());
    }

    @Test
    void postsFromManyThreadsAreAllCounted() throws Exception {
        ContinueProgress p = new ContinueProgress();
        p.beginRun(1);
        p.dayStarted(LocalDate.of(1888, 9, 8));
        p.fixturesPlanned("L", 400);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int t = 0; t < 8; t++) {
                futures.add(pool.submit(() -> {
                    for (int i = 0; i < 50; i++) {
                        p.fixtureDone("L", "H", "A", 1, 0);
                        p.snapshot(); // the render thread reads meanwhile
                    }
                }));
            }
            for (Future<?> f : futures) {
                f.get();
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(400, p.snapshot().done());
        assertEquals(1.0, p.snapshot().fixturesFraction(), 1e-9);
    }
}
