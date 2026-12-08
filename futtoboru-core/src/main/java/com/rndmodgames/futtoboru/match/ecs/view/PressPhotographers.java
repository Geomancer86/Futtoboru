package com.rndmodgames.futtoboru.match.ecs.view;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * VIEW-PRESSMEN (MATCH_ERA_ATMOSPHERE 1.4/1.6): from the 1900s (placeholder year, D30) press photographers crouch or
 * stand behind each goal line with big plate cameras on tripods. When a goal goes in, the men behind that goal fire
 * a flash, a few tenths of a second apart (magnesium powder, with a puff of white smoke, before about 1930; a flash bulb
 * after), then reload with the camera lowered before they are ready again. The effect is asked of the era table
 * ({@code press-photographers}, default deny: no row, none; 1888 has none); the row's share curve is the era scale of
 * their number, and the size of the match (the fill of the ground, a cup tie, a big cup tie) scales it again, so a cup
 * final has many and a small league match one or two at each goal. Pure and deterministic: every place, stance and
 * delay is a hash of the vfx seed and the goal's time on the view clock; no JDK random; the sim is untouched and
 * nothing here reaches the state hash (D17). All numbers placeholder (D30).
 */
public final class PressPhotographers {

    public static final String EFFECT = "press-photographers";

    /** The photographers at one goal line at the very most (a final in the 1950s and on). placeholder (D30) */
    public static final int MAX_PER_END = 6;
    /** The era row from which the bulb replaces magnesium powder (D80: the year is data). placeholder (D30) */
    public static final String BULB_EFFECT = "press-bulb";

    /** The flash a camera takes. */
    public enum Style {
        MAGNESIUM, BULB;

        /** Seconds the flash burns, and seconds the man takes to reload before he can fire again. placeholder (D30) */
        public double burn() {
            return this == MAGNESIUM ? 0.22 : 0.09;
        }

        public double reload() {
            return this == MAGNESIUM ? 7.0 : 3.0;
        }

        /** Peak white of the flash, and its biggest radius, m. */
        public double peak() {
            return this == MAGNESIUM ? 0.8 : 0.6;
        }

        public double radius() {
            return this == MAGNESIUM ? 1.5 : 0.9;
        }

        /** The flash's colour: cold white powder, warm white bulb. */
        public int colour() {
            return this == MAGNESIUM ? 0xFFFFF4 : 0xFFEFC8;
        }
    }

    /** Delay of a man after the goal before he fires: {@code MIN_DELAY_S + unit * DELAY_SPREAD_S}. placeholder (D30) */
    public static final double MIN_DELAY_S = 0.06, DELAY_SPREAD_S = 0.5;
    /** Metres behind the goal line of the nearest man, and how far back the furthest stands. placeholder (D30) */
    static final double BEHIND_M = 2.4, DEPTH_M = 1.0;
    /** Metres between two neighbours across the goal. placeholder (D30) */
    static final double STEP_M = 1.5;
    /** Share of the men that kneel. placeholder (D30) */
    static final double KNEEL_SHARE = 0.4;

    private static final long SALT = 0x5052_4553L;

    /** What the era table and the match allow: how many at each end and which flash. {@link #NONE}: nobody. */
    public record Plan(int perEnd, Style style) {
        public static final Plan NONE = new Plan(0, Style.MAGNESIUM);

        public boolean any() {
            return perEnd > 0;
        }
    }

    /** One man: his place, stance and the delay at which he fires after a goal at his end. */
    public record Spot(int end, int index, double x, double y, boolean kneeling, double delay) {
    }

    /** Where a man's camera is in the picture right now. */
    public enum State {
        READY, FLASHING, RELOADING
    }

    // ---- the count rule ----------------------------------------------------------------------------------------------

    /** The flash: a bulb where the {@code press-bulb} era row allows it, else magnesium powder. */
    public static Style styleOf(boolean bulb) {
        return bulb ? Style.BULB : Style.MAGNESIUM;
    }

    /**
     * How big the match is, 0.3..1: the fill of the ground, a cup tie and a big cup tie each add. A small league match
     * on a thin gate is about 0.4, a cup final or a full ground in a cup 1.
     */
    public static double sizeFactor(double fill, Set<String> kinds) {
        double f = 0.3 + 0.5 * Math.max(0, Math.min(1, fill));
        if (kinds != null) {
            if (kinds.contains("cup")) {
                f += 0.1;
            }
            if (kinds.contains("cup-tie-big")) {
                f += 0.3;
            }
        }
        return Math.min(1, f);
    }

    /**
     * Men at each goal line: {@code MAX_PER_END} scaled by the era (the row's share, 0.25 in 1900 to 1 from 1950) and
     * the size of the match, at least one wherever the era table allows the photographers at all, 0 where it does not
     * (a share of 0, or no row: 1888).
     */
    public static int perEnd(double eraShare, double matchSize) {
        if (!(eraShare > 0)) {
            return 0;
        }
        int n = (int) Math.round(MAX_PER_END * eraShare * matchSize);
        return Math.max(1, Math.min(MAX_PER_END, n));
    }

