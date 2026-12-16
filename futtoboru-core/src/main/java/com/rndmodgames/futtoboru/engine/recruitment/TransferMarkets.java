package com.rndmodgames.futtoboru.engine.recruitment;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * TRF-02 (D73, TRANSFERS_ABROAD 2.1): the transfer market's rules per country, a dated data file
 * ({@code gamedata/core/transfers/markets.json}, spec {@code transfer_market}): each row holds from its {@code from} day
 * until the country's next row. A country without a row (or a day before its first) trades under England's market,
 * which is what every club did before TRF-02, so play is unchanged.
 * <p>
 * A row names the holding system, the amateur status, the opening-fee scale, the foreign-player rule and, for rules
 * that are already dated era events (retain and transfer, the fee cap, the maximum wage), a <b>pointer</b> to the era
 * parameter and the competition whose events set it: {@code TransferFees} and {@code WageCap} read those through the
 * pointer, so England's values come from the same events as before.
 * <p>
 * TRF-04: {@code contractYears} is the longest engagement a club may sign (absent = 1, the one-season engagement of
 * every row before the multi-season era).
 * <p>
 * TRF-08: {@code signingOnMax} (pounds; absent = offers carry no signing-on term, 0 = no limit) and
 * {@code playerShare} (0-1, absent = 0: the man's share of a transfer fee), read by {@link TransferTerms}.
 * <p>
 * TRF-10: {@code exitAllowed} ({@code OPEN} / {@code AGE} with {@code exitAge} / {@code NONE}, absent = OPEN: may a man
 * of this body sign abroad) and {@code outsideFifa} (absent = false: the body gives and takes no international
 * clearance), read by {@link TransferGates}.
 * <p>
 * TRF-12: {@code foreignOnField} (absent = no limit): the most foreign players a club may field in one team sheet,
 * read by {@link ForeignSheet}.
 * <p>
 * TRF-13: {@code amateur} is the body's {@code amateur.status} ({@code NONE} / {@code STRICT} / {@code STATE}), read by
 * {@code engine/era/Amateurism} in place of the authority's {@code amateurUntil} wherever the country has a row;
 * {@code professionalLevels} (absent = 0, every level) is how deep professionalism reaches while two bodies run the
 * game (Argentina 1931-34: the professional league's top division pays, the amateur association below it does not).
 * <p>
 * TRF-15: {@code defectorBarMonths} (absent = {@link StateFootball#DEFAULT_BAR_MONTHS}, placeholder): how long a man
 * who leaves this body without its leave (a defector) may not play, read by {@link StateFootball}.
 * <p>
 * ARGD-07 (D87): {@code closedDuring} (competition data ids, absent = none): no signing, approach or loan while an
 * edition of one of them is in play (its first to its last day, from the competition's own calendar), read by
 * {@link TransferWindow}; {@code libreBy} (MM-DD) and {@code libreCompensation} (times the offered annual pay): an
 * engagement not registered by that day after it ends leaves the man free, and a man held by his registered offer
 * may go to a rival that pays the compensation ({@code engine/contracts/Libre}); {@code loanMaxMonths} (absent = to
 * the season's end) and {@code loansPerSeason} (absent = the era parameter) for {@link Loans};
 * {@code playerSharePaidBy} ({@code BUYER} absent / {@code SELLER}) for {@link TransferTerms}.
 */
public final class TransferMarkets {

    public static final String RESOURCE = "gamedata/core/transfers/markets.json";
    public static final String SPEC = "transfer_market";

    /** One dated row of a country's market. Null pointers: no such rule. */
    public record Market(String id, String country, LocalDate from, String system, String amateur,
            String eraCompetition, String retainParam, String feeCapParam, String wageCapParam, double feeWeeks,
            double feeSpan, String deadline, String foreignImport, Integer foreignYears, Integer foreignQuota,
            List<String> foreignCounts, String confidence, int contractYears, Double signingOnMax, double playerShare,
            String exitAllowed, Integer exitAge, boolean outsideFifa, Integer foreignOnField,
            int professionalLevels, Integer defectorBarMonths, boolean defaultMarket, List<String> closedDuring,
            String libreBy, double libreCompensation, Integer loanMaxMonths, Integer loansPerSeason,
            String playerSharePaidBy) {

        /** @return ARGD-07: true when the man's share of a fee is paid by the selling club (Ley 20.160 Art. 14) */
        public boolean sellerPaysShare() {
            return "SELLER".equals(playerSharePaidBy);
        }

        /** @return TRF-04: the longest engagement a club may sign under this row, in seasons (1 = one season) */
        public int maxSeasons() {
            return Math.max(1, contractYears);
        }

        /** @return TRF-08: true when an offer under this row carries a signing-on term (the row names a limit) */
        public boolean signingOnTerm() {
            return signingOnMax != null;
        }

        /** @return TRF-08: the most a club may pay a man to sign, in pence; 0 = no limit (or no term) */
        public int signingOnCapPence() {
            return signingOnMax == null || signingOnMax <= 0 ? 0 : (int) Math.round(signingOnMax * 240);
        }

        /** @return true when the system lets a club hold a man (not FREE, not strictly amateur) */
        public boolean holdingSystem() {
            return !"FREE".equals(system) && !"STRICT".equals(amateur);
        }

        /** @return true when no new foreign player may be registered */
        public boolean foreignClosed() {
            return "CLOSED".equals(foreignImport);
        }
    }

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static Map<String, List<Market>> cached;
    private static Map<String, List<Market>> classpath;

    private TransferMarkets() {
    }

    /** The markets of the loaded game data (the shipped file without one), by country, each by day. */
    public static synchronized Map<String, List<Market>> all() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db != null ? db.getGameData() : null;
        if (data != null) {
            if (GameData.keyOf(data) != cachedFor) {
                List<Market> rows = new ArrayList<>();
                for (DataRecord r : data.records(SPEC, null)) {
                    rows.add(read(r::raw));
                }
                cached = index(rows);
                cachedFor = GameData.keyOf(data);
            }
            if (!cached.isEmpty()) {
                return cached;
            }
        }
        if (classpath == null) {
            classpath = parse(readResource());
        }
        return classpath;
    }

    /** @return the markets of a JSON list of {@code transfer_market} rows, by country, each by day */
    public static Map<String, List<Market>> parse(String json) {
        List<Market> rows = new ArrayList<>();
        if (json != null) {
            for (JsonValue v = new JsonReader().parse(json).child; v != null; v = v.next) {
                JsonValue row = v;
                rows.add(read(f -> {
                    JsonValue x = row.get(f);
                    return x == null || x.isNull() ? null : x;
                }));
            }
        }
        return index(rows);
    }

    /** @return the row of {@code country} (a data id) in force on {@code day}, or null when it has none yet */
    public static Market of(Map<String, List<Market>> markets, String country, LocalDate day) {
        List<Market> rows = country == null || day == null ? null : markets.get(country);
        Market at = null;
        for (Market m : rows == null ? List.<Market>of() : rows) {
            if (m.from().isAfter(day)) {
                break;
            }
            at = m;
        }
        return at;
    }

    /**
     * DC-03b (D80): the country (data id) whose rows are the default market, the one row flagged {@code default} in
     * the data; null when no row is.
     */
    public static String defaultCountry(Map<String, List<Market>> markets) {
        for (List<Market> rows : markets.values()) {
            for (Market m : rows) {
                if (m.defaultMarket()) {
                    return m.country();
                }
            }
        }
        return null;
    }

    /** @return {@link #defaultCountry(Map)} of the loaded data */
    public static String defaultCountry() {
        return defaultCountry(all());
    }

    /** @return {@code country}'s row on {@code day}, else the default market's (the country the data flags) */
    public static Market at(Map<String, List<Market>> markets, String country, LocalDate day) {
        Market m = of(markets, country, day);
        String fallback = defaultCountry(markets);
        if (m == null) {
            m = of(markets, fallback, day);
        }
        if (m == null) { // a day before the default's first row: its first row
            List<Market> rows = fallback == null ? null : markets.get(fallback);
            m = rows == null || rows.isEmpty() ? null : rows.get(0);
        }
        if (m == null) {
            throw new IllegalStateException("no default market row (`default: true`) in " + RESOURCE);
        }
        return m;
    }

    /** @return the market of {@code country} (a data id, null for the default) on {@code day} in the loaded data */
    public static Market at(String country, LocalDate day) {
        return at(all(), country, day);
    }

    /** @return the default market on {@code day} (England's in the shipped data) */
    public static Market defaultMarket(LocalDate day) {
        return at(defaultCountry(), day);
    }

    /** @return the market a club trades under on {@code day}: its country's, else the default's */
    public static Market forClub(Club club, LocalDate day) {
        Country c = club != null ? club.getCountry() : null;
        return at(c != null ? c.getDataId() : null, day);
    }

    // ------------------------------------------------------------------------------------------------ reading

    private static Market read(Function<String, JsonValue> f) {
        return new Market(str(f, "id"), str(f, "country"), LocalDate.parse(str(f, "from")), str(f, "system"),
                str(f, "amateur") != null ? str(f, "amateur") : "NONE", str(f, "eraCompetition"),
                str(f, "retainParam"), str(f, "feeCapParam"), str(f, "wageCapParam"), num(f, "feeWeeks"),
                num(f, "feeSpan"), str(f, "deadline"),
                str(f, "foreignImport") != null ? str(f, "foreignImport") : "OPEN", integer(f, "foreignYears"),
                integer(f, "foreignQuota"), strs(f, "foreignCounts"), str(f, "confidence"),
                integer(f, "contractYears") != null ? integer(f, "contractYears") : 1,
                f.apply("signingOnMax") != null ? num(f, "signingOnMax") : null, num(f, "playerShare"),
                str(f, "exitAllowed") != null ? str(f, "exitAllowed") : "OPEN", integer(f, "exitAge"),
                f.apply("outsideFifa") != null && f.apply("outsideFifa").asBoolean(), integer(f, "foreignOnField"),
                integer(f, "professionalLevels") != null ? integer(f, "professionalLevels") : 0,
                integer(f, "defectorBarMonths"), f.apply("default") != null && f.apply("default").asBoolean(),
                strs(f, "closedDuring"), str(f, "libreBy"), num(f, "libreCompensation"), integer(f, "loanMaxMonths"),
                integer(f, "loansPerSeason"), str(f, "playerSharePaidBy"));
    }

    private static String str(Function<String, JsonValue> f, String field) {
        JsonValue v = f.apply(field);
        return v == null ? null : v.asString();
    }

    private static double num(Function<String, JsonValue> f, String field) {
        JsonValue v = f.apply(field);
        return v == null ? 0 : v.asDouble();
    }

    private static Integer integer(Function<String, JsonValue> f, String field) {
        JsonValue v = f.apply(field);
        return v == null ? null : v.asInt();
    }

    private static List<String> strs(Function<String, JsonValue> f, String field) {
        JsonValue v = f.apply(field);
        List<String> out = new ArrayList<>();
        for (JsonValue s = v == null ? null : v.child; s != null; s = s.next) {
            out.add(s.asString());
        }
        return Collections.unmodifiableList(out);
    }

    private static Map<String, List<Market>> index(List<Market> rows) {
        Map<String, List<Market>> by = new HashMap<>();
        for (Market m : rows) {
            by.computeIfAbsent(m.country(), k -> new ArrayList<>()).add(m);
        }
        Map<String, List<Market>> out = new HashMap<>();
        by.forEach((k, v) -> {
            v.sort(Comparator.comparing(Market::from));
            out.put(k, Collections.unmodifiableList(v));
        });
        return Collections.unmodifiableMap(out);
    }

    private static String readResource() {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = TransferMarkets.class.getClassLoader();
        }
        try (InputStream in = cl.getResourceAsStream(RESOURCE)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
}
