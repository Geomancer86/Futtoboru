package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;

/**
 * FIX-DEBT (D31): at the season's end (from the day the retained list opens, once a season) a club in debt calls on
 * its guarantors: the committee men who put their names to the overdraft each pay in what their generosity allows,
 * up to the debt. 1880s clubs carried a bad season this way (the guarantors, a special subscription among the
 * members) before the annual meeting saw the accounts. Every club, the player's and the AI's alike.
 *
 * <p>Booked once as a one-off income ({@code otherIncome} of a {@link #ONE_OFF} record in the expense history), so
 * the books explain it; {@link ClubBooks} leaves it out of what a season earns (it is not there next year).
 * Placeholder numbers (D30): a fully generous man of a League committee pays {@link #LEAGUE_POUNDS}, of any other
 * club {@link #OTHER_POUNDS}.
 */
public final class Guarantors {

    /** The kind of a one-off record in the expense history (the same as S-02's retaining fees) */
    public static final String ONE_OFF = "ONE_OFF";
    /** What a fully generous member of a League club's committee pays in a season (placeholder, D30) */
    public static final BigDecimal LEAGUE_POUNDS = new BigDecimal("15");
    /** What a fully generous member of any other club's committee pays in a season (placeholder, D30) */
    public static final BigDecimal OTHER_POUNDS = new BigDecimal("8");

    private Guarantors() {
    }

    /** @return true from the day the season's retained list opens to its end, when the season's accounts are drawn */
    public static boolean due(LocalDate day) {
        int season = ContractCalendar.seasonOf(day);
        return !day.isBefore(ContractCalendar.retainedListOpens(season));
    }

    /** @return what the guarantors pay in for the club now: their generosity's worth, at most its debt (book money) */
    public static BigDecimal amount(Club club, String standing) {
        return amount(club, standing, BigDecimal.ONE);
    }

    /** ECO65-WALK: as above, their pounds (figures of 1888) carried to the day's price level by {@code level} */
    public static BigDecimal amount(Club club, String standing, BigDecimal level) {
        BigDecimal debt = BudgetManager.debt(club);
        ClubCommittee committee = club != null ? club.getCommittee() : null;
        if (debt.signum() <= 0 || committee == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal each = (ContractBand.LEAGUE.equals(standing) ? LEAGUE_POUNDS : OTHER_POUNDS).multiply(level);
        double generosity = 0;
        for (CommitteeMember m : committee.getMembers()) {
            if (m != null) {
                generosity += m.getGenerosity();
            }
        }
        // ECO-06: their pounds in the club's book money, as its debt is
        BigDecimal offered = BookMoney.toBooks(club,
                each.multiply(BigDecimal.valueOf(generosity)).setScale(2, RoundingMode.HALF_UP));
        return offered.min(debt);
    }

    /** Books {@code amount} onto the balance and the season's and month's income, as a one-off record. */
    public static void book(Club club, BigDecimal amount, LocalDateTime now) {
        if (club == null || amount == null || amount.signum() <= 0) {
            return;
        }
        ClubExpenses e = new ClubExpenses(club.getId(), now, now, ONE_OFF);
        e.setOtherIncome(amount);
        e.calculateTotal();
        club.addExpense(e);
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        club.setClubBalance(balance.add(amount));
        club.setSeasonIncome(club.getSeasonIncome().add(amount));
        club.setMonthIncome(club.getMonthIncome().add(amount));
    }
}
