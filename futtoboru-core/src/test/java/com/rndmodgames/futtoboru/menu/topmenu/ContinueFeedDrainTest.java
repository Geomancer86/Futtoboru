package com.rndmodgames.futtoboru.menu.topmenu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.ContinueProgress;
import com.rndmodgames.futtoboru.engine.ContinueProgress.Entry;
import com.rndmodgames.futtoboru.engine.ContinueProgress.Kind;

/** CT-02: the feed's pace (readable, never behind for long) and the skip to the end; the words of its lines. */
class ContinueFeedDrainTest {

    private static ContinueProgress runWith(int results) {
        ContinueProgress p = new ContinueProgress();
        p.beginRun(1);
        p.dayStarted(LocalDate.of(1888, 9, 8));
        p.fixturesPlanned("First Division", results);
        for (int i = 0; i < results; i++) {
            p.fixtureDone("First Division", "H" + i, "A" + i, 1, 0);
        }
        return p;
    }

    @Test
    void theFeedIsReleasedAtAReadablePaceNotAllAtOnce() {
        ContinueProgress p = runWith(6); // 8 entries posted: day, planned, 6 results
        ContinueFeedDrain d = new ContinueFeedDrain(0);
        List<Entry> first = d.drain(p.snapshot(), 0.25f); // 7/s * 0.25 s * catch-up, a few only
        assertTrue(first.size() >= 1 && first.size() < 8, "a few entries, not the lot: " + first.size());
        assertEquals(first.size(), d.shown().size());
        assertTrue(d.behind(p.snapshot()));
        assertTrue(d.drain(p.snapshot(), 0f).isEmpty(), "no time passed, nothing more is due");
    }

    @Test
    void newestIsOnTopAndOrderIsKept() {
        ContinueProgress p = runWith(3);
        ContinueFeedDrain d = new ContinueFeedDrain(0);
        while (d.behind(p.snapshot())) {
            d.drain(p.snapshot(), 0.2f);
        }
        List<Entry> shown = d.shown();
        assertEquals(5, shown.size());
        assertEquals(Kind.RESULT, shown.get(0).kind(), "the latest result is on top");
        assertEquals("H2", shown.get(0).home());
        assertEquals(Kind.DAY, shown.get(shown.size() - 1).kind(), "the day line is the oldest");
    }

    @Test
    void theBacklogDrainsFasterThanTheBaseRate() {
        ContinueProgress p = runWith(100);
        ContinueFeedDrain d = new ContinueFeedDrain(0);
        int released = d.drain(p.snapshot(), 1f).size();
        assertTrue(released > (int) ContinueFeedDrain.BASE_RATE, "catch-up: " + released);
    }

    @Test
    void whenTheRunEndsEverythingIsShownAtOnce() {
        ContinueProgress p = runWith(50);
        ContinueFeedDrain d = new ContinueFeedDrain(0);
        d.drain(p.snapshot(), 0.1f);
        assertTrue(d.behind(p.snapshot()));
        p.endRun();
        List<Entry> rest = d.drain(p.snapshot(), 0f);
        assertFalse(d.behind(p.snapshot()), "skipped to the end");
        assertTrue(rest.size() > 40);
        assertEquals(52, d.shown().size());
        assertEquals(50, d.shown().stream().filter(e -> e.kind() == Kind.RESULT).count());
    }

    @Test
    void aNewRunStartsAfterTheOldOnesPosts() {
        ContinueProgress p = runWith(4);
        ContinueFeedDrain old = new ContinueFeedDrain(0);
        p.endRun();
        old.drain(p.snapshot(), 0f);
        p.beginRun(1);
        p.dayStarted(LocalDate.of(1888, 9, 9));
        ContinueFeedDrain d = new ContinueFeedDrain(0);
        assertEquals(1, d.drain(p.snapshot(), 1f).size(), "only this run's day line");
    }

    @Test
    void theLinesNameWhatHappened() {
        ContinueProgress p = new ContinueProgress();
        p.beginRun(1);
        p.dayStarted(LocalDate.of(1888, 9, 8));
        p.fixturesPlanned("First Division", 11);
        p.fixtureDone("First Division", "Everton", "Preston", 2, 1);
        p.event(Kind.INJURY, 2, "");
        p.event(Kind.MESSAGES, 3, "");
        p.event(Kind.TRANSFER, 1, "Jack Gordon (Preston)");
        List<Entry> feed = p.snapshot().feed();
        assertTrue(ContinueFeedLines.of(feed.get(1)).contains("11") && ContinueFeedLines.of(feed.get(1)).contains("First Division"));
        String result = ContinueFeedLines.of(feed.get(2));
        assertTrue(result.contains("Everton 2-1 Preston") && result.contains("First Division"), result);
        assertTrue(ContinueFeedLines.of(feed.get(3)).contains("2"));
        assertTrue(ContinueFeedLines.of(feed.get(4)).contains("3"));
        assertTrue(ContinueFeedLines.of(feed.get(5)).contains("Jack Gordon (Preston)"));
        for (Entry e : feed) {
            assertFalse(ContinueFeedLines.of(e).matches("[a-z][a-z0-9]*(_[a-z0-9]+)+"), "raw key");
        }
        assertTrue(ContinueFeedLines.target(null).length() > 0);
    }
}
