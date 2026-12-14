package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.finances.SeasonForecast;
import com.rndmodgames.futtoboru.engine.finances.WageBudget;

/** FIX-R88B (D31): R88B-02 visitors' share on away letters, R88B-03 gate wording from the rules, R88B-04 insolvent wage budget */
class FixR88BTests extends BaseTest {

    @Test
    void anAwayLetterShowsTheVisitorsShareOnlyWhenTheBooksHoldOne() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Match m = world.leagueMatch(world.club(0), world.club(1));
        assertEquals(0, MessageManager.visitorsShareOf(world.club(1), m).signum(), "no row: nothing");
        MatchIncome in = new MatchIncome(m.getId(), world.club(0).getId(), BigDecimal.TEN, 100, LocalDateTime.now(), Match.LEAGUE_MATCH);
        in.setVisitorsShare(BigDecimal.ZERO);
        world.club(1).getMatchIncomes().add(in);
        assertEquals(0, MessageManager.visitorsShareOf(world.club(1), m).signum(), "a rule with no share: nothing");
        in.setVisitorsShare(new BigDecimal("12.50"));
        assertEquals(0, new BigDecimal("12.50").compareTo(MessageManager.visitorsShareOf(world.club(1), m)));
    }

    @Test
    void theGateWhyNamesTheSeasonsOwnRules() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        var basis = SeasonForecast.gateBasis(world.club(0), LocalDate.of(1888, 10, 6));
        assertTrue(basis.get(0).contains("home club"), basis.get(0));
        assertEquals("", basis.get(1), "no season tickets, no clause");
    }

    @Test
    void aClubInDebtWithNoMeansGetsTheLeastWageBudget() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        assertNull(WageBudget.bareFloor(world.club(0)), "solvent: no floor");
        world.club(0).setClubBalance(new BigDecimal("-102"));
        PlayerContract c = new PlayerContract();
        c.setWeeklyWage(BigDecimal.ONE);
        world.club(0).getPlayerContracts().add(c);
        BigDecimal floor = WageBudget.bareFloor(world.club(0));
        assertNotNull(floor);
        assertTrue(floor.signum() > 0);
    }
}
