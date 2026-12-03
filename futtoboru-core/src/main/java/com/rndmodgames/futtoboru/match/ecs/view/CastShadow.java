package com.rndmodgames.futtoboru.match.ecs.view;

/**
 * FUT-03 C-01/C-02: the maths of cast shadows, pure and headless. A shadow is a quad of four ground points: the base
 * across the actor's feet, perpendicular to the way the light travels, and the top thrown along it. Every corner is a
 * true ground point, so the perspective of {@link ViewCamera} shrinks far shadows and stretches near ones exactly as it
 * does the pitch lines; {@link ShadowPass} draws the quad with the sprite's own texels tinted near black, so the
 * silhouette is the shadow.
 *
 * <p>World: {@code x} along the pitch, {@code y} away from the camera, {@code z} up, metres. Bearings are degrees
 * clockwise from north. The look numbers ({@link #E_MIN}, {@link #LEN_MAX}, {@link #HEAD_FADE}, {@link #A_MAX},
 * {@link #CONTACT_DIM}) and the hashed ground bearing are {@code placeholder} (D30).
 */
public final class CastShadow {

    /** Lowest sun elevation (degrees) the throw is computed from. placeholder */
    public static final double E_MIN = 2;
    /** Longest throw as a multiple of the caster's height (a winter sun would give 13x). placeholder */
    public static final double LEN_MAX = 3.5;
    /** Alpha at the head end as a share of the feet end: the far end goes soft. placeholder */
    public static final double HEAD_FADE = 0.35;
    /** Strongest alpha of one cast shadow (and of all of an actor's together). placeholder */
    public static final double A_MAX = 0.35;
    /** How much the contact ellipse fades when the actor casts a full shadow (it is always kept). placeholder */
    public static final double CONTACT_DIM = 0.25;
    /** Elevation (degrees) at which the sun's shadow reaches full strength. placeholder */
    public static final double SUN_FULL_ELEVATION = 10;
    /** Fog thickness above which the day counts as overcast (no sun shadow). placeholder */
    public static final double OVERCAST_FOG = 0.2;
    /** Under this distance from a point light the shadow has no direction. */
    static final double POINT_MIN_R = 0.3;

    private CastShadow() {
    }

    /**
     * The compass bearing of the pitch's +x axis for a ground with no stored orientation: hashed from its cosmetic
     * seed (a view value; nothing is drawn from the match stream). Invented data: {@code placeholder} (D30) until real
     * ground orientations exist.
     */
    public static double groundBearing(long groundSeed) {
        long z = groundSeed + 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z ^= z >>> 31;
        return (z >>> 11) * 0x1.0p-53 * 360.0;
    }

    /**
     * The unit ground direction (out[0] = x, out[1] = y) a sun shadow falls in: the light travels on bearing
     * {@code azimuth + 180}, and +y lies 90 degrees anticlockwise of +x.
     *
     * @param azimuth sun azimuth, degrees from north
     * @param bearing bearing of the pitch's +x axis, degrees from north
     */
    public static void sunDirection(double azimuth, double bearing, double[] out) {
        double rel = Math.toRadians(bearing - (azimuth + 180));
        out[0] = Math.cos(rel);
        out[1] = Math.sin(rel);
    }

    /** How far (metres) the head of a caster {@code h} metres tall is thrown by a sun at {@code elevation}, clamped. */
    public static double sunThrow(double h, double elevation) {
        double len = h / Math.tan(Math.toRadians(Math.max(elevation, E_MIN)));
        return Math.min(len, LEN_MAX * h);
    }

    /**
     * Strength 0..{@link #A_MAX} of the sun's shadow: grows over the first {@link #SUN_FULL_ELEVATION} degrees, none on
     * an overcast day or in the dusk.
     *
     * @param overcast 0 clear .. 1 grey (no shadow)
     * @param night    {@link LightGrade#darkness} of the moment
     */
    public static double sunStrength(double elevation, double overcast, double night) {
        return A_MAX * sat(elevation / SUN_FULL_ELEVATION) * (1 - sat(overcast)) * (1 - sat(night));
    }

    /** 1 on a grey day (rain, sleet or snow overcast, or fog over {@link #OVERCAST_FOG}), else 0. */
    public static double overcast(ViewWeather.Kind kind, double fog) {
        return (kind != null && kind.tint > 0) || fog > OVERCAST_FOG ? 1 : 0;
    }

    /**
     * The contact ellipse's alpha when the strongest cast shadow on the actor has strength {@code strongest}: it fades
     * by at most {@link #CONTACT_DIM} under a full cast shadow and is never dropped (it grounds the man).
     */
    public static float contactAlpha(float base, double strongest) {
        return (float) (base - CONTACT_DIM * sat(strongest / A_MAX));
    }

