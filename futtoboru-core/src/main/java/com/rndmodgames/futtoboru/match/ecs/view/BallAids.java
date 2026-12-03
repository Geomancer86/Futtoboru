package com.rndmodgames.futtoboru.match.ecs.view;

/**
 * FUT-03 D-06: the state behind the followable ball (view only, never read by the simulation, StateHash untouched):
 * a short trail of where the ball was, the squash of a bounce, and the dotted drop line from a flying ball to its
 * shadow. Fed one ball position per frame by {@link ShadowPass}; pure Java, tested headless. Numbers are
 * {@code placeholder} (D30).
 */
public final class BallAids {

    /** Trail points kept. */
    public static final int TRAIL = 6;
    /** Seconds between two trail points. */
    static final double TRAIL_STEP_S = 0.04;
    /** The trail forgets a point older than this, seconds. */
    static final double TRAIL_LIFE_S = 0.3;
    /** A jump bigger than this between two frames (m) is a restart or a replay seek: the trail starts again. */
    static final double TELEPORT_M = 12;
    /** The ball counts as airborne above this height (m) and as down below {@link #DOWN_M}. */
    static final double AIR_M = 0.35;
    static final double DOWN_M = 0.12;
    /** A squash lasts this long (s), at its widest {@link #SQUASH_MAX}. */
    static final double SQUASH_S = 0.14;
    static final double SQUASH_MAX = 0.4;
    /** The drop line shows above this height (m). */
    public static final double DROP_LINE_M = 0.6;

    private final double[] tx = new double[TRAIL];
    private final double[] ty = new double[TRAIL];
    private final double[] tz = new double[TRAIL];
    private final double[] tt = new double[TRAIL];
    private int head;
    private int size;
    private double lastX = Double.NaN;
    private double lastY;
    private double lastSample = Double.NEGATIVE_INFINITY;
    private boolean airborne;
    private double squashAt = Double.NEGATIVE_INFINITY;
    private double now = Double.NEGATIVE_INFINITY;

    /** Feeds this frame's ball position (m) at view time {@code seconds}. */
    public void update(double seconds, double x, double y, double z) {
        if (seconds < now || !Double.isNaN(lastX) && Math.hypot(x - lastX, y - lastY) > TELEPORT_M) {
            reset();
        }
        now = seconds;
        lastX = x;
        lastY = y;
        if (z > AIR_M) {
            airborne = true;
        } else if (z < DOWN_M && airborne) {
            airborne = false;
            squashAt = seconds;
        }
        while (size > 0 && seconds - tt[(head - size + TRAIL) % TRAIL] > TRAIL_LIFE_S) {
            size--;
        }
        if (seconds - lastSample >= TRAIL_STEP_S) {
            lastSample = seconds;
            tx[head] = x;
            ty[head] = y;
            tz[head] = z;
            tt[head] = seconds;
            head = (head + 1) % TRAIL;
            size = Math.min(TRAIL, size + 1);
        }
    }

    /** Forgets the trail and any squash. */
    public void reset() {
        head = 0;
        size = 0;
        lastX = Double.NaN;
        lastSample = Double.NEGATIVE_INFINITY;
        airborne = false;
        squashAt = Double.NEGATIVE_INFINITY;
        now = Double.NEGATIVE_INFINITY;
    }

    /** Trail points now held, oldest first by {@link #trailX}. */
    public int trailSize() {
        return size;
    }

    private int slot(int i) {
        return (head - size + i + TRAIL * 2) % TRAIL;
    }

    public double trailX(int i) {
        return tx[slot(i)];
    }

    public double trailY(int i) {
        return ty[slot(i)];
    }

    public double trailZ(int i) {
        return tz[slot(i)];
    }

    /** Opacity of trail point {@code i}: the newest the strongest, 0 to 1. */
    public double trailAlpha(int i) {
        return size <= 1 ? 0 : (i + 1.0) / (size + 1);
    }

    /** How flat the ball is squashed now, 0 (round) to {@link #SQUASH_MAX}. */
    public double squash() {
        double age = now - squashAt;
        return age < 0 || age >= SQUASH_S ? 0 : SQUASH_MAX * (1 - age / SQUASH_S);
    }

    /** Whether the drop line shows for a ball at height {@code z} (m). */
    public static boolean dropLine(double z) {
        return z > DROP_LINE_M;
    }

    /** The drawn ball's diameter factor with the Large ball option. */
    public static final double LARGE_FACTOR = 1.6;
}
