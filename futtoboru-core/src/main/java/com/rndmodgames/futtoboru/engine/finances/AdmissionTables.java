package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ECO-12 (D73, docs/design/ECONOMY_1965.md): the post-war gate as football rule money, from data.
 * <ul>
 * <li>{@code finances/admission.json} (spec {@code admission_price}): a country's League admission from a day, in
 * that day's money. Each record holds until the country's next; a {@code monthly} record steps each calendar month
 * toward the next record (geometric, Q7 A: Argentina's in-season inflation). England and Scotland step by season.</li>
 * <li>{@code finances/gate_shares.json} (spec {@code gate_share}): a country's League gate rule from a day: the
 * league's levy (share of the gross gate, to its pool) and the visitors' share of the gate after the levy.</li>
 * </ul>
 * A country's tables start in 1946: before its first record nothing here applies and the gate is the game it always
 * was (pre-1946 identical). Every number is a placeholder (D30). The same rules for every club, the player's and the
 * AI's (D31).
 */
public final class AdmissionTables {

    /** A country's admission from {@code day}: {@code price} in {@code currency}; {@code monthly} steps to the next. */
    public record Price(String country, String currency, LocalDate day, BigDecimal price, boolean monthly,
            String region, List<String> clubs, LocalDate until) {

        /** A national record (no scope, open-ended). */
        public Price(String country, String currency, LocalDate day, BigDecimal price, boolean monthly) {
            this(country, currency, day, price, monthly, null, List.of(), null);
        }

        /** @return true for a record scoped to a pool region and/or a club list (ADM-REGION), false for the country's own */
        public boolean scoped() {
            return region != null || !clubs.isEmpty();
        }

        /** @return true when {@code day} is in the record's from/until window */
        boolean holdsOn(LocalDate when) {
            return !when.isBefore(day) && (until == null || !when.isAfter(until));
        }
    }

    /** A country's League gate rule from {@code day}: the visitors' share (after the levy) and the levy. */
    public record Share(String country, LocalDate day, BigDecimal visitorsShare, BigDecimal levy,
            BigDecimal cupVisitorsShare, BigDecimal cupLevy) {

        /** A League-only rule (no cup rule). */
        public Share(String country, LocalDate day, BigDecimal visitorsShare, BigDecimal levy) {
            this(country, day, visitorsShare, levy, null, null);
        }

        /** @return true when the country's cup ties at the home ground are split too (GATE65-01) */
        public boolean hasCupRule() {
            return cupVisitorsShare != null && cupLevy != null;
        }

        /** @return the rule a cup tie is split by: the cup shares in the League's place (GATE65-01) */
        public Share forCup() {
            return new Share(country, day, cupVisitorsShare, cupLevy, null, null);
        }
    }

    /** The money split of one gate: the league's levy, the visitors' share, and what the home club keeps. */
    public record Split(BigDecimal levy, BigDecimal visitors, BigDecimal kept) {
    }

    /**
     * A club of a country without its own table that keeps its books in pounds reads the default country's (Welsh FL
     * clubs): the country of the default transfer market, the one the data flags (DC-03b).
     */
    static String poundFallback() {
        return com.rndmodgames.futtoboru.engine.recruitment.TransferMarkets.defaultCountry();
    }

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static Map<String, List<Price>> prices = Map.of();
    private static Map<String, List<Price>> scopedPrices = Map.of();
    private static Map<String, List<Share>> shares = Map.of();

    private AdmissionTables() {
    }

    private static GameData data() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        return db != null ? db.getGameData() : null;
    }

    private static synchronized void load(GameData data) {
        if (GameData.keyOf(data) == cachedFor) {
            return;
        }
        Map<String, List<Price>> p = new LinkedHashMap<>();
        Map<String, List<Price>> sp = new LinkedHashMap<>();
        Map<String, List<Share>> s = new LinkedHashMap<>();
        if (data != null) {
            for (DataRecord r : data.records("admission_price", null)) {
                String day = r.str("date");
                BigDecimal price = r.has("price") ? r.decimal("price") : null;
                if (r.str("country") == null || day == null || day.length() != 10 || price == null
                        || price.signum() <= 0) {
                    continue;
                }
                List<String> clubs = new ArrayList<>();
                if (r.has("clubs")) {
                    for (com.badlogic.gdx.utils.JsonValue x = r.raw("clubs").child; x != null; x = x.next) {
                        clubs.add(x.asString());
                    }
                }
                String until = r.str("until");
                Price rec = new Price(r.str("country"), r.str("currency", Amount.GBP), LocalDate.parse(day), price,
                        Boolean.TRUE.equals(r.bool("monthly", false)), r.str("region"),
                        Collections.unmodifiableList(clubs),
                        until != null && until.length() == 10 ? LocalDate.parse(until) : null);
                (rec.scoped() ? sp : p).computeIfAbsent(r.str("country"), k -> new ArrayList<>()).add(rec);
            }
            for (DataRecord r : data.records("gate_share", null)) {
                String day = r.str("date");
                if (r.str("country") == null || day == null || day.length() != 10) {
                    continue;
                }
                s.computeIfAbsent(r.str("country"), k -> new ArrayList<>()).add(new Share(r.str("country"),
                        LocalDate.parse(day), share(r, "visitorsShare"), share(r, "levy"),
                        r.has("cupVisitorsShare") ? share(r, "cupVisitorsShare") : null,
                        r.has("cupLevy") ? share(r, "cupLevy") : null));
            }
        }
        p.values().forEach(l -> l.sort(Comparator.comparing(Price::day)));
        sp.values().forEach(l -> l.sort(Comparator.comparing(Price::day)));
        sp.replaceAll((k, l) -> Collections.unmodifiableList(l));
        s.values().forEach(l -> l.sort(Comparator.comparing(Share::day)));
        p.replaceAll((k, l) -> Collections.unmodifiableList(l));
        s.replaceAll((k, l) -> Collections.unmodifiableList(l));
        prices = p;
        scopedPrices = sp;
        shares = s;
        cachedFor = GameData.keyOf(data);
    }

    private static BigDecimal share(DataRecord r, String field) {
        BigDecimal v = r.has(field) ? r.decimal(field) : null;
        return v == null || v.signum() < 0 ? BigDecimal.ZERO : v;
    }

    /** @return the admission records of {@code country} (empty without a table), by day */
    public static synchronized List<Price> prices(String country) {
        load(data());
        return prices.getOrDefault(country, List.of());
    }

    /** ADM-REGION: the region- or club-scoped admission records of {@code country} (empty without any), by day */
    public static synchronized List<Price> scopedPrices(String country) {
        load(data());
        return scopedPrices.getOrDefault(country, List.of());
    }

    /**
     * ADM-REGION: the most specific scoped record in force on {@code day} for a club: one naming the club beats one
     * naming its pool region; within a scope the latest from-date wins. Null when none applies (the country's own
     * record then holds). Pure: the caller passes the club's data id and its pool region id.
     */
    public static Price scopedOn(List<Price> rows, String clubId, String regionId, LocalDate day) {
        Price byRegion = null;
        for (Price r : rows) {
            if (day == null || !r.holdsOn(day)) {
                continue;
            }
            if (clubId != null && r.clubs().contains(clubId)) {
                return latest(rows, day, p -> p.clubs().contains(clubId));
            }
            if (regionId != null && regionId.equals(r.region()) && r.clubs().isEmpty()) {
                byRegion = r;
            }
        }
        return byRegion == null ? null : latest(rows, day, p -> regionId.equals(p.region()) && p.clubs().isEmpty());
    }

    private static Price latest(List<Price> rows, LocalDate day, java.util.function.Predicate<Price> in) {
        Price best = null;
        for (Price r : rows) {
            if (r.holdsOn(day) && in.test(r) && (best == null || r.day().isAfter(best.day()))) {
                best = r;
            }
        }
        return best;
    }

    /** @return the gate rules of {@code country} (empty without one), by day */
    public static synchronized List<Share> shares(String country) {
        load(data());
        return shares.getOrDefault(country, List.of());
    }

    /**
     * @return the admission in force in {@code country} on {@code day}, in its record's money (a monthly record
     *         stepped to the day's month, to the money's minor unit), or null before the country's first record
     */
    public static Price priceOn(String country, LocalDate day) {
        List<Price> list = prices(country);
        if (day == null || list.isEmpty() || day.isBefore(list.get(0).day())) {
            return null;
        }
        int at = 0;
        for (int i = 0; i < list.size(); i++) {
            if (!list.get(i).day().isAfter(day)) {
                at = i;
            }
        }
        Price p = list.get(at);
        if (!p.monthly() || at + 1 >= list.size()) {
            return p;
        }
        Price next = list.get(at + 1);
        long span = ChronoUnit.MONTHS.between(p.day(), next.day());
        long gone = ChronoUnit.MONTHS.between(p.day(), day);
        if (span <= 0 || gone <= 0) {
            return p;
        }
        double ratio = next.price().doubleValue() / p.price().doubleValue();
        BigDecimal stepped = p.price().multiply(BigDecimal.valueOf(Math.pow(ratio, (double) gone / span)),
                MathContext.DECIMAL64);
        return new Price(p.country(), p.currency(), p.day().plusMonths(gone), minorUnits(stepped, p.currency()),
                true);
    }

    /** A pound figure to the penny (1/240), any other money to its hundredth. */
    static BigDecimal minorUnits(BigDecimal v, String currency) {
        if (Amount.GBP.equals(currency)) {
            BigDecimal pence = v.multiply(BigDecimal.valueOf(240)).setScale(0, RoundingMode.HALF_UP);
            return pence.divide(BigDecimal.valueOf(240), 6, RoundingMode.HALF_UP).stripTrailingZeros();
        }
        return v.setScale(2, RoundingMode.HALF_UP);
    }

    /** @return the table country of {@code club}: its own when it has one, else the default country's for a pound club, or null */
    static String tableCountry(Club club, List<String> withTable) {
        String own = club == null || club.getCountry() == null ? null : club.getCountry().getDataId();
        if (own != null && withTable.contains(own)) {
            return own;
        }
        String fallback = poundFallback();
        return Amount.GBP.equals(BookMoney.ledgerMoney(club)) && fallback != null && withTable.contains(fallback)
                ? fallback : null;
    }

    /**
     * @return the League admission {@code club} charges on {@code day} as the table says, in engine pounds (the
     *         figure {@link BookMoney#toBooks} turns back into the club's money), or null when no table applies: before
     *         1946, a country without a table, or a table in a money the club's books cannot meet
     */
    public static BigDecimal leaguePounds(Club club, LocalDate day) {
        if (club == null || day == null) {
            return null;
        }
        load(data());
        String country = tableCountry(club, new ArrayList<>(prices.keySet()));
        Price p = country == null ? null : priceOn(country, day);
        if (country != null) {
            com.rndmodgames.futtoboru.data.recruitment.PoolRegion region =
                    com.rndmodgames.futtoboru.engine.recruitment.CandidatePools.regionOf(club);
            Price scoped = scopedOn(scopedPrices(country), club.getDataId(), region == null ? null : region.dataId(),
                    day);
            if (scoped != null) {
                p = scoped;
            }
        }
        if (p == null) {
            return null;
        }
        if (Amount.GBP.equals(p.currency()) && Amount.GBP.equals(BookMoney.ledgerMoney(club))) {
            return p.price();
        }
        if (p.currency().equals(BookMoney.ledgerMoney(club))) {
            return BookMoney.toPounds(club, p.price());
        }
        return null;
    }

    /** @return the gate rule of {@code club}'s country on {@code day}, or null (before 1946, or none) */
    public static Share shareOn(Club club, LocalDate day) {
        if (club == null || day == null) {
            return null;
        }
        load(data());
        String country = tableCountry(club, new ArrayList<>(shares.keySet()));
        if (country == null) {
            return null;
        }
        Share at = null;
        for (Share s : shares.get(country)) {
            if (s.day().isAfter(day)) {
                break;
            }
            at = s;
        }
        return at;
    }

    /**
     * @return {@code gate} (engine pounds) split by {@code rule}: the levy off the top, the visitors' share of the
     *         rest, the home club keeps the remainder; the three always add up to {@code gate}
     */
    public static Split split(Share rule, BigDecimal gate) {
        if (rule == null || gate == null || gate.signum() <= 0) {
            return new Split(BigDecimal.ZERO, BigDecimal.ZERO, gate == null ? BigDecimal.ZERO : gate);
        }
        int scale = Math.max(gate.scale(), 6);
        BigDecimal levy = gate.multiply(rule.levy()).setScale(scale, RoundingMode.DOWN);
        BigDecimal visitors = gate.subtract(levy).multiply(rule.visitorsShare()).setScale(scale, RoundingMode.DOWN);
        return new Split(levy, visitors, gate.subtract(levy).subtract(visitors));
    }
}
