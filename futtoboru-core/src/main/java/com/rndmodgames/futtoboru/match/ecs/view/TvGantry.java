package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;

/**
 * VIEW-GANTRY: the television camera platform of the 1960s. From the first Match of the Day (22 Aug 1964, placeholder
 * D30) the main stand carries a gantry on its roof edge at halfway: a small deck with one or two cameramen and a big
 * camera that pans to follow the ball's x on the view clock. A ground with no covered main stand (no covered or
 * pavilion section on the far touchline, or no stands of its own) gets a scaffold tower behind the far bank instead.
 * <p>
 * Whether a match has one is the era row {@code tv-gantry} (date, region; its share curve is the base chance) scaled
 * by the ground's capacity and the size of the tie ({@link #chance}), then a hash of the vfx seed against that chance:
 * pure, no JDK random, nothing touches the match (D17). All sizes, capacities and chances are placeholder (D30).
 */
public final class TvGantry {

    /** What carries the camera. */
    public enum Kind {
        NONE, GANTRY, TOWER
    }

    /** One decided gantry: what it stands on, where along the touchline, how many men, which camera body. */
    public record Plan(Kind kind, double x, int men, int tone) {
        public static final Plan NONE = new Plan(Kind.NONE, 0, 0, 0);

        public boolean any() {
            return kind != Kind.NONE;
        }
    }

    /** A ground at least this big always has one once the era row is open. placeholder (D30) */
    static final int SURE_CAPACITY = 45000;
    /** A big tie (semi-final, final, near-full cup tie) on a ground at least this big always has one. placeholder (D30) */
    static final int SURE_TIE_CAPACITY = 25000;
    /** Chance multipliers by ground size (applied to the row's share, capped at 1). placeholder (D30) */
    static final double MID_FACTOR = 1.5;
    static final int MID_CAPACITY = 25000;
    static final double SMALL_FACTOR = 1.0;
    static final int SMALL_CAPACITY = 12000;
    static final double TINY_FACTOR = 0.4;
    /** What a big tie adds to the multiplier below the sure size. placeholder (D30) */
    static final double TIE_BONUS = 1.5;

    /** Metres (placeholders, D30). */
    static final double DECK_W_M = 3.2, DECK_THICK_M = 0.12, STRUT_M = 0.9, BOARD_M = 0.55, RAIL_M = 0.95;
    static final double TOWER_H_M = 5.8, TOWER_W_M = 2.2, LEG_M = 0.14, BAY_M = 1.45;
    /** The most the camera barrel swings from the straight-ahead, as the ball goes from halfway to this share of the half length. */
    static final double PAN_REACH = 0.8;
    /** Hand tremble of the operator, as a share of the pan, and its pace (rad/s). */
    static final double TREMBLE = 0.03, TREMBLE_RATE = 1.7;
    private static final long SALT = 0x5456_4741L;

    private TvGantry() {
    }

    // ---- the rule ----------------------------------------------------------------------------------------------------

    /**
     * The chance a match has a gantry: the row's {@code share} times a multiplier by ground size, plus a bonus for a big
     * tie; 1 on the biggest grounds, and on a big tie at a big ground. 0 when the row is closed ({@code share} 0).
     */
    public static double chance(double share, int capacity, boolean bigTie) {
        if (share <= 0) {
            return 0;
        }
        int cap = capacity > 0 ? capacity : CrowdLayout.FALLBACK_CAPACITY;
        if (cap >= SURE_CAPACITY || (bigTie && cap >= SURE_TIE_CAPACITY)) {
            return 1;
        }
        double size = cap >= MID_CAPACITY ? MID_FACTOR : cap >= SMALL_CAPACITY ? SMALL_FACTOR : TINY_FACTOR;
        return Math.min(1, share * (size + (bigTie ? TIE_BONUS : 0)));
    }

    /** A steady 0..1 number for this seed and salt: the same every frame and every run. */
    static double unit(long seed, long salt) {
        long h = VfxEvents.mix(seed * 0x9E3779B97F4A7C15L + SALT + salt * 0xD1B54A32D192ED03L);
        return (h >>> 11) * (1.0 / (1L << 53));
    }

    /** The era chance of this match (0 with no context, no day, or the row closed). */
    public static double chance(AtmosphereContext ctx, AtmosphereEra era, int capacity) {
        if (ctx == null || ctx.day() == null || era == null) {
            return 0;
        }
        AtmosphereEra.Verdict v = ctx.allow(era, "tv-gantry");
        return v.allowed() ? chance(v.share(), capacity, ctx.eventKinds().contains("cup-tie-big")) : 0;
    }

