package com.rndmodgames.futtoboru.ui;

/**
 * TB-R1: where a full pitch's markings stand, in metres, and how that pitch fits a board box. Pure arithmetic (no
 * libGDX, no GL), so the proportions are unit-tested. Pitch frame: x across from the left touchline (0..68), y up
 * from the own goal line (0..105); the run-off is the margin around the pitch the board also shows.
 */
public final class PitchGeometry {

    public static final float WIDTH = 68f, LENGTH = 105f;
    /** the margin around the pitch: beside the touchlines and behind the goal lines */
    public static final float RUNOFF_SIDE = 4f, RUNOFF_END = 5f;
    public static final float AREA_WIDTH = 40.32f, AREA_DEPTH = 16.5f;
    public static final float SIX_WIDTH = 18.32f, SIX_DEPTH = 5.5f;
    public static final float SPOT = 11f, CIRCLE = 9.15f, CENTRE_SPOT = 0.45f, PEN_SPOT = 0.4f;
    public static final float GOAL_WIDTH = 7.32f, GOAL_DEPTH = 2f, CORNER = 1f;
    /** the whole drawn box: pitch plus run-off */
    public static final float BOX_WIDTH = WIDTH + 2 * RUNOFF_SIDE, BOX_LENGTH = LENGTH + 2 * RUNOFF_END;

    /** how far up the pitch (share of its length) the keeper's spot and the front line's spot stand on the board */
    public static final float KEEPER_AT = 0.08f, FRONT_AT = 0.70f;
    /** how far a lateral of 1 reaches from the middle (share of the pitch width) */
    public static final float LATERAL_REACH = 0.40f;

    /** the board box a pitch fits into: the pitch's rectangle inside it (y up) and the pixels per metre */
    public record Fit(float scale, float boxX, float boxY, float boxW, float boxH, float pitchX, float pitchY,
            float pitchW, float pitchH) {
        /** board x of a pitch x in metres */
        public float x(float metres) {
            return pitchX + metres * scale;
        }

        /** board y of a pitch y in metres (0 = own goal line) */
        public float y(float metres) {
            return pitchY + metres * scale;
        }
    }

    private PitchGeometry() {
    }

    /** the largest pitch-with-run-off that fits a {@code w} x {@code h} box, centred in it */
    public static Fit fit(float w, float h) {
        float s = Math.max(0f, Math.min(w / BOX_WIDTH, h / BOX_LENGTH));
        float bw = BOX_WIDTH * s, bh = BOX_LENGTH * s;
        float bx = (w - bw) / 2f, by = (h - bh) / 2f;
        return new Fit(s, bx, by, bw, bh, bx + RUNOFF_SIDE * s, by + RUNOFF_END * s, WIDTH * s, LENGTH * s);
    }

    /** the board x of a lateral (-1..1, positive to the left when attacking) */
    public static float xOfLateral(Fit f, double lateral) {
        return f.pitchX() + f.pitchW() * (0.5f - (float) lateral * LATERAL_REACH);
    }

    /** the board y of a depth (0 = keeper's spot, 1 = the front line's) */
    public static float yOfDepth(Fit f, double depth) {
        return f.pitchY() + f.pitchH() * (KEEPER_AT + (float) depth * (FRONT_AT - KEEPER_AT));
    }
}
