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
    /** C-14: a directional kick (woodwork, a save): a push along (kickX, kickY) that dies away, no random */
    private double kickX;
    private double kickY;
    private double kickDuration;
    private double kickRemaining;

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

    /**
     * C-14: a small directional kick, the picture jolts {@code (dx, dy)} art pixels (peak) and settles back over
     * {@code seconds}; a weaker one never cuts a stronger one that is still running.
     */
    public void kickToward(double dx, double dy, double seconds) {
        if (!(seconds > 0) || (dx == 0 && dy == 0)) {
            return;
        }
        if (Math.hypot(dx, dy) >= Math.hypot(kickNow(1), kickNow(0))) {
            kickX = dx;
            kickY = dy;
            kickDuration = seconds;
            kickRemaining = seconds;
        }
    }

    /** the kick's current x (axis 1) or y (axis 0) push, pixels (quadratic fade-out) */
    private double kickNow(int axis) {
        if (kickRemaining <= 0 || kickDuration <= 0) {
            return 0;
        }
        double k = kickRemaining / kickDuration;
        return (axis == 1 ? kickX : kickY) * k * k;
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
        kickRemaining = Math.max(0, kickRemaining - Math.max(0, seconds));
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
        return remaining > 0 || kickRemaining > 0;
    }

    /** Whole art pixels to shift the view right. */
    public int pixelX() {
        return (int) Math.round(offsetX + kickNow(1));
    }

    /** Whole art pixels to shift the view up. */
    public int pixelY() {
        return (int) Math.round(offsetY + kickNow(0));
    }
}
