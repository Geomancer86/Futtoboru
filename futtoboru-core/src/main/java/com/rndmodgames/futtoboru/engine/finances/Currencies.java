package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ECO-01 (D73, docs/design/ECONOMY_1965.md §2.2): the moneys of {@code gamedata/core/currencies.json} (spec
 * {@code currency}) and each country's dated {@code currencies} on its row in {@code countries.json}.
 * <p>
 * A redenomination turns {@code ratio} units of the old money into one of the new on its day (100 old francs = 1 new
 * franc on 1 Jan 1960); one to the money itself with ratio 1 only switches the display (the pound's Decimal Day,
 * 15 Feb 1971: 100 new pence instead of 240). Data and lookups only: the engine still keeps its sums in pounds and
 * {@code Currency}/{@code CareerCurrency} still read {@code currencyPerPound} (ECO-04/05 move the books).
 */
public final class Currencies {

    /** Pounds, shillings and pence. */
    public static final String SD = "sd";
    /** A decimal money. */
    public static final String DECIMAL = "decimal";

    /** From {@code day}, {@code ratio} units of the old money make one of {@code to}; display/minor units after it. */
    public record Redenomination(LocalDate day, String to, BigDecimal ratio, Integer minorUnits, String display) {

        /** @return true when the money stays the same and only its display changes (Decimal Day) */
        public boolean displaySwitch(String from) {
            return to.equals(from);
        }
    }

    /** One money: {@code minorUnits} minor units make one main unit (240 pence to the £sd pound, 100, 1 for lire). */
    public record Money(String id, String name, String symbol, String code, int minorUnits, String display,
            LocalDate from, LocalDate until, List<Redenomination> redenominations) {
    }

    /** A country keeps its books in {@code currency} from {@code from} to {@code until}, both days included (null = open). */
    public record Period(String currency, LocalDate from, LocalDate until) {

        boolean covers(LocalDate day) {
            return (from == null || !day.isBefore(from)) && (until == null || !day.isAfter(until));
        }
    }

    /** The moneys of one game data and the countries' dated mapping. */
    public static final class Table {

        private final Map<String, Money> moneys;
        private final Map<String, List<Period>> countries;

        Table(Map<String, Money> moneys, Map<String, List<Period>> countries) {
            this.moneys = Collections.unmodifiableMap(moneys);
            this.countries = Collections.unmodifiableMap(countries);
        }

        /** @return the money of that id, or null */
        public Money get(String id) {
            return id == null ? null : moneys.get(id);
        }

        /** @return every money by id, in file order */
        public Map<String, Money> all() {
            return moneys;
        }

        /** @return the country's dated periods (empty when it has none: the old {@code currencyPerPound} data rules) */
        public List<Period> periods(String countryId) {
            List<Period> p = countryId == null ? null : countries.get(countryId);
            return p == null ? List.of() : p;
        }

        /** @return the money {@code countryId} keeps its books in on {@code day}, or null for none on that day */
        public String countryCurrency(String countryId, LocalDate day) {
            if (day == null) {
                return null;
            }
            for (Period p : periods(countryId)) {
                if (p.covers(day)) {
                    return p.currency();
                }
            }
            return null;
        }

        /** @return how {@code id} is shown on {@code day}: {@link #SD} or {@link #DECIMAL} (null for an unknown money) */
        public String display(String id, LocalDate day) {
            Money m = get(id);
            if (m == null) {
                return null;
            }
            String display = m.display();
            for (Redenomination r : m.redenominations()) {
                if (r.displaySwitch(id) && day != null && !day.isBefore(r.day()) && r.display() != null) {
                    display = r.display();
                }
            }
            return display;
        }

        /** @return the minor units per main unit of {@code id} on {@code day} (240 for £sd before 15 Feb 1971), 0 if unknown */
        public int minorUnits(String id, LocalDate day) {
            Money m = get(id);
            if (m == null) {
                return 0;
            }
            int units = m.minorUnits();
            for (Redenomination r : m.redenominations()) {
                if (r.displaySwitch(id) && day != null && !day.isBefore(r.day()) && r.minorUnits() != null) {
                    units = r.minorUnits();
                }
            }
            return units;
        }

