package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * GALA-02 (MATCH_ERA_ATMOSPHERE 4.3): how a gala day (GALA-01: athletic sports, band and display, cycling meeting) is
 * dressed in the match viewer: bunting strung along the stand fronts, flags on the stand roofs, the band on the
 * touchline before kick-off and at half-time, and, on a sports or cycling day, hurdles and lane pegs by the track edge.
 * Each look is asked of the era table ({@code bunting}, {@code flags}, {@code gala-track}, {@code band}: rows gated on
 * the gala event, default deny), so a plain friendly shows none of it. Colours follow the home club
 * ({@link ViewFrame#sideColour}). Pure and deterministic: every place and every colour is a hash of the vfx seed and a
 * function of the view clock, so the same match always dresses the same way; no JDK random, nothing touches the match.
 * Fireworks stay off (the gala data flag is false; the display look keeps its own darkness gate). All sizes and spacings
 * are placeholder (D30).
 */
public final class GalaDressing {

    /** What the era table allows for this match; {@link #NONE} for a plain fixture. */
    public record Plan(boolean bunting, boolean flags, boolean hurdles, boolean lanes) {
        public static final Plan NONE = new Plan(false, false, false, false);

        public boolean any() {
            return bunting || flags || hurdles || lanes;
        }
    }

    /** Gala kind ids of occasions.json that have a track. */
    static final String ATHLETIC = "athletic-sports";
    static final String CYCLING = "cycling-meeting";

    /** Longest run of one bunting strand between two supports, m; pennant spacing, m; pennant size, m. placeholder (D30) */
    static final double STRAND_M = 6.0, PENNANT_STEP_M = 0.9, PENNANT_W_M = 0.4, PENNANT_H_M = 0.5;
    /** Deepest sag of a strand as a share of its length. placeholder (D30) */
    static final double SAG = 0.07;
    /** Flag spacing along a roof, m; pole height, flag width and height, m. placeholder (D30) */
    static final double FLAG_STEP_M = 7.0, POLE_M = 1.8, FLAG_W_M = 1.3, FLAG_H_M = 0.8;
    /** The band's place on a gala: share of the half length (nearer the centre than the stock band). placeholder (D30) */
    static final double BAND_AT = -0.30;
    /** Track edge: where the hurdle stack and the lane pegs stand, share of the half length. placeholder (D30) */
    static final double HURDLES_AT = 0.55, PEGS_AT = 0.32;
    static final int PEGS = 5, HURDLES = 3;
    static final double PEG_STEP_M = 2.2, PEG_M = 0.95;
    private static final long SALT = 0x4741_4C41L;

    private GalaDressing() {
    }

    /** What the era table and the gala kind allow for this match (default deny: no context, nothing). */
    public static Plan plan(ViewFrame view) {
        AtmosphereContext ctx = view.atmosphere();
        if (ctx == null) {
            return Plan.NONE;
        }
        boolean track = AtmosphereEmitters.allowed(view, "gala-track");
        return new Plan(AtmosphereEmitters.allowed(view, "bunting"), AtmosphereEmitters.allowed(view, "flags"),
                track && ATHLETIC.equals(ctx.galaKind()),
                track && (ATHLETIC.equals(ctx.galaKind()) || CYCLING.equals(ctx.galaKind())));
    }

    /**
     * Does the gala band stand on the touchline now? Before kick-off (the pre-match scene) and at half-time, not
     * during play. A match that is not a gala keeps the stock band (always on the line when the table allows it).
     */
    public static boolean bandPlays(boolean gala, boolean intro, boolean halfTime) {
        return !gala || intro || halfTime;
    }

    /** True when this match is a gala (its event kinds carry `gala`). */
    public static boolean isGala(ViewFrame view) {
        return view.atmosphere() != null && view.atmosphere().eventKinds().contains("gala");
    }

    // ---- colours -----------------------------------------------------------------------------------------------------

    /** The three colours of the day: the home club's, cream (a dark shade for a pale club), and a tint or shade. */
    public static int[] palette(int home) {
        int r = home >> 16 & 0xFF;
        int g = home >> 8 & 0xFF;
        int b = home & 0xFF;
        boolean pale = (r * 299 + g * 587 + b * 114) / 1000 > 150;
        int accent;
        if (pale) {
            accent = ((int) (r * 0.55)) << 16 | ((int) (g * 0.55)) << 8 | (int) (b * 0.55);
        } else {
            accent = (r + (int) ((255 - r) * 0.45)) << 16 | (g + (int) ((255 - g) * 0.45)) << 8
                    | (b + (int) ((255 - b) * 0.45));
        }
        // a cream home shirt must not make the cream pennants vanish: swap them for the dark shade and the club red
        return new int[] { home & 0xFFFFFF, pale ? accent : ArtMath.CREAM, pale ? ArtMath.RED : accent };
    }

    /** The colour of pennant {@code i} of strand {@code strand}: the three colours in turn from a hashed start. */
    public static int pennantColour(int[] palette, long seed, int strand, int i) {
        int start = (int) Math.floorMod(VfxEvents.mix(seed * 31 + SALT + strand), (long) palette.length);
        return palette[(start + i) % palette.length];
    }

    // ---- geometry ----------------------------------------------------------------------------------------------------

    /** Drop of a strand at fraction {@code u} (0..1) of a run of {@code span} m: a parabola, deepest in the middle. */
    public static double sag(double u, double span) {
        return SAG * span * 4 * u * (1 - u);
    }

    /** Supports along {@code x0..x1}: the run is cut into strands no longer than {@link #STRAND_M}. */
    public static int strands(double x0, double x1) {
        return Math.max(1, (int) Math.ceil(Math.abs(x1 - x0) / STRAND_M));
    }

    /** Pennants hung along a run {@code x0..x1}: the same count for the same run, whatever the camera. */
    public static int pennants(double x0, double x1) {
        double span = Math.abs(x1 - x0) / strands(x0, x1);
        return strands(x0, x1) * Math.max(1, (int) Math.floor(span / PENNANT_STEP_M));
    }

    /** x of the flags along a roof {@code x0..x1}: a flag at each end and one every {@link #FLAG_STEP_M}, hash-jittered. */
    public static double[] flagXs(long seed, double x0, double x1) {
        int n = Math.max(2, (int) Math.round((x1 - x0) / FLAG_STEP_M) + 1);
        double[] xs = new double[n];
        for (int i = 0; i < n; i++) {
            double x = x0 + (x1 - x0) * i / (n - 1);
            double jitter = i == 0 || i == n - 1 ? 0 : (unit(seed, i) - 0.5) * 1.2;
            xs[i] = x + jitter;
        }
        return xs;
    }

    /** The lift of the flag's free edge, m: a gentle ripple on the view clock, out of step from flag to flag. */
    public static double flutter(long seed, int i, double col, double t) {
        return Math.sin(t * 3.1 + unit(seed, 100 + i) * 6.28 + col * 1.3) * 0.08 * (0.3 + col);
    }

    private static double unit(long seed, int i) {
        long h = VfxEvents.mix(seed * 0x9E3779B97F4A7C15L + SALT + i * 0xBF58476D1CE4E5B9L);
        return (h >>> 11) * (1.0 / (1L << 53));
    }

    // ---- drawing -----------------------------------------------------------------------------------------------------

    /**
     * Bunting along the run {@code x0..x1} at ground line {@code y}, hung from height {@code z}: a dark line sagging
     * between supports and a pennant every {@link #PENNANT_STEP_M}. Returns the pieces drawn.
     */
    static int bunting(Batch batch, TextureRegion white, ViewCamera cam, int[] palette, long seed, int strand,
            double x0, double x1, double y, double z) {
        int pieces = 0;
        int n = strands(x0, x1);
        double seg = (x1 - x0) / n;
        double scale = cam.scale(y);
        int per = Math.max(1, (int) Math.floor(Math.abs(seg) / PENNANT_STEP_M));
        for (int s = 0; s < n; s++) {
            double a = x0 + seg * s;
            if (Math.max(cam.screenX(a, y), cam.screenX(a + seg, y)) < 0
                    || Math.min(cam.screenX(a, y), cam.screenX(a + seg, y)) > cam.orthoWidth()) {
                continue;
            }
            for (int k = 0; k < per; k++) {
                double u = (k + 0.5) / per;
                double u2 = (k + 1.0) / per;
                double drop = sag(u, Math.abs(seg));
                double drop2 = sag(u2, Math.abs(seg));
                double sx = cam.screenX(a + seg * u, y);
                double sx2 = cam.screenX(a + seg * u2, y);
                ViewColors.set(batch, ArtMath.SOOT, 1f);
                batch.draw(white, (float) Math.min(sx, sx2), (float) cam.screenY(y, z - (drop + drop2) / 2),
                        (float) Math.max(1, Math.abs(sx2 - sx)), 1f);
                ViewColors.set(batch, pennantColour(palette, seed, strand + s * 7, k), 1f);
                double w = Math.max(2, PENNANT_W_M * scale);
                double h = Math.max(2, PENNANT_H_M * scale);
                double top = cam.screenY(y, z - drop);
                // a pennant: a full row, then a narrower one below it
                batch.draw(white, (float) (sx - w / 2), (float) (top - h * 0.5), (float) w, (float) (h * 0.5));
                batch.draw(white, (float) (sx - w / 4), (float) (top - h), (float) (w / 2), (float) (h * 0.5));
                pieces++;
            }
        }
        ViewColors.white(batch);
        return pieces;
    }

    /**
     * Flags on a roof along {@code x0..x1} standing at ground line {@code y}, their poles rising from height {@code z};
     * {@code wind} (+1 / -1) is the side the cloth streams to. Returns the pieces drawn.
     */
    static int flags(Batch batch, TextureRegion white, ViewCamera cam, int[] palette, long seed, double t, double x0,
            double x1, double y, double z, int wind) {
        int pieces = 0;
        double[] xs = flagXs(seed, x0, x1);
        double scale = cam.scale(y);
        for (int i = 0; i < xs.length; i++) {
            double sx = cam.screenX(xs[i], y);
            if (sx < -40 || sx > cam.orthoWidth() + 40) {
                continue;
            }
            double base = cam.screenY(y, z);
            double pw = Math.max(1, 0.08 * scale);
            ViewColors.set(batch, ArtMath.WOOD_DK, 1f);
            batch.draw(white, (float) (sx - pw / 2), (float) base, (float) pw, (float) Math.max(2, POLE_M * scale));
            double top = base + POLE_M * scale;
            double fh = Math.max(2, FLAG_H_M * scale);
            double cw = Math.max(1, FLAG_W_M * scale / 3);
            int main = palette[i % 2 == 0 ? 0 : 1];
            int stripe = palette[2];
            for (int col = 0; col < 3; col++) {
                double lift = flutter(seed, i, col / 2.0, t) * scale;
                double cx = wind >= 0 ? sx + pw / 2 + col * cw : sx - pw / 2 - (col + 1) * cw;
                ViewColors.set(batch, main, 1f);
                batch.draw(white, (float) cx, (float) (top - fh + lift), (float) cw, (float) fh);
                ViewColors.set(batch, stripe, 1f);
                batch.draw(white, (float) cx, (float) (top - fh * 0.62 + lift), (float) cw, (float) (fh * 0.28));
            }
            pieces++;
        }
        ViewColors.white(batch);
        return pieces;
    }

    /** One upright rectangle at (x, y) from height z: width and height in metres. */
    private static void block(Batch batch, TextureRegion white, ViewCamera cam, double x, double y, double z,
            double wM, double hM) {
        double s = cam.scale(y);
        double w = Math.max(1, wM * s);
        batch.draw(white, (float) (cam.screenX(x, y) - w / 2), (float) cam.screenY(y, z), (float) w,
                (float) Math.max(1, hM * s));
    }

    /**
     * The track edge of a sports day: a stack of hurdles (athletic sports only) and a row of red and white lane pegs
     * (sports and cycling), beside the rope. Returns the pieces drawn.
     */
    static int track(Batch batch, TextureRegion white, ViewCamera cam, Plan plan, double hl, double y) {
        int pieces = 0;
        if (plan.hurdles()) {
            double x = HURDLES_AT * hl;
            for (int h = 0; h < HURDLES; h++) {
                double z = h * 0.1;
                double hx = x + h * 0.12;
                ViewColors.set(batch, ArtMath.WHITE, 1f);
                block(batch, white, cam, hx - 0.5, y, z, 0.06, 0.9);
                block(batch, white, cam, hx + 0.5, y, z, 0.06, 0.9);
                ViewColors.set(batch, ArtMath.RED, 1f);
                block(batch, white, cam, hx, y, z + 0.82, 1.1, 0.1);
                pieces += 3;
            }
        }
        if (plan.lanes()) {
            for (int i = 0; i < PEGS; i++) {
                double x = PEGS_AT * hl + i * PEG_STEP_M;
                ViewColors.set(batch, i % 2 == 0 ? ArtMath.WHITE : ArtMath.RED, 1f);
                block(batch, white, cam, x, y, 0, 0.09, PEG_M);
                ViewColors.set(batch, i % 2 == 0 ? ArtMath.RED : ArtMath.WHITE, 1f);
                block(batch, white, cam, x, y, PEG_M - 0.2, 0.09, 0.2);
                pieces++;
            }
        }
        ViewColors.white(batch);
        return pieces;
    }
}
