package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.Arrays;

/**
 * ANIM-08: finds a contested high ball and makes the men under it jump. Headless view logic, fed the ball and the men
 * (copies, read only); nothing here touches the simulation. A ball descending to head height within
 * {@link #LEAD_S} (the jump's apex is its arrival) with men of both sides within {@link #REACH_M} of its drop spot is a
 * duel: every one of them gets {@link PoseCues#contest}. Arrays are reused: no allocation per frame once grown.
 */
public final class AerialDuel {

    /** The ball is "at head height" at this height, m. */
    public static final double HEAD_M = 1.7;
    /** Higher balls than this are not reached yet, m. */
    public static final double MAX_Z = 3.6;
    /** Men within this of the drop spot contest it, m. */
    public static final double REACH_M = 1.5;
    /** A jump starts this long before the arrival: its apex (half its length) meets the ball. */
    public static final double LEAD_S = PoseCues.Cue.JUMP.seconds() / 2;
    /** No new duel within this long of the last one (the same ball), s. */
    public static final double COOLDOWN_S = 1.0;

    private double dropX;
    private double dropY;
    private int n;
    private int[] key = new int[32];
    private int[] team = new int[32];
    private long lastTick = Long.MIN_VALUE;
    private double lastDuel = Double.NEGATIVE_INFINITY;

    /** Whether the tick's state is new (a frame without a tick sees the same one). */
    public boolean newTick(long tick) {
        if (tick == lastTick) {
            return false;
        }
        lastTick = tick;
        return true;
    }

    /** Seconds until a ball at height {@code z} falling at {@code vz} reaches head height; infinite if it does not. */
    public static double arrival(double z, double vz) {
        if (z > MAX_Z || z < 1.0) {
            return Double.POSITIVE_INFINITY;
        }
        if (z <= HEAD_M) {
            return 0;
        }
        return vz < -0.3 ? (z - HEAD_M) / -vz : Double.POSITIVE_INFINITY;
    }

    /**
     * Starts a look at one tick: returns whether the ball is about to meet heads (and then where it drops). Candidates
     * are then {@link #offer}ed and the duel {@link #resolve}d.
     */
    public boolean begin(double bx, double by, double bz, double bvx, double bvy, double bvz, boolean held) {
        n = 0;
        if (held) {
            return false;
        }
        double t = arrival(bz, bvz);
        if (t > LEAD_S) {
            return false;
        }
        dropX = bx + bvx * t;
        dropY = by + bvy * t;
        return true;
    }

    /** Offers an outfield man on his feet; it counts when he stands within {@link #REACH_M} of the drop spot. */
    public void offer(int man, int side, double x, double y) {
        double dx = x - dropX;
        double dy = y - dropY;
        if (dx * dx + dy * dy > REACH_M * REACH_M) {
            return;
        }
        if (n == key.length) {
            key = Arrays.copyOf(key, n * 2);
            team = Arrays.copyOf(team, n * 2);
        }
        key[n] = man;
        team[n] = side;
        n++;
    }

    /** Whether the offered men make a duel: two or more, of both sides. */
    public boolean contested() {
        if (n < 2) {
            return false;
        }
        for (int i = 1; i < n; i++) {
            if (team[i] != team[0]) {
                return true;
            }
        }
        return false;
    }

    /** Makes every contestant jump (once per {@link #COOLDOWN_S}); returns whether a duel started. */
    public boolean resolve(PoseCues cues, double now) {
        if (!contested() || now - lastDuel < COOLDOWN_S) {
            return false;
        }
        lastDuel = now;
        for (int i = 0; i < n; i++) {
            cues.contest(key[i], now);
        }
        return true;
    }
}
