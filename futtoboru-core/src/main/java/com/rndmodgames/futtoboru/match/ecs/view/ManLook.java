package com.rndmodgames.futtoboru.match.ecs.view;

/**
 * SPR-01: what makes one man recognisable on the pitch, view only. A look is one int packed from a stable hash of his
 * player id (and, for grey hair, his age), so he looks the same in every match and every replay; nothing here reads or
 * writes the simulation. All values are placeholder shares (D30), 1888 style: moustaches common, full beards less so,
 * the odd cap (keepers wore them more), no modern hairstyles.
 *
 * <p>Layout of the packed int: hair colour (3 bits), facial hair (2), cap (1), height offset (7), width offset (7).
 */
public final class ManLook {

    public static final int HAIR_COLOURS = 7;
    /** Hair colours, 0xRRGGBB: black, dark brown, brown, light brown, fair, red, grey (older men). */
    private static final int[] HAIR_RGB = { 0x1E1A18, 0x342418, 0x563A24, 0x785430, 0xC4A05C, 0x964222, 0x949490 };
    public static final int GREY = 6;

    public static final int CLEAN = 0, MOUSTACHE = 1, BEARD = 2;
    public static final int FACIAL_KINDS = 3;

    /** Share (per cent) of each hair colour among men who are not grey. */
    private static final int[] HAIR_SHARE = { 12, 28, 28, 14, 10, 8 };
    /** Per cent clean-shaven / moustache / full beard. */
    private static final int[] FACIAL_SHARE = { 35, 45, 20 };
    public static final int KEEPER_CAP_PERCENT = 70;
    public static final int OUTFIELD_CAP_PERCENT = 10;
    /** Largest height offset, per mille (4 %), and width offset (3 %). */
    public static final int MAX_HEIGHT_PERMILLE = 40;
    public static final int MAX_WIDTH_PERMILLE = 30;

    private ManLook() {
    }

    /**
     * The look of a man.
     *
     * @param id     a stable number for him (his player id); any value works
     * @param age    his age in years, or 0 when unknown (no grey hair then)
     * @param keeper whether he keeps goal (wears a cap far more often)
     */
    public static int of(long id, int age, boolean keeper) {
        long h = mix(id);
        int hair = pick(HAIR_SHARE, (int) ((h >>> 8) % 100));
        int greyChance = age >= 40 ? 70 : age >= 33 ? 25 : 0;
        if (greyChance > 0 && (int) ((h >>> 16) % 100) < greyChance) {
            hair = GREY;
        }
        int facial = pick(FACIAL_SHARE, (int) ((h >>> 24) % 100));
        boolean cap = (int) ((h >>> 32) % 100) < (keeper ? KEEPER_CAP_PERCENT : OUTFIELD_CAP_PERCENT);
        int height = (int) ((h >>> 40) % (2 * MAX_HEIGHT_PERMILLE + 1)) - MAX_HEIGHT_PERMILLE;
        int width = (int) ((h >>> 50) % (2 * MAX_WIDTH_PERMILLE + 1)) - MAX_WIDTH_PERMILLE;
        return hair | facial << 3 | (cap ? 1 : 0) << 5 | (height + 64) << 6 | (width + 64) << 13;
    }

    public static int hair(int look) {
        return look & 7;
    }

    public static int facial(int look) {
        return look >> 3 & 3;
    }

    public static boolean cap(int look) {
        return (look >> 5 & 1) != 0;
    }

    /** Height offset in per mille, -40 .. +40. */
    public static int heightPermille(int look) {
        return (look >> 6 & 127) - 64;
    }

    /** Width offset in per mille, -30 .. +30. */
    public static int widthPermille(int look) {
        return (look >> 13 & 127) - 64;
    }

    /** Height factor, 0.96 .. 1.04. */
    public static float heightScale(int look) {
        return 1f + heightPermille(look) / 1000f;
    }

    /** Width factor, 0.97 .. 1.03. */
    public static float widthScale(int look) {
        return 1f + widthPermille(look) / 1000f;
    }

    /** Hair (and moustache, beard) colour, 0xRRGGBB. */
    public static int hairRgb(int look) {
        return HAIR_RGB[Math.min(hair(look), HAIR_RGB.length - 1)];
    }

    private static int pick(int[] shares, int roll) {
        int acc = 0;
        for (int i = 0; i < shares.length; i++) {
            acc += shares[i];
            if (roll < acc) {
                return i;
            }
        }
        return shares.length - 1;
    }

    /** SplitMix64 finaliser: a good spread from small consecutive ids. */
    static long mix(long x) {
        long z = x + 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
