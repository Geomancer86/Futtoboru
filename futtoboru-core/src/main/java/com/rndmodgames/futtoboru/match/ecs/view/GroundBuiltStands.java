package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.GroundBuilt;
import com.rndmodgames.futtoboru.engine.grounds.GroundWorks;
import com.rndmodgames.futtoboru.match.ecs.view.GroundStands.Kind;
import com.rndmodgames.futtoboru.match.ecs.view.GroundStands.Layout;
import com.rndmodgames.futtoboru.match.ecs.view.GroundStands.Section;
import com.rndmodgames.futtoboru.match.ecs.view.GroundStands.Side;

/**
 * GRD-VIS: the static stands descriptor ({@link GroundStands}) merged with the works a ground has had built
 * ({@link GroundBuilt}): a stand or press seats appear as a covered structure on the side they went up on, banking
 * turns that side's open part into a bank, fencing adds to its open part; each adds its places, and the shares are
 * made again over the new capacity so they add up to 1. A ground with no descriptor gets a generated one sized to its
 * capacity (FIX-VIEW-CROWD, placeholder D30): a small ground all four sides open, from {@link #BIG_GROUND} a covered
 * grandstand on the far side, from {@link #BOWL_GROUND} a bowl of stands on every side, and the terraces go deeper as
 * the capacity grows ({@link #depthFor}). View only, built once per match, never per frame.
 */
public final class GroundBuiltStands {

    /** Length along the side of a new stand and of the press seats, metres (placeholders, D30). */
    static final double STAND_LENGTH_M = 30;
    static final double PRESS_LENGTH_M = 8;
    /** Where a new structure is tried along its side, -1..1, in turn. */
    private static final double[] AT = { 0, -0.5, 0.5, -0.75, 0.75, -0.25, 0.25 };
    /** The shares of a generated ground (far, near, left, right; placeholders, D30). */
    private static final double[] BARE = { 0.2, 0.2, 0.3, 0.3 };
    /** FIX-VIEW-CROWD: from this capacity a generated ground has a far grandstand (placeholder, D30). */
    public static final int BIG_GROUND = 15_000;
    /** FIX-VIEW-CROWD: from this capacity a generated ground is a bowl of stands (placeholder, D30). */
    public static final int BOWL_GROUND = 30_000;
    /** FIX-VIEW-CROWD: the deepest a generated ground's terraces go against a section's rows (placeholder, D30). */
    static final double MAX_DEPTH = 2.2;

    /** FIX-VIEW-CROWD: how deep a generated ground's sections are: sqrt(capacity / 8,000), 1 to {@link #MAX_DEPTH}. */
    public static double depthFor(int capacity) {
        return Math.max(1, Math.min(MAX_DEPTH, Math.sqrt(capacity / (double) CrowdLayout.FALLBACK_CAPACITY)));
    }

    private GroundBuiltStands() {
    }

    /** A working section: people instead of a share, so works add plainly. */
    private static final class Part {
        final Side side;
        Kind kind;
        boolean covered;
        double at;
        double length;
        double people;

        Part(Side side, Kind kind, boolean covered, double at, double length, double people) {
            this.side = side;
            this.kind = kind;
            this.covered = covered;
            this.at = at;
            this.length = length;
            this.people = people;
        }

        boolean open() {
            return Double.isNaN(length);
        }
    }

    /**
     * The layout of a ground: {@code base} (the descriptor, or null for none) with {@code built} on it, at a ground of
     * {@code capacity} now (the places of the works included).
     */
    public static Layout merge(String groundId, Layout base, int capacity, List<GroundBuilt> built) {
        int added = 0;
        for (GroundBuilt b : built) {
            added += Math.max(0, b.getPlaces());
        }
        double before = Math.max(1, (capacity > 0 ? capacity : CrowdLayout.FALLBACK_CAPACITY) - added);
        List<Part> parts = new ArrayList<>();
        int size = capacity > 0 ? capacity : CrowdLayout.FALLBACK_CAPACITY;
        if (base == null) {
            generated(parts, (int) before, before);
        } else {
            for (Section s : base.sections()) {
                parts.add(new Part(s.side, s.kind, s.covered, s.at, s.length, s.share * before));
            }
        }
        for (GroundBuilt b : built) {
            apply(parts, b);
        }
        double total = 0;
        for (Part p : parts) {
            total += p.people;
        }
        // FIX-VIEW-CROWD: a generated ground's terraces go back with its size (the near line stays thin over the play)
        double depth = base == null ? depthFor(size) : 1;
        List<Section> out = new ArrayList<>();
        for (Side side : Side.values()) { // structures of a side first, then its open part
            for (int pass = 0; pass < 2; pass++) {
                for (Part p : parts) {
                    if (p.side == side && p.open() == (pass == 1)) {
                        out.add(new Section(out.size(), p.side, p.kind, p.covered, p.at, p.length,
                                total > 0 ? p.people / total : 0, side == Side.NEAR ? 1 : depth));
                    }
                }
            }
        }
        return new Layout(groundId, base == null || base.placeholder, out);
    }

