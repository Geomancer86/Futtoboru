package com.rndmodgames.futtoboru.menu.topmenu;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import com.rndmodgames.futtoboru.engine.ContinueProgress.Entry;
import com.rndmodgames.futtoboru.engine.ContinueProgress.Snapshot;

/**
 * CT-02: the pace of the Continue ticker's feed. The simulation posts as fast as it can; this releases the posted
 * entries to the screen at a readable rate (the render thread's own clock, so the simulation never waits for it): a
 * base rate that rises with the backlog so the feed does not fall far behind, and everything at once when the
 * Continue is over (skip to the end). Pure logic over {@link Snapshot}s: no widgets, no clock of its own.
 */
final class ContinueFeedDrain {

    /** Entries released per second at an empty backlog (about one every 0.14 s: readable). */
    static final float BASE_RATE = 7f;
    /** Every this many entries waiting adds one more base rate. */
    static final int CATCH_UP = 12;
    /** Entries kept as shown (the panel draws the newest few). */
    static final int KEEP = 60;

    private long cursor;
    private float credit;
    private final Deque<Entry> shown = new ArrayDeque<>(); // newest first

    /** @param afterSeq entries posted at or before this sequence number are not part of this run */
    ContinueFeedDrain(long afterSeq) {
        this.cursor = afterSeq;
    }

    /**
     * Releases the entries due after {@code delta} seconds.
     *
     * @return the entries newly shown, oldest first (empty when nothing was due)
     */
    List<Entry> drain(Snapshot s, float delta) {
        List<Entry> pending = s.since(cursor);
        if (pending.isEmpty()) {
            credit = 0;
            return List.of();
        }
        int release;
        if (!s.running()) {
            release = pending.size(); // the work is done: skip to the end
            credit = 0;
        } else {
            float rate = BASE_RATE * (1 + pending.size() / (float) CATCH_UP);
            credit += Math.max(0f, delta) * rate;
            release = Math.min(pending.size(), (int) credit);
            credit -= release;
        }
        if (release <= 0) {
            return List.of();
        }
        List<Entry> out = new ArrayList<>(pending.subList(0, release));
        for (Entry e : out) {
            shown.addFirst(e);
            cursor = e.seq();
        }
        while (shown.size() > KEEP) {
            shown.removeLast();
        }
        return out;
    }

    /** What is on show, newest first. */
    List<Entry> shown() {
        return List.copyOf(shown);
    }

    /** True when entries wait for their turn in {@code s}. */
    boolean behind(Snapshot s) {
        return !s.since(cursor).isEmpty();
    }
}
