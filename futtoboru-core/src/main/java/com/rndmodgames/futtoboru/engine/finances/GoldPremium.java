package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Currency;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ARG-PLAY-4 (D71 Q3): the gold premium, paper money per gold unit in a country on paper money (Argentina's m$n per
 * gold peso), a dated era fact: each value holds from its day until the next. The series is a placeholder (D30) for
 * research card R-ARG-GOLD.
 * <p>
 * ECO-03 (D73, ECONOMY_1965 §2.3): a view on {@link FxRates}. The series is the {@value FxRates#GOLD_PREMIUM} market of
 * {@code gamedata/core/exchange_rates.json} (pivot {@value FxRates#GOLD_COIN}, {@code perPivot} = the premium; moved
 * from the retired {@code finances/gold_premium.json} with the same ids and values), filed under every country that
 * keeps its books in that money ({@code countries.json} {@code currencies}).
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

    private static Object cachedFor; // GameData.keyOf: never the data itself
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
        if (GameData.keyOf(data) != cachedFor) {
            FxRates.Table fx = FxRates.table(data);
            Map<String, List<FxRates.Rate>> premiums = fx.market(FxRates.GOLD_PREMIUM);
            Map<String, List<Change>> byCountry = new HashMap<>();
            if (!premiums.isEmpty()) {
                for (DataRecord c : data.records("country", null)) {
                    String country = c.str("id", null);
                    if (country == null) {
                        continue;
                    }
                    Set<String> moneys = new LinkedHashSet<>();
                    for (Currencies.Period p : fx.currencies().periods(country)) {
                        moneys.add(p.currency());
                    }
                    for (String money : moneys) {
                        for (FxRates.Rate r : premiums.getOrDefault(money, List.of())) {
                            if (FxRates.GOLD_COIN.equals(r.pivot()) && r.den().compareTo(BigDecimal.ONE) == 0) {
                                byCountry.computeIfAbsent(country, k -> new ArrayList<>())
                                        .add(new Change(country, r.day(), r.num()));
                            }
                        }
                    }
                }
            }
            Map<String, List<Change>> sorted = new HashMap<>();
            byCountry.forEach((k, v) -> {
                v.sort(Comparator.comparing(Change::day));
                sorted.put(k, Collections.unmodifiableList(v));
            });
            cached = Collections.unmodifiableMap(sorted);
            cachedFor = GameData.keyOf(data);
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
     * ARGREV-14: the premium to show on the accounts: like {@link #on(Country, LocalDate)}, but null once {@code day}
     * is past the last dated change of the series (the sourced data ends there, the gold line of an 1890s page is not
     * a 1965 one); the premium itself still prices imports.
     */
    public static BigDecimal shownOn(Country country, LocalDate day) {
        return shownOn(country == null || country.getDataId() == null ? null : series().get(country.getDataId()), day);
    }

    /** @return {@link #shownOn(Country, LocalDate)} for a series already in hand */
    public static BigDecimal shownOn(List<Change> series, LocalDate day) {
        if (series == null || series.isEmpty() || day == null || day.isAfter(series.get(series.size() - 1).day())) {
            return null;
        }
        return on(series, day);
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
