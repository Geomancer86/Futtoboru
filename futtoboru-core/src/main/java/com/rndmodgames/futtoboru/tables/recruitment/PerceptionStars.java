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

    /** @return half stars as shown text: "3", "2.5" (in the language's decimal mark) */
    public static String starsText(int halves) {
        return com.rndmodgames.localization.GameFormat.decimal(halves / 2.0, halves % 2 == 0 ? 0 : 1);
    }
}
