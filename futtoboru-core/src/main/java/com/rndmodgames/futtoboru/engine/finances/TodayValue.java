package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIN-WORDS: "Today's value" (ERA_ECONOMY_MONEY 3.5, 6): roughly what a sum of a past year would be in present-day
 * pounds, shown on hover only when the player turns it on (off by default) and always labelled an anachronism. Display
 * only: no amount in the books changes.
 * <p>
 * The table is a <b>placeholder (D30)</b>: the rounded UK price-level anchors of ERA_ECONOMY_MONEY 3.1 (1888 = 100,
 * written from memory of the ONS composite series, low confidence for any single value), straight lines between them.
 * The data lane replaces it with the sourced yearly series (section 7 item 4).
 */
public final class TodayValue {

    /** placeholder (D30): year and price index, 1888 = 100 */
    static final int[][] INDEX = {
            { 1888, 100 }, { 1892, 101 }, { 1900, 103 }, { 1914, 112 }, { 1920, 280 }, { 1923, 195 },
            { 1933, 158 }, { 1938, 175 }, { 1950, 340 }, { 1970, 740 }, { 1980, 2700 }, { 1990, 5000 },
            { 2000, 6800 }, { 2025, 15000 } };

    private TodayValue() {
    }

    /** @return the price index of {@code year} (clamped to the table's ends) */
    static double index(int year) {
        if (year <= INDEX[0][0]) {
            return INDEX[0][1];
        }
        for (int i = 1; i < INDEX.length; i++) {
            if (year <= INDEX[i][0]) {
                int[] a = INDEX[i - 1];
                int[] b = INDEX[i];
                return a[1] + (double) (year - a[0]) / (b[0] - a[0]) * (b[1] - a[1]);
            }
        }
        return INDEX[INDEX.length - 1][1];
    }

    /** @return how many present-day pounds one pound of {@code year} is worth (about 150 in 1888) */
    public static double multiplier(int year) {
        return INDEX[INDEX.length - 1][1] / index(year);
    }

    /** @return {@code amount} of {@code year} in present-day pounds, whole pounds, half up (null as nothing) */
    public static BigDecimal of(BigDecimal amount, int year) {
        BigDecimal value = amount != null ? amount : BigDecimal.ZERO;
        return value.multiply(BigDecimal.valueOf(multiplier(year))).setScale(0, RoundingMode.HALF_UP);
    }

    /**
     * @return the hover text "About £18,000 in today's money (an anachronism)", or null when the option is off (the
     *         default) or there is no amount
     */
    public static String hover(BigDecimal amount, int year) {
        if (!GameOptions.todayValue() || amount == null) {
            return null;
        }
        BigDecimal today = of(amount, year);
        String sum = (today.signum() < 0 ? "-" : "") + Money.SYMBOL + GameFormat.integer(today.abs().longValue());
        return LanguageModLoader.format("money_today_value", sum);
    }
}
