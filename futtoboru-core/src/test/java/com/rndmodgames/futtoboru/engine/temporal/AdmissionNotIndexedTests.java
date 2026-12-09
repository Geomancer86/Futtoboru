package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.system.newgame.Inflation;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * ECO-08 (D73, ECONOMY_1965 §4.1): admission is football rule/market money, not a price index. The price a club
 * charges is the same in every inflation mode, even in a season where the running costs have moved.
 */
class AdmissionNotIndexedTests extends BaseTest {

    @Test
    void theAdmissionTakesNoInflationFactor() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Match match = world.leagueMatch(home, world.club(1));
        LocalDateTime day = LocalDateTime.of(1899, 10, 7, 15, 0);
        match.setMatchDateTime(day);
        MatchScheduler scheduler = new MatchScheduler(application);

        world.game.getWorld().remove(WorldOptions.INFLATION);
        BigDecimal plain = scheduler.ticketPrice(home, match);
        assertTrue(plain.signum() > 0);

        world.game.getWorld().put(WorldOptions.INFLATION, Inflation.HISTORICAL);
        assertTrue(Inflation.costFactor(world.game, day.toLocalDate()).compareTo(BigDecimal.ONE) > 0,
                "the costs have moved by 1899");
        for (String mode : Inflation.MODES) {
            world.game.getWorld().put(WorldOptions.INFLATION, mode);
            assertEquals(0, plain.compareTo(scheduler.ticketPrice(home, match)), mode);
        }
        assertEquals(0, BigDecimal.ONE.compareTo(Inflation.costFactor(world.game, LocalDate.of(1888, 10, 6))),
                "the start season is the base");
    }
}
