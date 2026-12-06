package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ECO-16 (D73, ECONOMY_1965): a country's own overdraft rate, a dated series ({@code gamedata/core/finances/
 * overdraft_rates.json}, spec {@code overdraft_rate}). A step holds from its day until the country's next one and is
 * either a {@code margin}, points over the UK Bank Rate ({@link BankRate}), or an own {@code rate}, the bank's whole
 * charge in per cent a year (Argentina, whose banks never followed the Bank of England). A club reads its country's
 * series only while its books are in that country's money ({@link #stepFor}); a country with no series, a day before its
 * first step, or a club with books in another money pays Bank Rate plus the finance rule {@code overdraft-margin},
 * so Scotland and Ireland follow the UK. Every club alike, the player's and the AI's (D31). Placeholders (D30).
 */
public final class OverdraftRates {

    /** From {@code day}, a bank charges {@code rate} per cent a year, or Bank Rate plus {@code margin} points (the other is null) */
    public record Step(LocalDate day, BigDecimal rate, BigDecimal margin) {
    }

    private static GameData cachedFor;
    private static Map<String, List<Step>> cached;

    private OverdraftRates() {
    }

    /** The series of the loaded game data (none without one), by country id. */
    public static synchronized Map<String, List<Step>> series() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        return series(db != null ? db.getGameData() : null);
    }

    /** The series of {@code data}, by country id, each by day; cached for the last data seen. */
    public static synchronized Map<String, List<Step>> series(GameData data) {
        if (data == null) {
            return Map.of();
        }
        if (data != cachedFor) {
            Map<String, List<Step>> by = new HashMap<>();
            for (DataRecord r : data.records("overdraft_rate", null)) {
                String country = r.str("country", null);
                String day = r.str("date", null);
                BigDecimal rate = r.has("rate") ? r.decimal("rate") : null;
                BigDecimal margin = r.has("margin") ? r.decimal("margin") : null;
                if (country == null || day == null || day.length() != 10 || (rate == null) == (margin == null)) {
                    continue;
                }
                by.computeIfAbsent(country, k -> new ArrayList<>()).add(new Step(LocalDate.parse(day), rate, margin));
            }
            by.values().forEach(v -> v.sort(Comparator.comparing(Step::day)));
            Map<String, List<Step>> frozen = new HashMap<>();
            by.forEach((k, v) -> frozen.put(k, Collections.unmodifiableList(v)));
            cached = Collections.unmodifiableMap(frozen);
            cachedFor = data;
        }
        return cached;
    }

    /** @return the step of {@code country} in force on {@code day}, or null (no series, or before its first step) */
    public static Step on(Map<String, List<Step>> series, String country, LocalDate day) {
        List<Step> steps = series == null || country == null || day == null ? null : series.get(country);
        Step at = null;
        if (steps != null) {
            for (Step s : steps) {
                if (s.day().isAfter(day)) {
                    break;
                }
                at = s;
            }
        }
        return at;
    }

    /**
     * @return the step that prices {@code club}'s overdraft on {@code day}: its country's, while its books are in that
     *         country's money; null when it follows the UK
     */
    public static Step stepFor(Map<String, List<Step>> series, Club club, LocalDate day) {
        if (club == null || club.getCountry() == null || day == null) {
            return null;
        }
        String country = club.getCountry().getDataId();
        Step step = on(series, country, day);
        if (step == null) {
            return null;
        }
        String own = BookMoney.resolve(country, day, Currencies.table());
        return own.equals(BookMoney.of(club, day)) ? step : null;
    }

    /**
     * @return what an overdraft costs a year on {@code day} in per cent: the club's own step (its {@code rate}, or Bank
     *         Rate plus its {@code margin}), else Bank Rate plus the rule margin ({@link Overdraft#annualRate})
     */
    public static BigDecimal annualRate(Map<String, List<Step>> series, Club club, List<BankRate.Change> bank,
            Map<String, BigDecimal> rules, LocalDate day) {
        Step step = stepFor(series, club, day);
        if (step == null) {
            return Overdraft.annualRate(bank, rules, day);
        }
        return step.rate() != null ? step.rate() : BankRate.on(bank, day).add(step.margin());
    }
}