    /**
     * FIX-VIEW-CROWD: the sections of a ground with no descriptor, by its capacity (placeholder shapes and shares, D30):
     * under {@link #BIG_GROUND} all four sides open (ropes on the touchlines, banks at the ends); from it a covered
     * grandstand along the middle of the far side; from {@link #BOWL_GROUND} a bowl: a long far grandstand, a stand on
     * the near side and terraced stands behind both goals, little left in the open.
     */
    private static void generated(List<Part> parts, int capacity, double people) {
        Side[] sides = Side.values();
        if (capacity < BIG_GROUND) {
            for (int i = 0; i < sides.length; i++) {
                parts.add(new Part(sides[i], sides[i].end() ? Kind.BANK : Kind.ROPES, false, 0, Double.NaN,
                        BARE[i] * people));
            }
            return;
        }
        if (capacity < BOWL_GROUND) {
            parts.add(new Part(Side.FAR, Kind.GRANDSTAND, true, 0, 60, 0.25 * people));
            parts.add(new Part(Side.FAR, Kind.BANK, false, 0, Double.NaN, 0.10 * people));
            parts.add(new Part(Side.NEAR, Kind.ROPES, false, 0, Double.NaN, 0.15 * people));
            parts.add(new Part(Side.LEFT, Kind.BANK, false, 0, Double.NaN, 0.25 * people));
            parts.add(new Part(Side.RIGHT, Kind.BANK, false, 0, Double.NaN, 0.25 * people));
            return;
        }
        parts.add(new Part(Side.FAR, Kind.GRANDSTAND, true, 0, 100, 0.30 * people));
        parts.add(new Part(Side.FAR, Kind.BANK, false, 0, Double.NaN, 0.05 * people));
        parts.add(new Part(Side.NEAR, Kind.STAND, false, 0, 100, 0.15 * people));
        parts.add(new Part(Side.NEAR, Kind.ROPES, false, 0, Double.NaN, 0.02 * people));
        for (Side end : new Side[] { Side.LEFT, Side.RIGHT }) {
            parts.add(new Part(end, Kind.STAND, false, 0, 56, 0.22 * people));
            parts.add(new Part(end, Kind.BANK, false, 0, Double.NaN, 0.02 * people));
        }
    }

    private static void apply(List<Part> parts, GroundBuilt b) {
        Side side = side(b.getSide());
        int places = Math.max(0, b.getPlaces());
        if (side == null || places == 0 || b.getKind() == null) {
            return;
        }
        switch (b.getKind()) {
            case GroundWorks.STAND -> structure(parts, side, STAND_LENGTH_M, places);
            case GroundWorks.PRESS -> structure(parts, side, PRESS_LENGTH_M, places);
            case GroundWorks.BANKING -> {
                Part open = open(parts, side);
                open.kind = Kind.BANK;
                open.people += places;
            }
            case GroundWorks.FENCING -> open(parts, side).people += places;
            default -> {
            }
        }
    }

    /** A new covered stand where there is room on the side, else its places go to what is there. */
    private static void structure(List<Part> parts, Side side, double length, int places) {
        double half = side.end() ? GroundStands.NOMINAL_END_HALF_M : GroundStands.NOMINAL_TOUCHLINE_HALF_M;
        for (double at : AT) {
            double a = at * half - length / 2;
            double z = at * half + length / 2;
            if (a < -half || z > half) {
                continue;
            }
            boolean free = true;
            for (Part p : parts) {
                if (p.side == side && !p.open() && a < p.at * half + p.length / 2 && z > p.at * half - p.length / 2) {
                    free = false;
                    break;
                }
            }
            if (free) {
                parts.add(new Part(side, Kind.STAND, true, at, length, places));
                return;
            }
        }
        Part best = null; // no room: the side's biggest structure grows, else its open part
        for (Part p : parts) {
            if (p.side == side && !p.open() && (best == null || p.people > best.people)) {
                best = p;
            }
        }
        (best != null ? best : open(parts, side)).people += places;
    }

    private static Part open(List<Part> parts, Side side) {
        for (Part p : parts) {
            if (p.side == side && p.open()) {
                return p;
            }
        }
        Part p = new Part(side, Kind.ROPES, false, 0, Double.NaN, 0);
        parts.add(p);
        return p;
    }

    private static Side side(String name) {
        if (name != null) {
            for (Side s : Side.values()) {
                if (s.name().equals(name)) {
                    return s;
                }
            }
        }
        return null;
    }

    /**
     * The side a new work of {@code kind} goes up on (a {@link Side} name): of the sides that suit it (a bank on an
     * end, fencing and press seats on a touchline, a stand anywhere) the one with least covered share; ties by the
     * order near, left, right, far (placeholder rule, D30).
     */
    public static String pickSide(Layout layout, String kind) {
        Side[] order = GroundWorks.BANKING.equals(kind) ? new Side[] { Side.LEFT, Side.RIGHT }
                : GroundWorks.FENCING.equals(kind) || GroundWorks.PRESS.equals(kind)
                        ? new Side[] { Side.NEAR, Side.FAR }
                        : new Side[] { Side.NEAR, Side.LEFT, Side.RIGHT, Side.FAR };
        Side best = order[0];
        double least = Double.MAX_VALUE;
        for (Side s : order) {
            double cover = 0;
            if (layout != null) {
                for (Section sec : layout.structures(s)) {
                    cover += sec.covered ? sec.share : 0;
                }
            }
            if (cover < least - 1e-9) {
                least = cover;
                best = s;
            }
        }
        return best.name();
    }
}
