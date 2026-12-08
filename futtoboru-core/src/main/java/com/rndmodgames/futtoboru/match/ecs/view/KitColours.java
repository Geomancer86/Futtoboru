package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.List;

import com.rndmodgames.futtoboru.ui.shell.AccessOptions;

/**
 * MD-02b: telling the two sides apart (docs/design/MATCH_DAY.md 2.2). One colour distance for the whole viewer and the
 * scoreboard chips, and the kit-clash rule: when the two sides' shirts are too close the visitors change, into their
 * change sheet when the index has one, otherwise into a neutral shirt (the away sheet's shirt pixels recoloured at
 * load). Who changed in 1888 and by what rule is not sourced: the thresholds and the neutral colours are
 * {@code placeholder} (D30), for the D42 research track. FUT-03 D-05: two shirts clash when they are too close in
 * lightness (a floor on the L* gap) unless their hues are far apart; with colour-blind-safe on, the same test is also run
 * on how a deutan and a protan eye see them. Pure Java, 0xRRGGBB colours; tested headless.
 */
public final class KitColours {

    /**
     * Two shirt {@link #tone}s whose lightness (CIE L*, 0-100) differs by less than this clash, unless they are
     * {@link #HUE_APART} (white against white-and-blue, the two red-and-white stripes...). placeholder (D30)
     */
    public static final double LUMINANCE_FLOOR = 18;
    /** {@link #distance} at which two shirts of the same lightness still read as different colours. placeholder (D30) */
    public static final double HUE_APART = 200;
    /** Linear-RGB matrices of how a deutan and a protan eye see a colour (Vienot, Brettel, Mollon 1999). */
    private static final double[][] DEUTAN = { { 0.29275, 0.70725, 0 }, { 0.29275, 0.70725, 0 },
            { -0.02234, 0.02234, 1 } };
    private static final double[][] PROTAN = { { 0.10889, 0.89111, 0 }, { 0.10889, 0.89111, 0 },
            { 0.00447, -0.00447, 1 } };
    /** How much the ground colour of a sash or spots shirt counts against the other colours. placeholder (D30) */
    static final double GROUND_WEIGHT = 3;
    /** The neutral change shirts: cream, and charcoal for when the home side wears light. placeholder (D30) */
    public static final int NEUTRAL_LIGHT = 0xE8E4D6;
    public static final int NEUTRAL_DARK = 0x34343C;
    /**
     * ERA-KIT: the plain shirts of a club with no kit sheet in any season, in order of preference: white, then grey,
     * then charcoal for visitors whose white or grey would clash with the home shirt. Worn with the template sheet's
     * dark knickers ({@link SpriteIndex#neutralTemplate}). placeholder (D30)
     */
    public static final int NO_KIT_WHITE = 0xF0F0EC;
    public static final int NO_KIT_GREY = 0x9A9A9E;
    static final int[] NO_KIT_SHIRTS = { NO_KIT_WHITE, NO_KIT_GREY, NEUTRAL_DARK };
    /** A pixel within this many levels per channel of a shirt tone counts as that tone (rounding in the baker). */
    static final int TONE_TOLERANCE = 3;
    /** The baker's outline ink (match_grids.py {@code OUT}), never recoloured. */
    static final int OUTLINE = 0x1E1A1E;

    /** How the visitors are drawn. */
    public enum Change {
        /** their own kit: no clash */
        NONE,
        /** their change sheet */
        CHANGE_KIT,
        /** their own sheet with the shirt recoloured to a neutral */
        NEUTRAL
    }

    /**
     * The resolved kits of one match: the clubs whose sheets are drawn, the away change, and the main shirt colour of
     * each side as drawn on the pitch (what the scoreboard chips show); -1 when unknown. ERA-KIT: {@code homeSeason} and
     * {@code awaySeason} are the seasons whose sheets each side wears (the match's season or the nearest earlier one);
     * a side whose club has no kit at all wears the plain neutral kit ({@code homePlain} / {@code awayPlain}: the
     * template sheet with its shirt recoloured to {@code homeShirt} / {@code neutral}), never another club's colours.
     */
    public record Resolution(String homeClub, String awayClub, Change awayChange, int homeShirt, int awayShirt,
            int neutral, String homeSeason, String awaySeason, boolean homePlain, boolean awayPlain) {

        /** The recolour of the home sheet's shirt at load, -1 to keep it (only the plain neutral kit). */
        public int homeRecolour() {
            return homePlain ? homeShirt : -1;
        }

        /** One line for logs and debug: "preston-north-end 1888-89 / plain kit 1888-89 (neutral)". */
        public String describe() {
            return side(homeClub, homeSeason, homePlain) + " / " + side(awayClub, awaySeason, awayPlain)
                    + (awayChange == Change.NONE ? "" : " (" + awayChange.name().toLowerCase(java.util.Locale.ROOT) + ")");
        }

        private static String side(String club, String season, boolean plain) {
            return (plain ? "plain kit" : club) + " " + season;
        }
    }

