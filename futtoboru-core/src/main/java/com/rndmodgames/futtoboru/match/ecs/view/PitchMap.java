package com.rndmodgames.futtoboru.match.ecs.view;

import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;

/**
 * PITCH-01a: where the simulated pitch's men stand on the drawn pitch. Since PITCH-01b the engine plays on the
 * ground's own pitch, so in a match the map is the identity; it stays for a sim pitch that differs from the drawn one. The map scales a simulated {@code x} and {@code y} by
 * the ratio of the drawn to the simulated half-length and half-width, so the sim's corners land on the drawn corners
 * and nobody stands off the turf. One place ({@link InterpolationPass#capture}); allocation-free, pure arithmetic.
 */
public final class PitchMap {

    /** Drawn = simulated. */
    public static final PitchMap IDENTITY = new PitchMap(1, 1);

    private final double sx;
    private final double sy;

    private PitchMap(double sx, double sy) {
        this.sx = sx;
        this.sy = sy;
    }

    /** The map from the engine's pitch to the drawn one (IDENTITY when both are the same size). */
    public static PitchMap of(PitchGeometry simulated, PitchGeometry drawn) {
        if (simulated == null || drawn == null) {
            return IDENTITY;
        }
        double sx = drawn.halfLength() / simulated.halfLength();
        double sy = drawn.halfWidth() / simulated.halfWidth();
        return sx == 1 && sy == 1 ? IDENTITY : new PitchMap(sx, sy);
    }

    public boolean identity() {
        return this == IDENTITY;
    }

    /** Drawn {@code x} of simulated {@code x}. */
    public double x(double simX) {
        return simX * sx;
    }

    /** Drawn {@code y} of simulated {@code y}. */
    public double y(double simY) {
        return simY * sy;
    }

    public double scaleX() {
        return sx;
    }

    public double scaleY() {
        return sy;
    }
}
