package com.rndmodgames.futtoboru.tables.recruitment;

import com.rndmodgames.futtoboru.engine.recruitment.Perception;

/**
 * PT1-04: a perceived range as a 1-5 star rating, counted in half stars (2 = one star .. 10 = five). The stars follow
 * the band words ({@code Perception.BANDS} 7/11/15/19: under 7 one star "poor", 7-11 two "middling", 11-15 three
 * "useful", 15-19 four "good", 19 and over five "rare"), so a star and its word never disagree. The precision is the
 * observer's: a range a star wide or less shows exact stars at his estimate; a wider one shows the stars he is sure of
 * and the doubtful ones up to the top of his range; an unseen range is no opinion. Reads the range only: no new number,
 * no draw.
 */
public final class PerceptionStars {

    /** half stars of one star and of five */
    static final int MIN_HALVES = 2;
    static final int MAX_HALVES = 10;
    /** a range this many half stars wide or less is shown exact (one star: the "seen plenty" width) */
    static final int EXACT_HALVES = 2;

    /** the attribute value of exactly one star, and the points per star (the band width) */
    private static final float ONE_STAR = 5f;
    private static final float POINTS_PER_STAR = 4f;

    /** No opinion. */
    public static final Rating NONE = new Rating(false, 0, 0);

    /**
     * A rating: {@code lo} the half stars he is sure of, {@code hi} the top of his range (equal when exact).
     *
     * @param seen false = no opinion (no stars)
     */
    public record Rating(boolean seen, int lo, int hi) {
        /** @return true when the stars are exact (a narrow range) */
        public boolean exact() {
            return seen && lo == hi;
        }

        /** @return the state of half star {@code h} (1..10): sure, doubtful or empty */
        public Half half(int h) {
            if (!seen || h > hi) {
                return Half.EMPTY;
            }
            return h <= lo ? Half.SURE : Half.DOUBT;
        }
    }

    /** One half star: filled, in doubt (inside his range but not sure), or empty. */
    public enum Half {
        SURE, DOUBT, EMPTY
    }

    private PerceptionStars() {
    }

    /** @return the rating of a perceived range ({@link #NONE} when nobody has seen it) */
    public static Rating of(Perception.Range r) {
        if (r == null || !r.seen()) {
            return NONE;
        }
        int lo = halves(r.lo());
        int hi = halves(r.hi());
        if (hi - lo <= EXACT_HALVES) {
            int c = halves(r.centre());
            return new Rating(true, c, c);
        }
        return new Rating(true, lo, hi);
    }

    /**
     * STARS-01 (D46): an attribute value (3..23) its observer knows fully (the club's own men, R-04): exact stars, no
     * doubt.
     */
    public static Rating exact(float value) {
        int h = halves(value);
        return new Rating(true, h, h);
    }

    /** the band edges of the attribute scale ({@code Perception.BANDS}): the four cuts between the five words */
    static final float[] ATTRIBUTE_CUTS = { 7f, 11f, 15f, 19f };

    /**
     * STARS-01 (D46): a value on any scale whose five words are cut by four rising {@code cuts} (a match mark, a
     * reputation...) as exact stars that read like an attribute's: the middle of a word's band is its whole star
     * (band 2 = two stars), its edges the half stars either side, so a star and its word never disagree. For a
     * judgement everyone sees the same (a mark in the paper, a man's name in the game).
     */
    public static Rating onScale(double value, double[] cuts) {
        int h = halves(toAttributeScale(value, cuts));
        return new Rating(true, h, h);
    }

    /**
     * STARS-02 (D46): a range on any scale cut by four rising {@code cuts} (a side's strength, a trainer's skill by
     * hearsay...) as stars as precise as its observer: the range moved onto the attribute scale, then read like a
     * perceived attribute ({@link #of(Perception.Range)}); unseen is no opinion.
     */
    public static Rating onScale(Perception.Range r, double[] cuts) {
        if (r == null || !r.seen()) {
            return NONE;
        }
        return of(Perception.seen(toAttributeScale(r.lo(), cuts), toAttributeScale(r.hi(), cuts),
                toAttributeScale(r.centre(), cuts)));
    }

