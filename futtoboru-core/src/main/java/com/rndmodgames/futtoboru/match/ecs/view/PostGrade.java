package com.rndmodgames.futtoboru.match.ecs.view;

/**
 * FUT-03 C-13: the colour grade of the picture as a small table of looks (clear noon, golden hour, dusk, overcast,
 * rain, snow) blended by sun elevation and weather. Pure numbers, no GL: {@link PostPass} draws the result as one
 * multiply wash (the cast of the light) and one lift wash (the haze over the shadows). The colours are {@code
 * placeholder} (D30). The sun's own dimming at dusk stays with {@link LightGrade}; the dusk look here only cools the
 * tone so the two do not double up.
 */
public final class PostGrade {

    /** Multiply colours (0xRRGGBB) of the looks; white is neutral. placeholder */
    static final int NOON = 0xFFFFFF;
    static final int GOLDEN = 0xFFE0AE;
    static final int DUSK = 0xD2D8F2;
    static final int OVERCAST = 0xE8ECEF;
    static final int RAIN = 0xD6DFE8;
    static final int SNOW = 0xF0F4FB;
    /** Lift colours and alpha at full strength: the golden glow and the grey haze. placeholder */
    static final int GOLDEN_LIFT = 0xFFB468;
    static final float GOLDEN_LIFT_ALPHA = 0.07f;
    static final int HAZE_LIFT = 0xB8C2CC;
    static final float HAZE_LIFT_ALPHA = 0.06f;
    /** Sun elevation (degrees) above which the light is plain noon, and at which it is full golden hour. placeholder */
    static final double NOON_ELEVATION = 28;
    static final double GOLDEN_ELEVATION = 9;

    private PostGrade() {
    }

    /** One grade: the multiply colour, and the lift colour and alpha. */
    public record Grade(int multiplyRgb, int liftRgb, float liftAlpha) {
        /** True when drawing it changes nothing. */
        public boolean neutral() {
            return multiplyRgb == 0xFFFFFF && liftAlpha <= 0.002f;
        }
    }

    /**
     * The grade of a moment.
     *
     * @param elevation sun elevation in degrees (NaN: a scene with no date, plain noon)
     * @param kind      the weather
     * @param fog       fog thickness 0..1
     * @param strength  0 (no grade) .. 1 (the table as written), the quality knob
     */
    public static Grade of(double elevation, ViewWeather.Kind kind, double fog, double strength) {
        double s = Math.max(0, Math.min(1, strength));
        double sun = Double.isNaN(elevation) ? 1
                : smooth((elevation - GOLDEN_ELEVATION) / (NOON_ELEVATION - GOLDEN_ELEVATION));
        double dusk = Double.isNaN(elevation) ? 0 : smooth((GOLDEN_ELEVATION - elevation) / (GOLDEN_ELEVATION + 4));
        // sun: noon at high sun, golden hour as it drops, then cooling into dusk
        int mul = mix(GOLDEN, NOON, sun);
        mul = mix(mul, DUSK, dusk);
        double glow = (1 - sun) * (1 - dusk);
        int lift = GOLDEN_LIFT;
        double liftAlpha = glow * GOLDEN_LIFT_ALPHA;
        // weather pulls the cast towards grey and adds haze
        double wet = Math.min(1, (kind == null ? 0 : kind.tint) / 0.26);
        double haze = Math.max(wet, Math.max(0, Math.min(1, fog)));
        int wetLook = kind == ViewWeather.Kind.SNOW ? SNOW : (wet > 0.5 ? RAIN : OVERCAST);
        mul = mix(mul, wetLook, haze * 0.85);
        lift = mix(lift, HAZE_LIFT, haze);
        liftAlpha = liftAlpha * (1 - haze) + haze * HAZE_LIFT_ALPHA;
        return new Grade(mix(0xFFFFFF, mul, s), lift, (float) (liftAlpha * s));
    }

    /** The vignette alpha at the corners for a strength (knob value) in a scene; deeper at dusk. */
    public static float vignetteAlpha(double knob, double duskDarkness) {
        return (float) Math.max(0, Math.min(0.8, knob * (1 + 0.5 * Math.max(0, Math.min(1, duskDarkness)))));
    }

    private static double smooth(double t) {
        double x = Math.max(0, Math.min(1, t));
        return x * x * (3 - 2 * x);
    }

    /** Linear mix of two 0xRRGGBB colours, {@code t} 0 = a, 1 = b. */
    static int mix(int a, int b, double t) {
        double k = Math.max(0, Math.min(1, t));
        int r = (int) Math.round(((a >> 16) & 0xFF) * (1 - k) + ((b >> 16) & 0xFF) * k);
        int g = (int) Math.round(((a >> 8) & 0xFF) * (1 - k) + ((b >> 8) & 0xFF) * k);
        int bl = (int) Math.round((a & 0xFF) * (1 - k) + (b & 0xFF) * k);
        return (r << 16) | (g << 8) | bl;
    }
}
