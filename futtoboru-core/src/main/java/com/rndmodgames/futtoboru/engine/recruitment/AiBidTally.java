package com.rndmodgames.futtoboru.engine.recruitment;

import java.util.Map;
import java.util.TreeMap;

/**
 * FIX-AIBUY: an off-by-default counter of where AI bids ({@link AiOffers}) are stopped, for review dumps. Not game
 * state, never saved; a no-op unless a review switches it on.
 */
public final class AiBidTally {

    private static boolean on;
    private static final Map<String, Integer> COUNTS = new TreeMap<>();

    private AiBidTally() {
    }

    /** switches counting on (clearing the counts) or off */
    public static synchronized void enable(boolean enabled) {
        on = enabled;
        COUNTS.clear();
    }

    static synchronized void hit(String gate) {
        if (on) {
            COUNTS.merge(gate, 1, Integer::sum);
        }
    }

    /** ENG65C-01: true while a review counts (so a costlier split of a gate is asked only then) */
    static synchronized boolean on() {
        return on;
    }

    /** @return a copy of the counts so far, by gate name */
    public static synchronized Map<String, Integer> counts() {
        return new TreeMap<>(COUNTS);
    }
}
