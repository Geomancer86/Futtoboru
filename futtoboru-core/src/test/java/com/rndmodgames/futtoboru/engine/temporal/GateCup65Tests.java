package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Currency;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.finances.AdmissionTables;
import com.rndmodgames.futtoboru.engine.finances.GateRuleTotals;

/**
 * GATE65-01: the 1965 gate math on the ECO-12 path. A League match: levy off the top, the visitors' share of the rest;
 * a cup tie at a home ground: expenses off the top and the rest split between the two clubs; Argentine gates in m$n;
 * nothing before 1946. Every club alike (D31).
 */
class GateCup65Tests extends BaseTest {

    private static final LocalDateTime OCT_65 = LocalDateTime.of(1965, 10, 2, 15, 0);

    private static Club country(Club club, String id) {
        Country c = new Country();
        c.setDataId(id);
        club.setCountry(c);
        return club;
    }

    private static MatchIncome entry(Club club, Match match) {
        for (MatchIncome i : club.getMatchIncomes()) {
            if (match.getId().equals(i.getMatchId())) {
                return i;
            }
        }
        throw new AssertionError("no gate entry for " + club.getName());
    }

    @Test
    void aLeagueGateKeepsWhatTheLevyAndTheVisitorsLeave() {
        AdmissionTables.Split s = AdmissionTables.split(
                AdmissionTables.shareOn(new Club("x"), java.time.LocalDate.of(1965, 10, 2)), new BigDecimal("1000"));
        assertEquals(0, new BigDecimal("40").compareTo(s.levy()), "4% levy");
        assertEquals(0, new BigDecimal("192").compareTo(s.visitors()), "20% of the rest");
        assertEquals(0, new BigDecimal("768").compareTo(s.kept()));
        assertEquals(0, new BigDecimal("1000").compareTo(s.levy().add(s.visitors()).add(s.kept())));
    }

    @Test
    void anEnglishCupTieIsSplitBetweenTheClubsAfterExpenses() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Club away = world.club(1);
        home.setClubBalance(BigDecimal.ZERO);
        away.setClubBalance(BigDecimal.ZERO);
        Match match = world.leagueMatch(home, away);
        match.setMatchType(Match.CUP_MATCH);
        match.setMatchDateTime(OCT_65);

        BigDecimal kept = new MatchScheduler(application).bookGateShares(match, home, away, new BigDecimal("1000"));
        assertEquals(0, new BigDecimal("450").compareTo(kept), "10% expenses, then half of the rest each");
        assertEquals(0, new BigDecimal("450").compareTo(entry(away, match).getVisitorsShare()));
        assertEquals(0, new BigDecimal("450").compareTo(away.getClubBalance()), "the away club is paid its half");
        assertEquals(0, new BigDecimal("100").compareTo(entry(home, match).getLeagueLevy()), "the expenses are recorded");
        assertEquals(0, new BigDecimal("450").compareTo(GateRuleTotals.of(home, null, null).shareGiven()));
        assertEquals(0, new BigDecimal("450").compareTo(GateRuleTotals.of(away, null, null).shareTaken()));
    }

    @Test
    void aScottishCupTieIsSplitToo() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = country(world.club(0), "scotland");
        Club away = country(world.club(1), "scotland");
        away.setClubBalance(BigDecimal.ZERO);
        Match match = world.leagueMatch(home, away);
        match.setMatchType(Match.CUP_MATCH);
        match.setMatchDateTime(OCT_65);
        BigDecimal kept = new MatchScheduler(application).bookGateShares(match, home, away, new BigDecimal("100"));
        assertEquals(0, new BigDecimal("45").compareTo(kept));
        assertTrue(entry(away, match).getVisitorsShare().signum() > 0);
    }

    @Test
    void anArgentineGateIsInPesosAndNoCupRuleIsInvented() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = country(world.club(0), "argentina");
        home.getCountry().setCurrency(new Currency("m$n", "ARS", new BigDecimal("11.45"), null));
        home.setBookCurrency("ars-mn");
        Club away = country(world.club(1), "argentina");
        away.setClubBalance(BigDecimal.ZERO);
        Match match = world.leagueMatch(home, away);
        match.setMatchType(Match.CUP_MATCH);
        match.setMatchDateTime(LocalDateTime.of(1965, 6, 6, 15, 0));
        BigDecimal gate = new BigDecimal("10");
        assertEquals(gate, new MatchScheduler(application).bookGateShares(match, home, away, gate),
                "Argentina has no cup rule: the home club keeps the gate");
        Match league = world.leagueMatch(home, away);
        league.setMatchDateTime(LocalDateTime.of(1965, 6, 13, 15, 0));
        new MatchScheduler(application).bookGateShares(league, home, away, gate);
        assertEquals(0, new BigDecimal("11.45").compareTo(entry(home, league).getLeagueLevy()),
                "levy in m$n (10% of 10 pounds)");
    }

    @Test
    void noCupSplitBefore1946() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Match match = world.leagueMatch(world.club(0), world.club(1));
        match.setMatchType(Match.CUP_MATCH);
        match.setMatchDateTime(LocalDateTime.of(1889, 1, 26, 15, 0));
        BigDecimal gate = new BigDecimal("100");
        assertEquals(gate, new MatchScheduler(application).bookGateShares(match, world.club(0), world.club(1), gate));
        assertTrue(world.club(1).getMatchIncomes().isEmpty());
    }
}