    /**
     * The four ground corners of one shadow quad into {@code out} (x, y pairs): B0, T0, T1, B1. The base runs from
     * {@code left} to {@code right} metres along {@code n} (the base direction, kept pointing screen right) through
     * the feet; the top is thrown {@code len} along {@code d} and widened by {@code widen}.
     */
    public static void corners(double px, double py, double left, double right, double dx, double dy, double len,
            double widen, double[] out) {
        double nx = -dy;
        double ny = dx;
        if (nx < 0 || (nx == 0 && ny < 0)) {
            nx = -nx;
            ny = -ny;
        }
        double tx = px + dx * len;
        double ty = py + dy * len;
        out[0] = px + nx * left;
        out[1] = py + ny * left;
        out[2] = tx + nx * left * widen;
        out[3] = ty + ny * left * widen;
        out[4] = tx + nx * right * widen;
        out[5] = ty + ny * right * widen;
        out[6] = px + nx * right;
        out[7] = py + ny * right;
    }

    static double sat(double v) {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }

    /**
     * The lights that cast shadows this frame. For now only the sun (light zero) is registered; lamps join with the
     * light map later. Per actor, the {@code n} strongest are picked ({@link #pick}).
     */
    public static final class Lights {
        private static final int SUN = 0;
        private static final int POINT = 1;
        private static final int CAP = 128;
        private final int[] kind = new int[CAP];
        /** Sun: dx, dy, elevation, strength. Point: x, y, z, intensity, radius. */
        private final double[][] data = new double[CAP][5];
        private int size;

        public void clear() {
            size = 0;
        }

        public int size() {
            return size;
        }

        /** Adds the sun: its ground direction (unit), elevation in degrees and strength ({@link #sunStrength}). */
        public void addSun(double dx, double dy, double elevation, double strength) {
            if (size == CAP || strength <= 0) {
                return;
            }
            kind[size] = SUN;
            double[] d = data[size++];
            d[0] = dx;
            d[1] = dy;
            d[2] = elevation;
            d[3] = strength;
        }

        /** Adds a point light at (x, y, z) with its intensity 0..1 and reach in metres; {@code night} 0..1 scales it. */
        public void addPoint(double x, double y, double z, double intensity, double radius, double night) {
            if (size == CAP || intensity * night <= 0 || radius <= 0) {
                return;
            }
            kind[size] = POINT;
            double[] d = data[size++];
            d[0] = x;
            d[1] = y;
            d[2] = z;
            d[3] = intensity * night;
            d[4] = radius;
        }

        /** Whether light {@code i} is a sun. */
        public boolean isSun(int i) {
            return kind[i] == SUN;
        }

        /** The strength of light {@code i} on an actor at (px, py). */
        public double strength(int i, double px, double py) {
            double[] d = data[i];
            if (kind[i] == SUN) {
                return d[3];
            }
            double r = Math.hypot(px - d[0], py - d[1]);
            double f = sat(1 - r / d[4]);
            return A_MAX * d[3] * f * f;
        }

        /** Sun elevation of light {@code i} (degrees); NaN for a point light. */
        public double elevation(int i) {
            return kind[i] == SUN ? data[i][2] : Double.NaN;
        }

        /**
         * Shadow geometry of light {@code i} for a caster {@code h} metres tall at (px, py): out = dx, dy, len, widen.
         * Returns false when the light casts nothing (a point light below the head).
         */
        public boolean throwOf(int i, double px, double py, double h, double[] out) {
            double[] d = data[i];
            if (kind[i] == SUN) {
                out[0] = d[0];
                out[1] = d[1];
                out[2] = sunThrow(h, d[2]);
                out[3] = 1;
                return true;
            }
            double lz = d[2];
            if (lz <= h) {
                return false;
            }
            double r = Math.hypot(px - d[0], py - d[1]);
            if (r < POINT_MIN_R) {
                out[0] = 0;
                out[1] = 1;
                out[2] = 0;
            } else {
                out[0] = (px - d[0]) / r;
                out[1] = (py - d[1]) / r;
                out[2] = Math.min(h * r / (lz - h), LEN_MAX * h);
            }
            out[3] = lz / (lz - h);
            return true;
        }

        /**
         * The {@code n} strongest lights on an actor at (px, py): their indices into {@code index} and strengths into
         * {@code alpha}, scaled down together so they sum to at most {@link #A_MAX}. Returns how many were picked.
         */
        public int pick(double px, double py, int n, int[] index, double[] alpha) {
            int picked = 0;
            for (int i = 0; i < size && n > 0; i++) {
                double a = strength(i, px, py);
                if (a <= 0 || (picked == n && a <= alpha[n - 1])) {
                    continue;
                }
                int at = picked < n ? picked++ : n - 1; // a full list drops its weakest
                while (at > 0 && alpha[at - 1] < a) {
                    alpha[at] = alpha[at - 1];
                    index[at] = index[at - 1];
                    at--;
                }
                alpha[at] = a;
                index[at] = i;
            }
            double sum = 0;
            for (int k = 0; k < picked; k++) {
                sum += alpha[k];
            }
            if (sum > A_MAX) {
                for (int k = 0; k < picked; k++) {
                    alpha[k] *= A_MAX / sum;
                }
            }
            return picked;
        }
    }
}
