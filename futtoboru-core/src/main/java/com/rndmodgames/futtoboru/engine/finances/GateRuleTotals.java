package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.MatchIncome;

/**
 * GATE65-01: what the gate rules took and gave in a season, summed from a club's gate entries (the ECO-12 levy and
 * visitors' share, League and cup ties alike), in the club's book money. The finances screen's gate-rules line.
 *
 * @param levy       paid off the club's own home gates (to the league's pool or the competition's expenses)
 * @param shareGiven the visitors' shares the club paid at its own ground
 * @param shareTaken the visitors' shares the club received away from home
 */
public record GateRuleTotals(BigDecimal levy, BigDecimal shareGiven, BigDecimal shareTaken) {

    public boolean isEmpty() {
        return levy.signum() == 0 && shareGiven.signum() == 0 && shareTaken.signum() == 0;
    }

    /** @return the totals of the gate entries dated {@code from} or later up to {@code to} (null = no end) */
    public static GateRuleTotals of(Club club, LocalDateTime from, LocalDateTime to) {
        BigDecimal levy = BigDecimal.ZERO;
        BigDecimal given = BigDecimal.ZERO;
        BigDecimal taken = BigDecimal.ZERO;
        if (club != null && club.getMatchIncomes() != null) {
            for (MatchIncome i : club.getMatchIncomes()) {
                if (i == null || i.getMatchDate() == null || from != null && i.getMatchDate().isBefore(from)
                        || to != null && i.getMatchDate().isAfter(to)) {
                    continue;
                }
                levy = levy.add(i.getLeagueLevy());
                BigDecimal v = i.getVisitorsShare();
                if (v.signum() < 0) {
                    given = given.add(v.negate());
                } else {
                    taken = taken.add(v);
                }
            }
        }
        return new GateRuleTotals(levy, given, taken);
    }
}
