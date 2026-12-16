package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.view.CrowdLayout;

/**
 * FIX-VIEW-CROWD: the watch screen fills its stands with the gate the result records over the ground's capacity
 * (River v Rosario Central once drew 5,000 men for 51,845 recorded). FIX-AIBUY: that gate is the tickets sold, or a draw
 * on the ground's capacity when nobody sold any.
 */
class WatchedGateTests extends BaseTest {

    @Test
    void theWatchedMatchGetsTheRecordedGateAndTheGroundsCapacity() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        world.club(0).getStadium().setCapacity(60_500);
        Match match = world.leagueMatch(world.club(0), world.club(1));
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(11), new InstantMatchEngine());
        MatchSimulator.Prepared prepared = sim.prepare(match);
        match.setAttendance(null);
        assertTrue(sim.gate(prepared) > 20_000, "no sale: a 60,500 ground draws its own gate, " + sim.gate(prepared));

        match.setAttendance(31_000); // FIX-AIBUY: the crowd is what the sale put on the match
        int watched = sim.gate(prepared);
        assertEquals(watched, sim.gate(prepared), "asking for the gate draws nothing from the match");
        assertEquals(31_000, watched, "the tickets sold are the gate");
        assertEquals(60_500, CrowdLayout.groundCapacity(false, null, id -> null, world.club(0).getStadium()));

        sim.apply(prepared, sim.compute(prepared));
        assertEquals(watched, match.getAttendance().intValue(), "the result records the gate the stands were filled with");
    }
}
