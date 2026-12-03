package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.laws.LawRecord;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.view.PoseCues.Cue;

/** F-20: which pose a scripted action or law record gives, how long it lasts, and that it ends. */
class PoseCuesTest {

    private static ActionRecord action(int outcome, ActionIntent intent, int actor) {
        ActionRecord r = new ActionRecord();
        r.outcome = outcome;
        r.intent = intent;
        r.actor = actor;
        return r;
    }

    @Test
    void outfieldActionsChoosePoses() {
        assertEquals(Cue.HEADER, PoseCues.forAction(action(ActionRecord.HEADED, ActionIntent.HEADER, 3), false, 0));
        assertEquals(Cue.KICK, PoseCues.forAction(action(ActionRecord.KICKED, ActionIntent.SHOT, 3), false, 0));
        assertEquals(Cue.KICK, PoseCues.forAction(action(ActionRecord.KICKED, ActionIntent.CLEAR, 3), false, 0));
        assertEquals(Cue.NONE, PoseCues.forAction(action(ActionRecord.TOUCHED, ActionIntent.DRIBBLE_TOUCH, 3), false, 0));
        assertEquals(Cue.NONE, PoseCues.forAction(action(ActionRecord.THROWN, ActionIntent.THROW_IN, 3), false, 0));
    }

    @Test
    void shortPassesPlayTheSideFootPassLongOnesKick() {
        ActionRecord pass = action(ActionRecord.KICKED, ActionIntent.PASS, 3);
        pass.targetX = 8;
        assertEquals(Cue.PASS, PoseCues.forAction(pass, false, 0));
        assertEquals(Cue.NONE, PoseCues.forAction(pass, true, 0)); // the keeper has no pass frames
        pass.targetX = PoseCues.LONG_PASS_M - 0.1;
        assertEquals(Cue.PASS, PoseCues.forAction(pass, false, 0));
        assertEquals(Cue.PASS.ordinal(), Cue.SIGNAL.ordinal() + 1); // appended: replays store the ordinal
        assertEquals("pass", Cue.PASS.anim);
        assertEquals(3, Cue.PASS.frames);
        pass.targetX = PoseCues.LONG_PASS_M + 1;
        assertEquals(Cue.KICK, PoseCues.forAction(pass, false, 0));
    }

    @Test
    void keeperCatchesPunchesAndDivesToTheSide() {
        ActionRecord caught = action(ActionRecord.CAUGHT, ActionIntent.KEEPER_CATCH, 0);
        assertEquals(Cue.CATCH, PoseCues.forAction(caught, true, 0.2));
        assertEquals(Cue.DIVE, PoseCues.forAction(caught, true, 1.5));
        assertEquals(Cue.DIVE, PoseCues.forAction(caught, true, -1.5));
        assertEquals(Cue.PUNCH, PoseCues.forAction(action(ActionRecord.PUNCHED, ActionIntent.KEEPER_PUNCH, 0), true, 3));
        assertEquals(Cue.PUNCH, PoseCues.forAction(action(ActionRecord.PARRIED, ActionIntent.KEEPER_CATCH, 0), true, 0));
        assertEquals(Cue.DIVE, PoseCues.forAction(action(ActionRecord.PARRIED, ActionIntent.KEEPER_CATCH, 0), true, 2));
        assertEquals(Cue.THROW, PoseCues.forAction(action(ActionRecord.THROWN, ActionIntent.THROW_IN, 0), true, 0));
    }

    @Test
    void diveHeadsToTheSideOfTheBall() {
        PoseCues cues = new PoseCues();
        ActionRecord caught = action(ActionRecord.CAUGHT, ActionIntent.KEEPER_CATCH, 0);
        cues.onAction(caught, true, 2.0, 0.0, 10.0);       // facing +x, ball to his left (+y)
        assertEquals(Math.PI / 2, cues.heading(0), 1e-9);
        cues.onAction(caught, true, -2.0, 0.0, 20.0);
        assertEquals(-Math.PI / 2, cues.heading(0), 1e-9);
        assertEquals(Cue.DIVE, cues.cue(0, 20.1));
    }

