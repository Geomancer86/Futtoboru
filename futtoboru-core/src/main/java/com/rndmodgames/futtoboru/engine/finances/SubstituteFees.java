package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.report.SubstituteWords;
import com.rndmodgames.futtoboru.system.Log;

/**
 * SUB-06 (D73, docs/design/ERA_RULES_1946_1966.md 6.1): a man named as substitute who did not come on is paid the
 * unused substitute's fee and gets no appearance. Booked once, when the match is recorded ({@code MatchResultRecorder},
 * every club alike, D31): the club's balance and its season and month spending move, and the man's contract counts it
 * among the bonuses paid.
 * <p>
 * The fee is his contract's {@code unusedSubstituteFee} when it names one (contract terms are in the club's book money,
 * ECO-11), else the rule money {@link #RULE_FEE_POUNDS} (engine pounds, nominal, not indexed) turned into the club's
 * book money ({@link BookMoney#toBooks}). An amateur takes no fee. Every match before 1965 names no bench, so nothing
 * is paid and no older game moves. A friendly has no sourced bench rule, so it pays none (FIX-SUBFEE-MN). The log
 * writes the sum in the club's own money ({@link BookMoney#text}): {@code Money.format} would read book money as pounds
 * and show an Argentine club's m$n 1,444.80 as m$n 695,815.68.
 */
public final class SubstituteFees {

    /**
     * The unused substitute's fee in engine pounds when his contract names none: rule money, {@code placeholder}
     * (D30): no source yet gives the 1965-66 Football League figure.
     */
    public static final BigDecimal RULE_FEE_POUNDS = new BigDecimal("3.00");

    private SubstituteFees() {
    }

    /**
     * Pays both sides' unused substitutes of a just-recorded match.
     *
     * @return what the two clubs paid, each in its own book money, added (zero when nobody was left on the bench)
     */
    public static BigDecimal book(Match match, Club home, Club away) {
        if (match == null || Integer.valueOf(Match.FRIENDLY_MATCH).equals(match.getMatchType())) {
            return BigDecimal.ZERO; // no sourced bench rule binds a friendly: nobody is paid for sitting out (D30)
        }
        return pay(match, home, true).add(pay(match, away, false));
    }

    /** @return what {@code club} paid its men named on the bench who did not come on, in its book money */
    static BigDecimal pay(Match match, Club club, boolean home) {
        BigDecimal total = BigDecimal.ZERO;
        if (club == null) {
            return total;
        }
        for (Long id : SubstituteWords.unused(match, home)) {
            PlayerContract contract = club.getContractForPlayer(id);
            BigDecimal fee = feeOf(club, contract);
            if (fee.signum() <= 0) {
                continue;
            }
            club.setClubBalance(club.getClubBalance().subtract(fee));
            club.setSeasonExpenditure(club.getSeasonExpenditure().add(fee));
            club.setMonthExpenditure(club.getMonthExpenditure().add(fee));
            if (contract != null) {
                BigDecimal paid = contract.getTotalBonusesPaid();
                contract.setTotalBonusesPaid((paid != null ? paid : BigDecimal.ZERO).add(fee));
            }
            total = total.add(fee);
        }
        if (total.signum() > 0) {
            Log.info(Log.ENGINE_MATCH, "SubstituteFees", club.getName() + " pay " + BookMoney.text(club, total)
                    + " to the unused substitute(s) of match " + match.getId());
        }
        return total;
    }

    /** @return the fee one unused substitute of {@code club} is owed, in its book money (zero for an amateur) */
    public static BigDecimal feeOf(Club club, PlayerContract contract) {
        if (contract != null && contract.isAmateur()) {
            return BigDecimal.ZERO;
        }
        if (contract != null && contract.getUnusedSubstituteFee().signum() > 0) {
            return contract.getUnusedSubstituteFee();
        }
        BigDecimal fee = BookMoney.toBooks(club, RULE_FEE_POUNDS);
        return fee != null ? fee : BigDecimal.ZERO;
    }
}