    /** The main stand: the covered (or pavilion) structure on the far touchline with the biggest share; null if none. */
    public static GroundStands.Section mainStand(GroundStands.Layout layout) {
        if (layout == null) {
            return null;
        }
        GroundStands.Section best = null;
        for (GroundStands.Section s : layout.structures(GroundStands.Side.FAR)) {
            if ((s.covered || s.kind == GroundStands.Kind.PAVILION) && (best == null || s.share > best.share)) {
                best = s;
            }
        }
        return best;
    }

    /** The gantry of this match on this ground; {@link Plan#NONE} when the era, the size of the ground or the hash say no. */
    public static Plan plan(ViewFrame view, PitchGeometry pitch) {
        return plan(view.atmosphere(), view.atmosphereEra(), view.crowdCapacity(), view.vfxSeed(), view.stands(), pitch);
    }

    public static Plan plan(AtmosphereContext ctx, AtmosphereEra era, int capacity, long seed, GroundStands.Layout layout,
            PitchGeometry pitch) {
        double p = chance(ctx, era, capacity);
        if (p <= 0 || (p < 1 && unit(seed, 1) >= p)) {
            return Plan.NONE;
        }
        int men = unit(seed, 2) < 0.4 ? 2 : 1;
        int tone = (int) (unit(seed, 3) * TONES.length) % TONES.length;
        GroundStands.Section main = mainStand(layout);
        if (main == null) {
            return new Plan(Kind.TOWER, 0, men, tone);
        }
        double x0 = main.from(pitch);
        double x1 = main.to(pitch);
        // halfway, or the nearest the stand reaches to it; never off the end of the roof
        double x = Math.max(x0 + DECK_W_M / 2, Math.min(x1 - DECK_W_M / 2, 0));
        return new Plan(Kind.GANTRY, x, men, tone);
    }

    /** The camera's pan, -1 (ball at the left end of its reach) .. 1: the ball's x against the gantry's. NaN ball = straight on. */
    public static double pan(double ballX, double gantryX, double halfLength) {
        if (Double.isNaN(ballX) || halfLength <= 0) {
            return 0;
        }
        return Math.max(-1, Math.min(1, (ballX - gantryX) / (PAN_REACH * halfLength)));
    }

    /** The pan with the operator's hand tremble on the view clock (pure in the clock and the seed). */
    public static double aim(double pan, long seed, double t) {
        return Math.max(-1, Math.min(1, pan + Math.sin(t * TREMBLE_RATE + unit(seed, 4) * 6.28) * TREMBLE));
    }

    // ---- drawing -----------------------------------------------------------------------------------------------------

    private static final int[] TONES = { ArtMath.SOOT, ArtMath.SLATE, ArtMath.NAVY };
    private static final int[] COATS = { ArtMath.NAVY, ArtMath.COAL, ArtMath.BRICK_DK, ArtMath.SLATE };

    /** One upright block centred on x at ground line y from height z, widths and heights in metres. */
    private static void block(Batch batch, TextureRegion white, ViewCamera cam, double x, double y, double z, double wM,
            double hM) {
        double s = cam.scale(y);
        double w = Math.max(1, wM * s);
        batch.draw(white, (float) (cam.screenX(x, y) - w / 2), (float) cam.screenY(y, z), (float) w,
                (float) Math.max(1, hM * s));
    }

    /** A block between two x, for the camera barrel. */
    private static void span(Batch batch, TextureRegion white, ViewCamera cam, double xa, double xb, double y, double z,
            double hM) {
        double s = cam.scale(y);
        double l = Math.min(cam.screenX(xa, y), cam.screenX(xb, y));
        double r = Math.max(cam.screenX(xa, y), cam.screenX(xb, y));
        batch.draw(white, (float) l, (float) cam.screenY(y, z), (float) Math.max(1, r - l), (float) Math.max(1, hM * s));
    }

    /**
     * The gantry on the roof of {@code main}: struts up from the slope at ground line {@code y}, roof height {@code z},
     * then the deck. Returns the pieces drawn (1: the whole thing).
     */
    static int gantry(Batch batch, TextureRegion white, ViewCamera cam, Plan plan, long seed, double ballX, double t,
            double halfLength, double y, double z) {
        double sx = cam.screenX(plan.x(), y);
        if (sx < -60 || sx > cam.orthoWidth() + 60) {
            return 1;
        }
        ViewColors.set(batch, ArtMath.SLATE, 1f);
        block(batch, white, cam, plan.x() - DECK_W_M / 2 + 0.25, y, z, 0.12, STRUT_M);
        block(batch, white, cam, plan.x() + DECK_W_M / 2 - 0.25, y, z, 0.12, STRUT_M);
        deck(batch, white, cam, plan, seed, ballX, t, halfLength, y, z + STRUT_M);
        ViewColors.white(batch);
        return 1;
    }

