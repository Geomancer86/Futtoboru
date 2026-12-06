package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Currency;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ARG-PLAY-4 (D71 Q3): the gold premium, paper money per gold unit in a country on paper money (Argentina's m$n per
 * gold peso), a dated era fact ({@code gamedata/core/finances/gold_premium.json}, spec {@code gold_premium}): each value
 * holds from its day until the next. The series is a placeholder (D30) for research card R-ARG-GOLD.
 * <p>
 * Imported goods (balls, kit) cost the premium times their gold price. The engine keeps its sums in pounds that a
 * country's money shows at a fixed era rate ({@link Currency#perPound()}), so an import priced at {@code P} pounds in
 * Britain costs {@code P x goldPerPound x premium / perPound} engine pounds there ({@link #importFactor}); a country
 * without a currency or a series pays its gold price (factor one, the English game unchanged).
 */
public final class GoldPremium {

    /** From {@code day}, {@code premium} paper units buy one gold unit in {@code country} (a data id). */
    public record Change(String country, LocalDate day, BigDecimal premium) {
    }

    private static GameData cachedFor;
    private static Map<String, List<Change>> cached = Map.of();

    private GoldPremium() {
    }

    /** The series of the loaded game data by country (empty without one). */
    public static synchronized Map<String, List<Change>> series() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        return series(db != null ? db.getGameData() : null);
    }

    /** The series of {@code data} by country, each by day; cached for the last data seen. */
    public static synchronized Map<String, List<Change>> series(GameData data) {
        if (data == null) {
            return Map.of();
        }
        if (data != cachedFor) {
            Map<String, List<Change>> byCountry = new HashMap<>();
            for (DataRecord r : data.records("gold_premium", null)) {
                String day = r.str("date");
                String country = r.str("country", null);
                BigDecimal premium = r.has("premium") ? r.decimal("premium") : null;
                if (day == null || day.length() != 10 || premium == null || country == null) {
                    continue;
                }
                byCountry.computeIfAbsent(country, k -> new ArrayList<>()).add(new Change(country, LocalDate.parse(day), premium));
            }
            Map<String, List<Change>> sorted = new HashMap<>();
            byCountry.forEach((k, v) -> {
                v.sort(Comparator.comparing(Change::day));
                sorted.put(k, Collections.unmodifiableList(v));
            });
            cached = Collections.unmodifiableMap(sorted);
            cachedFor = data;
        }
        return cached;
    }

    /** @return the premium in force on {@code day} (the first of the series before it starts), or null for none */
    public static BigDecimal on(List<Change> series, LocalDate day) {
        if (series == null || series.isEmpty() || day == null) {
            return null;
        }
        Change at = series.get(0);
        for (Change c : series) {
            if (c.day().isAfter(day)) {
                break;
            }
            at = c;
        }
        return at.premium();
    }

    /** @return the premium of {@code country} on {@code day} in the loaded data, or null when it has no series */
    public static BigDecimal on(Country country, LocalDate day) {
        return country == null || country.getDataId() == null ? null : on(series().get(country.getDataId()), day);
    }

    /**
     * @return what one pound of gold price costs in engine pounds in {@code currency}'s country at {@code premium}:
     *         {@code goldPerPound x premium / perPound}; one when either is missing
     */
    public static BigDecimal importFactor(Currency currency, BigDecimal premium) {
        if (currency == null || premium == null || currency.goldPerPound() == null || currency.perPound() == null
                || currency.perPound().signum() <= 0) {
            return BigDecimal.ONE;
        }
        return currency.goldPerPound().multiply(premium).divide(currency.perPound(), 6, RoundingMode.HALF_UP);
    }

    /** @return the import factor of {@code country} on {@code day} (one for a £ country or one without a series) */
    public static BigDecimal importFactor(Country country, LocalDate day) {
        return country == null ? BigDecimal.ONE : importFactor(country.getCurrency(), on(country, day));
    }

    /**
     * @return {@code goldPrice} (engine pounds at the British price) as the club's country pays it on {@code day}:
     *         the same object, untouched, where the factor is one (England byte-identical); else to the penny
     */
    public static BigDecimal importCost(BigDecimal goldPrice, Country country, LocalDate day) {
        if (country == null || country.getCurrency() == null) {
            return goldPrice; // a £ country pays the gold price itself
        }
        return importCost(goldPrice, country.getCurrency(), on(country, day));
    }

    /** {@link #importCost(BigDecimal, Country, LocalDate)} with the currency and premium given */
    public static BigDecimal importCost(BigDecimal goldPrice, Currency currency, BigDecimal premium) {
        BigDecimal factor = importFactor(currency, premium);
        if (goldPrice == null || factor.compareTo(BigDecimal.ONE) == 0) {
            return goldPrice;
        }
        return goldPrice.multiply(factor).setScale(Math.max(2, goldPrice.scale()), RoundingMode.HALF_UP);
    }

    /** @return the accounts' one-line note "Gold at 3.2" for {@code premium}, or null without one */
    public static String note(BigDecimal premium) {
        if (premium == null) {
            return null;
        }
        int digits = premium.stripTrailingZeros().scale() > 1 ? 2 : 1;
        return LanguageModLoader.format("finances_gold_premium_line", GameFormat.decimal(premium.doubleValue(), digits));
    }
}
