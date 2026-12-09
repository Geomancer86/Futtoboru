package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.util.Iterator;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.system.Log;

/**
 * FIN-OD (D31): a friendly called off after its tickets went on sale (a clash with a competition match, the weather)
 * hands the money back. Each club's gate entry of the match is taken off the books with what it took (balance and
 * period income), and the match's takings and crowd go back to nothing, so no club keeps a gate of a match never
 * played. Every club alike, the player's and the AI's.
 */
public final class GateRefund {

    private GateRefund() {
    }

    /** @return what the clubs handed back for {@code match} (zero when no ticket was sold), in their book money */
    public static BigDecimal refund(Match match, Club... clubs) {
        BigDecimal total = BigDecimal.ZERO;
        if (match == null || match.getId() == null) {
            return total;
        }
        for (Club club : clubs) {
            // PRESS-01: a famous friendly called off hands the host's guarantee back too
            com.rndmodgames.futtoboru.engine.committee.FamousFriendlies.refundGuarantee(match, club);
        }
        for (Club club : clubs) {
            if (club == null || club.getMatchIncomes() == null) {
                continue;
            }
            for (Iterator<MatchIncome> it = club.getMatchIncomes().iterator(); it.hasNext();) {
                MatchIncome income = it.next();
                if (income == null || !match.getId().equals(income.getMatchId())) {
                    continue;
                }
                BigDecimal cash = income.getTicketRevenue() != null ? income.getTicketRevenue() : BigDecimal.ZERO;
                it.remove();
                if (cash.signum() == 0) {
                    continue;
                }
                BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
                club.setClubBalance(balance.subtract(cash));
                club.setSeasonIncome(club.getSeasonIncome().subtract(cash));
                club.setMonthIncome(club.getMonthIncome().subtract(cash).max(BigDecimal.ZERO));
                total = total.add(cash);
                Log.info(Log.ENGINE_SCHEDULING, "GateRefund", club.getName() + " hand back " + BookMoney.text(club, cash)
                        + " taken for the called-off match " + match.getId());
            }
        }
        match.setMatchRevenue(BigDecimal.ZERO);
        match.setAttendance(0);
        return total;
    }
}