    /** The scaffold tower at ground line {@code y}: two legs, bays of cross bars and diagonals, the deck on top. */
    static int tower(Batch batch, TextureRegion white, ViewCamera cam, Plan plan, long seed, double ballX, double t,
            double halfLength, double y) {
        double sx = cam.screenX(plan.x(), y);
        if (sx < -60 || sx > cam.orthoWidth() + 60) {
            return 1;
        }
        double l = plan.x() - TOWER_W_M / 2;
        double r = plan.x() + TOWER_W_M / 2;
        ViewColors.set(batch, ArtMath.SLATE_HI, 1f);
        block(batch, white, cam, l, y, 0, LEG_M, TOWER_H_M);
        block(batch, white, cam, r, y, 0, LEG_M, TOWER_H_M);
        int bays = (int) Math.ceil(TOWER_H_M / BAY_M);
        for (int b = 0; b <= bays; b++) {
            double z = Math.min(TOWER_H_M, b * BAY_M);
            span(batch, white, cam, l, r, y, z, 0.08);
            if (b < bays) {
                // a diagonal brace, alternating, stepped across the bay in four blocks
                boolean up = b % 2 == 0;
                for (int k = 0; k < 4; k++) {
                    double u = (k + 0.5) / 4;
                    double x = l + (r - l) * (up ? u : 1 - u);
                    block(batch, white, cam, x, y, z + BAY_M * u, (r - l) / 4 + 0.02, 0.08);
                }
            }
        }
        deck(batch, white, cam, plan, seed, ballX, t, halfLength, y, TOWER_H_M);
        ViewColors.white(batch);
        return 1;
    }

    /** The platform at height {@code zDeck}: boards and rail, the cameramen behind them, the camera on its tripod. */
    private static void deck(Batch batch, TextureRegion white, ViewCamera cam, Plan plan, long seed, double ballX,
            double t, double halfLength, double y, double zDeck) {
        double x = plan.x();
        // the men first, so the front boards cover their legs
        for (int m = 0; m < plan.men(); m++) {
            double mx = plan.men() == 1 ? x - 0.9 : x - 1.15 + m * 2.3;
            ViewColors.set(batch, COATS[(int) (unit(seed, 10 + m) * COATS.length) % COATS.length], 1f);
            block(batch, white, cam, mx, y, zDeck + DECK_THICK_M, 0.42, 1.0);
            ViewColors.set(batch, ArtMath.SKIN, 1f);
            block(batch, white, cam, mx, y, zDeck + DECK_THICK_M + 1.0, 0.22, 0.22);
        }
        // the camera: tripod, body, barrel swung to the ball
        double aim = aim(pan(ballX, x, halfLength), seed, t);
        double cx = x + (plan.men() == 1 ? 0.35 : 0);
        double camZ = zDeck + DECK_THICK_M + 0.55;
        ViewColors.set(batch, ArtMath.INK, 1f);
        block(batch, white, cam, cx, y, zDeck + DECK_THICK_M, 0.1, 0.55);
        ViewColors.set(batch, TONES[plan.tone()], 1f);
        block(batch, white, cam, cx, y, camZ, 0.95, 0.5);
        double dir = aim < 0 ? -1 : 1;
        double reach = 0.35 + 0.65 * Math.abs(aim);
        ViewColors.set(batch, ArtMath.INK, 1f);
        span(batch, white, cam, cx + dir * 0.4, cx + dir * (0.4 + reach), y, camZ + 0.1, 0.28);
        ViewColors.set(batch, ArtMath.GLASS, 1f);
        block(batch, white, cam, cx + dir * (0.4 + reach), y, camZ + 0.13, 0.05, 0.22);
        // the viewfinder hood on the back
        ViewColors.set(batch, ArtMath.BLACK, 1f);
        block(batch, white, cam, cx - dir * 0.55, y, camZ + 0.2, 0.2, 0.3);
        // the deck, the front boards and the rail
        ViewColors.set(batch, ArtMath.WOOD, 1f);
        span(batch, white, cam, x - DECK_W_M / 2, x + DECK_W_M / 2, y, zDeck, DECK_THICK_M);
        ViewColors.set(batch, ArtMath.WOOD_DK, 1f);
        span(batch, white, cam, x - DECK_W_M / 2, x + DECK_W_M / 2, y, zDeck + DECK_THICK_M, BOARD_M);
        ViewColors.set(batch, ArtMath.SLATE_HI, 1f);
        block(batch, white, cam, x - DECK_W_M / 2, y, zDeck, 0.08, RAIL_M);
        block(batch, white, cam, x + DECK_W_M / 2, y, zDeck, 0.08, RAIL_M);
        span(batch, white, cam, x - DECK_W_M / 2, x + DECK_W_M / 2, y, zDeck + RAIL_M, 0.06);
    }
}
