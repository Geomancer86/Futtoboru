package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;

/**
 * FIX-REG-GAP (D31): a called-off famous friendly hands back its guarantee by striking its own record only, never an
 * untagged payment of the same day and sum (a week away booked the same morning).
 */
class FamousGuaranteeRefundTests {

    private static final LocalDateTime FIXED = LocalDateTime.of(1892, 10, 3, 10, 0);

    private static Club host() {
        Club c = new Club();
        c.setId(1L);
        c.setClubBalance(new BigDecimal("90.00"));
        c.setSeasonExpenditure(new BigDecimal("20.00"));
        c.setMonthExpenditure(new BigDecimal("20.00"));
        return c;
    }

    private static ClubExpenses oneOff(Club c, String pounds, String tag) {
        ClubExpenses e = new ClubExpenses(c.getId(), FIXED, FIXED, Shortlists.ONE_OFF);
        e.setOtherExpenses(new BigDecimal(pounds));
        e.setTag(tag);
        e.calculateTotal();
        c.addExpense(e);
        return e;
    }

    private static Match friendly() {
        Match m = new Match();
        m.setId(77L);
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(1L);
        m.setAwayClubId(2L);
        m.setProposeDateTime(FIXED);
        m.setMatchDateTime(FIXED.plusDays(12));
        m.setGuaranteePence(2400); // ten pounds
        return m;
    }

    @Test
    void aSameDaySameSumTrainingPaymentSurvivesTheRefund() {
        Club c = host();
        ClubExpenses training = oneOff(c, "10.00", null); // a week away, booked the same morning
        ClubExpenses guarantee = oneOff(c, "10.00", FamousFriendlies.TAG_GUARANTEE);
        FamousFriendlies.refundGuarantee(friendly(), c);
        assertTrue(c.getExpensesHistory().contains(training), "the week away's payment stays on the books");
        assertTrue(!c.getExpensesHistory().contains(guarantee), "the guarantee's own record is struck");
        assertEquals(1, c.getExpensesHistory().size());
        assertEquals(0, new BigDecimal("100.00").compareTo(c.getClubBalance()));
        assertEquals(0, new BigDecimal("10.00").compareTo(c.getSeasonExpenditure()));
    }

    @Test
    void anOldSavesUntaggedRecordIsLeftAndTheGuaranteeComesBackAsIncome() {
        Club c = host();
        c.setSeasonIncome(BigDecimal.ZERO);
        c.setMonthIncome(BigDecimal.ZERO);
        ClubExpenses untagged = oneOff(c, "10.00", null);
        Match m = friendly();
        FamousFriendlies.refundGuarantee(m, c);
        assertTrue(c.getExpensesHistory().contains(untagged), "no untagged payment ever leaves the books");
        assertEquals(0, new BigDecimal("100.00").compareTo(c.getClubBalance()), "handed back all the same");
        assertEquals(0, new BigDecimal("20.00").compareTo(c.getSeasonExpenditure()));
        assertEquals(null, m.getGuaranteePence(), "once only");
    }
}
