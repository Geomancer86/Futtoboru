package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.ArrayList;
import java.util.List;

/**
 * VIEW-HAWKERS (MATCH_ERA_ATMOSPHERE 1.6): the vendors who walk the terrace aisles crying their wares: pies and drinks
 * from a tray or a basket, later match cards and programmes (generic wares only, never a brand). They are busy before
 * kick-off and at the interval, thin on the ground during play and gone after the whistle. Pure: every place and
 * every motion is a function of (seed, view seconds, phase), so a replay scrubbed to any minute draws the same
 * vendors; nothing here touches the match or a random source. The era table is asked by {@link TouchlinePass}
 * through {@link AtmosphereEmitters#allowed}; this class turns the answers into figures. All numbers are placeholder (D30).
 */
public final class HawkerLife {

    /** What a vendor carries (the art tints the tray by this). */
    public enum Ware {
        PIES(0x9A6A3A), DRINKS(0x5A6A70), CARDS(0xD8D0B8), PROGRAMMES(0xC8B890);

        public final int tint;

        Ware(int tint) {
            this.tint = tint;
        }
    }

    /** Where the match is: the vendors work the breaks. */
    public enum Phase {
        PLAY, BREAK, OVER
    }

    /** One vendor: ground position (m), height of his feet on the terrace (m), facing (compass index) and his ware. */
    public record Hawker(Ware ware, double x, double y, double z, int dir, boolean shortJacket) {
    }

    /** What the era table and the quality knobs allow for this match. */
    public record Plan(boolean pies, boolean cards, boolean programmes, int cap, boolean shortJackets) {
        public static final Plan NONE = new Plan(false, false, false, 0);

        /** A plan in the early coat and apron. */
        public Plan(boolean pies, boolean cards, boolean programmes, int cap) {
            this(pies, cards, programmes, cap, false);
        }
    }

    /** Most vendors on a ground at once. placeholder (D30) */
    public static final int MAX = 5;
    /** The terrace the aisles climb: first row this far past the far touchline, last row, metres; rise per metre. placeholder (D30) */
    static final double AISLE_NEAR_M = 3.4, AISLE_FAR_M = 7.2, RISE = 0.45;
    /** A vendor strolls along his aisle at this speed, m/s. placeholder (D30) */
    static final double STROLL_MPS = 0.5;
    /** Gate share above which one more vendor works a break, and below which none work the play. placeholder (D30) */
    static final double BUSY_FILL = 0.6, PLAY_FILL = 0.3;
    /** The aisles, as shares of the half length. placeholder (D30) */
    static final double[] AISLES = { -0.62, -0.24, 0.18, 0.56, 0.84 };
    private static final int SALT_AISLE = 0x48, SALT_PHASE = 0x50;

    private HawkerLife() {
    }

    private static int food(Plan plan, Phase phase, double fill) {
        if (!plan.pies() || phase == Phase.OVER) {
            return 0;
        }
        return phase == Phase.BREAK ? (fill > BUSY_FILL ? 3 : 2) : (fill >= PLAY_FILL ? 1 : 0);
    }

    /** How many vendors work this phase: 2-3 pie and drink sellers at a break plus a card and a programme boy; fewer in play. */
    public static int count(Plan plan, Phase phase, double fill) {
        if (phase == Phase.OVER) {
            return 0;
        }
        int extra = phase == Phase.BREAK ? (plan.cards() ? 1 : 0) + (plan.programmes() ? 1 : 0)
                : (!plan.pies() && fill >= PLAY_FILL && (plan.cards() || plan.programmes()) ? 1 : 0);
        return Math.min(Math.min(food(plan, phase, fill) + extra, MAX), Math.max(0, plan.cap()));
    }

    /** The vendors of one match at view time {@code t}. */
    public static List<Hawker> figures(Plan plan, Phase phase, long seed, double halfLength, double halfWidth,
            double fill, double t) {
        List<Hawker> out = new ArrayList<>();
        int n = count(plan, phase, fill);
        int foodSlots = food(plan, phase, fill);
        for (int i = 0; i < n; i++) {
            Ware ware;
            if (i < foodSlots) {
                ware = i % 2 == 0 ? Ware.PIES : Ware.DRINKS;
            } else {
                boolean card = plan.cards() && (!plan.programmes() || (i - foodSlots) % 2 == 0);
                ware = card ? Ware.CARDS : Ware.PROGRAMMES;
            }
            // a vendor keeps his own aisle whatever the phase, so one who stays through the play does not jump
            int aisle = (int) (CrowdMoments.unit(seed, SALT_AISLE, i, 1) * AISLES.length) % AISLES.length;
            double span = AISLE_FAR_M - AISLE_NEAR_M;
            double start = CrowdMoments.unit(seed, SALT_PHASE, i, 1) * 2 * span;
            double s = (t * STROLL_MPS + start) % (2 * span);
            boolean up = s < span;
            double along = up ? s : 2 * span - s;
            double y = halfWidth + AISLE_NEAR_M + along;
            double z = (y - halfWidth - AISLE_NEAR_M) * RISE;
            double x = AISLES[(aisle + i) % AISLES.length] * halfLength + 0.4 * Math.sin(t * 0.6 + i * 1.7);
            // up the terrace he faces away from the pitch (N, 4), back down he faces it (S, 0)
            out.add(new Hawker(ware, x, y, z, up ? 4 : 0, plan.shortJackets()));
        }
        return out;
    }
}
