package com.rndmodgames.futtoboru.tables.match.result;

import java.util.function.Supplier;

/**
 * CMP-01 / PT1-11: when the result screen shows the minute ticker and when the report. Only the build that follows
 * Play match starts a ticker; any later build (another visit, a skip, the final whistle) shows the report. The ticker
 * lives on through a re-parent of the screen (the content scroll pane wraps it after the build), so Skip and Space
 * still find it.
 */
final class TickerFlow {

    private boolean next;
    private MinuteTicker ticker;
    /** MATCH-02: the seconds the next ticker starts from (the change of ends), -1: from kick-off */
    private float resumeAt = -1;

    /** Play match: the next build tells the result minute by minute. */
    void playNext() {
        next = true;
    }

    /**
     * MATCH-02: the word at the interval was given: the next build tells the match again from {@code seconds} (the
     * change of ends), its second half as now played.
     */
    void resume(float seconds) {
        next = true;
        resumeAt = seconds;
    }

    /** SUB-INSTANT-STOP: the referee refused the order at a stop: the ticker stays where it stands */
    void unresume() {
        next = false;
        resumeAt = -1;
    }

    /** @return true when the next build starts a ticker */
    boolean pending() {
        return next;
    }

    /** Another match picked: no ticker running for it (a pending {@link #playNext()} stays). */
    void select() {
        ticker = null;
    }

    /**
     * A build of the screen.
     *
     * @param make the ticker of the match shown, or null when its minutes are unknown
     * @return true when the build shows the ticker, false for the report
     */
    boolean build(Supplier<MinuteTicker> make) {
        if (next) {
            next = false;
            ticker = make.get();
            if (ticker != null && resumeAt >= 0) {
                ticker.resumeFrom(resumeAt);
            }
            resumeAt = -1;
        } else {
            ticker = null; // a fresh visit, a skip or the whistle: the report
        }
        return running();
    }

    /** @return true while the ticker runs */
    boolean running() {
        return ticker != null && !ticker.finished();
    }

    MinuteTicker ticker() {
        return ticker;
    }

    /**
     * One press: the final whistle.
     *
     * @return true when a ticker was running (the screen rebuilds with the report)
     */
    boolean skip() {
        if (!running()) {
            return false;
        }
        ticker.skip();
        ticker = null;
        return true;
    }

    /**
     * A frame.
     *
     * @return true when the ticker just reached full time (the screen rebuilds with the report)
     */
    boolean advance(float delta) {
        if (ticker == null) {
            return false;
        }
        ticker.advance(delta);
        if (ticker.finished()) {
            ticker = null;
            return true;
        }
        return false;
    }
}
