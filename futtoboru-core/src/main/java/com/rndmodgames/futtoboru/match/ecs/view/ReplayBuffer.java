package com.rndmodgames.futtoboru.match.ecs.view;

/**
 * View-side ring buffer of drawn poses for the goal replay (E-21j, D24): the position of every drawn entity (ball,
 * bodies, officials, in {@link InterpolationPass} order) at each of the last {@code capacity} simulation ticks.
 * Pre-allocated on the first record and never grown, so memory is bounded; it only copies {@link ViewTransform}s, it
 * never reads or writes simulation state.
 */
public final class ReplayBuffer {

    /** About 20 s at 30 Hz. */
    public static final int DEFAULT_TICKS = 20 * 30;

    private final int capacity;
    private final long[] ticks;
    private float[] data;
    private int entities;
    private long written;

    public ReplayBuffer(int capacity) {
        if (capacity < 2) {
            throw new IllegalArgumentException("capacity " + capacity);
        }
        this.capacity = capacity;
        this.ticks = new long[capacity];
    }

    /** Stores the current (last captured) position of every entity as one more frame. */
    public void record(InterpolationPass interpolation, long tick) {
        if (data == null) {
            if (interpolation.size() == 0) {
                return;
            }
            entities = interpolation.size();
            data = new float[capacity * entities * 3];
        }
        int slot = (int) (written % capacity);
        int base = slot * entities * 3;
        int n = Math.min(entities, interpolation.size());
        for (int i = 0; i < n; i++) {
            ViewTransform t = interpolation.get(i);
            data[base + i * 3] = (float) t.currX();
            data[base + i * 3 + 1] = (float) t.currY();
            data[base + i * 3 + 2] = (float) t.currZ();
        }
        ticks[slot] = tick;
        written++;
    }

    /** Frames held (at most the capacity). */
    public int size() {
        return (int) Math.min(written, capacity);
    }

    public int capacity() {
        return capacity;
    }

    /** Entities per frame. */
    public int entities() {
        return entities;
    }

    /** Simulation tick of frame {@code k} (0 = oldest held). */
    public long tickAt(int k) {
        return ticks[slotOf(k)];
    }

    /** Component {@code axis} (0 x, 1 y, 2 z) of entity {@code e} at frame position {@code k}, blended between frames. */
    public float sample(double k, int e, int axis) {
        int k0 = (int) Math.floor(k);
        int last = size() - 1;
        if (k0 >= last) {
            return at(last, e, axis);
        }
        if (k0 < 0) {
            return at(0, e, axis);
        }
        float a = at(k0, e, axis);
        float b = at(k0 + 1, e, axis);
        return (float) (a + (b - a) * (k - k0));
    }

    public float at(int k, int e, int axis) {
        return data[slotOf(k) * entities * 3 + e * 3 + axis];
    }

    private int slotOf(int k) {
        if (k < 0 || k >= size()) {
            throw new IndexOutOfBoundsException(k + " of " + size());
        }
        return (int) ((written - size() + k) % capacity);
    }

    /** Replaces this buffer's frames with a chronological copy of {@code other} (same capacity; arrays allocated once). */
    public void copyFrom(ReplayBuffer other) {
        copyLast(other, Integer.MAX_VALUE);
    }

    /**
     * MD-02d: replaces this buffer's frames with a chronological copy of the last {@code frames} frames of
     * {@code other} (all it holds when it holds fewer); same capacity.
     */
    public void copyLast(ReplayBuffer other, int frames) {
        if (other.capacity != capacity) {
            throw new IllegalArgumentException("capacity differs");
        }
        if (other.data == null) {
            written = 0;
            return;
        }
        if (data == null || entities != other.entities) {
            data = new float[capacity * other.entities * 3];
            entities = other.entities;
        }
        int n = Math.max(0, Math.min(frames, other.size()));
        int skip = other.size() - n;
        int stride = entities * 3;
        for (int k = 0; k < n; k++) {
            int s = other.slotOf(skip + k);
            System.arraycopy(other.data, s * stride, data, k * stride, stride);
            ticks[k] = other.ticks[s];
        }
        written = n;
    }
}
