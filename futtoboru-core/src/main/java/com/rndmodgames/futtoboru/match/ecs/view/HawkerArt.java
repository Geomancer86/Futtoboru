package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.Locale;

/**
 * VIEW-HAWKERS-ART: which baked figure a terrace vendor is. The figures are drawn in code by
 * {@code tools/art/match/match_art.py} on the "hawkers" sheet kind (one per ware and era: the long pale coat, apron, flat
 * cap and neck-strap tray of the early years, or the short white jacket and the box held in front of the later ones).
 * Wares show on the tray as pies (brown), bottles (grey), cards and programmes (pale sheets); their colours are the
 * {@link HawkerLife.Ware#tint} the baker uses too. Pure naming and the code-drawn fallback; nothing here draws.
 */
public final class HawkerArt {

    /** The sheet kind in {@code art/match/index.json}. */
    public static final String KIND = "hawkers";
    /** The only animation the vendors need: they never stand still. */
    public static final String WALK = "walk";
    /** Suffix of the short-jacket (box) variant. */
    static final String SHORT = "-short";
    /** Fallback (no sheet): the pale coat of the early man and the white jacket of the later one, as 0xRRGGBB. placeholder (D30) */
    static final int COAT = 0xE4E0D2, JACKET = 0xECECE6;

    private HawkerArt() {
    }

    /** The figure's name on the sheet: {@code hawker-pies}, {@code hawker-programmes-short} ... */
    public static String name(HawkerLife.Ware ware, boolean shortJacket) {
        return "hawker-" + ware.name().toLowerCase(Locale.ROOT) + (shortJacket ? SHORT : "");
    }

    /** The region-name prefix of a walk cycle in one direction: {@code hawker-pies/walk/S/}. */
    public static String prefix(HawkerLife.Ware ware, boolean shortJacket, int dir) {
        return name(ware, shortJacket) + "/" + WALK + "/" + TouchlinePass.DIRS[dir] + "/";
    }

    /** The colour of the coat in the code-drawn fallback. */
    public static int coat(boolean shortJacket) {
        return shortJacket ? JACKET : COAT;
    }
}
