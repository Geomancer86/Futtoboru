package com.rndmodgames.futtoboru.match.ecs.view;

/**
 * FUT-03 C-04: this frame's list of lights for the light map, pure and headless. {@link #STRIDE} floats per light:
 * ground x and y (metres), reach in metres, r, g, b (0..1), intensity (0..1) and flicker (0..1, how far the light
 * wavers). Sources: the lamps of the ground (faded in by {@link #lampFade} as the dusk deepens, the lamplighter),
 * and the live particles of emitters that carry a {@code light} (match_vfx.json schema 2). The list is capped by the
 * {@code cap} knob of the quality level; nothing here touches GL, a seed or the match. The numbers are
 * {@code placeholder} (D30).
 */
public final class ViewLights {

    /** Floats per light: x, y, reach, r, g, b, intensity, flicker. */
    public static final int STRIDE = 8;
    /** Hard size of the list (the ultra {@code cap}). */
    public static final int MAX = 32;
    /** Darkness (0..1, {@link LightGrade#darkness}) below which no lamp is lit. */
    public static final double LAMP_DARKNESS = 0.35;
    /** Darkness span over which the lamps come up (the lamplighter). placeholder */
    public static final double LAMP_RAMP = 0.25;
    /** Gaslight colour. placeholder */
    public static final int GAS_RGB = 0xFFC46A;
    /** Reach of a lamp in metres. placeholder */
    public static final double LAMP_REACH_M = 9;
    /** Share of a lamp's strength its flicker takes away at most. placeholder */
    public static final double LAMP_FLICKER = 0.12;

    private final float[] data = new float[STRIDE * MAX];
    private int size;
    private int cap = MAX;

    /** Empties the list and sets how many lights it may hold (clamped to {@code 0..MAX}). */
    public void begin(int cap) {
        size = 0;
        this.cap = Math.max(0, Math.min(MAX, cap));
    }

    public int size() {
        return size;
    }

    /** Adds a light; false when the list is full or the light would give nothing. */
    public boolean add(double x, double y, double reach, int rgb, double intensity, double flicker) {
        if (size >= cap || intensity <= 0 || reach <= 0) {
            return false;
        }
        int i = size++ * STRIDE;
        data[i] = (float) x;
        data[i + 1] = (float) y;
        data[i + 2] = (float) reach;
        data[i + 3] = ((rgb >> 16) & 0xFF) / 255f;
        data[i + 4] = ((rgb >> 8) & 0xFF) / 255f;
        data[i + 5] = (rgb & 0xFF) / 255f;
        data[i + 6] = (float) Math.min(1, intensity);
        data[i + 7] = (float) Math.min(1, Math.max(0, flicker));
        return true;
    }

    /** Field {@code f} (0 x, 1 y, 2 reach, 3..5 rgb, 6 intensity, 7 flicker) of light {@code i}. */
    public float get(int i, int f) {
        return data[i * STRIDE + f];
    }

    /** How lit the lamps are, 0..1, for a darkness of the moment: none in daylight, full when the dusk is deep. */
    public static double lampFade(double darkness) {
        double t = (darkness - LAMP_DARKNESS) / LAMP_RAMP;
        return t <= 0 ? 0 : Math.min(1, t);
    }

    /**
     * Intensity multiplier of light {@code i} at view time {@code seconds}: a function of time and place only (a sum
     * of two sines whose phase comes from the light's position), 1 for a light that does not flicker.
     */
    public float wave(int i, double seconds) {
        float flicker = data[i * STRIDE + 7];
        if (flicker <= 0) {
            return 1f;
        }
        double phase = data[i * STRIDE] * 1.7 + data[i * STRIDE + 1] * 2.9;
        double w = 0.5 + 0.25 * Math.sin(seconds * 7.3 + phase) + 0.25 * Math.sin(seconds * 17.1 + phase * 1.9);
        return (float) (1 - flicker * w);
    }

    /**
     * Adds the lamps of a ground: {@code count} lamps along the street behind each touchline, evenly spread between
     * the goal lines. Placeholder positions (D30) until the ground data names its lamps.
     *
     * @param halfLength half the pitch length, metres
     * @param halfWidth  half the pitch width, metres
     * @param fade       {@link #lampFade} of the moment; 0 adds nothing
     */
    public void addLamps(double halfLength, double halfWidth, int count, double fade) {
        addLamps(halfLength, halfWidth, count, fade, GAS_RGB, 1);
    }

    /** As above, in the colour and brightness of the era's street lamps ({@link StreetLamps}). */
    public void addLamps(double halfLength, double halfWidth, int count, double fade, int rgb, double brightness) {
        if (fade <= 0 || count <= 0) {
            return;
        }
        double y = halfWidth + 6;
        int perSide = (count + 1) / 2;
        for (int k = 0; k < count; k++) {
            int slot = k / 2;
            double x = perSide == 1 ? 0 : -halfLength + 2 * halfLength * slot / (perSide - 1);
            add(x, k % 2 == 0 ? -y : y, LAMP_REACH_M, rgb, 0.9 * fade * brightness, LAMP_FLICKER);
        }
    }
}
