package com.rndmodgames.futtoboru.engine.finances;

import java.io.InputStream;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ECO-07 (D73, docs/design/ECONOMY_1965.md §4.3): each country's price level from {@code gamedata/core/price_index.json}
 * (spec {@code price_index}). A record gives the level on its day <b>in the money of that day</b>; the series is made
 * continuous by the {@link Currencies} redenomination ratio (100 old francs = 1 new franc in 1960, 100 m$n = 1 peso ley
 * in 1970), and straight lines join the records in fractional years (a record on 1 January of each year, read on
 * 1 January, gives exactly the old year table). Before the first record the first holds, after the last the last.
 * <p>
 * A country with no record of its own (Q10 A, placeholder) uses the UK level carried through the dated exchange rate
 * ({@link FxRates}): a purchasing-power stand-in, so a price is never missing (D30).
 */
public final class PriceIndex {

    /**
     * DC-03b (D80): the country whose series is the stand-in for unstaged countries (the UK index): the country of the
     * default transfer market, the one the data flags.
     */
    public static String reference() {
        return com.rndmodgames.futtoboru.engine.recruitment.TransferMarkets.defaultCountry();
    }

    /** One record: the level {@code index} of {@code country} on {@code day}, counted in {@code currency}. */
    public record Point(String country, String currency, LocalDate day, double index, String confidence) {
    }

    /** The price series of one game data. */
    public static final class Table {

        private final Map<String, List<Point>> byCountry;
        private final Currencies.Table currencies;
        private final FxRates.Table fx;

        Table(Map<String, List<Point>> byCountry, Currencies.Table currencies, FxRates.Table fx) {
            this.byCountry = Collections.unmodifiableMap(byCountry);
            this.currencies = currencies;
            this.fx = fx;
        }

        /** @return the country's records by day (empty when it has none: the UK stand-in rules) */
        public List<Point> points(String country) {
            List<Point> p = country == null ? null : byCountry.get(country);
            return p == null ? List.of() : p;
        }

        /** ECO-08: @return the first country whose series starts in {@code currency}, or null when none does */
        public String countryKeeping(String currency) {
            for (Map.Entry<String, List<Point>> e : byCountry.entrySet()) {
                if (!e.getValue().isEmpty() && e.getValue().get(0).currency().equals(currency)) {
                    return e.getKey();
                }
            }
            return null;
        }

        /** @return true when {@code country} has a series of its own */
        public boolean has(String country) {
            return !points(country).isEmpty();
        }

        /** @return the day of the country's last record (the "today" of the today's-value hover), or null */
        public LocalDate lastDay(String country) {
            List<Point> p = points(country);
            return p.isEmpty() ? null : p.get(p.size() - 1).day();
        }

        /**
         * @return the price level of {@code country} on {@code day} counted in {@code unit} (null = the money of the
         *         country's own record nearest before the day), or NaN when there is no series, the unit is not on the
         *         record's redenomination chain and no exchange rate links them
         */
        public double level(String country, LocalDate day, String unit) {
            List<Point> p = points(country);
            if (p.isEmpty()) {
                return standIn(country, day, unit);
            }
            String u = unit != null ? unit : at(p, day).currency();
            double t = fractionalYear(day);
            Point first = p.get(0);
            if (t <= fractionalYear(first.day())) {
                return in(first, u);
            }
            for (int i = 1; i < p.size(); i++) {
                Point b = p.get(i);
                double tb = fractionalYear(b.day());
                if (t <= tb) {
                    Point a = p.get(i - 1);
                    double ta = fractionalYear(a.day());
                    double ia = in(a, u);
                    return ia + (t - ta) / (tb - ta) * (in(b, u) - ia);
                }
            }
            return in(p.get(p.size() - 1), u);
        }

        /** @return the price level of {@code country} on 1 January of {@code year}, in its records' own money */
        public double level(String country, int year) {
            return level(country, LocalDate.of(year, 1, 1), null); // SEASON-WINDOW-OK: a price index is kept by calendar year (1 January anchor), not a season window
        }

        /**
         * @return what {@code amount} of {@code fromMoney} on {@code from} is worth in {@code toMoney} on {@code to} at
         *         {@code country}'s prices (unrounded), or null when either level is unknown
         */
        public BigDecimal value(String country, BigDecimal amount, String fromMoney, LocalDate from, String toMoney,
                LocalDate to) {
            double a = level(country, from, fromMoney);
            double b = level(country, to, toMoney);
            if (amount == null || !(a > 0) || !(b > 0)) {
                return null;
            }
            return amount.multiply(BigDecimal.valueOf(b / a), MathContext.DECIMAL64);
        }

