package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.Arrays;

/**
 * ANIM-07: the view-only knock-back of a man shouldered in a charge. It shifts his drawn position along the charge
 * and eases back to the simulated spot: the offset is zero when it starts and when it ends (no teleport), and
 * the simulation is never touched. State per man (by creation index); no allocation per frame once the arrays
 * have grown.
 */
public final class KnockBack {

    private double[] start = new double[32];
    private double[] dx = new double[32];
    private double[] dy = new double[32];
    private double[] amp = new double[32];
    private double[] span = new double[32];

    public KnockBack() {
        Arrays.fill(start, Double.NaN);
    }

    /**
     * Starts a knock on man {@code key}: pushed along ({@code nx}, {@code ny}) (need not be a unit vector) by an
     * amount and for a time that grow with the charge {@code strength} (0..1). Ignored while a knock still runs.
     */
    public void start(int key, double nx, double ny, double strength, double now) {
        if (key < 0 || active(key, now)) {
            return;
        }
        grow(key);
        double len = Math.sqrt(nx * nx + ny * ny);
        if (len < 1e-9) {
            return;
        }
        start[key] = now;
        dx[key] = nx / len;
        dy[key] = ny / len;
        amp[key] = ChargeImpact.knockMetres(strength);
        span[key] = ChargeImpact.seconds(strength);
    }

    /** Whether a knock on {@code key} is running at view time {@code now}. */
    public boolean active(int key, double now) {
        return key >= 0 && key < start.length && !Double.isNaN(start[key]) && now >= start[key]
                && now - start[key] < span[key];
    }

    /** The shape of a knock at fraction {@code u} of its span: 0 at both ends, 1 at its peak (a third in). */
    public static double shape(double u) {
        if (u <= 0 || u >= 1) {
            return 0;
        }
        double r = 1 - u;
        return 6.75 * u * r * r;
    }

    private double factor(int key, double now) {
        return active(key, now) ? amp[key] * shape((now - start[key]) / span[key]) : 0;
    }

    /** World x offset (m) of man {@code key} at {@code now}; 0 when none runs. */
    public double offsetX(int key, double now) {
        return factor(key, now) * (key >= 0 && key < dx.length ? dx[key] : 0);
    }

    /** World y offset (m) of man {@code key} at {@code now}; 0 when none runs. */
    public double offsetY(int key, double now) {
        return factor(key, now) * (key >= 0 && key < dy.length ? dy[key] : 0);
    }

    /** Number of men a knock could be running on (keys below this). */
    public int size() {
        return start.length;
    }

    private void grow(int key) {
        if (key >= start.length) {
            int n = Math.max(key + 1, start.length * 2);
            int old = start.length;
            start = Arrays.copyOf(start, n);
            Arrays.fill(start, old, n, Double.NaN);
            dx = Arrays.copyOf(dx, n);
            dy = Arrays.copyOf(dy, n);
            amp = Arrays.copyOf(amp, n);
            span = Arrays.copyOf(span, n);
        }
    }
}
