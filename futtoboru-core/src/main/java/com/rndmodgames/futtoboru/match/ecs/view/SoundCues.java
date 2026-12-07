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
    /** SND-04b flag: the cue's side is home (goal, near miss: the attacking side; save: the keeper's side). */
    public static final int HOME = 4;
    /** SND-04b flag: the referee blows from the touchline (before 1891, off the pitch). */
    public static final int TOUCHLINE = 8;
    /** SND-04b flag: re-emitted by a replay from the {@link SoundCueRing}, not heard live. */
    public static final int REPLAY = 16;

    private static final SoundCue[] KINDS = SoundCue.values();

    private final int capacity;
    private final byte[] kind;
    private final long[] tick;
    private final float[] strength;
    private final float[] pan;
    private final float[] x;
    private final float[] y;
    private final byte[] flags;
    private final long[] seed;
    /** SND-04b: seconds after the cue's tick the sound starts (the goal whistle, the full-time blasts). */
    private final float[] delay;
    private int head;
    private int size;
    private long pushed;

    /** The live queue: {@link #CAPACITY} slots. */
    public SoundCues() {
        this(CAPACITY);
    }

    /** A ring of {@code capacity} slots (SND-04b: the replay's {@link SoundCueRing} holds more). */
    public SoundCues(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity " + capacity);
        }
        this.capacity = capacity;
        kind = new byte[capacity];
        tick = new long[capacity];
        strength = new float[capacity];
        pan = new float[capacity];
        x = new float[capacity];
        y = new float[capacity];
        flags = new byte[capacity];
        seed = new long[capacity];
        delay = new float[capacity];
    }

    /** Slots in this ring. */
    public int capacity() {
        return capacity;
    }

    /**
     * Queues one cue.
     *
     * @param strength 0..1 (clamped)
     * @param pan      -1 (left) .. 1 (right) (clamped)
     */
    public void push(SoundCue cue, long tick, double strength, double pan, double px, double py, int flags, long seed) {
        push(cue, tick, strength, pan, px, py, flags, seed, 0);
    }

    /**
     * SND-04b: as above, sounding {@code delaySeconds} after the tick.
     */
    public void push(SoundCue cue, long tick, double strength, double pan, double px, double py, int flags, long seed,
            double delaySeconds) {
        int slot = (head + size) % capacity;
        if (size == capacity) {
            head = (head + 1) % capacity;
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
        this.delay[slot] = (float) Math.max(0, delaySeconds);
        pushed++;
    }

    /** SND-04b: queues a copy of {@code src}'s {@code i}-th cue with {@code extraFlags} added. */
    public void copyFrom(SoundCues src, int i, int extraFlags) {
        int s = src.slot(i);
        push(KINDS[src.kind[s]], src.tick[s], src.strength[s], src.pan[s], src.x[s], src.y[s], src.flags[s] | extraFlags,
                src.seed[s], src.delay[s]);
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
        return (head + i) % capacity;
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

    /** SND-04b: the cue's side is home. */
    public boolean home(int i) {
        return (flags[slot(i)] & HOME) != 0;
    }

    /** SND-04b: the whistle comes from the touchline (before 1891). */
    public boolean touchline(int i) {
        return (flags[slot(i)] & TOUCHLINE) != 0;
    }

    /** SND-04b: re-emitted by a replay. */
    public boolean replayed(int i) {
        return (flags[slot(i)] & REPLAY) != 0;
    }

    /** SND-04b: seconds after its tick the cue sounds. */
    public double delay(int i) {
        return delay[slot(i)];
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