    /**
     * HIST-01 (D46): a known value on a scale cut by four rising {@code cuts} (a season's average mark) as seen by an
     * observer whose doubt is {@code spread} attribute points either side: exact at no spread, else the stars he is
     * sure of and the doubtful ones, read like a perceived attribute. No draw.
     */
    public static Rating around(double value, double[] cuts, double spread) {
        float t = toAttributeScale(value, cuts);
        if (spread <= 0) {
            int h = halves(t);
            return new Rating(true, h, h);
        }
        return of(Perception.seen((float) (t - spread), (float) (t + spread), t));
    }

    /** STARS-02 (D46): whole stars (1..5) everyone sees alike (a tier the crowd gives a man); 0 or less = no opinion */
    public static Rating whole(int stars) {
        if (stars <= 0) {
            return NONE;
        }
        int h = Math.max(MIN_HALVES, Math.min(MAX_HALVES, stars * 2));
        return new Rating(true, h, h);
    }

    /** @return the band (1..5) of a value cut by four rising {@code cuts}: the index of its word */
    public static int band(double value, double[] cuts) {
        int band = 1;
        for (double c : cuts) {
            if (value >= c) {
                band++;
            }
        }
        return band;
    }

    /** the value moved onto the attribute scale, piecewise straight between the cuts (the outer bands as wide as their neighbours) */
    static float toAttributeScale(double value, double[] cuts) {
        if (cuts.length != ATTRIBUTE_CUTS.length) {
            throw new IllegalArgumentException("four cuts, five words");
        }
        float width = ATTRIBUTE_CUTS[1] - ATTRIBUTE_CUTS[0];
        if (value < cuts[0]) {
            return (float) (ATTRIBUTE_CUTS[0] - (cuts[0] - value) / (cuts[1] - cuts[0]) * width);
        }
        for (int i = 0; i < cuts.length - 1; i++) {
            if (value < cuts[i + 1]) {
                return (float) (ATTRIBUTE_CUTS[i] + (value - cuts[i]) / (cuts[i + 1] - cuts[i]) * width);
            }
        }
        int last = cuts.length - 1;
        return (float) (ATTRIBUTE_CUTS[last] + (value - cuts[last]) / (cuts[last] - cuts[last - 1]) * width);
    }

    /** @return an attribute value (3..23) in half stars, rounded, 2..10 */
    static int halves(float value) {
        double stars = 1 + (value - ONE_STAR) / POINTS_PER_STAR;
        long h = Math.round(stars * 2);
        return (int) Math.max(MIN_HALVES, Math.min(MAX_HALVES, h));
    }

    /**
     * @return the bundle key of the rating's words for a tooltip: {@code perceive_stars_none}, {@code _exact} ("3
     *         stars"), {@code _range} ("2 to 4 stars, not sure")
     */
    public static String tipKey(Rating r) {
        return !r.seen() ? "perceive_stars_none" : r.exact() ? "perceive_stars_exact" : "perceive_stars_range";
    }

    /**
     * D46: a rating in the words of a letter ("3 stars", "2 to 4 stars"), or empty when the rating is unseen or the
     * "Show figures" dial is on words only. Letters are text, so this is how their stars are told.
     */
    public static String text(Rating r) {
        if (r == null || !r.seen() || !com.rndmodgames.futtoboru.system.GameOptions.showStars()) {
            return "";
        }
        return r.exact()
                ? com.rndmodgames.localization.LanguageModLoader.format(r.lo() == 2 ? "stars_text_one" : "stars_text_exact", // REV65-R3: "1 star"
                        starsText(r.lo()))
                : com.rndmodgames.localization.LanguageModLoader.format("stars_text_range", starsText(r.lo()),
                        starsText(r.hi()));
    }

    /** D46: a word with the stars of a letter after it ("a good player (4 stars)"); the word alone when none show */
    public static String withText(String word, Rating r) {
        String stars = text(r);
        return stars.isEmpty() ? word
                : com.rndmodgames.localization.LanguageModLoader.format("stars_in_words", word, stars);
    }

    /** @return half stars as shown text: "3", "2.5" (in the language's decimal mark) */
    public static String starsText(int halves) {
        return com.rndmodgames.localization.GameFormat.decimal(halves / 2.0, halves % 2 == 0 ? 0 : 1);
    }
}
