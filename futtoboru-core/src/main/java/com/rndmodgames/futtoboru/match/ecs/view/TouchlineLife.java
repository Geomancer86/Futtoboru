package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.ArrayList;
import java.util.List;

/**
 * E-09 (LANE_E_HISTORY_ATMOSPHERE, MATCH_ERA_ATMOSPHERE 1.6): the touchline figures that depend on the season: the
 * officials of the day (a referee on the line until 1891-08, two linesmen after), the reporter's boy with his pigeon
 * basket (a bird goes up at half-time and full time), watchers on the wall and in the next field at big gates, and a
 * brass band on big days. Pure: every place and every motion is a function of (seed, view seconds), so the same match
 * draws the same line and a scrubbed replay agrees; nothing here touches the match or the cosmetic random source. The
 * era table is asked by {@link TouchlinePass} through {@link AtmosphereEmitters#allowed}; this class only turns the
 * answers and the quality caps into figures. All sizes, rates and counts are placeholder (D30).
 */
public final class TouchlineLife {

    /** Which sprite of the people sheet stands in for the figure, and the tint that tells him apart (placeholder art). */
    public enum Kind {
        REFEREE(0, 0x2A2622), LINESMAN(1, 0x2A2622), BOY(5, 0x8A7A5A), BANDSMAN(0, 0x6A2A2A), WATCHER(5, 0x5A5448),
        FIELD_WATCHER(5, 0x4A5240);

        /** Index into {@link TouchlinePass#PEOPLE}. */
        public final int person;
        public final int tint;

        Kind(int person, int tint) {
            this.person = person;
            this.tint = tint;
        }
    }

    /** One figure: ground position (m), height of his feet (m, on the wall), whether he walks, facing -1 = the play. */
    public record Figure(Kind kind, double x, double y, double z, boolean moving, int dir) {
    }

    /** The flying pigeon: ground position, height (m), flapping frame. */
    public record Bird(double x, double y, double z, int flap) {
    }

    /** Priority: the officials always, then the boy, the band, the near watchers, the field watchers. */
    public static final int MAX_FIGURES = 32;
    /** The wall behind the far bank and the field beyond it, metres past the far touchline. placeholder (D30) */
    static final double WALL_M = 8.2, WALL_Z = 1.7, FIELD_M = 15.5;
    /** The linesman paces his own half at this speed, m/s. placeholder (D30) */
    static final double LINESMAN_MPS = 1.4;
    /** Band: bandsmen in a row, spacing m, share of the half length it stands at. placeholder (D30) */
    static final double BAND_SPACING_M = 1.1, BAND_AT = -0.62;
    /** The bird climbs for this long, s, flying out at this speed (m/s) and climb rate (m/s). placeholder (D30) */
    static final double BIRD_S = 9, BIRD_MPS = 7, BIRD_CLIMB = 2.6;
    /** Share of the ground's capacity above which the field beyond the wall holds watchers too. placeholder (D30) */
    static final double FIELD_FILL = 0.85;
    private static final int SALT_WALL = 0x57, SALT_BAND = 0x42, SALT_OFF = 0x4F;

    /** What the era table and the quality knobs allow for this match. */
    public record Plan(boolean umpires, boolean linesmen, boolean pigeon, boolean wall, boolean band, int cap,
            int wallMax, int bandMax, double bandAt) {
        public static final Plan NONE = new Plan(false, false, false, false, false, 0, 0, 0, BAND_AT);

        /** The stock band place (GALA-02: a gala band stands nearer the centre, {@link GalaDressing#BAND_AT}). */
        public Plan(boolean umpires, boolean linesmen, boolean pigeon, boolean wall, boolean band, int cap, int wallMax,
                int bandMax) {
            this(umpires, linesmen, pigeon, wall, band, cap, wallMax, bandMax, BAND_AT);
        }
    }

    private TouchlineLife() {
    }

