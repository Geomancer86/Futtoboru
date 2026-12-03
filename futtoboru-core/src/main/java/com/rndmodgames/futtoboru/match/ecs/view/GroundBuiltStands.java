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
 * made again over the new capacity so they add up to 1. A ground with no descriptor gets a generated one (all four
 * sides open, placeholder D30). View only, built once per match, never per frame.
 */
public final class GroundBuiltStands {

    /** Length along the side of a new stand and of the press seats, metres (placeholders, D30). */
    static final double STAND_LENGTH_M = 30;
    static final double PRESS_LENGTH_M = 8;
    /** Where a new structure is tried along its side, -1..1, in turn. */
    private static final double[] AT = { 0, -0.5, 0.5, -0.75, 0.75, -0.25, 0.25 };
    /** The shares of a generated ground (far, near, left, right; placeholders, D30). */
    private static final double[] BARE = { 0.2, 0.2, 0.3, 0.3 };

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
        if (base == null) {
            Side[] sides = Side.values();
            for (int i = 0; i < sides.length; i++) {
                parts.add(new Part(sides[i], sides[i].end() ? Kind.BANK : Kind.ROPES, false, 0, Double.NaN,
                        BARE[i] * before));
            }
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
        List<Section> out = new ArrayList<>();
        for (Side side : Side.values()) { // structures of a side first, then its open part
            for (int pass = 0; pass < 2; pass++) {
                for (Part p : parts) {
                    if (p.side == side && p.open() == (pass == 1)) {
                        out.add(new Section(out.size(), p.side, p.kind, p.covered, p.at, p.length,
                                total > 0 ? p.people / total : 0));
                    }
                }
            }
        }
        return new Layout(groundId, base == null || base.placeholder, out);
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
