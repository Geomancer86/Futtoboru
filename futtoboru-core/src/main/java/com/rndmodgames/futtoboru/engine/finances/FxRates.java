package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ECO-02 (D73, docs/design/ECONOMY_1965.md §2.3): dated exchange rates ({@code gamedata/core/exchange_rates.json},
 * spec {@code exchange_rate}). Each record quotes one money against a pivot ({@code gold} before 1914, {@code usd}
 * for 1946-71, {@code gbp}) and holds from its day until that money's next record (the last-record rule of
 * {@code bank_rate.json}; before a money's first record its first record holds).
 * <p>
 * {@link #rate(String, String, LocalDate)} crosses two moneys through the pivot they share on the day; a pivot that is
 * itself a money is followed through its own record (m$n per US$ times US$ per gold unit), so moneys on different
 * pivots still meet. A money's record may be kept in the money before or after a redenomination: the seam is crossed
 * with ECO-01's {@link Currencies} ratio (493.7 old francs per US$ = 4.937 new francs). Official market only (Q2 A);
 * every number is a placeholder (D30) until RESEARCH_PLAN_1965 stages it. The engine still counts in pounds.
 * <p>
 * ECO-03: records of another market are kept apart and never enter {@link Table#rate}; {@link Table#records(String,
 * String)} serves them. Market {@value #GOLD_PREMIUM} (pivot {@value #GOLD_COIN}) is the paper money per gold coin
 * that {@link GoldPremium} reads (Argentina's m$n per gold peso, D71; was {@code finances/gold_premium.json}).
 */
public final class FxRates {

    /** Before 1914: the gold of one pre-1914 pound sterling. */
    public static final String GOLD = "gold";
    /** The official market (the default of a record without {@code market}). */
    public static final String OFFICIAL = "official";
    /** ECO-03: the market of a paper money quoted per its own country's gold coin (the gold premium). */
    public static final String GOLD_PREMIUM = "gold-premium";
    /** ECO-03: the pivot of a {@link #GOLD_PREMIUM} record, one gold coin of the money's country (a gold peso). */
    public static final String GOLD_COIN = "gold-coin";

    /** From {@code day}, {@code num / den} units of {@code currency} buy one unit of {@code pivot}. */
    public record Rate(String currency, LocalDate day, String pivot, BigDecimal num, BigDecimal den, String regime) {

        /** @return units of the money per pivot unit */
        public BigDecimal perPivot() {
            return num.divide(den, MathContext.DECIMAL64);
        }
    }

    /** A value kept as a fraction so a rate given as {@code inPivot} (US$ 2.80 a pound) crosses back exactly. */
    private record Frac(BigDecimal num, BigDecimal den) {

        Frac times(BigDecimal n, BigDecimal d) {
            return new Frac(num.multiply(n), den.multiply(d));
        }
    }

    /** The rates of one game data, by money. */
    public static final class Table {

        private final Map<String, List<Rate>> byCurrency;
        private final Map<String, Map<String, List<Rate>>> otherMarkets;
        private final Currencies.Table currencies;

        Table(Map<String, List<Rate>> byCurrency, Map<String, Map<String, List<Rate>>> otherMarkets,
                Currencies.Table currencies) {
            this.byCurrency = Collections.unmodifiableMap(byCurrency);
            this.otherMarkets = Collections.unmodifiableMap(otherMarkets);
            this.currencies = currencies;
        }

        /**
         * @return the records of {@code market} kept in {@code currency}, by day (empty for none); {@link #OFFICIAL}
         *         gives {@link #records(String)}
         */
        public List<Rate> records(String currency, String market) {
            List<Rate> r = currency == null ? null : market(market).get(currency);
            return r == null ? List.of() : r;
        }

        /** @return every money with records of {@code market}, each by day (empty for none) */
        public Map<String, List<Rate>> market(String market) {
            if (market == null || OFFICIAL.equals(market)) {
                return byCurrency;
            }
            Map<String, List<Rate>> m = otherMarkets.get(market);
            return m == null ? Map.of() : m;
        }

        /** @return the moneys and country periods this table crosses with */
        public Currencies.Table currencies() {
            return currencies;
        }

        /** @return the official records kept in {@code currency} itself, by day (empty for none) */
        public List<Rate> records(String currency) {
            List<Rate> r = currency == null ? null : byCurrency.get(currency);
            return r == null ? List.of() : r;
        }

        /**
         * @return how many units of {@code to} one unit of {@code from} buys on {@code day} (US$ 2.80 for a pound in
         *         1965), 1 for the same money, the redenomination ratio along one chain (0.01 new franc per old franc),
         *         or null when either money has no rate that day
         */
        public BigDecimal rate(String from, String to, LocalDate day) {
            if (from == null || to == null || day == null) {
                return null;
            }
            BigDecimal chain = currencies.ratio(to, from);
            if (chain != null) {
                return chain;
            }
            Map<String, Frac> a = reach(from, day);
            Map<String, Frac> b = reach(to, day);
            for (Map.Entry<String, Frac> e : a.entrySet()) {
                Frac f = b.get(e.getKey());
                if (f != null) {
                    Frac x = e.getValue(); // units of `from` per key; f = units of `to` per key
                    return f.num().multiply(x.den()).divide(f.den().multiply(x.num()), MathContext.DECIMAL64);
                }
            }
            return null;
        }

        /** @return {@code amount} of {@code from} in {@code to} on {@code day} (unrounded), or null without a rate */
        public BigDecimal convert(BigDecimal amount, String from, String to, LocalDate day) {
            BigDecimal r = rate(from, to, day);
            return amount == null || r == null ? null : amount.multiply(r, MathContext.DECIMAL64);
        }

        /**
         * @return units of {@code currency} per unit of every pivot reachable on {@code day}, nearest first: the money
         *         itself (1), its record's pivot, that pivot's own record's pivot, and so on
         */
        private Map<String, Frac> reach(String currency, LocalDate day) {
            Map<String, Frac> out = new LinkedHashMap<>();
            out.put(currency, new Frac(BigDecimal.ONE, BigDecimal.ONE));
            String key = currency;
            Frac value = out.get(currency);
            for (int depth = 0; depth < 4; depth++) {
                Rate r = locate(key, day);
                // one unit of the record's money is `ratio(key, record money)` units of `key` (the redenomination seam)
                BigDecimal seam = r == null ? null : currencies.ratio(key, r.currency());
                if (seam == null || out.containsKey(r.pivot())) {
                    break;
                }
                value = value.times(r.num().multiply(seam), r.den());
                out.put(r.pivot(), value);
                key = r.pivot();
            }
            return out;
        }

        /**
         * The record in force on {@code day} for {@code currency}, looking at every money on its redenomination chain:
         * the latest record on or before the day, else the earliest record of all (before the series starts).
         */
        private Rate locate(String currency, LocalDate day) {
            if (currency == null || GOLD.equals(currency)) {
                return null;
            }
            Rate best = null;
            Rate first = null;
            for (Map.Entry<String, List<Rate>> e : byCurrency.entrySet()) {
                if (!e.getKey().equals(currency) && currencies.ratio(currency, e.getKey()) == null) {
                    continue;
                }
                for (Rate r : e.getValue()) {
                    if (first == null || r.day().isBefore(first.day())) {
                        first = r;
                    }
                    if (!r.day().isAfter(day) && (best == null || r.day().isAfter(best.day()))) {
                        best = r;
                    }
                }
            }
            return best != null ? best : first;
        }
    }

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static Table cached;

    private FxRates() {
    }

    /** @return {@link Table#rate} in the loaded game data (null without one) */
    public static BigDecimal rate(String from, String to, LocalDate day) {
        return table().rate(from, to, day);
    }

    /** The table of the loaded game data (empty without one). */
    public static synchronized Table table() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        return table(db != null ? db.getGameData() : null);
    }

    /** The table of {@code data}; cached for the last data seen. */
    public static synchronized Table table(GameData data) {
        if (data == null) {
            return new Table(Map.of(), Map.of(), Currencies.table(null));
        }
        if (GameData.keyOf(data) != cachedFor) {
            Map<String, List<Rate>> by = new HashMap<>();
            Map<String, Map<String, List<Rate>>> others = new HashMap<>();
            for (DataRecord r : data.records("exchange_rate", null)) {
                String market = r.str("market", OFFICIAL);
                String day = r.str("date", null);
                String currency = r.str("currency", null);
                String pivot = r.str("pivot", null);
                if (market == null || day == null || day.length() != 10 || currency == null || pivot == null) {
                    continue;
                }
                BigDecimal num;
                BigDecimal den;
                if (r.has("perPivot")) {
                    num = r.decimal("perPivot");
                    den = BigDecimal.ONE;
                } else if (r.has("inPivot")) {
                    num = BigDecimal.ONE;
                    den = r.decimal("inPivot");
                } else {
                    continue;
                }
                if (num == null || den == null || num.signum() <= 0 || den.signum() <= 0) {
                    continue;
                }
                Map<String, List<Rate>> into = OFFICIAL.equals(market) ? by
                        : others.computeIfAbsent(market, k -> new HashMap<>());
                into.computeIfAbsent(currency, k -> new ArrayList<>())
                        .add(new Rate(currency, LocalDate.parse(day), pivot, num, den, r.str("regime", null)));
            }
            Map<String, Map<String, List<Rate>>> otherSorted = new HashMap<>();
            others.forEach((m, v) -> otherSorted.put(m, Collections.unmodifiableMap(sortByDay(v))));
            cached = new Table(sortByDay(by), otherSorted, Currencies.table(data));
            cachedFor = GameData.keyOf(data);
        }
        return cached;
    }

    private static Map<String, List<Rate>> sortByDay(Map<String, List<Rate>> by) {
        Map<String, List<Rate>> sorted = new LinkedHashMap<>();
        by.forEach((k, v) -> {
            v.sort(Comparator.comparing(Rate::day));
            sorted.put(k, Collections.unmodifiableList(v));
        });
        return sorted;
    }
}