    @Test
    void aCueEndsAndTheManIsFreeAgain() {
        PoseCues cues = new PoseCues();
        cues.onAction(action(ActionRecord.HEADED, ActionIntent.HEADER, 5), false, 0, 0, 100.0);
        assertEquals(Cue.HEADER, cues.cue(5, 100.0));
        assertEquals(Cue.HEADER, cues.cue(5, 100.0 + Cue.HEADER.seconds() - 0.01));
        assertEquals(Cue.NONE, cues.cue(5, 100.0 + Cue.HEADER.seconds() + 0.01));
        assertEquals(Cue.NONE, cues.cue(6, 100.0));
        assertEquals(Cue.NONE, cues.cue(500, 100.0));
    }

    @Test
    void aKickStartsOnTheContactFrame() {
        PoseCues cues = new PoseCues();
        cues.onAction(action(ActionRecord.KICKED, ActionIntent.SHOT, 4), false, 0, 0, 50.0);
        double age = cues.age(4, 50.0);
        assertEquals(1, IndexActorSprites.cueFrame(Cue.KICK, age, Cue.KICK.fps, Cue.KICK.frames));
        assertEquals(3, IndexActorSprites.cueFrame(Cue.KICK, 5.0, Cue.KICK.fps, Cue.KICK.frames));
        // the cue is shorter than a full kick: contact and follow-through only
        assertEquals(Cue.NONE, cues.cue(4, 50.0 + 0.31));
    }

    @Test
    void throwInIsHeldOverheadThenThrownThenEnds() {
        PoseCues cues = new PoseCues();
        cues.setThrowReady(7);
        assertEquals(Cue.THROW_READY, cues.cue(7, 10.0));
        assertEquals(Cue.NONE, cues.cue(8, 10.0));
        assertEquals(0, IndexActorSprites.cueFrame(Cue.THROW_READY, 9.0, 4, 2));
        LawRecord taken = new LawRecord();
        taken.type = LawRecord.RESTART_TAKEN;
        taken.restartType = RestartType.THROW_IN.ordinal();
        taken.offender = 7;
        cues.onLaw(taken, 11.0);
        cues.setThrowReady(-1);
        assertEquals(Cue.THROW, cues.cue(7, 11.1));
        assertEquals(1, IndexActorSprites.cueFrame(Cue.THROW, 0.3, Cue.THROW.fps, Cue.THROW.frames));
        assertEquals(Cue.NONE, cues.cue(7, 11.0 + Cue.THROW.seconds() + 0.1));
    }

    @Test
    void otherRestartsAreNotThrowIns() {
        PoseCues cues = new PoseCues();
        LawRecord taken = new LawRecord();
        taken.type = LawRecord.RESTART_TAKEN;
        taken.restartType = RestartType.GOAL_KICK.ordinal();
        taken.offender = 2;
        cues.onLaw(taken, 1.0);
        assertEquals(Cue.NONE, cues.cue(2, 1.0));
    }

    @Test
    void recordsAreReadOncePerTick() {
        PoseCues cues = new PoseCues();
        assertTrue(cues.newActions(5));
        assertFalse(cues.newActions(5));
        assertTrue(cues.newActions(6));
        assertTrue(cues.newLaws(6));
        assertFalse(cues.newLaws(6));
    }

    @Test
    void windUpOnlyForAnArmedKickWithTheBallAtHisFeet() {
        assertTrue(PoseCues.windup(ActionIntent.SHOT, true, 0.5));
        assertFalse(PoseCues.windup(ActionIntent.SHOT, true, 6));
        assertFalse(PoseCues.windup(ActionIntent.SHOT, false, 0.5));
        assertFalse(PoseCues.windup(ActionIntent.DRIBBLE_TOUCH, true, 0.5));
    }

    @Test
    void gettingUpPlaysTheFallBackwards() {
        assertEquals(3, IndexActorSprites.gettingUpFrame(0.0, 4));
        assertEquals(2, IndexActorSprites.gettingUpFrame(0.17, 4));
        assertEquals(0, IndexActorSprites.gettingUpFrame(0.49, 4));
    }
}
