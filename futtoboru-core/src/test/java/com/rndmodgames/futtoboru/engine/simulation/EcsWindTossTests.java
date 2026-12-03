package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.simulation.MatchWeather.Wind;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/** ECS-WIND: the adapter hands the engine MATCH-04's wind and toss. */
class EcsWindTossTests {

    private static final MatchWeather WET = new MatchWeather(Surface.WET, PitchConditions.RAIN);

    @Test
    void theWindOfTheDayBecomesMetresPerSecond() {
        assertTrue(EcsMatchEngineAdapter.windOf(WET).calm());
        double last = 0;
        for (Wind w : new Wind[] { Wind.BREEZE, Wind.STRONG, Wind.GALE }) {
            EcsMatchInput.Wind e = EcsMatchEngineAdapter.windOf(WET.withWind(w, false));
            assertTrue(e.speedMs() > last, w + " stronger than the one before");
            assertFalse(e.across());
            last = e.speedMs();
        }
        assertTrue(EcsMatchEngineAdapter.windOf(WET.withWind(Wind.STRONG, true)).across());
    }

    @Test
    void theTossKeepsItsWinnerAndChoice() {
        assertNull(EcsMatchEngineAdapter.tossOf(null));
        assertEquals(new EcsMatchInput.Toss(Team.HOME, EcsMatchInput.Toss.Choice.WIND_FIRST), EcsMatchEngineAdapter
                .tossOf(new MatchToss(true, MatchToss.Choice.WIND_FIRST, Wind.GALE, false)));
        assertEquals(new EcsMatchInput.Toss(Team.AWAY, EcsMatchInput.Toss.Choice.WIND_LATER), EcsMatchEngineAdapter
                .tossOf(new MatchToss(false, MatchToss.Choice.WIND_LATER, Wind.BREEZE, false)));
        assertEquals(new EcsMatchInput.Toss(Team.AWAY, EcsMatchInput.Toss.Choice.OTHER), EcsMatchEngineAdapter
                .tossOf(new MatchToss(false, MatchToss.Choice.SUN, Wind.CALM, false)));
        assertEquals(new EcsMatchInput.Toss(Team.HOME, EcsMatchInput.Toss.Choice.OTHER), EcsMatchEngineAdapter
                .tossOf(new MatchToss(true, MatchToss.Choice.SLOPE, Wind.STRONG, true)));
    }

    @Test
    void theTossIsTheInstantResultsDraw() {
        com.rndmodgames.futtoboru.engine.random.RandomSource rng =
                com.rndmodgames.futtoboru.engine.random.RandomSource.seeded(7).fork("match:x");
        MatchWeather windy = WET.withWind(Wind.STRONG, false);
        MatchFixture f = new MatchFixture("x", new com.rndmodgames.futtoboru.data.Club(),
                new com.rndmodgames.futtoboru.data.Club(), null, windy, false,
                new com.rndmodgames.futtoboru.data.TeamSheet(), new com.rndmodgames.futtoboru.data.TeamSheet());
        assertEquals(MatchToss.draw(windy, rng.fork("toss")), EcsMatchEngineAdapter.tossOf(f, rng));
    }
}