    private KitColours() {
    }

    /**
     * Distance between two colours, 0 (same) to about 765: the "redmean" weighted RGB distance, close enough to how the
     * eye separates shirts and cheap. -1 colours (unknown) are never close: {@link Double#MAX_VALUE}.
     */
    public static double distance(int rgbA, int rgbB) {
        if (rgbA < 0 || rgbB < 0) {
            return Double.MAX_VALUE;
        }
        int r1 = rgbA >> 16 & 0xFF;
        int r2 = rgbB >> 16 & 0xFF;
        double rMean = (r1 + r2) / 2.0;
        int dr = r1 - r2;
        int dg = (rgbA >> 8 & 0xFF) - (rgbB >> 8 & 0xFF);
        int db = (rgbA & 0xFF) - (rgbB & 0xFF);
        return Math.sqrt((2 + rMean / 256) * dr * dr + 4 * dg * dg + (2 + (255 - rMean) / 256) * db * db);
    }

    /**
     * The colour a shirt reads as from the stand: the mean of its colours, the first counted {@link #GROUND_WEIGHT}
     * times for a sash or spots (a white shirt with a blue sash reads white); -1 for no colours.
     */
    public static int tone(List<Integer> colours, String pattern) {
        if (colours == null || colours.isEmpty()) {
            return -1;
        }
        double r = 0;
        double g = 0;
        double b = 0;
        double total = 0;
        boolean ground = "sash".equals(pattern) || "spots".equals(pattern);
        for (int i = 0; i < colours.size(); i++) {
            int c = colours.get(i);
            double w = i == 0 && ground ? GROUND_WEIGHT : 1;
            r += w * (c >> 16 & 0xFF);
            g += w * (c >> 8 & 0xFF);
            b += w * (c & 0xFF);
            total += w;
        }
        return rgb((int) Math.round(r / total), (int) Math.round(g / total), (int) Math.round(b / total));
    }

    /** The {@link #tone} of a kit sheet, -1 when the sheet or its colours are missing. */
    public static int tone(SpriteIndex.Sheet sheet) {
        return sheet == null ? -1 : tone(sheet.colours(), sheet.pattern());
    }

    /**
     * Whether two shirt tones are too close to tell apart ({@link #LUMINANCE_FLOOR}); unknown never clashes. Reads
     * {@link AccessOptions#colourBlindSafe()} for the deutan and protan check.
     */
    public static boolean clash(int toneA, int toneB) {
        return clash(toneA, toneB, AccessOptions.colourBlindSafe());
    }

    /** {@link #clash(int, int)} with the colour-blind check given (tests). */
    public static boolean clash(int toneA, int toneB, boolean colourBlindSafe) {
        if (toneA < 0 || toneB < 0) {
            return false;
        }
        if (clashSeen(toneA, toneB)) {
            return true;
        }
        return colourBlindSafe && (clashSeen(simulate(toneA, DEUTAN), simulate(toneB, DEUTAN))
                || clashSeen(simulate(toneA, PROTAN), simulate(toneB, PROTAN)));
    }

    private static boolean clashSeen(int a, int b) {
        return Math.abs(lightness(a) - lightness(b)) < LUMINANCE_FLOOR && distance(a, b) < HUE_APART;
    }

    /** CIE L* (0-100) of an sRGB colour. */
    public static double lightness(int rgb) {
        double y = 0.2126 * linear(rgb >> 16 & 0xFF) + 0.7152 * linear(rgb >> 8 & 0xFF) + 0.0722 * linear(rgb & 0xFF);
        return y > 216.0 / 24389 ? 116 * Math.cbrt(y) - 16 : y * 24389 / 27;
    }

    /** How a deutan or protan eye sees an sRGB colour (the matrix rows act on linear RGB). */
    private static int simulate(int rgb, double[][] m) {
        double r = linear(rgb >> 16 & 0xFF);
        double g = linear(rgb >> 8 & 0xFF);
        double b = linear(rgb & 0xFF);
        return rgb(gamma(m[0][0] * r + m[0][1] * g + m[0][2] * b), gamma(m[1][0] * r + m[1][1] * g + m[1][2] * b),
                gamma(m[2][0] * r + m[2][1] * g + m[2][2] * b));
    }

