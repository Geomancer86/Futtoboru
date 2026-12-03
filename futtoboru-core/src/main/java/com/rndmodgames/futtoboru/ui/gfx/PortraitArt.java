package com.rndmodgames.futtoboru.ui.gfx;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.utils.Scaling;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.match.ecs.view.IndexActorSprites;
import com.rndmodgames.futtoboru.match.ecs.view.ManLook;
import com.rndmodgames.futtoboru.system.Log;

/**
 * F-10: a small deterministic pixel portrait (head and shoulders, {@link #W} x {@link #H}) from a person id and the
 * club kit: skin, hair colour and style, moustache or beard, a cap for some, and a shirt in the club colours and
 * pattern. No Random: every choice is a seeded integer hash of the id. The pixel core ({@link #pixels}) needs no GL;
 * {@link #image} builds a nearest-filtered texture, cached per (id, look, kit).
 *
 * <p>DESK-ART (G-5b): hair colour, moustache or beard and cap come from the man's {@link ManLook} (the look the pitch
 * sprites wear, from {@link ManLooks}); a player's shirt and the side's cap come from the pitch's kit sheet
 * ({@link ClubKits}). Only what the pitch cannot show at its size (skin tone, the cut of the hair) is the portrait's own.
 */
public final class PortraitArt {

    public static final int W = 32;
    public static final int H = 40;

    public static final int PLAIN = 0, HALVES = 1, QUARTERS = 2, HOOPS = 3, STRIPES = 4, SASH = 5, SPOTS = 6;

    private static final int DEFAULT_SHIRT = 0xE8E4D6;
    private static final int BACKDROP = 0xFF2A2F36;
    private static final int[] SKIN = {0xF0C8A0, 0xE2AC80, 0xD09468, 0xC08060};

    /** Club data id | pattern | rrggbb colours (tools/art/match/kits.json, 1888-89). */
    private static final String[] KITS = {
        "preston-north-end|0|e8e4d6",
        "aston-villa|1|6a3c2c,84aace",
        "wolverhampton-wanderers|4|a82c28,e8e4d6",
        "blackburn-rovers|1|6e96c8,e8e4d6",
        "bolton-wanderers|6|e8e4d6,a8302c",
        "west-bromwich-albion|4|8cb0d6,e8e4d6",
        "accrington|0|a82c28",
        "everton|4|d8968a,2c3456",
        "burnley|5|e8e4d6,4a62a0",
        "derby-county|3|c48c3a,603c2a,8cb0d6",
        "notts-county|1|603c2a,4a62a0",
        "stoke|4|a82c28,e8e4d6",
        "old-westminsters|1|e0a0b0,e8e4d6",
        "swifts|0|1c1a1c",
        "old-brightonians|3|4a62a0,e8e4d6",
        "wrexham|3|a82c28,1c1a1c",
        "nottingham-forest|0|b03028",
        "linfield|0|3a52a0",
        "witton|1|2c3c78,e8e4d6",
        "bootle|3|4a62a0,e8e4d6",
        "chatham-town|3|a82c28,2c3c78",
        "south-shore|0|283c6c",
        "grimsby-town|2|603c2a,8cb0d6",
        "sunderland-albion|4|2c3456,e8e4d6",
        "halliwell|0|e8e4d6",
        "crewe-alexandra|0|e8e4d6",
        "old-carthusians|1|e0a0b0,2c3456",
        "derby-junction|4|c48c3a,1c1a1c",
        "notts-rangers|4|1c1a1c,e8e4d6",
        "sheffield-wednesday|2|4a62a0,e8e4d6",
        "birmingham-st-georges|0|e8e4d6",
        "long-eaton-rangers|0|e8e4d6",
        "small-heath|5|2c3c78,e8e4d6",
        "walsall|1|a82c28,e8e4d6",
        "heeley|1|6a3c86,1c1a1c"
    };
    private static final Map<String, int[]> KIT_BY_CLUB = new HashMap<>();
    static {
        for (String row : KITS) {
            String[] a = row.split("\\|");
            String[] cs = a[2].split(",");
            int[] kit = new int[cs.length + 1];
            kit[0] = Integer.parseInt(a[1]);
            for (int i = 0; i < cs.length; i++) {
                kit[i + 1] = Integer.parseInt(cs[i], 16);
            }
            KIT_BY_CLUB.put(a[0], kit);
        }
    }

    private static final Map<String, Texture> CACHE = new HashMap<>();

    private PortraitArt() {
    }

