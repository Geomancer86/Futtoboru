package com.rndmodgames.futtoboru.ui.gfx;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.match.ecs.view.KitColours;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * DESK-ART (Council FUT-04 G-5a): a club's crest, code-drawn: a small heater shield or roundel ({@link #W} x
 * {@link #H} art pixels) filled with the club's shirt pattern from the pitch kit ({@link ClubKits}), with one simple
 * charge on it (a pale, a hoop, a cross, a star or the club's initials) picked by a hash of the club's data id, and a
 * one-pixel ink rim. No Random, no image files: the same club always gets the same crest. A club without a kit sheet
 * gets a kit hashed from the period's shirt colours, so it still has a crest of its own. These are game marks, not the
 * clubs' historical badges (most clubs of 1888 wore none).
 */
public final class ClubCrest {

    public static final int W = 16;
    public static final int H = 18;

    /** The actor name of a club page's header crest (layout tests). */
    public static final String CREST_NAME = "club-crest";

    public static final int SHIELD = 0, ROUNDEL = 1;
    public static final int PALE = 0, HOOP = 1, CROSS = 2, STAR = 3, INITIALS = 4;
    static final int CHARGES = 5;

    /** Shirt tones of the 1888-89 kits, for a club with no kit sheet. */
    private static final int[] PERIOD_TONES = {0xA82C28, 0x4A62A0, 0x2C3456, 0x1C1A1C, 0x603C2A, 0x8CB0D6, 0xC48C3A,
        0x6A3C86, 0x3A7A3A, 0xE8E4D6};

    /** A 3x5 pixel letter, rows top to bottom, bit 2 = left column. */
    private static final int[][] GLYPHS = {
        {2, 5, 7, 5, 5}, {6, 5, 6, 5, 6}, {3, 4, 4, 4, 3}, {6, 5, 5, 5, 6}, {7, 4, 6, 4, 7}, {7, 4, 6, 4, 4},
        {3, 4, 5, 5, 3}, {5, 5, 7, 5, 5}, {7, 2, 2, 2, 7}, {1, 1, 1, 5, 2}, {5, 5, 6, 5, 5}, {4, 4, 4, 4, 7},
        {5, 7, 7, 5, 5}, {6, 5, 5, 5, 5}, {2, 5, 5, 5, 2}, {6, 5, 6, 4, 4}, {2, 5, 5, 6, 3}, {6, 5, 6, 5, 5},
        {3, 4, 2, 1, 6}, {7, 2, 2, 2, 2}, {5, 5, 5, 5, 7}, {5, 5, 5, 5, 2}, {5, 5, 7, 7, 5}, {5, 5, 2, 5, 5},
        {5, 5, 2, 2, 2}, {7, 1, 2, 4, 7}};

    private static final String[] STAR_SHAPE = {
        "..#..",
        ".###.",
        "#####",
        ".###.",
        ".#.#.",
    };

    private ClubCrest() {
    }

    /** The shape: two clubs in three get a shield. */
    public static int shape(String key) {
        return PortraitArt.hash(key == null ? 0 : key.hashCode(), 11) % 3 == 2 ? ROUNDEL : SHIELD;
    }

    /** The charge on the field. */
    public static int charge(String key) {
        return PortraitArt.hash(key == null ? 0 : key.hashCode(), 12) % CHARGES;
    }

    /** The kit a crest is painted in: the pitch kit, else the portrait table, else one hashed from the period tones. */
    public static int[] kitFor(String clubDataId, LocalDate date) {
        int[] k = ClubKits.kit(clubDataId, date);
        if (k != null) {
            return k;
        }
        int[] table = PortraitArt.kit(clubDataId);
        if (clubDataId != null && !(table.length == 2 && table[0] == PortraitArt.PLAIN && table[1] == 0xE8E4D6)) {
            return table;
        }
        long h = clubDataId == null ? 0 : clubDataId.hashCode();
        int c0 = PERIOD_TONES[PortraitArt.hash(h, 21) % PERIOD_TONES.length];
        int c1 = PERIOD_TONES[PortraitArt.hash(h, 22) % PERIOD_TONES.length];
        if (c1 == c0) {
            c1 = PERIOD_TONES[(PortraitArt.hash(h, 22) + 1) % PERIOD_TONES.length];
        }
        return new int[] {PortraitArt.hash(h, 23) % 7, c0, c1};
    }

    /** Whether art pixel (x, y) is inside the crest's outline. */
    static boolean inside(int shape, int x, int y) {
        if (shape == ROUNDEL) {
            double dx = x + 0.5 - W / 2.0, dy = y + 0.5 - H / 2.0;
            return dx * dx + dy * dy <= 7.9 * 7.9;
        }
        if (y < 1) {
            return false;
        }
        if (y < 10) {
            return true;
        }
        // the point: the half width shrinks from 8 at row 10 to 1 at the last row
        double half = 8 - (y - 9) * 7.0 / (H - 10);
        return Math.abs(x + 0.5 - W / 2.0) <= half;
    }

    /**
     * ARGB pixels, row-major from the top, {@link #W} x {@link #H}: outside clear.
     *
     * @param key      the club's data id (shape and charge follow it)
     * @param kit      {pattern, rgb...}
     * @param initials up to two letters for the initials charge (others are skipped)
     * @param ink      the rim colour, 0xRRGGBB
     */
    public static int[] pixels(String key, int[] kit, String initials, int ink) {
        if (kit == null || kit.length < 2) {
            kit = new int[] {PortraitArt.PLAIN, KitColours.NEUTRAL_LIGHT};
        }
        int shape = shape(key);
        int charge = charge(key);
        String letters = letters(initials);
        if (charge == INITIALS && letters.isEmpty()) {
            charge = STAR;
        }
        int c0 = kit[1];
        int c1 = kit[Math.min(2, kit.length - 1)];
        // the charge stands out from the field's main colour: ink on a light field, cream on a dark one
        int mark = KitColours.lightness(c0) > 55 ? ink : KitColours.NEUTRAL_LIGHT;
        boolean oneGround = kit[0] == PortraitArt.PLAIN || kit[0] == PortraitArt.SPOTS;
        if (oneGround && c1 != c0 && KitColours.distance(c1, c0) > KitColours.HUE_APART && charge != INITIALS
                && charge != STAR) {
            mark = c1;
        }
        int[] p = new int[W * H];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                if (!inside(shape, x, y)) {
                    continue;
                }
                boolean rim = !inside(shape, x - 1, y) || !inside(shape, x + 1, y) || !inside(shape, x, y - 1)
                        || !inside(shape, x, y + 1);
                p[y * W + x] = 0xFF000000 | (rim ? ink : field(kit, x, y));
            }
        }
        switch (charge) {
        case PALE:
            fill(p, shape, 6, 0, 10, H, mark);
            break;
        case HOOP:
            fill(p, shape, 0, 7, W, 11, mark);
            break;
        case CROSS:
            fill(p, shape, 7, 0, 9, H, mark);
            fill(p, shape, 0, 7, W, 9, mark);
            break;
        case STAR:
            for (int y = 0; y < STAR_SHAPE.length; y++) {
                for (int x = 0; x < 5; x++) {
                    if (STAR_SHAPE[y].charAt(x) == '#') {
                        put(p, shape, 6 + x, 6 + y, mark);
                    }
                }
            }
            break;
        default:
            int width = letters.length() * 4 - 1;
            int x0 = (W - width) / 2;
            for (int i = 0; i < letters.length(); i++) {
                int[] g = GLYPHS[letters.charAt(i) - 'A'];
                for (int y = 0; y < 5; y++) {
                    for (int x = 0; x < 3; x++) {
                        if ((g[y] >> (2 - x) & 1) != 0) {
                            put(p, shape, x0 + i * 4 + x, 6 + y, mark);
                        }
                    }
                }
            }
            break;
        }
        return p;
    }

    /** Up to two capital letters A-Z from the initials. */
    static String letters(String initials) {
        StringBuilder b = new StringBuilder();
        if (initials != null) {
            for (char c : initials.toUpperCase(java.util.Locale.ROOT).toCharArray()) {
                if (c >= 'A' && c <= 'Z' && b.length() < 2) {
                    b.append(c);
                }
            }
        }
        return b.toString();
    }

    private static int field(int[] kit, int x, int y) {
        int n = kit.length - 1;
        int c0 = kit[1];
        int c1 = kit[Math.min(2, n)];
        switch (kit[0]) {
        case PortraitArt.HALVES:
            return x < W / 2 ? c0 : c1;
        case PortraitArt.QUARTERS:
            return ((x < W / 2) ^ (y < H / 2)) ? c0 : c1;
        case PortraitArt.HOOPS:
            return kit[1 + (y / 3) % n];
        case PortraitArt.STRIPES:
            return kit[1 + (x / 2) % n];
        case PortraitArt.SASH:
            return Math.abs(x - y + 1) <= 2 ? c1 : c0;
        case PortraitArt.SPOTS:
            return (x % 4 == 1 && y % 4 == 2) ? c1 : c0;
        default:
            return c0;
        }
    }

    /** Paints the inner (not rim) pixels of a box. */
    private static void fill(int[] p, int shape, int x0, int y0, int x1, int y1, int rgb) {
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                put(p, shape, x, y, rgb);
            }
        }
    }

    private static void put(int[] p, int shape, int x, int y, int rgb) {
        if (x < 0 || y < 0 || x >= W || y >= H || !inside(shape, x, y) || !inside(shape, x - 1, y)
                || !inside(shape, x + 1, y) || !inside(shape, x, y - 1) || !inside(shape, x, y + 1)) {
            return;
        }
        p[y * W + x] = 0xFF000000 | rgb;
    }

    /** The club's initials: its own, else the first letters of its name's words. */
    public static String initialsOf(Club club) {
        if (club == null) {
            return "";
        }
        if (club.getInitials() != null && !club.getInitials().isBlank()) {
            return club.getInitials();
        }
        StringBuilder b = new StringBuilder();
        if (club.getName() != null) {
            for (String w : club.getName().split("\\s+")) {
                if (!w.isEmpty()) {
                    b.append(w.charAt(0));
                }
            }
        }
        return b.toString();
    }

    /**
     * The crest of a club on a date as a crisp picture, {@code scale} design pixels per art pixel; null when there is
     * no club.
     */
    public static PixelPicture picture(Club club, LocalDate date, int scale) {
        if (club == null) {
            return null;
        }
        String key = club.getDataId() != null ? club.getDataId() : club.getName();
        int[] kit = kitFor(club.getDataId(), date);
        int inkRgb = com.badlogic.gdx.graphics.Color.rgb888(UiTheme.color("art.ink"));
        int[] px = pixels(key, kit, initialsOf(club), inkRgb);
        return new PixelPicture("crest|" + key + "|" + java.util.Arrays.toString(kit) + "|" + inkRgb, px, W, H, scale);
    }
}
