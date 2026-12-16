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
 * FIN-OD: the Bank of England's rate, a dated series ({@code gamedata/core/finances/bank_rate.json}, spec
 * {@code bank_rate}): each change holds from its day until the next. An overdraft costs this rate plus a margin
 * ({@link FinanceRules#OVERDRAFT_MARGIN}). ECO-16 (D73): the series runs 1888-1971 (1888-93 from the staged R-411
 * table, the rest a placeholder, D30) and a country may carry its own series (a record's {@code country}; Argentina's
 * banks from 1888): a club's overdraft follows its own country's series, the Bank of England's where its country has
 * none. The code defaults below are the shipped series, so a pack without the file plays the same game.
 */
public final class BankRate {

    /** A change of the rate: from {@code day}, {@code rate} per cent; {@code reason} names the why line (or null) */
    public record Change(LocalDate day, BigDecimal rate, String reason) {
    }

    /** The series key of the Bank of England's rate (records without a country) */
    public static final String BASE = "-";

    /** The shipped series: "country day rate [reason]", {@link #BASE} for the Bank of England */
    private static final String[] DEFAULTS = {
            "- 1888-01-01 4",
            "- 1888-01-12 3.5",
            "- 1888-01-19 3",
            "- 1888-02-16 2.5",
            "- 1888-03-15 2 easy-money",
            "- 1888-05-10 3",
            "- 1888-06-07 2.5",
            "- 1888-08-09 3",
            "- 1888-09-13 4",
            "- 1888-10-04 5 gold-drain",
            "- 1889-01-10 4",
            "- 1889-01-24 3.5",
            "- 1889-01-31 3",
            "- 1889-04-18 2.5 easy-money",
            "- 1889-08-08 3",
            "- 1889-08-29 4",
            "- 1889-09-26 5",
            "- 1889-12-30 6 gold-drain",
            "- 1890-02-20 5",
            "- 1890-03-06 4.5",
            "- 1890-03-13 4",
            "- 1890-04-10 3.5",
            "- 1890-04-17 3",
            "- 1890-06-26 4",
            "- 1890-07-31 5",
            "- 1890-08-21 4",
            "- 1890-09-25 5",
            "- 1890-11-07 6 baring",
            "- 1890-12-04 5",
            "- 1891-01-08 4",
            "- 1891-01-22 3.5",
            "- 1891-01-29 3",
            "- 1891-04-16 3.5",
            "- 1891-05-07 4",
            "- 1891-05-14 5 gold-drain",
            "- 1891-06-04 4",
            "- 1891-06-18 3",
            "- 1891-07-02 2.5 easy-money",
            "- 1891-09-24 3",
            "- 1891-10-29 4",
            "- 1891-12-10 3.5",
            "- 1892-01-21 3",
            "- 1892-04-07 2.5",
            "- 1892-04-28 2 easy-money",
            "- 1892-10-20 3",
            "- 1893-01-26 2.5",
            "- 1893-05-04 3",
            "- 1893-05-11 3.5",
            "- 1893-05-18 4",
            "- 1893-06-08 3",
            "- 1893-06-15 2.5",
            "- 1893-08-03 3",
            "- 1893-08-10 4",
            "- 1893-08-24 5 gold-drain",
            "- 1893-09-14 4",
            "- 1893-09-21 3.5",
            "- 1893-10-05 3",
            "- 1894-02-22 2 easy-money",
            "- 1896-09-10 2.5",
            "- 1896-09-24 3",
            "- 1896-10-22 4 gold-drain",
            "- 1897-01-21 3.5",
            "- 1897-02-04 3",
            "- 1897-04-08 2.5",
            "- 1897-10-14 3",
            "- 1898-04-07 4",
            "- 1898-05-26 3",
            "- 1898-10-13 4",
            "- 1899-07-13 3.5",
            "- 1899-10-05 5",
            "- 1899-11-30 6 war",
            "- 1900-01-11 5",
            "- 1900-01-25 4",
            "- 1900-06-14 3",
            "- 1900-11-29 4",
            "- 1901-06-13 3",
            "- 1901-10-31 4",
            "- 1902-02-06 3",
            "- 1902-10-02 4",
            "- 1903-06-18 3",
            "- 1903-09-03 4",
            "- 1904-04-21 3",
            "- 1905-03-09 2.5 easy-money",
            "- 1905-09-28 4",
            "- 1906-04-05 3.5",
            "- 1906-09-13 4",
            "- 1906-10-19 6 gold-drain",
            "- 1907-04-25 4.5",
            "- 1907-08-15 4",
            "- 1907-11-04 5.5",
            "- 1907-11-07 7 panic",
            "- 1908-01-02 6",
            "- 1908-01-16 5",
            "- 1908-01-23 4",
            "- 1908-03-19 3",
            "- 1908-05-28 2.5 easy-money",
            "- 1909-10-07 3",
            "- 1909-10-14 4",
            "- 1909-10-21 5",
            "- 1909-12-09 4.5",
            "- 1910-01-06 4",
            "- 1910-02-10 3",
            "- 1910-09-29 4",
            "- 1910-10-20 5",
            "- 1911-02-16 3",
            "- 1911-09-21 4",
            "- 1912-10-17 5",
            "- 1913-04-17 4.5",
            "- 1914-01-08 4.5",
            "- 1914-01-22 4",
            "- 1914-01-29 3",
            "- 1914-07-30 4",
            "- 1914-07-31 8 war",
            "- 1914-08-01 10 war",
            "- 1914-08-06 6",
            "- 1914-08-08 5",
            "- 1916-07-13 6 war",
            "- 1917-01-18 5.5",
            "- 1917-04-05 5",
            "- 1919-11-06 6 dear-money",
            "- 1920-04-15 7 dear-money",
            "- 1921-04-28 6.5",
            "- 1921-06-23 6",
            "- 1921-07-21 5.5",
            "- 1921-11-03 5",
            "- 1922-02-16 4.5",
            "- 1922-04-13 4",
            "- 1922-06-15 3.5",
            "- 1922-07-13 3 easy-money",
            "- 1923-07-05 4",
            "- 1925-03-05 5 gold-return",
            "- 1925-08-06 4.5",
            "- 1925-10-01 4",
            "- 1925-12-03 5",
            "- 1927-04-21 4.5",
            "- 1929-02-07 5.5",
            "- 1929-09-26 6.5 gold-drain",
            "- 1929-10-31 6",
            "- 1929-11-21 5.5",
            "- 1929-12-12 5",
            "- 1930-02-06 4.5",
            "- 1930-03-06 4",
            "- 1930-03-20 3.5",
            "- 1930-05-01 3",
            "- 1931-05-14 2.5",
            "- 1931-07-23 3.5",
            "- 1931-07-30 4.5",
            "- 1931-09-21 6 off-gold",
            "- 1932-02-18 5",
            "- 1932-03-10 4",
            "- 1932-03-17 3.5",
            "- 1932-04-21 3",
            "- 1932-05-12 2.5",
            "- 1932-06-30 2 cheap-money",
            "- 1939-08-24 4 war",
            "- 1939-09-28 3",
            "- 1939-10-26 2 cheap-money",
            "- 1951-11-08 2.5",
            "- 1952-03-12 4 sterling",
            "- 1953-09-17 3.5",
            "- 1954-05-13 3",
            "- 1955-01-27 3.5",
            "- 1955-02-24 4.5",
            "- 1956-02-16 5.5",
            "- 1957-02-07 5",
            "- 1957-09-19 7 sterling",
            "- 1958-03-20 6",
            "- 1958-05-22 5.5",
            "- 1958-06-19 5",
            "- 1958-08-14 4.5",
            "- 1958-11-20 4",
            "- 1960-01-21 5",
            "- 1960-06-23 6",
            "- 1960-10-27 5.5",
            "- 1960-12-08 5",
            "- 1961-07-26 7 sterling",
            "- 1961-10-05 6.5",
            "- 1961-11-02 6",
            "- 1962-03-08 5.5",
            "- 1962-03-22 5",
            "- 1962-04-26 4.5",
            "- 1963-01-03 4",
            "- 1964-02-27 5",
            "- 1964-11-23 7 sterling",
            "- 1965-06-03 6",
            "- 1966-07-14 7 sterling",
            "- 1967-01-26 6.5",
            "- 1967-03-16 6",
            "- 1967-05-04 5.5",
            "- 1967-10-19 6",
            "- 1967-11-09 6.5",
            "- 1967-11-18 8 devaluation",
            "- 1968-03-21 7.5",
            "- 1968-09-19 7",
            "- 1969-02-27 8",
            "- 1970-03-05 7.5",
            "- 1970-04-15 7",
            "- 1971-04-01 6",
            "- 1971-09-02 5",
            "argentina 1888-01-01 7",
            "argentina 1890-04-01 9 ar-crisis",
            "argentina 1891-12-01 8 ar-nacion",
            "argentina 1895-01-01 7",
            "argentina 1900-01-01 6",
            "argentina 1914-08-01 7 ar-war",
            "argentina 1920-01-01 6",
            "argentina 1931-01-01 7 ar-slump",
            "argentina 1935-06-01 4.5 ar-central",
            "argentina 1946-04-01 3.5 ar-peron",
            "argentina 1952-01-01 6",
            "argentina 1959-01-01 12 ar-inflation",
            "argentina 1962-04-01 18 ar-inflation",
            "argentina 1967-03-01 15",
            "argentina 1970-01-01 18 ar-inflation",
    };

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static Map<String, List<Change>> cached;

    private BankRate() {
    }

    /** The shipped Bank of England series (the same as the data file). */
    public static List<Change> defaults() {
        return defaults(BASE);
    }

    /** ECO-16: the shipped series of {@code country} ({@link #BASE} for the Bank of England), empty for none */
    public static List<Change> defaults(String country) {
        String key = country == null ? BASE : country;
        List<Change> s = new ArrayList<>();
        for (String row : DEFAULTS) {
            String[] p = row.split(" ");
            if (p[0].equals(key)) {
                s.add(new Change(LocalDate.parse(p[1]), new BigDecimal(p[2]), p.length > 3 ? p[3] : null));
            }
        }
        return s;
    }

    /** The Bank of England series of the loaded game data (the code defaults without one), by day. */
    public static synchronized List<Change> series() {
        return series(loaded());
    }

    /** The Bank of England series of {@code data} (the code defaults when it has none), by day. */
    public static synchronized List<Change> series(GameData data) {
        return series(data, BASE);
    }

    /**
     * ECO-16: the series a club of {@code country} borrows at on the loaded data: its country's own, else the Bank of
     * England's.
     */
    public static synchronized List<Change> forCountry(String country) {
        return series(loaded(), country);
    }

    /** ECO-16: the series {@code club}'s overdraft follows (its country's own, else the Bank of England's) */
    public static List<Change> forClub(Club club) {
        return forCountry(countryOf(club));
    }

    /** ECO-16: the country a club borrows in ({@code null} for none: the Bank of England's series) */
    public static String countryOf(Club club) {
        return club != null && club.getCountry() != null ? club.getCountry().getDataId() : null;
    }

    /** ECO-16: the club's country when it borrows at its own country's series, else null (the Bank of England's) */
    public static String ownSeriesOf(Club club) {
        String country = countryOf(club);
        return hasOwnSeries(country) ? country : null;
    }

    /** ECO-16: true when {@code country} has a series of its own on the loaded data (its banks, not the Bank of England) */
    public static synchronized boolean hasOwnSeries(String country) {
        return hasOwnSeries(loaded(), country);
    }

    /** ECO-16: true when {@code country} has a series of its own in {@code data} (the code defaults without data) */
    public static synchronized boolean hasOwnSeries(GameData data, String country) {
        if (country == null || BASE.equals(country)) {
            return false;
        }
        return data == null ? !defaults(country).isEmpty() : load(data).containsKey(country);
    }

    /**
     * ECO-16: the series of {@code country} in {@code data} ({@code null} or {@link #BASE}: the Bank of England's); a
     * country with no series of its own borrows at the Bank of England's; the code defaults when the data has no rows.
     */
    public static synchronized List<Change> series(GameData data, String country) {
        String key = country == null ? BASE : country;
        if (data == null) {
            List<Change> own = defaults(key);
            return Collections.unmodifiableList(own.isEmpty() ? defaults(BASE) : own);
        }
        Map<String, List<Change>> all = load(data);
        List<Change> own = all.get(key);
        return own != null ? own : all.get(BASE);
    }

    private static GameData loaded() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        return db != null ? db.getGameData() : null;
    }

    /** Every series of {@code data} by country key (the code defaults without rows); cached for the last data seen */
    private static Map<String, List<Change>> load(GameData data) {
        if (GameData.keyOf(data) != cachedFor) {
            Map<String, List<Change>> byCountry = new HashMap<>();
            for (DataRecord r : data.records("bank_rate", null)) {
                String day = r.str("date");
                BigDecimal rate = r.has("rate") ? r.decimal("rate") : null;
                if (day == null || day.length() != 10 || rate == null) {
                    continue;
                }
                String country = r.str("country", null);
                byCountry.computeIfAbsent(country == null || country.isBlank() ? BASE : country, k -> new ArrayList<>())
                        .add(new Change(LocalDate.parse(day), rate, r.str("reason", null)));
            }
            if (!byCountry.containsKey(BASE)) {
                byCountry.clear();
                for (String row : DEFAULTS) {
                    String key = row.substring(0, row.indexOf(' '));
                    byCountry.computeIfAbsent(key, BankRate::defaults);
                }
            }
            Map<String, List<Change>> frozen = new HashMap<>();
            for (Map.Entry<String, List<Change>> e : byCountry.entrySet()) {
                List<Change> s = new ArrayList<>(e.getValue());
                s.sort(Comparator.comparing(Change::day));
                frozen.put(e.getKey(), Collections.unmodifiableList(s));
            }
            cached = frozen;
            cachedFor = GameData.keyOf(data);
        }
        return cached;
    }

    /** @return the change in force on {@code day} (the first of the series before it starts), or null for none */
    public static Change changeOn(List<Change> series, LocalDate day) {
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
        return at;
    }

    /** @return the rate in per cent on {@code day} (zero without a series) */
    public static BigDecimal on(List<Change> series, LocalDate day) {
        Change c = changeOn(series, day);
        return c != null ? c.rate() : BigDecimal.ZERO;
    }

    /** @return the change before {@code change} in the series, or null for the first */
    public static Change previous(List<Change> series, Change change) {
        Change before = null;
        for (Change c : series) {
            if (c == change || !c.day().isBefore(change.day())) {
                break;
            }
            before = c;
        }
        return before;
    }

    /** @return the last change dated after {@code after} up to and including {@code upTo}, or null for none */
    public static Change changedBetween(List<Change> series, LocalDate after, LocalDate upTo) {
        Change last = null;
        if (series == null || after == null || upTo == null) {
            return null;
        }
        for (Change c : series) {
            if (c.day().isAfter(after) && !c.day().isAfter(upTo)) {
                last = c;
            }
        }
        return last;
    }
}
