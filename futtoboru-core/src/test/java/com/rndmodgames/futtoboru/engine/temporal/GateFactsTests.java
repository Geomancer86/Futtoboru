package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.finances.GateFacts;

/** POST-MATCH-GATE-2: the panel's gate lines equal the ledger rows the gate rules booked, home and away. */
class GateFactsTests extends BaseTest {

    private static MatchIncome entry(Club club, Match match) {
        return club.getMatchIncomes().stream().filter(i -> match.getId().equals(i.getMatchId())).findFirst().orElseThrow();
    }

    @Test
    void anEnglishHome1965MatchShowsTheLevyAndBothSidesReadTheLedger() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Club away = world.club(1);
        home.setClubBalance(BigDecimal.ZERO);
        away.setClubBalance(BigDecimal.ZERO);
        Match match = world.leagueMatch(home, away);
        match.setMatchDateTime(LocalDateTime.of(1965, 10, 2, 15, 0));
        match.setMatchRevenue(new BigDecimal("100"));
        match.setAttendance(9000);
        BigDecimal kept = new MatchScheduler(application).bookGateShares(match, home, away, new BigDecimal("100"));
        entry(home, match).setTicketRevenue(kept); // what book() adds for the home club
        Stadium ground = new Stadium();
        ground.setCapacity(10000);

        GateFacts.Facts h = GateFacts.of(home, home, match, ground);
        assertEquals(0, entry(home, match).getTicketRevenue().compareTo(h.take()), "the take is the booked row");
        assertEquals(0, new BigDecimal("4").compareTo(h.levy()), "the League levy");
        assertEquals(0, new BigDecimal("-19.2").compareTo(h.visitorsShare()));
        assertEquals(0, new BigDecimal("100").compareTo(h.gross()));
        assertEquals(0.9, h.fill(), 1e-9);
        assertTrue(GateFacts.fillText(h).contains("90%"), GateFacts.fillText(h));

        GateFacts.Facts a = GateFacts.of(away, home, match, ground);
        assertEquals(0, entry(away, match).getTicketRevenue().compareTo(a.take()), "the visitors' take is the booked row");
        assertEquals(0, new BigDecimal("19.2").compareTo(a.visitorsShare()));
        assertEquals(0, new BigDecimal("4").compareTo(a.levy()), "the home club's levy, told in the visitors' books");
    }
}
