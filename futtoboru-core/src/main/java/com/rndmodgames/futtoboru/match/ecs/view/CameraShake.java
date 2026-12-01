package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.Random;

/**
 * Camera shake for goals and big charges (the DarkBlade idea, without statics): {@link #kick} sets an amplitude in art
 * pixels that dies away over a time; {@link #update} draws this frame's offset from the shake's own seeded random
 * source (never the match's), so a screenshot run repeats. The offset is a view value; the camera pass adds it to the
 * projection in whole art pixels.
 */
public final class CameraShake {

    private final Random random;
    private double amplitude;
    private double duration;
    private double remaining;
    private double offsetX;
    private double offsetY;

    public CameraShake(long seed) {
        this.random = new Random(seed);
    }

    /** Starts a shake; a weaker one never cuts a stronger one that is still running. */
    public void kick(double amplitudePixels, double seconds) {
        if (!(amplitudePixels > 0) || !(seconds > 0)) {
            return;
        }
        if (amplitudePixels >= strength()) {
            amplitude = amplitudePixels;
            duration = seconds;
            remaining = seconds;
        }
    }

    /** The current amplitude, pixels (quadratic fade-out). */
    public double strength() {
        if (remaining <= 0 || duration <= 0) {
            return 0;
        }
        double k = remaining / duration;
        return amplitude * k * k;
    }

    /** Advances by view time and picks this frame's offset. */
    public void update(double seconds) {
        if (remaining <= 0) {
            offsetX = 0;
            offsetY = 0;
            return;
        }
        remaining = Math.max(0, remaining - Math.max(0, seconds));
        double a = strength();
        offsetX = (random.nextDouble() * 2 - 1) * a;
        offsetY = (random.nextDouble() * 2 - 1) * a;
    }

    public boolean active() {
        return remaining > 0;
    }

    /** Whole art pixels to shift the view right. */
    public int pixelX() {
        return (int) Math.round(offsetX);
    }

    /** Whole art pixels to shift the view up. */
    public int pixelY() {
        return (int) Math.round(offsetY);
    }
}
