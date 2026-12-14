package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;

/**
 * ENG65M-04: a cup tie's sale reaches the crowd its result records, over the days it is on sale (a replay drawn three
 * days out too), so its gate books the price a head; a League match keeps its own sale.
 */
class CupGateFloorTests extends BaseTest {

    @Test
    void aCupTieSellsTheRecordedCrowdOverItsDaysAndALeagueMatchHasNoFloor() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        world.club(0).getStadium().setCapacity(20_000);
        Match tie = world.leagueMatch(world.club(0), world.club(1));
        tie.setMatchType(Match.CUP_MATCH);
        int expected = MatchSimulator.expectedGate(world.game, tie, world.club(0));
        assertTrue(expected >= 12_000, "60-90% of the ground: " + expected);

        int sold = 0;
        for (long days = 3; days >= 0; days--) { // a replay on sale four days
            sold += MatchSimulator.cupDailyFloor(world.game, tie, world.club(0), sold, days);
        }
        assertTrue(sold >= expected && sold <= expected + 4, "sold " + sold + " of " + expected);
        assertEquals(0, MatchSimulator.cupDailyFloor(world.game, tie, world.club(0), expected, 0), "nothing left to sell");

        Match league = world.leagueMatch(world.club(0), world.club(1));
        // R88B-01: a League match sells to its recorded crowd over the days too
        int leagueExpected = MatchSimulator.expectedGate(world.game, league, world.club(0));
        int leagueSold = 0;
        for (long days = 7; days >= 0; days--) {
            leagueSold += MatchSimulator.cupDailyFloor(world.game, league, world.club(0), leagueSold, days);
        }
        assertTrue(leagueSold >= leagueExpected && leagueSold <= leagueExpected + 8, "league sold " + leagueSold + " of " + leagueExpected);
        tie.setCharity("hospital");
        assertEquals(0, MatchSimulator.cupDailyFloor(world.game, tie, world.club(0), 0, 7), "a charity tie: the charity's gate");
    }
}
