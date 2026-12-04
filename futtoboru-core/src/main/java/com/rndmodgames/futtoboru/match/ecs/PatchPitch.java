package com.rndmodgames.futtoboru.match.ecs;

import com.rndmodgames.futtoboru.engine.random.SplittableRandomSource;

/**
 * A-10 pitch patches (FUT-03, option C, after the wind): the ground is not one surface. A coarse grid of
 * {@link #COLS} x {@link #ROWS} cells over the pitch, each with a {@link Patch}: the goalmouths and the centre are worn
 * bare by play, a few hollows hold water, a few crowns drain. The layout is a pure function of the ground's seed, so a
 * ground has the same patches every match; what a patch does depends on the day's surface:
 * <ul>
 * <li>a firm (DRY) or frozen day: one surface everywhere, as before;</li>
 * <li>a WET day: worn ground and hollows are MUDDY, crowns are DRY (firm);</li>
 * <li>a MUDDY day: crowns are WET, the rest MUDDY.</li>
 * </ul>
 * The ball's bounce and roll and the men's footing read {@link #surfaceAt} (ball system, launch planner, locomotion),
 * so a patch changes both. Layout and mapping are placeholders (D30) until a sourced ground model; the viewer draws
 * these cells read only (PatchTint). Deterministic and allocation-free: the cell surfaces are fixed at construction.
 */
public final class PatchPitch implements PitchConditions {

    public static final int COLS = 11, ROWS = 7;
    /** One hollow and one crown in this many cells (by the seed's hash), placeholder D30. */
    static final int HOLLOW_EVERY = 9, CROWN_EVERY = 9;

    /** What a cell of the ground is like. */
    public enum Patch {
        /** Ordinary turf. */
        FIRM,
        /** Worn bare by play: the goalmouths and the centre. */
        WORN,
        /** A hollow that holds water. */
        HOLLOW,
        /** A crown that drains. */
        CROWN
    }

    private final PitchConditions day;
    private final long groundSeed;
    private final double halfLength, halfWidth;
    private final Patch[] patches;
    private final Surface[] surfaces;

    private PatchPitch(PitchConditions day, long groundSeed, double halfLength, double halfWidth, boolean[] bare) {
        this.day = day;
        this.groundSeed = groundSeed;
        this.halfLength = halfLength;
        this.halfWidth = halfWidth;
        this.patches = bare == null ? layout(groundSeed) : layout(groundSeed, bare);
        Surface base = day.surfaceAt(0, 0);
        this.surfaces = new Surface[patches.length];
        for (int k = 0; k < patches.length; k++) {
            surfaces[k] = surface(base, patches[k]);
        }
    }

    /**
     * The day's ground with the patches of ground {@code groundSeed}, on a pitch of these half sizes (m). A day on
     * which no patch differs (firm or frozen) gives {@code day} back unchanged, so the uniform fast paths stay.
     * Only a {@link UniformPitch} day is patched; any other conditions are returned as they are.
     */
    public static PitchConditions of(PitchConditions day, long groundSeed, double halfLength, double halfWidth) {
        return of(day, groundSeed, halfLength, halfWidth, null);
    }

    /**
     * PITCH-01b: as {@link #of(PitchConditions, long, double, double)} on a ground whose season wear is known:
     * {@code bare[r * COLS + c]} says which cells are worn bare (WEAR-01's {@code Turf}, same grid). Those cells are
     * the WORN ones, wherever they are; the rest keep the ground's hollows, crowns and firm turf. Null: the A-10
     * layout (goalmouths and centre worn).
     */
    public static PitchConditions of(PitchConditions day, long groundSeed, double halfLength, double halfWidth,
            boolean[] bare) {
        if (bare != null && bare.length != COLS * ROWS) {
            throw new IllegalArgumentException("bare cells " + bare.length);
        }
        if (day == null || !(halfLength > 0 && halfWidth > 0)) {
            throw new IllegalArgumentException("day " + day + ", " + halfLength + " x " + halfWidth);
        }
        if (!(day instanceof UniformPitch u) || u.surface() == Surface.DRY || u.surface() == Surface.FROZEN) {
            return day;
        }
        return new PatchPitch(day, groundSeed, halfLength, halfWidth, bare);
    }

    /** The cell layout of a ground, row by row (row 0 at y = -halfWidth, column 0 at the WEST goal). */
    public static Patch[] layout(long groundSeed) {
        Patch[] out = new Patch[COLS * ROWS];
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                boolean goalmouth = (c == 0 || c == COLS - 1) && r >= 2 && r <= ROWS - 3;
                boolean centre = c == COLS / 2 && r == ROWS / 2;
                Patch p = Patch.FIRM;
                if (goalmouth || centre) {
                    p = Patch.WORN;
                } else {
                    long h = SplittableRandomSource.mix64(groundSeed
                            + (r * COLS + c + 1L) * SplittableRandomSource.GOLDEN_GAMMA) >>> 1;
                    int k = (int) (h % (HOLLOW_EVERY * CROWN_EVERY));
                    if (k % HOLLOW_EVERY == 0) {
                        p = Patch.HOLLOW;
                    } else if (k / HOLLOW_EVERY == 0) {
                        p = Patch.CROWN;
                    }
                }
                out[r * COLS + c] = p;
            }
        }
        return out;
    }

    /**
     * PITCH-01b: the cell layout of a ground with its season's wear: a bare cell is WORN, any other is the A-10
     * layout's hollow, crown or firm turf (its goalmouths and centre count as firm until they are worn bare).
     */
    public static Patch[] layout(long groundSeed, boolean[] bare) {
        Patch[] out = layout(groundSeed);
        for (int k = 0; k < out.length; k++) {
            if (bare[k]) {
                out[k] = Patch.WORN;
            } else if (out[k] == Patch.WORN) {
                out[k] = Patch.FIRM;
            }
        }
        return out;
    }

    /** The surface of a patch on a day whose surface is {@code base}. */
    public static Surface surface(Surface base, Patch p) {
        switch (base) {
            case WET:
                return p == Patch.WORN || p == Patch.HOLLOW ? Surface.MUDDY : p == Patch.CROWN ? Surface.DRY : base;
            case MUDDY:
                return p == Patch.CROWN ? Surface.WET : base;
            default:
                return base;
        }
    }

    private int cell(double x, double y) {
        int c = (int) ((x + halfLength) / (2 * halfLength) * COLS);
        int r = (int) ((y + halfWidth) / (2 * halfWidth) * ROWS);
        c = c < 0 ? 0 : (c >= COLS ? COLS - 1 : c);
        r = r < 0 ? 0 : (r >= ROWS ? ROWS - 1 : r);
        return r * COLS + c;
    }

    @Override
    public Surface surfaceAt(double x, double y) {
        return surfaces[cell(x, y)];
    }

    /** The patch under (x, y), m from the centre spot (the view may draw it). */
    public Patch patchAt(double x, double y) {
        return patches[cell(x, y)];
    }

    @Override
    public double wetness() {
        return day.wetness();
    }

    /** The day's ground without the patches (the match report describes the day). */
    public PitchConditions day() {
        return day;
    }

    public long groundSeed() {
        return groundSeed;
    }
}
