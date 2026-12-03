package com.rndmodgames.futtoboru.match.ecs.voice;

import com.rndmodgames.futtoboru.match.ecs.StateHash;

/**
 * The crowd's noise over the ground (B-19, MATCH_VOICES section 2; a port of DarkBlade {@code fields/SignalField}): a
 * coarse float grid over the pitch and a margin of stand, {@link #deposit} into the nearest cell, and {@link #step}:
 * one diffusion and decay step in a fixed cell order. Float, no Random, no allocation after construction. The noise
 * at a point ({@link #at}) is its cell plus a share of the field's mean (the ground's general din). Hashed by its owner
 * ({@code CrowdComponent}).
 */
public final class NoiseField {

    private final int cols, rows;
    private final double x0, y0, cell;
    private final float[] v;
    private final float[] scratch;
    private final float keep;
    private final float diffusion;
    private final double meanGain;
    private float mean;

    /**
     * @param halfLength half the pitch's length, m
     * @param halfWidth  half its width, m
     * @param p          cell size, margin, decay, diffusion, mean gain; {@code tickSeconds} the clock
     */
    public NoiseField(double halfLength, double halfWidth, VoiceParams p, double tickSeconds) {
        cell = p.noiseCellM;
        x0 = -halfLength - p.noiseMarginM;
        y0 = -halfWidth - p.noiseMarginM;
        cols = Math.max(1, (int) Math.ceil(2 * (halfLength + p.noiseMarginM) / cell));
        rows = Math.max(1, (int) Math.ceil(2 * (halfWidth + p.noiseMarginM) / cell));
        v = new float[cols * rows];
        scratch = new float[cols * rows];
        keep = (float) StrictMath.exp(-p.noiseStepTicks * tickSeconds / p.noiseTauS);
        diffusion = (float) p.noiseDiffusion;
        meanGain = p.noiseMeanGain;
    }

    public int cols() {
        return cols;
    }

    public int rows() {
        return rows;
    }

    /** The cell of a ground point (clamped to the grid). */
    public int cellOf(double x, double y) {
        int c = (int) ((x - x0) / cell);
        int r = (int) ((y - y0) / cell);
        c = c < 0 ? 0 : c >= cols ? cols - 1 : c;
        r = r < 0 ? 0 : r >= rows ? rows - 1 : r;
        return r * cols + c;
    }

    /** Adds {@code amount} of noise at cell {@code k}. */
    public void deposit(int k, double amount) {
        v[k] += (float) amount;
    }

    /** One diffusion (toward the mean of the four neighbours) and decay step, cells in row order. */
    public void step() {
        float[] v = this.v;
        float[] out = scratch;
        float d = diffusion;
        float kp = keep;
        float sum = 0;
        for (int r = 0; r < rows; r++) {
            boolean edgeRow = r == 0 || r == rows - 1;
            for (int c = 0; c < cols; c++) {
                int k = r * cols + c;
                float here = v[k];
                float next;
                if (!edgeRow && c > 0 && c < cols - 1) {
                    // PERF-1: an inner cell has all four neighbours, summed in the edge path's order (from 0)
                    float n = 0;
                    n += v[k - 1];
                    n += v[k + 1];
                    n += v[k - cols];
                    n += v[k + cols];
                    next = here + d * (n - 4 * here);
                } else {
                    float n = 0;
                    int m = 0;
                    if (c > 0) {
                        n += v[k - 1];
                        m++;
                    }
                    if (c < cols - 1) {
                        n += v[k + 1];
                        m++;
                    }
                    if (r > 0) {
                        n += v[k - cols];
                        m++;
                    }
                    if (r < rows - 1) {
                        n += v[k + cols];
                        m++;
                    }
                    next = m == 0 ? here : here + d * (n - m * here);
                }
                next *= kp;
                float s = next < 0 ? 0 : next;
                out[k] = s;
                sum += s;
            }
        }
        System.arraycopy(out, 0, v, 0, v.length);
        mean = sum / v.length;
    }

    /** The noise at a ground point: its cell plus the field's mean times the mean gain. */
    public double at(double x, double y) {
        return v[cellOf(x, y)] + meanGain * mean;
    }

    /** The value of cell {@code k} (tests, debug). */
    public float cell(int k) {
        return v[k];
    }

    /** The field's mean at the last step. */
    public double mean() {
        return mean;
    }

    public void hashInto(StateHash h) {
        h.mix("noise.mean", (double) mean);
        for (int k = 0; k < v.length; k++) {
            h.mix("noise.v", (double) v[k]);
        }
    }
}