        /** The record in force on {@code day} (the latest on or before it, else the first). */
        private static Point at(List<Point> p, LocalDate day) {
            Point best = p.get(0);
            for (Point x : p) {
                if (day != null && !x.day().isAfter(day)) {
                    best = x;
                }
            }
            return best;
        }

        /** A record's level counted in {@code unit}: times the units of {@code unit} per unit of its money. */
        private double in(Point p, String unit) {
            if (unit.equals(p.currency())) {
                return p.index();
            }
            BigDecimal r = currencies.ratio(unit, p.currency());
            return r == null ? Double.NaN : p.index() * r.doubleValue();
        }

        /** Q10 A: the UK level on {@code day} carried into {@code unit} (default the country's money) by the rate. */
        private double standIn(String country, LocalDate day, String unit) {
            String uk0 = reference();
            if (uk0 == null || uk0.equals(country) || !has(uk0)) {
                return Double.NaN;
            }
            double uk = level(uk0, day, null);
            String u = unit != null ? unit : currencies.countryCurrency(country, day);
            String gbp = at(points(uk0), day).currency();
            if (u == null || u.equals(gbp)) {
                return uk;
            }
            BigDecimal r = fx.rate(gbp, u, day);
            return r == null ? Double.NaN : uk * r.doubleValue();
        }
    }

    private static final String CORE_FILE = "/gamedata/core/price_index.json";

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static Table cached;
    private static Table shipped;

    private PriceIndex() {
    }

    /** The year as a number, with the day as its fraction (1 January of 1890 = 1890.0 exactly). */
    static double fractionalYear(LocalDate day) {
        return day.getYear() + (day.getDayOfYear() - 1) / (double) day.lengthOfYear();
    }

    /**
     * The table of the loaded game data; without one (before a game, pure tests) the shipped core file read from the
     * classpath, so the today's-value hover always has its series.
     */
    public static synchronized Table table() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db != null ? db.getGameData() : null;
        return data != null ? table(data) : shipped();
    }

    /** The table of {@code data}; cached for the last data seen. */
    public static synchronized Table table(GameData data) {
        if (data == null) {
            return shipped();
        }
        if (GameData.keyOf(data) != cachedFor) {
            Map<String, List<Point>> by = new LinkedHashMap<>();
            for (DataRecord r : data.records("price_index", null)) {
                String country = r.str("country", null);
                String currency = r.str("currency", null);
                String day = r.str("date", null);
                BigDecimal index = r.decimal("index");
                if (country == null || currency == null || day == null || index == null || index.signum() <= 0) {
                    continue;
                }
                by.computeIfAbsent(country, k -> new ArrayList<>()).add(new Point(country, currency,
                        LocalDate.parse(day), index.doubleValue(), r.str("confidence", null)));
            }
            cached = new Table(sorted(by), Currencies.table(data), FxRates.table(data));
            cachedFor = GameData.keyOf(data);
        }
        return cached;
    }

    private static Table shipped() {
        if (shipped == null) {
            Map<String, List<Point>> by = new LinkedHashMap<>();
            try (InputStream in = PriceIndex.class.getResourceAsStream(CORE_FILE)) {
                JsonValue root = in == null ? null : new JsonReader().parse(in);
                for (JsonValue x = root == null ? null : root.child; x != null; x = x.next) {
                    String country = x.getString("country", null);
                    String currency = x.getString("currency", null);
                    String day = x.getString("date", null);
                    double index = x.getDouble("index", 0);
                    if (country != null && currency != null && day != null && index > 0) {
                        by.computeIfAbsent(country, k -> new ArrayList<>()).add(new Point(country, currency,
                                LocalDate.parse(day), index, x.getString("confidence", null)));
                    }
                }
            } catch (java.io.IOException | RuntimeException e) {
                by.clear();
            }
            shipped = new Table(sorted(by), Currencies.table(null), FxRates.table(null));
        }
        return shipped;
    }

    private static Map<String, List<Point>> sorted(Map<String, List<Point>> by) {
        Map<String, List<Point>> out = new LinkedHashMap<>();
        by.forEach((k, v) -> {
            List<Point> copy = new ArrayList<>(v);
            copy.sort((a, b) -> a.day().compareTo(b.day()));
            out.put(k, Collections.unmodifiableList(copy));
        });
        return out;
    }
}
