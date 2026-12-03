package com.rndmodgames.futtoboru.match.ecs.view;

import com.rndmodgames.futtoboru.match.ecs.PatchPitch;
import com.rndmodgames.futtoboru.match.ecs.Surface;

/**
 * A-10 view: the tint of the sim's pitch patches (the 11 x 7 grid of {@link PatchPitch}) over the drawn ground. Read
 * only: the cells come from {@link PatchPitch#layout} and {@link PatchPitch#surface} for the ground's seed and the day's
 * surface, the very functions the physics reads, so a muddy hollow looks muddy where the ball drags. A cell wetter than
 * the day is dark mud, a cell firmer than the day a lighter dry crown; between cell centres the tint is blended with a
 * smoothstep, so the edges are soft. Closed form: {@link #level} and {@link #alpha} allocate nothing, and the table is
 * rebuilt only when the ground or the day changes. Placeholder look (D30).
 */
public final class PatchTint {

    /** Dark wet earth of a cell wetter than the day. */
    public static final int MUD = 0x3E2F1C;
    /** Lighter, drier turf of a cell firmer than the day. */
    public static final int FIRM = 0x8E9A55;
    /** Strongest alpha of the mud and of the firm tint (before the quality and build-up scaling). placeholder (D30) */
    static final float MUD_ALPHA = 0.42f, FIRM_ALPHA = 0.22f;

    private final float[] level = new float[PatchPitch.COLS * PatchPitch.ROWS];
    private long seed;
    private Surface base;
    private boolean built;
    private boolean any;

    /** (Re)builds the cell table when the ground or the day's surface changed; true when the ground has any patch. */
    public boolean prepare(long groundSeed, Surface day) {
        if (!built || seed != groundSeed || base != day) {
            seed = groundSeed;
            base = day;
            built = true;
            any = false;
            PatchPitch.Patch[] cells = PatchPitch.layout(groundSeed);
            for (int k = 0; k < cells.length; k++) {
                level[k] = rank(PatchPitch.surface(day, cells[k])) - rank(day);
                any |= level[k] != 0;
            }
        }
        return any;
    }

    private static int rank(Surface s) {
        return s == Surface.WET ? 1 : s == Surface.MUDDY ? 2 : 0;
    }

    /** The cell value (-2 firmer .. +2 wetter than the day) of column c, row r (0 = WEST goal, row 0 at -halfWidth). */
    public float cell(int c, int r) {
        return level[r * PatchPitch.COLS + c];
    }

    /** Smoothly blended level -2..2 at a ground point of a pitch of these half sizes (m); 0 outside the pitch. */
    public float level(double wx, double wy, double halfLength, double halfWidth) {
        if (Math.abs(wx) > halfLength || Math.abs(wy) > halfWidth) {
            return 0;
        }
        double gx = (wx + halfLength) / (2 * halfLength) * PatchPitch.COLS - 0.5;
        double gy = (wy + halfWidth) / (2 * halfWidth) * PatchPitch.ROWS - 0.5;
        int c0 = (int) Math.floor(gx), r0 = (int) Math.floor(gy);
        double fx = smooth(gx - c0), fy = smooth(gy - r0);
        int c1 = Math.max(0, Math.min(PatchPitch.COLS - 1, c0 + 1)), r1 = Math.max(0, Math.min(PatchPitch.ROWS - 1, r0 + 1));
        c0 = Math.max(0, Math.min(PatchPitch.COLS - 1, c0));
        r0 = Math.max(0, Math.min(PatchPitch.ROWS - 1, r0));
        double top = cell(c0, r0) * (1 - fx) + cell(c1, r0) * fx;
        double bottom = cell(c0, r1) * (1 - fx) + cell(c1, r1) * fx;
        return (float) (top * (1 - fy) + bottom * fy);
    }

    /** Alpha of the tint for a blended level, scaled by {@code strength} 0..1; the colour is {@link #colour}. */
    public static float alpha(float level, float strength) {
        return level > 0 ? Math.min(1, level) * MUD_ALPHA * strength : Math.min(1, -level) * FIRM_ALPHA * strength;
    }

    public static int colour(float level) {
        return level > 0 ? MUD : FIRM;
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }
}