    /** Kit of a club as {pattern, colour...}; plain off-white when unknown or null. */
    public static int[] kit(String clubDataId) {
        int[] k = clubDataId == null ? null : KIT_BY_CLUB.get(clubDataId);
        return k != null ? k : new int[] {PLAIN, DEFAULT_SHIRT};
    }

    /** SplitMix-style integer hash, the only source of variety. */
    static int hash(long id, int salt) {
        long z = id * 0x9E3779B97F4A7C15L + salt * 0xBF58476D1CE4E5B9L + 0x632BE59BD9B4E019L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return (int) ((z ^ (z >>> 31)) >>> 33);
    }

    private static int pick(long id, int salt, int n) {
        return hash(id, salt) % n;
    }

    /** ARGB pixels of someone who is not a player (a manager): his look from his id, no age, an outfield man. */
    public static int[] pixels(long id, int[] kit) {
        int[] k = kit == null || kit.length < 2 ? new int[] {PLAIN, DEFAULT_SHIRT} : kit;
        int look = ManLook.of(id, 0, false);
        return pixels(id, look, k, capColour(look, false, -1, k));
    }

    /**
     * The cap a man wears, as the pitch draws it (IndexActorSprites.applyLook): a keeper's dark cap, else the side's
     * cap when its kit has one, else his own cap in the shirt colour; -1 for no cap.
     */
    public static int capColour(int look, boolean keeper, int sideCap, int[] kit) {
        boolean capped = ManLook.cap(look) || (!keeper && sideCap >= 0);
        if (!capped) {
            return -1;
        }
        if (keeper) {
            return IndexActorSprites.KEEPER_CAP_RGB;
        }
        if (sideCap >= 0) {
            return sideCap;
        }
        return kit != null && kit.length > 1 ? kit[1] : DEFAULT_SHIRT;
    }

    /**
     * ARGB pixels, row-major, {@link #W} x {@link #H}. {@code look} is the man's packed {@link ManLook}, kit =
     * {pattern, rgb colours...}, {@code capRgb} the cap colour or -1 (see {@link #capColour}).
     */
    public static int[] pixels(long id, int look, int[] kit, int capRgb) {
        if (kit == null || kit.length < 2) {
            kit = new int[] {PLAIN, DEFAULT_SHIRT};
        }
        int[] p = new int[W * H];
        Arrays.fill(p, BACKDROP);
        int skin = 0xFF000000 | SKIN[pick(id, 1, SKIN.length)];
        int skinShade = shade(skin, 0.82f);
        int hair = 0xFF000000 | ManLook.hairRgb(look);
        int style = pick(id, 3, 4); // 0 short, 1 parted, 2 receding, 3 long
        int facial = ManLook.facial(look);
        boolean cap = capRgb >= 0;
        int capCol = 0xFF000000 | Math.max(0, capRgb);

        // shoulders and shirt
        for (int y = 29; y < H; y++) {
            int inset = Math.max(0, 3 - (y - 29));
            for (int x = 3 + inset; x < W - 3 - inset; x++) {
                p[y * W + x] = 0xFF000000 | shirtAt(kit, x, y);
            }
        }
        // neck
        for (int y = 26; y < 31; y++) {
            for (int x = 13; x < 19; x++) {
                p[y * W + x] = y < 29 ? skinShade : skin;
            }
        }
        // head: oval, x 9..22, y 7..25
        for (int y = 7; y < 26; y++) {
            double dy = (y - 16) / 9.5, half = 7.2 * Math.sqrt(Math.max(0, 1 - dy * dy));
            for (int x = 0; x < W; x++) {
                if (Math.abs(x + 0.5 - 16) <= half) {
                    p[y * W + x] = skin;
                }
            }
        }
        // ears, eyes, nose
        for (int[] e : new int[][] {{8, 17}, {9, 17}, {8, 18}, {22, 17}, {23, 17}, {23, 18}, {15, 19}, {16, 19}}) {
            p[e[1] * W + e[0]] = skinShade;
        }
        p[16 * W + 13] = 0xFF1C1A1C;
        p[16 * W + 18] = 0xFF1C1A1C;
        // hair
        for (int y = 6; y < 24; y++) {
            for (int x = 8; x < 24; x++) {
                if (p[y * W + x] != skin) {
                    continue;
                }
                boolean top = style == 2 ? (y < 9 && (x < 11 || x > 20)) : y < 10;
                boolean side = y < 15 && (x < 10 || x > 21);
                boolean longer = style == 3 && (y < 14 || ((x < 10 || x > 21) && y < 24));
                if (top || side || longer) {
                    p[y * W + x] = hair;
                }
            }
        }
        if (style == 1) {
            for (int y = 9; y < 12; y++) {
                p[y * W + 16] = skin;
            }
        }
        // moustache / full beard (with its moustache), as the pitch look
        if (facial == ManLook.MOUSTACHE || facial == ManLook.BEARD) {
            for (int x = 12; x < 20; x++) {
                p[21 * W + x] = hair;
            }
            p[20 * W + 14] = hair;
            p[20 * W + 17] = hair;
        }
        if (facial == ManLook.BEARD) {
            for (int y = 22; y < 26; y++) {
                for (int x = 10; x < 22; x++) {
                    if (p[y * W + x] == skin) {
                        p[y * W + x] = hair;
                    }
                }
            }
        }
        // cap: crown and a darker band
        if (cap) {
            for (int y = 4; y < 10; y++) {
                double dy = (y - 9.5) / 5.5, half = 7.4 * Math.sqrt(Math.max(0, 1 - dy * dy));
                for (int x = 9; x < 23; x++) {
                    if (Math.abs(x + 0.5 - 16) <= half) {
                        p[y * W + x] = capCol;
                    }
                }
            }
            for (int x = 10; x < 22; x++) {
                p[10 * W + x] = shade(capCol, 0.7f);
            }
        }
        return p;
    }

