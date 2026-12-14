package com.rndmodgames.futtoboru.match.ecs.body;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.simulation.TickProfiles;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;

/** FATIGUE-BITE: a man low on match reserve is tired; the clock (engine/ticks.json) sets how much it bites. */
class FatigueBiteTest {

    @Test
    void tiredRisesBelowBiteFromAndIsOffByDefault() {
        BodyParams p = new BodyParams();
        AthleteComponent a = AthleteComponent.from(AthleteInputs.stub(Position.HALF_BACK), p);
        a.reserve = 0.2;
        assertEquals(0, a.tired(p), 0, "biteFrom 0: no bite, play as before");
        p.biteFrom = 0.8;
        p.biteSpan = 0.3;
        a.reserve = 0.9;
        assertEquals(0, a.tired(p), 0);
        a.reserve = 0.65;
        assertEquals(0.5, a.tired(p), 1e-12);
        a.reserve = 0.4;
        assertEquals(1, a.tired(p), 0);
    }

    @Test
    void theClockTurnsTheBiteOnAndBadValuesAreRefused() {
        TickProfiles profiles = TickProfiles.loadDefault();
        Map<String, Double> clock = profiles.tuning(profiles.watched());
        assertTrue(clock.getOrDefault("body.biteFrom", 0.0) > 0, "engine/ticks.json sets the bite: " + clock);
        assertTrue(clock.getOrDefault("body.biteSpeed", 0.0) > 0);
        assertTrue(clock.getOrDefault("action.biteNoise", 0.0) > 0);
        PhysicsParams tuned = new PhysicsParams().withTuning(Map.of("body.biteFrom", clock.get("body.biteFrom")));
        assertEquals(clock.get("body.biteFrom"), tuned.body.biteFrom, 0);
        assertThrows(IllegalArgumentException.class,
                () -> new PhysicsParams().withTuning(Map.of("body.biteSpeed", 1.5)));
    }

    /** CAL-LATE: the late lapse (marking slack, late reaction to a run) is off by default; bad values are refused. */
    @Test
    void theLateLapseIsOffByDefaultAndBadValuesAreRefused() {
        BodyParams p = new BodyParams();
        assertEquals(0, p.biteMark, 0);
        assertEquals(0, p.biteTrailS, 0);
        PhysicsParams tuned = new PhysicsParams().withTuning(Map.of("body.biteMark", 0.5, "body.biteTrailS", 0.6));
        assertEquals(0.5, tuned.body.biteMark, 0);
        assertEquals(0.6, tuned.body.biteTrailS, 0);
        assertThrows(IllegalArgumentException.class,
                () -> new PhysicsParams().withTuning(Map.of("body.biteMark", 1.5)));
        assertThrows(IllegalArgumentException.class,
                () -> new PhysicsParams().withTuning(Map.of("body.biteTrailS", -0.1)));
    }
}
