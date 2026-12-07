package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.localization.GameFormat;

/**
 * FIN-OD (ERA_ECONOMY_MONEY 2.4, 7 "after 1.0" (a)): a club below zero runs an overdraft at its bank. The bank lets it
 * overdraw up to a limit set by what secures the debt: a share of the value of a ground the club owns
 * ({@link FinanceRules#OVERDRAFT_GROUND_SHARE}) and the names of its guarantors, the committee men who sign for it
 * (each stands for his generosity's worth of {@link FinanceRules#OVERDRAFT_GUARANTEE_LEAGUE} or
 * {@link FinanceRules#OVERDRAFT_GUARANTEE_OTHER} pounds). Each week the debt costs Bank Rate ({@link BankRate}) plus
 * {@link FinanceRules#OVERDRAFT_MARGIN} points a year. Past the limit the guarantors are called on
 * ({@link Guarantors}, through {@link BudgetManager}). Every club, the player's and the AI's alike (D31). All the
 * numbers are placeholders (D30).
 */
public final class Overdraft {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal WEEKS = BigDecimal.valueOf(52);

    private Overdraft() {
    }

    /** @return what an overdraft costs a year on {@code day}, in per cent: Bank Rate plus the margin */
    public static BigDecimal annualRate(List<BankRate.Change> series, Map<String, BigDecimal> rules, LocalDate day) {
        BigDecimal margin = rules != null ? rules.get(FinanceRules.OVERDRAFT_MARGIN) : null;
        return BankRate.on(series, day).add(margin != null ? margin : BigDecimal.ZERO);
    }

    /** @return a week's interest on {@code debt} at {@code annualRate} per cent a year (pounds, to the penny) */
    public static BigDecimal weeklyInterest(BigDecimal debt, BigDecimal annualRate) {
        if (debt == null || debt.signum() <= 0 || annualRate == null || annualRate.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        return debt.multiply(annualRate).divide(HUNDRED.multiply(WEEKS), 2, RoundingMode.HALF_UP);
    }

    /** @return the part of the limit an owned ground secures (none for a tenant) */
    public static BigDecimal groundSecurity(Club club, Map<String, BigDecimal> rules) {
        return groundSecurity(club, rules, BigDecimal.ONE);
    }

    /**
     * ECO65-WALK: as above, the default ground value (a figure of 1888 pounds) carried to the day's price level by
     * {@code level} ({@link com.rndmodgames.futtoboru.system.newgame.Inflation#costFactor}); a ground's own value
     * in the data stands as it is.
     */
    public static BigDecimal groundSecurity(Club club, Map<String, BigDecimal> rules, BigDecimal level) {
        Stadium ground = club != null ? club.getStadium() : null;
        if (ground == null || !ground.isOwned()) {
            return BigDecimal.ZERO;
        }
        // Stadium.getValue() reads zero for a ground with no value in the data: the default value stands in
        BigDecimal value = ground.getValue() != null && ground.getValue().signum() > 0 ? ground.getValue()
                : rules.get(FinanceRules.DEFAULT_GROUND_VALUE).multiply(level);
        BigDecimal share = rules.get(FinanceRules.OVERDRAFT_GROUND_SHARE);
        return value == null || share == null ? BigDecimal.ZERO : value.multiply(share).setScale(2, RoundingMode.HALF_UP);
    }

    /** @return the part of the limit the guarantors' names secure: their generosity times the pounds of a name */
    public static BigDecimal guarantee(Club club, String standing, Map<String, BigDecimal> rules) {
        return guarantee(club, standing, rules, BigDecimal.ONE);
    }

    /** ECO65-WALK: as above, a name's pounds (a figure of 1888) carried to the day's price level by {@code level} */
    public static BigDecimal guarantee(Club club, String standing, Map<String, BigDecimal> rules, BigDecimal level) {
        ClubCommittee committee = club != null ? club.getCommittee() : null;
        if (committee == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal each = rules.get(ContractBand.LEAGUE.equals(standing) ? FinanceRules.OVERDRAFT_GUARANTEE_LEAGUE
                : FinanceRules.OVERDRAFT_GUARANTEE_OTHER);
        double generosity = 0;
        for (CommitteeMember m : committee.getMembers()) {
            if (m != null) {
                generosity += m.getGenerosity();
            }
        }
        return each == null ? BigDecimal.ZERO
                : each.multiply(level).multiply(BigDecimal.valueOf(generosity)).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * @return how far the bank lets the club overdraw: its owned ground's share plus its guarantors' names, in the
     *         club's book money (ECO-06; the parts are engine pounds)
     */
    public static BigDecimal limit(Club club, String standing, Map<String, BigDecimal> rules) {
        return limit(club, standing, rules, BigDecimal.ONE);
    }

    /** ECO65-WALK: {@link #limit(Club, String, Map)} with the 1888-pound figures carried to the price level {@code level} */
    public static BigDecimal limit(Club club, String standing, Map<String, BigDecimal> rules, BigDecimal level) {
        return BookMoney.toBooks(club,
                groundSecurity(club, rules, level).add(guarantee(club, standing, rules, level)));
    }

    /** @return true when {@code debt} has reached the near share of {@code limit} but not passed the limit */
    public static boolean near(BigDecimal debt, BigDecimal limit, Map<String, BigDecimal> rules) {
        if (debt == null || limit == null || limit.signum() <= 0 || debt.compareTo(limit) > 0) {
            return false;
        }
        BigDecimal share = rules.get(FinanceRules.OVERDRAFT_NEAR_SHARE);
        return share != null && debt.compareTo(limit.multiply(share)) >= 0;
    }

    /** A rate in per cent as words read it: "6", "2.5" (Spanish "2,5") */
    public static String percent(BigDecimal rate) {
        if (rate == null) {
            return "0";
        }
        BigDecimal r = rate.stripTrailingZeros();
        return r.scale() <= 0 ? GameFormat.integer(r.longValue()) : GameFormat.decimal(r.doubleValue(), r.scale());
    }

    /**
     * @return the bundle key of the why line of the rate in force on {@code day}: the change's own reason
     *         ({@code finances_bank_why_baring}...), else raised or lowered against the change before it; null
     *         without a series
     */
    public static String whyKey(List<BankRate.Change> series, LocalDate day) {
        return whyKey(series, day, null);
    }

    /**
     * ECO-16: the why line's key for a club borrowing at {@code country}'s own series ({@code null}: the Bank of
     * England's): a change's own reason as above, else the country's raised/lowered/stands line
     * ({@code finances_bank_why_argentina_up}...).
     */
    public static String whyKey(List<BankRate.Change> series, LocalDate day, String country) {
        String generic = country == null ? "finances_bank_why_" : "finances_bank_why_" + country.replace('-', '_') + "_";
        BankRate.Change c = BankRate.changeOn(series, day);
        if (c == null) {
            return null;
        }
        if (c.reason() != null && !c.reason().isBlank()) {
            return "finances_bank_why_" + c.reason().replace('-', '_');
        }
        BankRate.Change before = BankRate.previous(series, c);
        if (before == null) {
            return generic + "stands";
        }
        return generic + (c.rate().compareTo(before.rate()) >= 0 ? "up" : "down");
    }

    /** ECO-16: the key of the screen's rate line: "Bank Rate 6 per cent..." or the country's own bank's line */
    public static String rateLineKey(String country) {
        return country == null ? "finances_bank_rate_line" : "finances_bank_rate_line_" + country.replace('-', '_');
    }
}
