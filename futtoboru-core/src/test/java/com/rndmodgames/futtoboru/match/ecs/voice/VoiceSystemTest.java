package com.rndmodgames.futtoboru.match.ecs.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Locale;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.CrowdComponent;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchResult;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.StateHash;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;

/**
 * FUT-03 B-19 "voices on the pitch" (lane ENG-VOICES), slices V1-V3: params, the shout ring and delivery queue, the
 * held calls, the hearing rule and the noise field (whole matches: {@code VoiceMatchTest}).
 */
class VoiceSystemTest {

    // ---- V1 params, ring, queue ------------------------------------------------------------------------------------

    @Test
    void paramsValidate() {
        new VoiceParams().validate();
        VoiceParams p = new VoiceParams();
        p.confusedFloor = 1.2;
        assertThrows(IllegalArgumentException.class, p::validate);
        VoiceParams q = new VoiceParams();
        q.benchOrders = 4;
        assertThrows(IllegalArgumentException.class, q::validate);
        assertEquals(0, new VoiceParams().benchOrders, "1888: no orders in play");
        assertNotNull(new PhysicsParams().validate().voice);
    }

    @Test
    void theLogRingWrapsInPlace() {
        MatchVoiceLog log = new MatchVoiceLog(4);
        for (int k = 0; k < 10; k++) {
            log.add(k, Shout.MAN_ON, 0, k, k, -k, -1);
        }
        assertEquals(10, log.total());
        assertEquals(4, log.size());
        assertEquals(9, log.tick(0), "newest first");
        assertEquals(6, log.tick(3));
        assertEquals(-9, log.y(0), 0);
        assertEquals(Hearing.LOST, log.band(0));
    }

    @Test
    void deliveriesKeepTickThenHearerOrderAndDropWhenFull() {
        VoiceComponent v = new VoiceComponent(4, 16);
        assertTrue(v.schedule(10, 3, Shout.TIME, 0, -1, 0, 0));
        assertTrue(v.schedule(5, 2, Shout.TIME, 0, -1, 0, 0));
        assertTrue(v.schedule(10, 1, Shout.SHOOT, 0, -1, 0, 0));
        assertTrue(v.schedule(10, 1, Shout.AWAY, 0, -1, 0, 0));
        assertEquals(5, v.dTick[0]);
        assertEquals(1, v.dHearer[1]);
        assertEquals(Shout.SHOOT, v.dKind[1], "equal keys keep insertion order");
        assertEquals(Shout.AWAY, v.dKind[2]);
        assertEquals(3, v.dHearer[3]);
        v.dropFront(2);
        assertEquals(2, v.pending());
        assertEquals(Shout.AWAY, v.dKind[0]);
        v.schedule(1, 0, Shout.CAPTAIN_ORDER, 0, 3, 0, 0);
        v.clearCalls();
        assertEquals(1, v.pending(), "a restart forgets calls, not orders");
        assertEquals(Shout.CAPTAIN_ORDER, v.dKind[0]);
        for (int k = 0; k < 20; k++) {
            v.schedule(k, 0, Shout.TIME, 0, -1, 0, 0);
        }
        assertEquals(16, v.pending());
        assertEquals(5, v.dropped);
    }

    @Test
    void heldCallsExpireAndPhasesFallBackToTheSide() {
        VoiceComponent v = new VoiceComponent(2, 16);
        v.easeUntil[0] = 100;
        v.releaseUntil[1] = 50;
        v.releaseBy[1] = 0;
        assertTrue(v.eased(0, 99));
        assertFalse(v.eased(0, 100));
        assertEquals(0, v.releasedTo(1, 10));
        assertEquals(-1, v.releasedTo(1, 50));
        assertEquals(4, v.phaseOf(0, 4), "nothing heard: the side's phase");
        v.knownPhase[0] = 2;
        assertEquals(2, v.phaseOf(0, 4));
        StateHash a = new StateHash();
        a.begin(null);
        v.hashInto(a);
        v.knownPhase[0] = 3;
        StateHash b = new StateHash();
        b.begin(null);
        v.hashInto(b);
        assertNotEquals(a.value(), b.value(), "what a man heard is state");
    }

    // ---- V3 hearing ------------------------------------------------------------------------------------------------

    @Test
    void hearingBandsAndNoise() {
        assertEquals(Hearing.UNDERSTOOD, Hearing.band(Hearing.ratio(25, 1, 0, 1, 20), 0.6));
        assertEquals(Hearing.CONFUSED, Hearing.band(Hearing.ratio(25, 1, 0, 1, 35), 0.6));
        assertEquals(Hearing.LOST, Hearing.band(Hearing.ratio(25, 1, 0, 1, 50), 0.6));
        assertEquals(Hearing.CONFUSED, Hearing.band(Hearing.ratio(25, 1, 0.5, 1, 20), 0.6), "a loud ground");
        assertEquals(Hearing.LOST, Hearing.band(Hearing.ratio(25, 1, 2, 1, 20), 0.6), "a roaring ground");
        assertTrue(Hearing.range(25, 1.05, 0.4, 1) > Hearing.range(25, 1, 0.4, 1), "the home calls carry");
        assertEquals(25, Hearing.ratio(25, 1, 0, 1, 0), 0, "in his ear");
    }

    // ---- V2 noise field ----------------------------------------------------------------------------------------------

    private static NoiseField field() {
        return new NoiseField(50, 32, new VoiceParams(), 1.0 / 30);
    }

    @Test
    void theNoiseFieldSpreadsDecaysAndRepeats() {
        NoiseField a = field();
        NoiseField b = field();
        int k = a.cellOf(0, 40);
        for (int s = 0; s < 20; s++) {
            a.deposit(k, 1);
            b.deposit(k, 1);
            a.step();
            b.step();
        }
        assertEquals(a.at(0, 40), b.at(0, 40), 0, "same inputs, same field");
        assertTrue(a.at(0, 40) > a.at(0, 10), "loudest where it is made");
        assertTrue(a.at(0, 10) > 0, "heard across the ground");
        double loud = a.at(0, 40);
        for (int s = 0; s < 100; s++) {
            a.step();
        }
        assertTrue(a.at(0, 40) < loud * 0.1, "it dies away");
        assertEquals(a.cellOf(-1000, -1000), 0, "clamped to the grid");
    }
}
