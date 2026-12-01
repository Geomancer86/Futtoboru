package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.FinancialSnapshot;

/**
 * BUG-09: one weekly snapshot per club, written with the week's books. Expenditure is the week's expenses; income is
 * what the balance gained since the previous snapshot plus that expenditure (the first snapshot: the subscriptions).
 */
public final class FinancialSnapshots {

    private FinancialSnapshots() {
    }

    public static FinancialSnapshot weekly(Club club, ClubExpenses week, LocalDateTime date) {
        if (club == null || week == null || date == null) {
            return null;
        }
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        BigDecimal expenditure = week.getTotalExpenses();
        List<FinancialSnapshot> history = club.getFinancialHistory();
        FinancialSnapshot previous = history.isEmpty() ? null : history.get(history.size() - 1);
        BigDecimal income = previous == null || previous.getBalance() == null ? week.getSubscriptions()
                : balance.subtract(previous.getBalance()).add(expenditure);
        FinancialSnapshot s = new FinancialSnapshot(club.getId(), date, balance);
        s.setPeriodType("WEEKLY");
        s.setIncome(income);
        s.setExpenditure(expenditure);
        s.setOtherIncome(week.getSubscriptions());
        s.setPlayerWages(week.getPlayerWages());
        s.setStaffWages(week.getStaffWages().add(week.getSecretaryWage()));
        s.setOtherExpenditure(expenditure.subtract(s.getPlayerWages()).subtract(s.getStaffWages()));
        club.addFinancialSnapshot(s);
        return s;
    }
}
