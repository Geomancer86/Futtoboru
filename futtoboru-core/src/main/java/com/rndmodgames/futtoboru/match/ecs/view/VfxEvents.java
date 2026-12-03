// Shape of DarkBlade's VfxEvents queue (fixed ring, drained once per frame), ported under D23/D24.
package com.rndmodgames.futtoboru.match.ecs.view;

/**
 * VFX-01: the view event queue between {@link VfxEventPass} (which reads the tick's ball and action state) and
 * {@link ParticlePass} (which turns each event into a burst). A fixed ring: nothing is allocated after construction;
 * when more events arrive in one frame than it holds the oldest are dropped. Each event carries its own seed, mixed
 * from the match's {@link ViewFrame#vfxSeed()}, its tick and its order in the tick, so a burst looks the same every
 * time that match is watched. Also remembers the last strike of the woodwork for the frame's shudder.
 */
public final class VfxEvents {

    /** Events held between two frames. */
    public static final int CAPACITY = 64;
    /** How long the frame shudders after a strike, view seconds. placeholder (D30) */
    public static final double SHUDDER_S = 0.45;
    /** Peak sideways shake of the struck frame, art pixels. placeholder (D30) */
    public static final double SHUDDER_PX = 1.6;
    private static final double SHUDDER_HZ = 14;

    private final byte[] event = new byte[CAPACITY];
    private final float[] x = new float[CAPACITY];
    private final float[] y = new float[CAPACITY];
    private final float[] z = new float[CAPACITY];
    private final float[] strength = new float[CAPACITY];
    private final float[] dirX = new float[CAPACITY];
    private final float[] dirY = new float[CAPACITY];
    private final long[] seed = new long[CAPACITY];
    private final double[] born = new double[CAPACITY];
    private int head;
    private int size;
    private long pushed;

    private double woodworkAt = Double.NEGATIVE_INFINITY;
    private double woodworkX;

    /**
     * Queues one event.
     *
     * @param strength 0..1, scales the burst
     * @param dx       horizontal direction the burst leans to (need not be normalised; 0,0 = all round)
     * @param born     view seconds the burst starts
     */
    public void push(VfxCatalog.Event e, double px, double py, double pz, double strength, double dx, double dy,
            long seed, double born) {
        int slot = (head + size) % CAPACITY;
        if (size == CAPACITY) {
            head = (head + 1) % CAPACITY;
        } else {
            size++;
        }
        event[slot] = (byte) e.ordinal();
        x[slot] = (float) px;
        y[slot] = (float) py;
        z[slot] = (float) pz;
        this.strength[slot] = (float) Math.max(0, Math.min(1, strength));
        dirX[slot] = (float) dx;
        dirY[slot] = (float) dy;
        this.seed[slot] = seed;
        this.born[slot] = born;
        pushed++;
        if (e == VfxCatalog.Event.WOODWORK) {
            woodworkAt = born;
            woodworkX = px;
        }
    }

    /** Events waiting. */
    public int size() {
        return size;
    }

    /** Events queued since the start (tests). */
    public long pushed() {
        return pushed;
    }

    public void clear() {
        head = 0;
        size = 0;
    }

    // waiting event k (0 = oldest)
    int slot(int k) {
        return (head + k) % CAPACITY;
    }

    VfxCatalog.Event event(int slot) {
        return VfxCatalog.Event.values()[event[slot]];
    }

    float x(int slot) {
        return x[slot];
    }

    float y(int slot) {
        return y[slot];
    }

    float z(int slot) {
        return z[slot];
    }

    float strength(int slot) {
        return strength[slot];
    }

    float dirX(int slot) {
        return dirX[slot];
    }

    float dirY(int slot) {
        return dirY[slot];
    }

    long seed(int slot) {
        return seed[slot];
    }

    double born(int slot) {
        return born[slot];
    }

    /**
     * The sideways shudder of a goal frame standing at {@code postX} (metres along the pitch) at view time
     * {@code now}, in whole art pixels: a short damped shake of the frame at the end of the last strike, 0 elsewhere.
     */
    public int shudder(double postX, double now) {
        double age = now - woodworkAt;
        if (age < 0 || age >= SHUDDER_S || Math.signum(postX) != Math.signum(woodworkX)) {
            return 0;
        }
        return (int) Math.round(Math.sin(age * 2 * Math.PI * SHUDDER_HZ) * SHUDDER_PX * (1 - age / SHUDDER_S));
    }

    /** View seconds of the last woodwork strike (-infinity before one). */
    public double woodworkAt() {
        return woodworkAt;
    }

    /** SplitMix64 step: the seed mixer of every burst (no allocation, same on every machine). */
    public static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /** The seed of event number {@code n} of kind {@code e} in {@code tick} of the match seeded {@code matchSeed}. */
    public static long seedOf(long matchSeed, long tick, VfxCatalog.Event e, int n) {
        return mix(mix(mix(matchSeed) + tick) + e.ordinal() * 0x9E3779B97F4A7C15L + n);
    }
}