        /** @return the redenomination of {@code id} that falls on {@code day} exactly, or null (the era event's hook) */
        public Redenomination on(String id, LocalDate day) {
            Money m = get(id);
            if (m == null || day == null) {
                return null;
            }
            for (Redenomination r : m.redenominations()) {
                if (r.day().equals(day)) {
                    return r;
                }
            }
            return null;
        }

        /** @return the money that {@code id} has become by {@code day}, following its redenominations (itself if none) */
        public String successor(String id, LocalDate day) {
            String cur = id;
            Set<String> seen = new HashSet<>();
            while (cur != null && seen.add(cur)) {
                Redenomination next = nextChange(cur);
                if (next == null || day == null || day.isBefore(next.day())) {
                    return cur;
                }
                cur = next.to();
            }
            return cur;
        }

        /**
         * @return how many units of {@code from} make one unit of {@code to} along the redenomination chain (100 for
         *         old franc to new franc, 0.01 the other way, 1 for the same money), or null when the two are not on one
         *         chain (two countries' moneys: that is an exchange rate, ECO-02)
         */
        public BigDecimal ratio(String from, String to) {
            if (from == null || to == null) {
                return null;
            }
            if (from.equals(to)) {
                return BigDecimal.ONE;
            }
            BigDecimal forward = chain(from, to);
            if (forward != null) {
                return forward;
            }
            BigDecimal back = chain(to, from);
            return back == null ? null : BigDecimal.ONE.divide(back, MathContext.DECIMAL64);
        }

        private BigDecimal chain(String from, String to) {
            BigDecimal product = BigDecimal.ONE;
            String cur = from;
            Set<String> seen = new HashSet<>();
            while (seen.add(cur)) {
                Redenomination next = nextChange(cur);
                if (next == null) {
                    return null;
                }
                product = product.multiply(next.ratio());
                cur = next.to();
                if (cur.equals(to)) {
                    return product;
                }
            }
            return null;
        }

        /** The last redenomination of {@code id} into another money (a display switch is not one). */
        private Redenomination nextChange(String id) {
            Money m = get(id);
            if (m == null) {
                return null;
            }
            Redenomination found = null;
            for (Redenomination r : m.redenominations()) {
                if (!r.displaySwitch(id)) {
                    found = r;
                }
            }
            return found;
        }
    }

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static Table cached = new Table(Map.of(), Map.of());

    private Currencies() {
    }

    /** The table of the loaded game data (empty without one). */
    public static synchronized Table table() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        return table(db != null ? db.getGameData() : null);
    }

    /** The table of {@code data}; cached for the last data seen. */
    public static synchronized Table table(GameData data) {
        if (data == null) {
            return new Table(Map.of(), Map.of());
        }
        if (GameData.keyOf(data) != cachedFor) {
            Map<String, Money> moneys = new LinkedHashMap<>();
            for (DataRecord r : data.records("currency", null)) {
                List<Redenomination> list = new ArrayList<>();
                JsonValue reds = r.raw("redenominations");
                for (JsonValue x = reds == null ? null : reds.child; x != null; x = x.next) {
                    JsonValue minor = x.get("minorUnits");
                    list.add(new Redenomination(LocalDate.parse(x.getString("date")), x.getString("to"),
                            new BigDecimal(x.get("ratio").asString()), minor == null ? null : minor.asInt(),
                            x.getString("display", null)));
                }
                list.sort((a, b) -> a.day().compareTo(b.day()));
                moneys.put(r.id(), new Money(r.id(), r.str("name"), r.str("symbol"), r.str("code", null),
                        r.integer("minorUnits"), r.str("display"), day(r.str("from", null)), day(r.str("until", null)),
                        Collections.unmodifiableList(list)));
            }
            Map<String, List<Period>> countries = new LinkedHashMap<>();
            for (DataRecord r : data.records("country", null)) {
                JsonValue periods = r.raw("currencies");
                if (periods == null) {
                    continue;
                }
                List<Period> list = new ArrayList<>();
                for (JsonValue x = periods.child; x != null; x = x.next) {
                    list.add(new Period(x.getString("currency"), day(x.getString("from", null)),
                            day(x.getString("until", null))));
                }
                countries.put(r.id(), Collections.unmodifiableList(list));
            }
            cached = new Table(moneys, countries);
            cachedFor = GameData.keyOf(data);
        }
        return cached;
    }

    private static LocalDate day(String text) {
        return text == null ? null : LocalDate.parse(text);
    }
}
