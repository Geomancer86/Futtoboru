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
 * FIX-VIEW-CROWD: the watch screen fills its stands with the gate the result records over the ground's capacity, not
 * the tickets sold so far that sit on the match before kick-off (River v Rosario Central: 51,845 recorded, 5,000 drawn).
 */
class WatchedGateTests extends BaseTest {

    @Test
    void theWatchedMatchGetsTheRecordedGateAndTheGroundsCapacity() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        world.club(0).getStadium().setCapacity(60_500);
        Match match = world.leagueMatch(world.club(0), world.club(1));
        match.setAttendance(5_000); // the tickets sold by the morning of the match
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(11), new InstantMatchEngine());
        MatchSimulator.Prepared prepared = sim.prepare(match);

        int watched = sim.gate(prepared);
        assertEquals(watched, sim.gate(prepared), "asking for the gate draws nothing from the match");
        assertTrue(watched > 20_000, "a 60,500 ground's gate, not the morning's 5,000 tickets: " + watched);
        assertEquals(60_500, CrowdLayout.groundCapacity(false, null, id -> null, world.club(0).getStadium()));

        sim.apply(prepared, sim.compute(prepared));
        assertEquals(watched, match.getAttendance().intValue(), "the result records the gate the stands were filled with");
    }
}
