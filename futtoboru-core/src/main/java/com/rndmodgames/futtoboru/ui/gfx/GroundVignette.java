package com.rndmodgames.futtoboru.ui.gfx;

import java.util.List;

import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.view.GroundStands;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * DESK-ART (Council FUT-04 G-5c): a small code-drawn picture of a ground ({@link #W} x {@link #H} art pixels), seen
 * from the near touchline across the turf: the far side's stands, pavilion, bank or ropes where the viewer's stand
 * layout puts them ({@link GroundStands#generatedFor}: the descriptor plus the works built), the ends' banks or stands
 * at the edges, and the crowd's density from the capacity. Same ground, same picture; no image files.
 */
public final class GroundVignette {

    public static final int W = 64;
    public static final int H = 28;
    /** The actor name of the club page's ground vignette (layout tests). */
    public static final String VIGNETTE_NAME = "club-ground-vignette";
    /** The row the far side stands on (top of the turf). */
    static final int GROUND_ROW = 16;
    /** A capacity at which the crowd dots are thickest (placeholder, D30). */
    static final int FULL_CAPACITY = 20000;

    /** The colours, 0xRRGGBB. */
    public record Palette(int ink, int sky, int smoke, int turf, int turfDark, int timber, int roof, int paint,
            int crowd, int line) {
    }

    private GroundVignette() {
    }

    /** The theme's palette. */
    public static Palette themePalette() {
        return new Palette(rgb("art.ink"), rgb("art.sky"), rgb("art.smoke"), rgb("art.turf"), rgb("art.turf.dark"),
                rgb("art.timber"), rgb("art.roof"), rgb("art.paint"), rgb("art.crowd"), rgb("pitch.line"));
    }

    private static int rgb(String token) {
        return com.badlogic.gdx.graphics.Color.rgb888(UiTheme.color(token));
    }

    /**
     * ARGB pixels, row-major from the top. {@code layout} may be null (an open field with ropes); {@code capacity} 0
     * when unknown.
     */
    public static int[] pixels(GroundStands.Layout layout, int capacity, Palette c) {
        int[] p = new int[W * H];
        // sky, a band of town smoke on the horizon, the turf (darker in front)
        for (int y = 0; y < H; y++) {
            int rgb = y < GROUND_ROW - 4 ? c.sky() : y < GROUND_ROW ? c.smoke() : y < H - 5 ? c.turf() : c.turfDark();
            for (int x = 0; x < W; x++) {
                p[y * W + x] = 0xFF000000 | rgb;
            }
        }
        // the far touchline
        for (int x = 2; x < W - 2; x++) {
            p[(GROUND_ROW + 2) * W + x] = 0xFF000000 | c.line();
        }
        int density = Math.max(1, Math.min(4, 1 + capacity * 4 / FULL_CAPACITY)); // 1 thin .. 4 packed
        PitchGeometry pitch = new PitchGeometry(PitchParams.defaults1888());
        // the open part of the far side first (structures stand in front of it)
        GroundStands.Section open = layout == null ? null : layout.open(GroundStands.Side.FAR);
        GroundStands.Kind openKind = layout == null ? GroundStands.Kind.ROPES : open == null ? null : open.kind;
        if (openKind == GroundStands.Kind.BANK) {
            bank(p, 2, W - 2, 4, c, density);
        } else if (openKind == GroundStands.Kind.ROPES) {
            ropes(p, 2, W - 2, c, density);
        }
        // the ends, at the edges
        if (layout != null) {
            end(p, layout, GroundStands.Side.LEFT, 0, c, density);
            end(p, layout, GroundStands.Side.RIGHT, W - 6, c, density);
            double half = GroundStands.halfSpan(GroundStands.Side.FAR, pitch);
            List<GroundStands.Section> far = layout.structures(GroundStands.Side.FAR);
            for (GroundStands.Section s : far) {
                int x0 = 2 + (int) Math.round((s.from(pitch) + half) / (2 * half) * (W - 4));
                int x1 = 2 + (int) Math.round((s.to(pitch) + half) / (2 * half) * (W - 4));
                structure(p, s, Math.max(1, x0), Math.min(W - 1, Math.max(x0 + 4, x1)), c, density);
            }
        }
        return p;
    }

    private static void set(int[] p, int x, int y, int rgb) {
        if (x >= 0 && x < W && y >= 0 && y < H) {
            p[y * W + x] = 0xFF000000 | rgb;
        }
    }

    /** A fixed hash of an art pixel, 0..255. */
    private static int mix(int x, int y) {
        int h = x * 73856093 ^ y * 19349663;
        h = (h ^ (h >>> 13)) * 0x5BD1E995;
        return (h ^ (h >>> 15)) >>> 24;
    }

    /** Is there a spectator at (x, y)? A fixed sprinkle, thicker with density 1..4. */
    private static boolean crowdAt(int x, int y, int density) {
        return mix(x, y) < density * 56;
    }

    /** The colour at (x, y) of a place that holds people: a man (a dark coat, now and then a light face) or the place. */
    private static int person(int x, int y, int density, int place, Palette c) {
        if (!crowdAt(x, y, density)) {
            return place;
        }
        return (mix(y, x) & 3) == 0 ? c.paint() : c.crowd();
    }

    /** An earth bank from x0 to x1, {@code h} rows high, sloping at both ends, people on it. */
    private static void bank(int[] p, int x0, int x1, int h, Palette c, int density) {
        for (int x = x0; x < x1; x++) {
            int rows = Math.min(h, Math.min(x - x0 + 1, x1 - x));
            for (int r = 1; r <= rows; r++) {
                int y = GROUND_ROW - r;
                set(p, x, y, r < rows ? person(x, y, density, c.turfDark(), c) : c.turfDark());
            }
        }
    }

    /** Ropes on posts with a line of people behind them. */
    private static void ropes(int[] p, int x0, int x1, Palette c, int density) {
        for (int x = x0; x < x1; x++) {
            if (crowdAt(x, 1, density)) {
                set(p, x, GROUND_ROW - 1, c.crowd());
                if (density > 2 && crowdAt(x, 2, density)) {
                    set(p, x, GROUND_ROW - 2, c.crowd());
                }
            }
            if (x % 5 == 0) {
                set(p, x, GROUND_ROW, c.timber());
                set(p, x, GROUND_ROW + 1, c.timber());
            } else {
                set(p, x, GROUND_ROW, c.ink());
            }
        }
    }

    /** An end's bank or stand, a small block at the picture's edge. */
    private static void end(int[] p, GroundStands.Layout layout, GroundStands.Side side, int x0, Palette c,
            int density) {
        boolean stand = !layout.structures(side).isEmpty();
        boolean pavilion = layout.structures(side).stream().anyMatch(s -> s.kind == GroundStands.Kind.PAVILION);
        GroundStands.Section open = layout.open(side);
        if (pavilion) { // a small painted house with a dark roof
            for (int x = x0; x < x0 + 6; x++) {
                set(p, x, GROUND_ROW - 5, c.roof());
                set(p, x, GROUND_ROW - 6, x > x0 && x < x0 + 5 ? c.roof() : c.sky());
                for (int y = GROUND_ROW - 4; y < GROUND_ROW + 1; y++) {
                    set(p, x, y, c.paint());
                }
            }
            set(p, x0 + 3, GROUND_ROW, c.ink());
        } else if (stand) {
            for (int x = x0; x < x0 + 6; x++) {
                set(p, x, GROUND_ROW - 6, c.roof());
                for (int y = GROUND_ROW - 5; y < GROUND_ROW + 1; y++) {
                    set(p, x, y, person(x, y, density, c.timber(), c));
                }
            }
        } else if (open != null && open.kind == GroundStands.Kind.BANK) {
            for (int x = x0; x < x0 + 6; x++) {
                int rows = side == GroundStands.Side.LEFT ? 6 - (x - x0) : 1 + (x - x0);
                for (int r = 0; r < rows; r++) {
                    int y = GROUND_ROW + 1 - r;
                    set(p, x, y, r > 0 ? person(x, y, density, c.turfDark(), c) : c.turfDark());
                }
            }
        }
    }

    /** A stand, grandstand or pavilion on the far side between x0 and x1. */
    private static void structure(int[] p, GroundStands.Section s, int x0, int x1, Palette c, int density) {
        int base = GROUND_ROW;
        switch (s.kind) {
        case PAVILION: {
            // a timber house painted light, a gabled roof, a dark door and two windows
            int top = base - 6;
            for (int x = x0; x < x1; x++) {
                for (int y = top; y < base + 1; y++) {
                    set(p, x, y, c.paint());
                }
            }
            int mid = (x0 + x1) / 2;
            for (int r = 0; r < 4; r++) {
                for (int x = x0 - 1 + r; x <= x1 - r; x++) {
                    set(p, x, top - 1 - r, c.roof());
                }
            }
            set(p, mid, top - 5, c.timber()); // the flagpole
            set(p, mid, top - 6, c.timber());
            set(p, mid, base, c.ink());
            set(p, mid, base - 1, c.ink());
            set(p, x0 + 1, base - 4, c.ink());
            set(p, x1 - 2, base - 4, c.ink());
            break;
        }
        case GRANDSTAND:
        case STAND: {
            boolean grand = s.kind == GroundStands.Kind.GRANDSTAND;
            int rows = (grand ? 8 : 5) + (int) Math.round(Math.min(0.4, s.share) * 5);
            int top = base - rows;
            for (int x = x0; x < x1; x++) {
                for (int y = top; y < base + 1; y++) {
                    boolean front = y == base;
                    set(p, x, y, front ? c.timber() : person(x, y, density, s.covered ? c.roof() : c.timber(), c));
                }
            }
            if (s.covered) {
                for (int x = x0 - 1; x <= x1; x++) {
                    set(p, x, top - 1, c.roof());
                }
                for (int x = x0; x < x1; x += 4) { // the roof's posts
                    for (int y = top; y < base; y++) {
                        set(p, x, y, c.ink());
                    }
                }
                if (grand) { // a pediment over the middle
                    int mid = (x0 + x1) / 2;
                    for (int r = 0; r < 3; r++) {
                        for (int x = mid - 3 + r; x <= mid + 3 - r; x++) {
                            set(p, x, top - 2 - r, c.roof());
                        }
                    }
                }
            } else {
                for (int y = top; y < base; y += 2) { // open terraces: the steps show
                    for (int x = x0; x < x1; x++) {
                        if (!crowdAt(x, y, density)) {
                            set(p, x, y, c.paint());
                        }
                    }
                }
            }
            break;
        }
        case BANK:
            bank(p, x0, x1, 4, c, density);
            break;
        default:
            ropes(p, x0, x1, c, density);
            break;
        }
    }

    /** The vignette of a ground as a crisp picture, {@code scale} design pixels per art pixel; null without a ground. */
    public static PixelPicture picture(Stadium ground, int scale) {
        if (ground == null) {
            return null;
        }
        GroundStands.Layout layout = GroundStands.generatedFor(ground);
        int capacity = ground.getCapacity() != null ? ground.getCapacity() : 0;
        int[] px = pixels(layout, capacity, themePalette());
        String key = "ground|" + ground.getDataId() + "|" + capacity + "|" + ground.getBuilt().size() + "|"
                + java.util.Arrays.hashCode(px);
        return new PixelPicture(key, px, W, H, scale);
    }
}