    /** What this view's match gets (default deny: no context, no row, no photographers). */
    public static Plan plan(ViewFrame view) {
        AtmosphereContext ctx = view.atmosphere();
        if (ctx == null || ctx.day() == null || !AtmosphereEmitters.allowed(view, EFFECT)) {
            return Plan.NONE;
        }
        double share = AtmosphereEmitters.share(view, EFFECT);
        double fill = CrowdLayout.groundFill(view.crowdSize(), view.crowdCapacity());
        int n = perEnd(share, sizeFactor(fill, ctx.eventKinds()));
        return n == 0 ? Plan.NONE : new Plan(n, styleOf(AtmosphereEmitters.allowed(view, BULB_EFFECT)));
    }

    // ---- places and timing (pure) ------------------------------------------------------------------------------------

    /** The goal end of an x: 0 the goal at -x, 1 the goal at +x. */
    public static int endOf(double x) {
        return x < 0 ? 0 : 1;
    }

    /** Man {@code i} of {@code n} behind goal {@code end}: spread across the goal, a little back and out of line. */
    public static Spot spot(long seed, int end, int i, int n, double halfLength) {
        long h = VfxEvents.mix(seed * 31 + SALT + end * 0x9E3779B97F4A7C15L + i * 0xBF58476D1CE4E5B9L);
        double across = (i - (n - 1) / 2.0) * STEP_M + (unit(h) - 0.5) * 0.6;
        double back = BEHIND_M + DEPTH_M * unit(VfxEvents.mix(h + 1));
        double x = (end == 0 ? -1 : 1) * (halfLength + back);
        boolean kneel = unit(VfxEvents.mix(h + 2)) < KNEEL_SHARE;
        double delay = MIN_DELAY_S + DELAY_SPREAD_S * unit(VfxEvents.mix(h + 3));
        return new Spot(end, i, x, across, kneel, delay);
    }

    /** All the men of a plan, farthest from the camera first (the draw order). */
    public static List<Spot> spots(long seed, Plan plan, double halfLength) {
        List<Spot> all = new ArrayList<>();
        for (int end = 0; end < 2 && plan.any(); end++) {
            for (int i = 0; i < plan.perEnd(); i++) {
                all.add(spot(seed, end, i, plan.perEnd(), halfLength));
            }
        }
        all.sort(Comparator.comparingDouble(Spot::y).reversed());
        return all;
    }

    /**
     * The camera of {@code s} at view time {@code now}, for a goal at {@code goalEnd} that went in at {@code goalAt}
     * (NaN or -inf: none yet). Only the men behind the goal that scored fire.
     */
    public static State state(Spot s, Style style, int goalEnd, double goalAt, double now) {
        if (Double.isNaN(goalAt) || Double.isInfinite(goalAt) || s.end() != goalEnd) {
            return State.READY;
        }
        double since = now - goalAt - s.delay();
        if (since < 0) {
            return State.READY;
        }
        if (since < style.burn()) {
            return State.FLASHING;
        }
        return since < style.burn() + style.reload() ? State.RELOADING : State.READY;
    }

    /** The flash's white 0..peak: bright at once and dying away over the burn; 0 when the camera is not flashing. */
    public static double flashAlpha(Spot s, Style style, int goalEnd, double goalAt, double now) {
        if (state(s, style, goalEnd, goalAt, now) != State.FLASHING) {
            return 0;
        }
        double k = 1 - (now - goalAt - s.delay()) / style.burn();
        return style.peak() * k * k;
    }

    private static double unit(long h) {
        return (h >>> 11) * (1.0 / (1L << 53));
    }

    // ---- smoke (the particle events) --------------------------------------------------------------------------------

    private double lastGoal = Double.NEGATIVE_INFINITY;
    private int fired;

    /** One per view: pushes the powder cloud (or the bulb's glint) of each man as he fires; call once per live frame. */
    public PressPhotographers() {
    }

    public void emit(ViewFrame view) {
        double goalAt = view.moment().startSeconds();
        if (!view.quality().on(ParticlePass.MODULE) || view.pitch() == null || Double.isInfinite(goalAt)
                || view.moment().side() == null) {
            return;
        }
        Plan plan = plan(view);
        if (!plan.any()) {
            return;
        }
        if (goalAt != lastGoal) {
            lastGoal = goalAt;
            fired = 0;
        }
        double now = view.viewSeconds();
        int end = endOf(view.moment().goalX());
        VfxCatalog.Event event = plan.style() == Style.MAGNESIUM ? VfxCatalog.Event.PRESS_MAGNESIUM
                : VfxCatalog.Event.PRESS_BULB;
        for (int i = 0; i < plan.perEnd(); i++) {
            Spot s = spot(view.vfxSeed(), end, i, plan.perEnd(), view.pitch().halfLength());
            if ((fired & (1 << i)) != 0 || now < goalAt + s.delay()) {
                continue;
            }
            fired |= 1 << i;
            if (now - goalAt - s.delay() > plan.style().burn() + 1.0) {
                continue; // a late frame or a scrub: the moment passed, no cloud out of nowhere
            }
            long seed = VfxEvents.seedOf(view.vfxSeed(), Double.doubleToLongBits(goalAt), event, end * 16 + i);
            view.vfx().push(event, s.x(), s.y(), 1.4, 1.0, end == 0 ? 0.4 : -0.4, 0, seed, goalAt + s.delay());
        }
    }