    /** The colour-blind-safe simulation, exposed for tests: {@code deutan} or protan. */
    static int simulated(int rgb, boolean deutan) {
        return simulate(rgb, deutan ? DEUTAN : PROTAN);
    }

    private static double linear(int c8) {
        double c = c8 / 255.0;
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static int gamma(double l) {
        double c = Math.max(0, Math.min(1, l));
        return (int) Math.round(255 * (c <= 0.0031308 ? 12.92 * c : 1.055 * Math.pow(c, 1 / 2.4) - 0.055));
    }

    /** The neutral shirt farther from {@code against} (the home shirt's tone). */
    public static int neutral(int against) {
        return distance(NEUTRAL_LIGHT, against) >= distance(NEUTRAL_DARK, against) ? NEUTRAL_LIGHT : NEUTRAL_DARK;
    }

    /**
     * The clash rule over a sprite index: the home side keeps its kit; the visitors keep theirs unless it clashes, then
     * wear their change sheet if the index has one that does not clash, else the neutral shirt. ERA-KIT: each side
     * wears its kit of the match's season or the nearest earlier one ({@link SpriteIndex#kitSeason}); a club with no kit
     * at all wears the plain neutral kit (white, or for visitors grey or charcoal when white clashes with the home
     * shirt), never another club's. Null clubs in the result when the index has no kit to draw from at all.
     */
    public static Resolution resolve(SpriteIndex index, String season, String homeClub, String awayClub) {
        SpriteIndex.Sheet template = index.neutralTemplate();
        String homeSeason = index.kitSeason(season, homeClub);
        boolean homePlain = homeSeason == null;
        SpriteIndex.Sheet homeKit = homePlain ? template : index.kit(homeSeason, homeClub, 1);
        if (homeKit == null) {
            return new Resolution(null, null, Change.NONE, -1, -1, -1, null, null, false, false);
        }
        int homeMain = homePlain ? NO_KIT_WHITE : main(shirt(homeKit));
        int homeTone = homePlain ? NO_KIT_WHITE : tone(homeKit);
        String home = homeKit.club();
        // a plain kit is drawn on the template sheet but belongs to the match's season, not the template's (1888-89)
        homeSeason = homePlain && season != null ? season : homeKit.season();

        String awaySeason = index.kitSeason(season, awayClub);
        if (awaySeason == null) {
            if (template == null) {
                return new Resolution(home, null, Change.NONE, homeMain, -1, -1, homeSeason, null, homePlain, false);
            }
            int plain = plainShirt(homeTone);
            return new Resolution(home, template.club(), Change.NEUTRAL, homeMain, plain, plain, homeSeason,
                    season != null ? season : template.season(), homePlain, true);
        }
        SpriteIndex.Sheet awayKit = index.kit(awaySeason, awayClub, 1);
        if (!clash(homeTone, tone(awayKit))) {
            return new Resolution(home, awayClub, Change.NONE, homeMain, main(shirt(awayKit)), -1, homeSeason,
                    awaySeason, homePlain, false);
        }
        SpriteIndex.Sheet change = index.changeKit(awaySeason, awayClub, 1);
        if (change != null && !clash(homeTone, tone(change))) {
            return new Resolution(home, awayClub, Change.CHANGE_KIT, homeMain, main(shirt(change)), -1, homeSeason,
                    awaySeason, homePlain, false);
        }
        int neutral = neutral(homeTone);
        return new Resolution(home, awayClub, Change.NEUTRAL, homeMain, neutral, neutral, homeSeason, awaySeason,
                homePlain, false);
    }

    /** ERA-KIT: the first {@link #NO_KIT_SHIRTS} shirt that does not clash with the home tone. */
    static int plainShirt(int homeTone) {
        for (int shirt : NO_KIT_SHIRTS) {
            if (!clash(homeTone, shirt)) {
                return shirt;
            }
        }
        return neutral(homeTone);
    }

    /**
     * The season whose kits a match of {@code season} is drawn in: itself when the index has kits for it, else the
     * nearest earlier season with kits, else the viewer's default season. Null season = the default. (Per club,
     * {@link SpriteIndex#kitSeason} is what the pitch uses.)
     */
    public static String drawnSeason(SpriteIndex index, String season) {
        if (season == null) {
            return IndexActorSprites.DEFAULT_SEASON;
        }
        int wanted = SpriteIndex.startYear(season);
        String best = null;
        int bestYear = Integer.MIN_VALUE;
        for (SpriteIndex.Sheet s : index.sheets()) {
            if ("kit".equals(s.kind()) && s.season() != null) {
                if (season.equals(s.season())) {
                    return season;
                }
                int year = SpriteIndex.startYear(s.season());
                if (year != Integer.MIN_VALUE && year <= wanted && year > bestYear) {
                    best = s.season();
                    bestYear = year;
                }
            }
        }
        return best != null ? best : IndexActorSprites.DEFAULT_SEASON;
    }

    /**
     * A club's own main shirt colour (0xRRGGBB) in a season (no clash rule): its kit of that season or the nearest
     * earlier one; the plain neutral white when the club has no kit at all (as the pitch draws it); -1 for no club.
     */
    public static int shirtColour(SpriteIndex index, String season, String club) {
        if (club == null) {
            return -1;
        }
        String kitSeason = index.kitSeason(season, club);
        return kitSeason == null ? NO_KIT_WHITE : main(shirt(index.kit(kitSeason, club, 1)));
    }

    /** Both sides' shirt colours for a match, after the clash rule: {home, away}, as the pitch draws them. */
    public static int[] matchColours(SpriteIndex index, String season, String homeClub, String awayClub) {
        Resolution r = resolve(index, season, homeClub, awayClub);
        return new int[] { r.homeShirt(), r.awayShirt() };
    }

    /** The shirt colours of a kit sheet (empty when the sheet or its colours are missing). */
    static List<Integer> shirt(SpriteIndex.Sheet sheet) {
        return sheet == null ? List.of() : sheet.colours();
    }

    /** The first (main) shirt colour, -1 when none. */
    static int main(List<Integer> shirt) {
        return shirt.isEmpty() ? -1 : shirt.get(0);
    }

    /** "#rrggbb" or "rrggbb" to 0xRRGGBB, -1 when it does not parse. */
    public static int parse(String hex) {
        if (hex == null) {
            return -1;
        }
        String s = hex.startsWith("#") ? hex.substring(1) : hex;
        if (s.length() != 6) {
            return -1;
        }
        try {
            return Integer.parseInt(s, 16);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * The baker's three tones of a colour (tools/art/match/match_art.py {@code ramp}): shade, base, highlight. The
     * pixels of a shirt are these tones of its colours.
     */
    public static int[] ramp(int rgb) {
        int r = rgb >> 16 & 0xFF;
        int g = rgb >> 8 & 0xFF;
        int b = rgb & 0xFF;
        int shade = rgb(mix(mul(r, 0.64), 38, 0.2), mix(mul(g, 0.64), 42, 0.2), mix(mul(b, 0.64), 80, 0.2));
        int light = rgb(mix(r, 255, 0.24), mix(g, 246, 0.24), mix(b, 222, 0.24));
        return new int[] { shade, rgb, light };
    }

    /**
     * One RGBA8888 pixel of the away sheet with every tone of the {@code from} shirt colours changed to the same tone
     * of {@code to}; other pixels (outline, skin, boots, transparent) are returned as they are.
     */
    public static int recolour(int rgba8888, List<Integer> from, int to) {
        if ((rgba8888 & 0xFF) == 0) {
            return rgba8888;
        }
        int rgb = rgba8888 >>> 8;
        if (rgb == OUTLINE) {
            return rgba8888;
        }
        int[] target = ramp(to);
        for (int c : from) {
            int[] tones = ramp(c);
            for (int t = 0; t < tones.length; t++) {
                if (near(rgb, tones[t])) {
                    return target[t] << 8 | (rgba8888 & 0xFF);
                }
            }
        }
        return rgba8888;
    }

    private static boolean near(int a, int b) {
        return Math.abs((a >> 16 & 0xFF) - (b >> 16 & 0xFF)) <= TONE_TOLERANCE
                && Math.abs((a >> 8 & 0xFF) - (b >> 8 & 0xFF)) <= TONE_TOLERANCE
                && Math.abs((a & 0xFF) - (b & 0xFF)) <= TONE_TOLERANCE;
    }

    private static double mul(int v, double f) {
        return Math.max(0, Math.min(255, Math.round(v * f)));
    }

    private static int mix(double a, double b, double t) {
        return (int) Math.round(a + (b - a) * t);
    }

    private static int rgb(int r, int g, int b) {
        return clamp(r) << 16 | clamp(g) << 8 | clamp(b);
    }

    private static int clamp(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }
}
