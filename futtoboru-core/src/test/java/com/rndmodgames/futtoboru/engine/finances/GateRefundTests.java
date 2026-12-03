package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;

/** FIN-OD (D31): a called-off friendly hands back the takings of the tickets sold for it. */
class GateRefundTests {

    private static Club club(long id, String balance, String income) {
        Club c = new Club();
        c.setId(id);
        c.setClubBalance(new BigDecimal(balance));
        c.setSeasonIncome(new BigDecimal(income));
        c.setMonthIncome(new BigDecimal(income));
        return c;
    }

    @Test
    void theHomeClubHandsBackWhatItTookAndTheMatchReadsNothing() {
        Club home = club(1L, "50.00", "20.00");
        Club away = club(2L, "10.00", "0.00");
        Match m = new Match();
        m.setId(77L);
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setMatchRevenue(new BigDecimal("8.10"));
        m.setAttendance(648);
        home.addMatchIncome(new MatchIncome(77L, 1L, new BigDecimal("8.10"), 648,
                LocalDateTime.of(1888, 10, 6, 15, 0), Match.FRIENDLY_MATCH));
        home.addMatchIncome(new MatchIncome(78L, 1L, new BigDecimal("5.00"), 400,
                LocalDateTime.of(1888, 9, 29, 15, 0), Match.FRIENDLY_MATCH));

        assertEquals(0, new BigDecimal("8.10").compareTo(GateRefund.refund(m, home, away)));
        assertEquals(0, new BigDecimal("41.90").compareTo(home.getClubBalance()));
        assertEquals(0, new BigDecimal("11.90").compareTo(home.getSeasonIncome()));
        assertEquals(0, new BigDecimal("11.90").compareTo(home.getMonthIncome()));
        assertEquals(1, home.getMatchIncomes().size(), "only the called-off match's entry goes");
        assertEquals(78L, home.getMatchIncomes().get(0).getMatchId());
        assertEquals(0, new BigDecimal("10.00").compareTo(away.getClubBalance()), "the visitors took nothing");
        assertEquals(0, m.getMatchRevenue().signum());
        assertEquals(0, m.getAttendance());
        // once only: a second call hands back nothing
        assertEquals(0, GateRefund.refund(m, home, away).signum());
        assertEquals(0, new BigDecimal("41.90").compareTo(home.getClubBalance()));
    }

    @Test
    void noTicketsSoldMeansNothingHandedBack() {
        Club home = club(1L, "5.00", "0.00");
        Match m = new Match();
        m.setId(9L);
        assertEquals(0, GateRefund.refund(m, home, null).signum());
        assertEquals(0, new BigDecimal("5.00").compareTo(home.getClubBalance()));
    }
}