    // ---- drawing -----------------------------------------------------------------------------------------------------

    /** Metres of a man's height standing and kneeling; the camera's height on its tripod. */
    static final double STAND_M = 1.72, KNEEL_M = 1.05, CAMERA_Z = 1.25;

    /** A block of {@code wM} x {@code hM} metres, centred on x, standing on height {@code z} at ground line {@code y}. */
    private static void block(Batch batch, TextureRegion white, ViewCamera cam, double x, double y, double z,
            double wM, double hM) {
        double s = cam.scale(y);
        double w = Math.max(1, wM * s);
        batch.draw(white, (float) (cam.screenX(x, y) - w / 2), (float) cam.screenY(y, z), (float) w,
                (float) Math.max(1, hM * s));
    }

    /**
     * Draws the men, farthest first: a tripod of three dark legs, the plate camera (a box with a lens toward the
     * pitch), and the man behind it in a dark coat and cap, kneeling or standing; while he reloads the camera is
     * lowered and his head bowed over it. Returns the pieces drawn.
     */
    static int draw(Batch batch, TextureRegion white, ViewCamera cam, List<Spot> spots, Style style, int goalEnd,
            double goalAt, double now) {
        int pieces = 0;
        for (Spot s : spots) {
            double sx = cam.screenX(s.x(), s.y());
            if (sx < -60 || sx > cam.orthoWidth() + 60) {
                continue;
            }
            State st = state(s, style, goalEnd, goalAt, now);
            double dir = s.end() == 0 ? 1 : -1; // faces the pitch
            double body = s.kneeling() ? KNEEL_M : STAND_M;
            double camZ = st == State.RELOADING ? CAMERA_Z - 0.35 : CAMERA_Z;
            // tripod: two legs splayed and a centre leg
            ViewColors.set(batch, ArtMath.WOOD_DK, 1f);
            block(batch, white, cam, s.x() + dir * 0.35, s.y(), 0, 0.05, camZ);
            block(batch, white, cam, s.x() + dir * 0.55, s.y() - 0.12, 0, 0.05, camZ * 0.7);
            block(batch, white, cam, s.x() + dir * 0.15, s.y() + 0.12, 0, 0.05, camZ * 0.8);
            // the man behind it: legs, coat, head, cap
            ViewColors.set(batch, ArtMath.INK, 1f);
            block(batch, white, cam, s.x(), s.y(), 0, 0.32, body * 0.45);
            ViewColors.set(batch, ArtMath.NAVY, 1f);
            block(batch, white, cam, s.x(), s.y(), body * 0.4, 0.42, body * 0.38);
            double headZ = body * 0.78 - (st == State.RELOADING ? 0.12 : 0);
            ViewColors.set(batch, ArtMath.SKIN, 1f);
            block(batch, white, cam, s.x() + dir * 0.05, s.y(), headZ, 0.2, 0.2);
            ViewColors.set(batch, ArtMath.SOOT, 1f);
            block(batch, white, cam, s.x() + dir * 0.03, s.y(), headZ + 0.16, 0.26, 0.07);
            // the camera: a dark box on the tripod head, a lens toward the pitch, a cream bellows
            ViewColors.set(batch, ArtMath.BLACK, 1f);
            block(batch, white, cam, s.x() + dir * 0.45, s.y(), camZ, 0.34, 0.3);
            ViewColors.set(batch, ArtMath.CREAM, 1f);
            block(batch, white, cam, s.x() + dir * 0.66, s.y(), camZ + 0.08, 0.1, 0.14);
            pieces++;
        }
        ViewColors.white(batch);
        return pieces;
    }

    /**
     * The flashes of the men, over the grade: a white burst at each camera that fires now. Returns the pieces drawn.
     * {@code strength} is the juice strength (0 with Reduce motion: no flashing light at all).
     */
    static int drawFlashes(Batch batch, TextureRegion white, ViewCamera cam, List<Spot> spots, Style style,
            int goalEnd, double goalAt, double now, double strength) {
        int pieces = 0;
        if (!(strength > 0)) {
            return 0;
        }
        for (Spot s : spots) {
            double a = flashAlpha(s, style, goalEnd, goalAt, now) * Math.min(1, strength);
            if (a <= 0) {
                continue;
            }
            double dir = s.end() == 0 ? 1 : -1;
            double x = s.x() + dir * 0.7;
            double age = (now - goalAt - s.delay()) / style.burn();
            double r = style.radius() * (0.5 + 0.5 * Math.min(1, age * 3));
            ViewColors.set(batch, style.colour(), (float) a);
            block(batch, white, cam, x, s.y(), CAMERA_Z - r * 0.5 + 0.1, r * 2, r);
            block(batch, white, cam, x, s.y(), CAMERA_Z - r * 0.2 + 0.1, r * 3, r * 0.4);
            pieces++;
        }
        ViewColors.white(batch);
        return pieces;
    }
}
