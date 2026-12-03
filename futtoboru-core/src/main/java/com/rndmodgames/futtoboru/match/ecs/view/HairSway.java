package com.rndmodgames.futtoboru.match.ecs.view;

/**
 * ANIM-09: hair and caps stir in the wind, view only. The sideways offset (art pixels, + = screen right) follows the
 * air over the ground (the sim's read-only ball wind, gust included): along the pitch's x it leans the hair
 * downwind, a little more the stronger the wind, with a small flutter that differs per man. A cap only shifts half as
 * much (it sits on the head). Still air: no offset. Pure and allocation-free.
 */
public final class HairSway {

    /** Art pixels of lean per m/s of wind along x. */
    public static final double LEAN_PER_MPS = 0.12;
    /** Largest lean, art pixels. */
    public static final double MAX_LEAN = 1.5;
    /** The flutter (art pixels) at {@link #FLUTTER_FULL_MPS} of wind and above; less in lighter air. */
    public static final double FLUTTER = 0.25;
    public static final double FLUTTER_FULL_MPS = 6.0;
    /** Flutter beats per second. */
    public static final double FLUTTER_HZ = 1.4;
    /** A cap moves this share of the hair's offset. */
    public static final double CAP_SHARE = 0.5;

    private HairSway() {
    }

    /** The hair's sideways offset, art pixels; windX/windY NaN (unknown) or 0 give 0. */
    public static float hair(double windX, double windY, double now, int key) {
        if (Double.isNaN(windX) || Double.isNaN(windY)) {
            return 0;
        }
        double w = Math.sqrt(windX * windX + windY * windY);
        if (w < 1e-6) {
            return 0;
        }
        double lean = Math.max(-MAX_LEAN, Math.min(MAX_LEAN, windX * LEAN_PER_MPS));
        double flutter = FLUTTER * Math.min(1, w / FLUTTER_FULL_MPS)
                * Math.sin(2 * Math.PI * (now * FLUTTER_HZ + (key * 0.37) % 1.0));
        return (float) (lean + flutter);
    }

    /** The cap's sideways offset: the hair's lean, half of it. */
    public static float cap(float hair) {
        return (float) (hair * CAP_SHARE);
    }
}
