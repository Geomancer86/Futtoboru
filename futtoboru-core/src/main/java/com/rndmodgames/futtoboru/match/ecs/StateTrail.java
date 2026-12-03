package com.rndmodgames.futtoboru.match.ecs;

import java.util.Arrays;

/**
 * A-02 (FUT-03): the {@link StateHash} of the world at kick-off and after every simulated minute, so two runs that end
 * on different hashes can say where they parted ("first bad minute N") instead of only that they did. Entry 0 is the
 * kick-off state, entry {@code m} the state after minute {@code m} ({@code m * 60 * tickHz} ticks). Reading the hash
 * changes no simulated bit.
 */
public final class StateTrail {

    private final int tickHz;
    private long[] hashes = new long[96];
    private int size;

    public StateTrail(int tickHz) {
        if (tickHz <= 0) {
            throw new IllegalArgumentException("tickHz " + tickHz);
        }
        this.tickHz = tickHz;
    }

    /** Appends the hash of the next minute boundary. */
    public void add(long hash) {
        if (size == hashes.length) {
            hashes = Arrays.copyOf(hashes, size * 2);
        }
        hashes[size++] = hash;
    }

    /** The clock the trail was recorded at. */
    public int tickHz() {
        return tickHz;
    }

    /** Number of checkpoints (kick-off included): minutes played + 1. */
    public int size() {
        return size;
    }

    /** The hash after {@code minute} minutes (0: kick-off). */
    public long at(int minute) {
        if (minute < 0 || minute >= size) {
            throw new IndexOutOfBoundsException("minute " + minute + " of " + size);
        }
        return hashes[minute];
    }

    /**
     * The first minute whose checkpoint differs between the two trails (a missing checkpoint differs), or -1 when
     * they are the same. Trails at different clocks differ at minute 0.
     */
    public static int firstDivergence(StateTrail a, StateTrail b) {
        if (a.tickHz != b.tickHz) {
            return 0;
        }
        int n = Math.min(a.size, b.size);
        for (int m = 0; m < n; m++) {
            if (a.hashes[m] != b.hashes[m]) {
                return m;
            }
        }
        return a.size == b.size ? -1 : n;
    }

    /** One line naming the first bad minute of {@code actual} against {@code expected}; null when they agree. */
    public static String report(StateTrail expected, StateTrail actual) {
        int m = firstDivergence(expected, actual);
        if (m < 0) {
            return null;
        }
        if (expected.tickHz != actual.tickHz) {
            return "first bad minute 0: clock " + actual.tickHz + " Hz, expected " + expected.tickHz + " Hz";
        }
        return "first bad minute " + m + ": " + (m < actual.size ? Long.toHexString(actual.hashes[m]) : "missing")
                + ", expected " + (m < expected.size ? Long.toHexString(expected.hashes[m]) : "missing")
                + " (last good minute " + (m - 1) + ")";
    }

    /** Text form: a {@code tickHz=N} line, then one {@code minute hexHash} line per checkpoint. */
    public String encode() {
        StringBuilder sb = new StringBuilder("tickHz=").append(tickHz).append('\n');
        for (int m = 0; m < size; m++) {
            sb.append(m).append(' ').append(Long.toHexString(hashes[m])).append('\n');
        }
        return sb.toString();
    }

    /** Reads {@link #encode()}'s form; blank lines and {@code #} comments are skipped. */
    public static StateTrail decode(String text) {
        StateTrail trail = null;
        for (String raw : text.split("\n")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (trail == null) {
                if (!line.startsWith("tickHz=")) {
                    throw new IllegalArgumentException("trail must start with tickHz=: " + line);
                }
                trail = new StateTrail(Integer.parseInt(line.substring("tickHz=".length())));
                continue;
            }
            String[] parts = line.split("\\s+");
            if (parts.length != 2 || Integer.parseInt(parts[0]) != trail.size) {
                throw new IllegalArgumentException("bad trail line " + trail.size + ": " + line);
            }
            trail.add(Long.parseUnsignedLong(parts[1], 16));
        }
        if (trail == null) {
            throw new IllegalArgumentException("empty trail");
        }
        return trail;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof StateTrail t && firstDivergence(this, t) < 0;
    }

    @Override
    public int hashCode() {
        return 31 * tickHz + Arrays.hashCode(Arrays.copyOf(hashes, size));
    }

    @Override
    public String toString() {
        return "StateTrail[" + tickHz + " Hz, " + (size - 1) + " min]";
    }
}
