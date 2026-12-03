package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.Arrays;

/**
 * ANIM-09: caps blown off by a strong gust, pure view state (the simulation is never read for it and never told). A man
 * who wears a cap ({@link #note}) may lose it when the air over the ground is at least {@link #STRONG_MPS}: every
 * {@link #ROLL_S} of view time each capped man rolls once on a hash of the match's seed, his slot and the roll's number
 * (so the same match with the same wind loses the same caps, whatever the frame rate), and the odds are
 * {@link #LOSS_PER_MILLION} in a million: rare (D30 placeholder). A lost cap stays lost for the rest of the match: the
 * man runs on bare-headed ({@link #bare}, recorded with each replay frame by {@link ReplayBuffer}) and the cap tumbles
 * a few metres downwind and lies where it stops ({@link #tumbleX} ...). Allocation-free per frame.
 */
public final class CapWind {

    /** Wind (m/s over the ground, gust included) from which caps may go. */
    public static final double STRONG_MPS = 5.0;
    /** Seconds of view time between rolls. */
    public static final double ROLL_S = 0.5;
    /** Chance per capped man per roll, in a million. */
    public static final int LOSS_PER_MILLION = 50;
    /** The cap's flight: initial speed over the ground = base + per m/s of wind; slows with {@link #TAU_S}. */
    public static final double FLIGHT_BASE_MPS = 2.0;
    public static final double FLIGHT_PER_WIND = 0.5;
    public static final double TAU_S = 0.8;
    /** Seconds the cap spins and bounces before it lies. */
    public static final double TUMBLE_S = 2.2;
    static final int SLOTS = 32;
    private static final int N = 2 * SLOTS;
    /** At most this many rolls are caught up in one update (after a long pause of the clock). */
    private static final int MAX_CATCH_UP = 4;

    private final boolean[] capped = new boolean[N];
    private final boolean[] lost = new boolean[N];
    private final double[] lostAt = new double[N];
    private final double[] x = new double[N];
    private final double[] y = new double[N];
    private final double[] vx = new double[N];
    private final double[] vy = new double[N];
    private final int[] rgb = new int[N];
    private long bucket = Long.MIN_VALUE;
    private int count;

    private static int index(int team, int slot) {
        return (team & 1) * SLOTS + Math.floorMod(slot, SLOTS);
    }

    /** A man wearing a cap, where he is and how fast he runs (metres, m/s) and the cap's colour; every frame he is drawn. */
    public void note(int team, int slot, double px, double py, double pvx, double pvy, int capRgb) {
        int i = index(team, slot);
        capped[i] = true;
        if (!lost[i]) {
            x[i] = px;
            y[i] = py;
            vx[i] = pvx;
            vy[i] = pvy;
            rgb[i] = capRgb;
        }
    }

    /** Whether this man has lost his cap. */
    public boolean bare(int team, int slot) {
        return lost[index(team, slot)];
    }

    /** Caps lost so far. */
    public int lostCount() {
        return count;
    }

    /**
     * Rolls the new {@link #ROLL_S} periods up to {@code now} (view seconds) in the air {@code (windX, windY)} (NaN is
     * a still day). Call once a frame, live play only.
     */
    public void update(double now, double windX, double windY, long seed) {
        long b = (long) Math.floor(now / ROLL_S);
        if (bucket == Long.MIN_VALUE || b < bucket) {
            bucket = b;
            return;
        }
        double wx = Double.isNaN(windX) ? 0 : windX;
        double wy = Double.isNaN(windY) ? 0 : windY;
        double w = Math.sqrt(wx * wx + wy * wy);
        long from = Math.max(bucket + 1, b - MAX_CATCH_UP + 1);
        bucket = b;
        if (w < STRONG_MPS) {
            return;
        }
        for (long r = from; r <= b; r++) {
            for (int i = 0; i < N; i++) {
                if (capped[i] && !lost[i] && roll(seed, i, r) < LOSS_PER_MILLION) {
                    blow(i, now, wx / w, wy / w, w);
                }
            }
        }
    }

    /** Scripts one loss (the viewer tour and tests): the man's cap goes at {@code now} in the air {@code (windX, windY)}. */
    void blowNow(int team, int slot, double now, double windX, double windY) {
        int i = index(team, slot);
        double w = Math.sqrt(windX * windX + windY * windY);
        if (!lost[i] && w > 0) {
            capped[i] = true;
            blow(i, now, windX / w, windY / w, w);
        }
    }

    private void blow(int i, double now, double dx, double dy, double wind) {
        lost[i] = true;
        lostAt[i] = now;
        double v = FLIGHT_BASE_MPS + FLIGHT_PER_WIND * wind;
        vx[i] = dx * v + vx[i] * 0.3;
        vy[i] = dy * v + vy[i] * 0.3;
        count++;
    }

    static int roll(long seed, int man, long period) {
        long h = ManLook.mix(seed ^ ManLook.mix(man * 31L + period * 0x9E3779B1L));
        return (int) ((h >>> 11) % 1_000_000L);
    }

    // ---- tumbling caps (drawn by ActorPass) ------------------------------------------------------------------------

    /** Number of man indices ({@code team * 32 + slot}) to scan with {@link #isLost}. */
    int indices() {
        return N;
    }

    boolean isLost(int i) {
        return lost[i];
    }

    private double age(int i, double now) {
        return Math.max(0, now - lostAt[i]);
    }

    private double travel(int i, double now) {
        return TAU_S * (1 - Math.exp(-Math.min(age(i, now), TUMBLE_S) / TAU_S));
    }

    /** Where the lost cap of man {@code i} is on the pitch at view time {@code now}, m. */
    double tumbleX(int i, double now) {
        return x[i] + vx[i] * travel(i, now);
    }

    double tumbleY(int i, double now) {
        return y[i] + vy[i] * travel(i, now);
    }

    /** Height of the cap above the ground, m: dropped from head height, bouncing smaller until it lies. */
    double tumbleZ(int i, double now) {
        double t = age(i, now);
        if (t >= TUMBLE_S) {
            return 0;
        }
        return 1.7 * Math.exp(-2.2 * t) * Math.abs(Math.cos(3.5 * t));
    }

    /** Spin of the tumbling cap, degrees (settles when it lies). */
    float tumbleDegrees(int i, double now) {
        return (float) (900 * (1 - Math.exp(-Math.min(age(i, now), TUMBLE_S) / 0.7)) + i * 37);
    }

    int tumbleRgb(int i) {
        return rgb[i] == 0 ? 0x303030 : rgb[i];
    }

    /** Forgets everything (a new match). */
    public void clear() {
        Arrays.fill(capped, false);
        Arrays.fill(lost, false);
        bucket = Long.MIN_VALUE;
        count = 0;
    }
}
