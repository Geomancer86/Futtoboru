package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.FinancialSnapshot;

/**
 * FIN-02: how long the money lasts, pure: the balance's average weekly change over the last weekly snapshots
 * ({@link FinancialSnapshots}), and from it the weeks until the balance, then the bank facility, is used up. "At this
 * rate" only: gates, the close season and the Cup move it. Window and horizon are placeholders (D30).
 */
public final class FinanceForecast {

    /** Weekly snapshots the rate is taken over (at most). */
    public static final int WINDOW = 8;
    /** Balances listed on the screen. */
    public static final int LISTED = 6;
    /** Beyond this many weeks the money "holds". */
    public static final int HORIZON_WEEKS = 104;

    /** What the forecast says. */
    public enum Kind {
        /** fewer than two weekly snapshots */
        UNKNOWN,
        /** the balance rises, or lasts past the horizon */
        HOLDS,
        /** the balance (no facility) runs out in {@code weeks} */
        BALANCE,
        /** the bank facility is used up in {@code weeks} */
        FACILITY,
        /** the facility (or, without one, the balance) is used up already */
        SPENT,
        /** QOL2-U3: the club is overdrawn, the balance rising */
        MENDING,
        /** QOL2-U3: the club is overdrawn, the balance not rising */
        IN_DEBT,
        /** FIX-REV3-MONEY: the last weeks ran at a loss, but the season forecast still ends with money in hand */
        SEASON_CARRIES,
        /** FIX-REV3-MONEY: the last weeks held, but the season forecast ends overdrawn */
        SEASON_SHORT
    }

    /** The forecast: its kind, the weeks (BALANCE, FACILITY), the weekly rate and the last balances (oldest first). */
    public record Forecast(Kind kind, int weeks, BigDecimal weeklyRate, List<FinancialSnapshot> recent) {
    }

    private FinanceForecast() {
    }

    /**
     * @param history the club's snapshots (only weekly ones count)
     * @param balance the balance today
     * @param facility the bank's overdraft limit (null or 0: none)
     */
    public static Forecast of(List<FinancialSnapshot> history, BigDecimal balance, BigDecimal facility) {
        List<FinancialSnapshot> weekly = new ArrayList<>();
        if (history != null) {
            for (FinancialSnapshot s : history) {
                if (s != null && s.getBalance() != null && "WEEKLY".equals(s.getPeriodType())) {
                    weekly.add(s);
                }
            }
        }
        List<FinancialSnapshot> recent = new ArrayList<>(weekly.subList(Math.max(0, weekly.size() - LISTED),
                weekly.size()));
        BigDecimal now = balance != null ? balance : BigDecimal.ZERO;
        BigDecimal limit = facility != null && facility.signum() > 0 ? facility : BigDecimal.ZERO;
        BigDecimal headroom = now.add(limit);
        if (headroom.signum() <= 0) {
            return new Forecast(Kind.SPENT, 0, rate(weekly), recent);
        }
        if (weekly.size() < 2) {
            return new Forecast(Kind.UNKNOWN, 0, BigDecimal.ZERO, recent);
        }
        BigDecimal rate = rate(weekly);
        boolean overdrawn = now.signum() < 0; // QOL2-U3: money in debt never "holds"
        if (rate.signum() > 0 && overdrawn) {
            return new Forecast(Kind.MENDING, 0, rate, recent);
        }
        if (rate.signum() >= 0) {
            return new Forecast(overdrawn ? Kind.IN_DEBT : Kind.HOLDS, 0, rate, recent);
        }
        double weeks = headroom.doubleValue() / -rate.doubleValue();
        if (weeks > HORIZON_WEEKS) {
            return new Forecast(overdrawn ? Kind.IN_DEBT : Kind.HOLDS, 0, rate, recent);
        }
        return new Forecast(limit.signum() > 0 ? Kind.FACILITY : Kind.BALANCE, Math.max(1, (int) Math.floor(weeks)),
                rate, recent);
    }

    /**
     * FIX-REV3-MONEY (REV3-08): the run-out line agrees with the season forecast (GP-11) on the same screen. "At this
     * rate" reads the last weeks only (a close season of wages and no gates); the season forecast counts the gates and
     * costs still to come. A run-out within the season's weeks left while the season ends with money in hand reads
     * {@link Kind#SEASON_CARRIES}; money that "holds" while the season ends overdrawn reads {@link Kind#SEASON_SHORT}.
     *
     * @param seasonEnd the season forecast's balance at the season's end (null: no forecast, unchanged)
     * @param weeksLeft the season forecast's weeks to the season's end
     */
    public static Forecast agree(Forecast f, BigDecimal seasonEnd, int weeksLeft) {
        if (f == null || seasonEnd == null) {
            return f;
        }
        boolean runsOut = f.kind() == Kind.FACILITY || f.kind() == Kind.BALANCE;
        if (runsOut && f.weeks() <= weeksLeft && seasonEnd.signum() >= 0) {
            return new Forecast(Kind.SEASON_CARRIES, 0, f.weeklyRate(), f.recent());
        }
        if (f.kind() == Kind.HOLDS && seasonEnd.signum() < 0) {
            return new Forecast(Kind.SEASON_SHORT, 0, f.weeklyRate(), f.recent());
        }
        return f;
    }

    /** @return the average weekly change of the balance over the last {@link #WINDOW} weekly snapshots */
    static BigDecimal rate(List<FinancialSnapshot> weekly) {
        if (weekly.size() < 2) {
            return BigDecimal.ZERO;
        }
        List<FinancialSnapshot> window = weekly.subList(Math.max(0, weekly.size() - WINDOW), weekly.size());
        BigDecimal change = window.get(window.size() - 1).getBalance().subtract(window.get(0).getBalance());
        return change.divide(BigDecimal.valueOf(window.size() - 1), 2, RoundingMode.HALF_UP);
    }
}
