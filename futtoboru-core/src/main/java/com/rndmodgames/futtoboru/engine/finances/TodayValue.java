package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIN-WORDS: "Today's value" (ERA_ECONOMY_MONEY 3.5, 6): roughly what a sum of a past year would be in present-day
 * pounds, shown on hover only when the player turns it on (off by default) and always labelled an anachronism. Display
 * only: no amount in the books changes.
 * <p>
 * ECO-07 (D73): the series is the UK one of {@code gamedata/core/price_index.json} ({@link PriceIndex}, country
 * {@link PriceIndex#reference()}); "today" is its last record (2025). The anchors are still the rounded ERA_ECONOMY_MONEY 3.1
 * values (1888 = 100, straight lines between them); the research card replaces them in data, without code change.
 */
public final class TodayValue {

    private TodayValue() {
    }

    /** @return the UK price index of {@code year} (clamped to the series' ends) */
    static double index(int year) {
        return PriceIndex.table().level(PriceIndex.reference(), year);
    }

    /** @return how many present-day pounds one pound of {@code year} is worth (about 150 in 1888); 1 without a series */
    public static double multiplier(int year) {
        PriceIndex.Table t = PriceIndex.table();
        LocalDate today = t.lastDay(PriceIndex.reference());
        if (today == null) {
            return 1;
        }
        double then = t.level(PriceIndex.reference(), year);
        return then > 0 ? t.level(PriceIndex.reference(), today, null) / then : 1;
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