    private static int shirtAt(int[] kit, int x, int y) {
        int n = kit.length - 1;
        int c0 = kit[1];
        int c1 = kit[Math.min(2, n)];
        switch (kit[0]) {
        case HALVES:
            return x < W / 2 ? c0 : c1;
        case QUARTERS:
            return ((x < W / 2) ^ (y < 34)) ? c0 : c1;
        case HOOPS:
            return kit[1 + ((y - 29) / 2) % n];
        case STRIPES:
            return kit[1 + (x / 3) % n];
        case SASH:
            return Math.abs((x - 16) + (y - 34)) <= 3 ? c1 : c0;
        case SPOTS:
            return (x % 5 == 2 && y % 4 == 1) ? c1 : c0;
        default:
            return c0;
        }
    }

    private static int shade(int argb, float f) {
        int r = (int) (((argb >> 16) & 255) * f), g = (int) (((argb >> 8) & 255) * f), b = (int) ((argb & 255) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /**
     * DESK-ART: a player's portrait on {@code date}: his pitch look ({@link ManLooks}), his club's pitch kit and cap
     * ({@link ClubKits}, else {@link #kit}); W*scale x H*scale, nearest; an empty Image when anything fails.
     */
    public static Image image(Player player, String clubDataId, LocalDate date, int scale) {
        try {
            if (player == null) {
                return new Image();
            }
            long id = ManLooks.id(player);
            int look = ManLooks.of(player, date);
            int[] k = ClubKits.kit(clubDataId, date);
            if (k == null) {
                k = kit(clubDataId);
            }
            int cap = capColour(look, ManLooks.keeper(player), ClubKits.cap(clubDataId, date), k);
            long faceId = player.getPerson() != null && player.getPerson().getId() != null ? player.getPerson().getId() : id;
            return image(faceId, look, k, cap, scale);
        } catch (RuntimeException e) {
            Log.warn(Log.UI_CLUB, "PortraitArt", "portrait failed: " + e);
            return new Image();
        }
    }

    /** Portrait image of W*scale x H*scale (nearest); null-safe: an empty Image when anything fails. */
    public static Image image(Long personId, String personDataId, String clubDataId, int scale) {
        try {
            long id = personId != null ? personId : (personDataId != null ? personDataId.hashCode() : 0);
            int[] k = kit(clubDataId);
            int look = ManLook.of(id, 0, false);
            return image(id, look, k, capColour(look, false, -1, k), scale);
        } catch (RuntimeException e) {
            Log.warn(Log.UI_CLUB, "PortraitArt", "portrait failed: " + e);
            return new Image();
        }
    }

    private static Image image(long id, int look, int[] kit, int cap, int scale) {
        String key = id + "|" + look + "|" + Arrays.toString(kit) + "|" + cap;
        Texture t = CACHE.get(key);
        if (t == null) {
            int[] px = pixels(id, look, kit, cap);
            Pixmap pm = new Pixmap(W, H, Pixmap.Format.RGBA8888);
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    pm.drawPixel(x, y, (px[y * W + x] << 8) | 0xFF);
                }
            }
            t = new Texture(pm);
            t.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
            pm.dispose();
            CACHE.put(key, t);
        }
        Image img = new Image(t);
        img.setScaling(Scaling.fit);
        img.setSize(W * scale, H * scale);
        return img;
    }
}
