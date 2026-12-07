package com.rndmodgames.futtoboru.match.ecs.view;

/**
 * SND-04a (docs/design/MATCH_SOUND.md §1): the sound cue queue between {@link SoundCuePass} (which reads the tick's
 * ball, action and contact state) and the match screen's player (SND-05), the shape of {@link VfxEvents}. A fixed ring
 * of {@link #CAPACITY} slots: nothing is allocated after construction, and when more cues arrive than it holds the
 * oldest are dropped. Each cue carries its tick, a strength 0..1, a stereo pan, the drawn pitch spot, flags and its
 * own variant seed (mixed from the match's view seed, never the simulation's randomness). Pure data: no audio here.
 */
public final class SoundCues {

    /** Cues held between two drains. */
    public static final int CAPACITY = 64;
    /** Flag: the cue is more than {@link SoundCuePass#FAR_M} from the camera centre (the player lowers it). */
    public static final int FAR = 1;
    /** Flag: the ground is wet (a duller, lower bounce layer). */
    public static final int WET = 2;

    private static final SoundCue[] KINDS = SoundCue.values();

    private final byte[] kind = new byte[CAPACITY];
    private final long[] tick = new long[CAPACITY];
    private final float[] strength = new float[CAPACITY];
    private final float[] pan = new float[CAPACITY];
    private final float[] x = new float[CAPACITY];
    private final float[] y = new float[CAPACITY];
    private final byte[] flags = new byte[CAPACITY];
    private final long[] seed = new long[CAPACITY];
    private int head;
    private int size;
    private long pushed;

    /**
     * Queues one cue.
     *
     * @param strength 0..1 (clamped)
     * @param pan      -1 (left) .. 1 (right) (clamped)
     */
    public void push(SoundCue cue, long tick, double strength, double pan, double px, double py, int flags, long seed) {
        int slot = (head + size) % CAPACITY;
        if (size == CAPACITY) {
            head = (head + 1) % CAPACITY;
        } else {
            size++;
        }
        kind[slot] = (byte) cue.ordinal();
        this.tick[slot] = tick;
        this.strength[slot] = (float) clamp(strength, 0, 1);
        this.pan[slot] = (float) clamp(pan, -1, 1);
        x[slot] = (float) px;
        y[slot] = (float) py;
        this.flags[slot] = (byte) flags;
        this.seed[slot] = seed;
        pushed++;
    }

    /** Cues waiting. */
    public int size() {
        return size;
    }

    /** Cues queued since the start (tests, counters). */
    public long pushed() {
        return pushed;
    }

    /** Empties the ring (the player calls it after draining). */
    public void clear() {
        head = 0;
        size = 0;
    }

    private int slot(int i) {
        if (i < 0 || i >= size) {
            throw new IndexOutOfBoundsException(i);
        }
        return (head + i) % CAPACITY;
    }

    /** The {@code i}-th waiting cue, oldest first. */
    public SoundCue cue(int i) {
        return KINDS[kind[slot(i)]];
    }

    public long tick(int i) {
        return tick[slot(i)];
    }

    public double strength(int i) {
        return strength[slot(i)];
    }

    public double pan(int i) {
        return pan[slot(i)];
    }

    public double x(int i) {
        return x[slot(i)];
    }

    public double y(int i) {
        return y[slot(i)];
    }

    public boolean far(int i) {
        return (flags[slot(i)] & FAR) != 0;
    }

    public boolean wet(int i) {
        return (flags[slot(i)] & WET) != 0;
    }

    /** The cue's own seed (variant and pitch picks; the same match always picks the same). */
    public long seed(int i) {
        return seed[slot(i)];
    }

    /** Which of {@code variants} sound files this cue plays, from its seed. */
    public int variant(int i, int variants) {
        if (variants <= 1) {
            return 0;
        }
        return (int) Long.remainderUnsigned(seed(i), variants);
    }

    /** Waiting cues of one kind (tests). */
    public int count(SoundCue cue) {
        int n = 0;
        for (int i = 0; i < size; i++) {
            if (cue(i) == cue) {
                n++;
            }
        }
        return n;
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
