package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.AdmissionChoice;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;

/** FIX-GATE65 (D31): from 1946 a home crowd pays the club's own step, never below the League's dated minimum. */
class GatePrice65Tests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1965, 10, 2);
    private static final BigDecimal MINIMUM = new BigDecimal("0.125"); // ECO65-ANCHOR: 2s 6d, the nearest printed minimum (1960)

    @AfterEach
    void clear() {
        BookMoney.useDay(null);
    }

    private static ClubEconomy ladder(double league, double... steps) {
        ClubEconomy e = ClubEconomy.defaults("league");
        e.setLeagueAdmissionPence(league);
        e.setCupAdmissionPence(league);
        e.setAdmissionSteps(steps);
        return e;
    }

    private static void choose(Club club, double step) {
        club.setAdmissionChoice(new AdmissionChoice());
        club.getAdmissionChoice().set(Match.LEAGUE_MATCH, (int) step);
    }

    @Test
    void aRealMoneyLadderIsPaidAsItIsAndNeverBelowTheMinimum() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Match match = world.leagueMatch(home, world.club(1));
        match.setMatchDateTime(DAY.atTime(15, 0));
        ClubEconomy economy = ladder(48, 30, 36, 48, 54, 60); // 1965-66: 2s 6d, 3s, 4s, 4s 6d, 5s
        assertEquals(0, MINIMUM.compareTo(AdmissionTables.leaguePounds(home, DAY)), "the League's 2s 6d");
        assertEquals(0, new BigDecimal("0.2").compareTo(GatePrice.tablePounds(home, economy, match, DAY)),
                "the club's own 4s, not the 2s 6d minimum");
        assertEquals(0, new BigDecimal("0.2").compareTo(
                GatePrice.kindTablePounds(home, economy, Match.LEAGUE_MATCH, false, DAY)), "the price panel agrees");
        for (double step : economy.getAdmissionSteps()) {
            choose(home, step);
            assertTrue(GatePrice.tablePounds(home, economy, match, DAY).compareTo(MINIMUM) >= 0, "step " + step);
        }
        choose(home, 30);
        assertEquals(0, MINIMUM.compareTo(GatePrice.tablePounds(home, economy, match, DAY)), "2s 6d is the cheapest");
    }

    @Test
    void aCarriedOverCheapLadderIsPricedByTheTableAndNoStepGoesBelowIt() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Match match = world.leagueMatch(home, world.club(1));
        match.setMatchDateTime(DAY.atTime(15, 0));
        ClubEconomy economy = ladder(4, 2, 3, 4, 6);
        for (double step : economy.getAdmissionSteps()) {
            choose(home, step);
            assertTrue(GatePrice.tablePounds(home, economy, match, DAY).compareTo(MINIMUM) >= 0, "step " + step);
        }
    }

    @Test
    void theReadersAgreeOnTheLeaguePrice() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Match match = world.leagueMatch(home, world.club(1));
        match.setMatchDateTime(DAY.atTime(15, 0));
        ClubEconomy economy = ladder(48, 30, 36, 48, 54, 60);
        double pence = GatePrice.leaguePence(home, economy, DAY);
        assertEquals(48.0, pence, 1e-6, "the estimates read the sale's 4s");
        assertEquals(ClubEconomy.pounds(pence).setScale(4, RoundingMode.HALF_UP),
                GatePrice.tablePounds(home, economy, match, DAY).setScale(4, RoundingMode.HALF_UP));
    }

    @Test
    void before1946TheGateIsTheClubsPenceAsItWas() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Match match = world.leagueMatch(home, world.club(1));
        LocalDate day = LocalDate.of(1899, 10, 7);
        match.setMatchDateTime(day.atTime(15, 0));
        ClubEconomy economy = ladder(4, 2, 3, 4, 6);
        assertEquals(0, ClubEconomy.pounds(4).compareTo(GatePrice.tablePounds(home, economy, match, day)));
        assertEquals(4.0, GatePrice.leaguePence(home, economy, day), 0.0);
    }
}
