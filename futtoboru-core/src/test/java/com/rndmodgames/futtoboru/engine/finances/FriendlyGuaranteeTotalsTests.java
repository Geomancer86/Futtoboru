package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;

/** G-13b: the season and month guarantee totals the Finances screen reads. */
public class FriendlyGuaranteeTotalsTests {

    private static MatchIncome income(long id, int month, int day, String guarantee) {
        MatchIncome m = new MatchIncome(id, 1L, BigDecimal.ZERO, 0, LocalDateTime.of(1888, month, day, 15, 0),
                Match.FRIENDLY_MATCH);
        m.setGuarantee(new BigDecimal(guarantee));
        return m;
    }

    @Test
    void receivedAndPaidSplitBySignAndPeriod() {
        Club club = new Club();
        club.addMatchIncome(income(1, 10, 6, "3.00"));
        club.addMatchIncome(income(1, 11, 3, "1.50"));
        club.addMatchIncome(income(1, 11, 10, "-2.00"));
        club.addMatchIncome(income(1, 9, 1, "-4.00"));
        club.addMatchIncome(income(1, 11, 12, "0"));
        LocalDateTime season = LocalDateTime.of(1888, 9, 1, 0, 0);
        LocalDateTime month = LocalDateTime.of(1888, 11, 1, 0, 0);
        assertEquals(0, new BigDecimal("4.50").compareTo(FriendlyGuarantee.received(club, season)));
        assertEquals(0, new BigDecimal("6.00").compareTo(FriendlyGuarantee.paid(club, season)));
        assertEquals(0, new BigDecimal("1.50").compareTo(FriendlyGuarantee.received(club, month)));
        assertEquals(0, new BigDecimal("2.00").compareTo(FriendlyGuarantee.paid(club, month)));
        assertEquals(0, BigDecimal.ZERO.compareTo(FriendlyGuarantee.paid(new Club(), season)));
    }
}
