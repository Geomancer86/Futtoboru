package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;

/** F-05: an ECS match plays by the rules, ball, kit and ground of its date. */
class EcsEraWiringTest {

    private final EcsMatchEngineAdapter adapter = new EcsMatchEngineAdapter();

    private MatchFixture base(LocalDateTime kickOff) {
        MatchFixture f = MatchEngineContractTests.fixture(new MatchWeather(
                com.rndmodgames.futtoboru.match.ecs.Surface.DRY, 0.0));
        return new MatchFixture(f.matchKey(), f.home(), f.away(), kickOff, f.weather(), false, f.homeSheet(),
                f.awaySheet());
    }

    private EcsMatchEngine at(LocalDateTime kickOff) {
        return adapter.engineFor(base(kickOff));
    }

    @Test
    void season1888KeepsToday() {
        EcsMatchEngine e = at(LocalDateTime.of(1888, 9, 8, 15, 30));
        assertEquals(RulesProfile.season1888(), e.params().rules);
        assertEquals(new PhysicsParams().ballDryMassKg, e.params().ballDryMassKg, 1e-12);
        assertFalse(e.pitchParams().nets());
        assertTrue(e.pitchParams().markings().isEmpty());
    }

    @Test
    void season1891HasPenaltiesNetsAndReferee() {
        EcsMatchEngine e = at(LocalDateTime.of(1891, 10, 3, 15, 0));
        assertTrue(e.params().rules.penalties());
        assertTrue(e.params().rules.refereeOnField());
        // POL-01: the nets are the League's rule (1891-92); a friendly the same day has none
        assertFalse(e.pitchParams().nets(), "a friendly takes the era default");
        MatchFixture f = base(LocalDateTime.of(1891, 10, 3, 15, 0));
        MatchFixture league = new MatchFixture(f.matchKey(), f.home(), f.away(), f.kickOff(), f.weather(), false,
                f.homeSheet(), f.awaySheet(), java.util.List.of(), java.util.List.of(), null, null, "football-league");
        assertTrue(adapter.engineFor(league).pitchParams().nets(), "a League match has them");
        assertFalse(e.pitchParams().markings().isEmpty());
        assertEquals(3, e.params().rules.offsideOpponents());
    }

    @Test
    void keeperProtectedFrom1892AndPenaltyAreaFrom1912() {
        assertTrue(at(LocalDateTime.of(1892, 11, 5, 15, 0)).params().rules.keeperChargeProtected());
        assertEquals(RulesProfile.forSeason(1912).keeperHandling(),
                at(LocalDateTime.of(1913, 2, 1, 15, 0)).params().rules.keeperHandling());
    }

    @Test
    void season1925HasTwoPlayerOffside() {
        assertEquals(3, at(LocalDateTime.of(1925, 5, 1, 15, 0)).params().rules.offsideOpponents());
        assertEquals(2, at(LocalDateTime.of(1925, 9, 5, 15, 0)).params().rules.offsideOpponents());
    }

    @Test
    void ballMassFollowsTheEra() {
        double early = at(LocalDateTime.of(1888, 9, 8, 15, 0)).params().ballDryMassKg;
        double late = at(LocalDateTime.of(1938, 9, 8, 15, 0)).params().ballDryMassKg;
        assertEquals(0.400, early, 1e-9);
        assertTrue(late > 0.3 && late < 0.5);
    }

    @Test
    void undatedFixtureUsesTheEngineAsBuilt() {
        assertSame(adapter.engineFor(base(null)), adapter.engineFor(base(null)));
        assertEquals(RulesProfile.season1888(), adapter.engineFor(base(null)).params().rules);
    }
}
