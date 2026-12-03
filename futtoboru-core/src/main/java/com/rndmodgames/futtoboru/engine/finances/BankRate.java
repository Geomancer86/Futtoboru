package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * FIN-OD: the Bank of England's rate, a dated series ({@code gamedata/core/finances/bank_rate.json}, spec
 * {@code bank_rate}): each change holds from its day until the next. An overdraft costs this rate plus a margin
 * ({@link FinanceRules#OVERDRAFT_MARGIN}). The series is a placeholder (D30) until the research lane stages the Bank's
 * dated figures; the code defaults below are the shipped series, so a pack without the file plays the same game.
 */
public final class BankRate {

    /** A change of the rate: from {@code day}, {@code rate} per cent; {@code reason} names the why line (or null) */
    public record Change(LocalDate day, BigDecimal rate, String reason) {
    }

    private static GameData cachedFor;
    private static List<Change> cached;

    private BankRate() {
    }

    /** The shipped series (the same as the data file). */
    public static List<Change> defaults() {
        List<Change> s = new ArrayList<>();
        add(s, "1888-01-01", "3", null);
        add(s, "1888-03-15", "2", "easy-money");
        add(s, "1888-08-09", "3", null);
        add(s, "1888-10-04", "5", "gold-drain");
        add(s, "1889-01-10", "4", null);
        add(s, "1889-02-14", "3", null);
        add(s, "1889-04-18", "2.5", "easy-money");
        add(s, "1889-09-26", "4", null);
        add(s, "1889-12-30", "6", "gold-drain");
        add(s, "1890-02-13", "4", null);
        add(s, "1890-04-10", "3", null);
        add(s, "1890-06-26", "4", null);
        add(s, "1890-11-07", "6", "baring");
        add(s, "1890-12-04", "5", null);
        add(s, "1891-01-22", "3", null);
        add(s, "1891-05-07", "5", "gold-drain");
        add(s, "1891-07-02", "2.5", "easy-money");
        add(s, "1891-10-01", "3", null);
        add(s, "1892-04-07", "2", "easy-money");
        return s;
    }

    private static void add(List<Change> s, String day, String rate, String reason) {
        s.add(new Change(LocalDate.parse(day), new BigDecimal(rate), reason));
    }

    /** The series of the loaded game data (the code defaults without one), by day. */
    public static synchronized List<Change> series() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        return series(db != null ? db.getGameData() : null);
    }

    /** The series of {@code data} (the code defaults when it has none), by day; cached for the last data seen. */
    public static synchronized List<Change> series(GameData data) {
        if (data == null) {
            return Collections.unmodifiableList(defaults());
        }
        if (data != cachedFor) {
            List<Change> s = new ArrayList<>();
            for (DataRecord r : data.records("bank_rate", null)) {
                String day = r.str("date");
                BigDecimal rate = r.has("rate") ? r.decimal("rate") : null;
                if (day == null || day.length() != 10 || rate == null) {
                    continue;
                }
                s.add(new Change(LocalDate.parse(day), rate, r.str("reason", null)));
            }
            if (s.isEmpty()) {
                s = defaults();
            }
            s.sort(Comparator.comparing(Change::day));
            cached = Collections.unmodifiableList(s);
            cachedFor = data;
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
