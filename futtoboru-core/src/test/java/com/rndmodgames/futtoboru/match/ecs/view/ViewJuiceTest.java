package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;

/** C-14: the hold, kick and flash are view-clock state, scaled by one strength and the speed. */
class ViewJuiceTest {

    private static MatchEvent at(MatchEventType type, double x) {
        return new MatchEvent(1L, 1, type, null, -1, -1, x, 0, 0);
    }

    @Test
    void labelsDrawAfterTheDuskGrade() {
        assertTrue(SystemPriority.DRAW_LABELS > SystemPriority.DRAW_GRADE);
        assertTrue(SystemPriority.DRAW_FLASH > SystemPriority.DRAW_GRADE);
        assertTrue(SystemPriority.DRAW_LABELS < SystemPriority.DRAW_DEBUG);
    }

    @Test
    void goalHoldsBetween80And120MsAndStartsTheFlash() {
        ViewJuice j = new ViewJuice();
        CameraShake shake = new CameraShake(1);
        double hold = j.onEvent(at(MatchEventType.GOAL, 50), 10.0, shake);
        assertTrue(hold >= 0.08 && hold <= 0.12, "hold " + hold);
        assertEquals(2, j.flashPost());
        assertTrue(j.flashAlpha(10.05) > 0);
        assertEquals(0.0, j.flashAlpha(10.0 + ViewJuice.FLASH_S + 0.01));
        assertEquals(0.0, j.flashAlpha(9.0));
        j.onEvent(at(MatchEventType.GOAL, -50), 20.0, shake);
        assertEquals(0, j.flashPost());
    }

    @Test
    void woodworkAndSavesKickTowardTheGoal() {
        ViewJuice j = new ViewJuice();
        CameraShake shake = new CameraShake(1);
        assertEquals(0.0, j.onEvent(at(MatchEventType.WOODWORK, 50), 1, shake));
        shake.update(0.0);
        assertTrue(shake.pixelX() != 0 && shake.active());
        int right = Integer.signum(shake.pixelX());
        CameraShake other = new CameraShake(1);
        j.onEvent(at(MatchEventType.SAVE, -50), 1, other);
        other.update(0.0);
        assertEquals(-right, Integer.signum(other.pixelX()));
        shake.update(1.0);
        assertEquals(0, shake.pixelX());
    }

    @Test
    void strengthZeroTurnsEverythingOff() {
        ViewJuice j = new ViewJuice();
        j.setStrength(0);
        CameraShake shake = new CameraShake(1);
        assertEquals(0.0, j.onEvent(at(MatchEventType.GOAL, 50), 1, shake));
        j.onEvent(at(MatchEventType.WOODWORK, 50), 1, shake);
        shake.update(0.0);
        assertEquals(0, shake.pixelX());
        assertEquals(0.0, j.flashAlpha(1.01));
    }

    @Test
    void fasterSpeedsScaleItDown() {
        ViewJuice j = new ViewJuice();
        double one = j.onEvent(at(MatchEventType.GOAL, 1), 0, null);
        j.setSpeed(2);
        double two = j.onEvent(at(MatchEventType.GOAL, 1), 0, null);
        j.setSpeed(4);
        double four = j.onEvent(at(MatchEventType.GOAL, 1), 0, null);
        assertEquals(one / 2, two, 1e-9);
        assertEquals(one / 4, four, 1e-9);
    }
}