    /**
     * The figures of one match at view time {@code t}, at most {@code plan.cap()}.
     *
     * @param fill gate over capacity, 0..1 (0.5 when the capacity is unknown)
     */
    public static List<Figure> figures(Plan plan, long seed, double halfLength, double halfWidth, double fill,
            double t) {
        List<Figure> out = new ArrayList<>();
        int cap = Math.min(MAX_FIGURES, plan.cap());
        double hl = halfLength;
        double hw = halfWidth;
        if (plan.umpires() && out.size() < cap) {
            // the referee stood off the pitch at the touchline until 1891; the umpires work on the pitch (actors)
            out.add(new Figure(Kind.REFEREE, refereeX(seed, hl, t), hw + 0.7, 0, false, -1));
        }
        if (plan.linesmen()) {
            for (int s = 0; s < 2 && out.size() < cap; s++) {
                out.add(new Figure(Kind.LINESMAN, linesmanX(seed, s, hl, t), hw + 0.5, 0, true,
                        linesmanWest(seed, s, hl, t) ? 6 : 2));
            }
        }
        if (plan.pigeon() && out.size() < cap) {
            out.add(new Figure(Kind.BOY, 0.22 * hl + 2.6, hw + 1.2, 0, false, -1));
        }
        if (plan.band()) {
            int n = Math.min(plan.bandMax(), cap - out.size());
            for (int i = 0; i < n; i++) {
                double sway = Math.sin(t * 2.2 + i * 0.9) * 0.05;
                out.add(new Figure(Kind.BANDSMAN, plan.bandAt() * hl + i * BAND_SPACING_M + sway, hw + 1.2, 0, false, -1));
            }
        }
        if (plan.wall()) {
            int n = (int) Math.round(plan.wallMax() * Math.max(0, Math.min(1, fill)));
            n = Math.min(n, cap - out.size());
            for (int i = 0; i < n; i++) {
                boolean field = fill > FIELD_FILL && i % 3 == 2;
                double u = CrowdMoments.unit(seed, SALT_WALL, i, 1);
                double x = (-0.9 + 1.8 * u) * hl;
                double bob = 0.08 * Math.max(0, Math.sin(t * 1.7 + CrowdMoments.unit(seed, SALT_WALL, i, 2) * 6.28));
                out.add(field ? new Figure(Kind.FIELD_WATCHER, x, hw + FIELD_M, 0, false, -1)
                        : new Figure(Kind.WATCHER, x, hw + WALL_M, WALL_Z + bob, false, -1));
            }
        }
        return out;
    }

    /** The referee shifts a little along the line, a slow function of the clock. */
    static double refereeX(long seed, double hl, double t) {
        double u = CrowdMoments.unit(seed, SALT_OFF, 0, 1);
        return (-0.1 + 0.2 * u) * hl + 3.0 * Math.sin(t * 0.07 + u * 6.28);
    }

    /** A linesman paces up and down his own half of the touchline (side 0 the west half, 1 the east). */
    static double linesmanX(long seed, int side, double hl, double t) {
        double a = side == 0 ? -hl : 0;
        double span = hl;
        double phase = CrowdMoments.unit(seed, SALT_OFF, 1 + side, 1) * 2 * span;
        double s = (t * LINESMAN_MPS + phase) % (2 * span);
        return a + (s < span ? s : 2 * span - s);
    }

    static boolean linesmanWest(long seed, int side, double hl, double t) {
        double span = hl;
        double phase = CrowdMoments.unit(seed, SALT_OFF, 1 + side, 1) * 2 * span;
        return (t * LINESMAN_MPS + phase) % (2 * span) >= span;
    }

    /** The pigeon {@code since} seconds after its release from the basket at (x0, y0); null before or after its flight. */
    public static Bird bird(long seed, double x0, double y0, double since) {
        if (!(since >= 0) || since > BIRD_S) {
            return null;
        }
        double dir = CrowdMoments.unit(seed, SALT_BAND, 9, 1) < 0.5 ? -1 : 1;
        double a = (CrowdMoments.unit(seed, SALT_BAND, 9, 2) - 0.5) * 0.6;
        double x = x0 + dir * Math.cos(a) * BIRD_MPS * since * 0.5;
        double y = y0 + Math.sin(a) * BIRD_MPS * since;
        double z = 1.0 + BIRD_CLIMB * since;
        return new Bird(x, y + 3 * since, z, (int) Math.floor(since * 10) & 1);
    }
}
