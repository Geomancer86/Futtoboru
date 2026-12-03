package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.view.PoseCues.Cue;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;
import com.rndmodgames.futtoboru.ui.gfx.atlas.RuntimeAtlas;

/** ANIM-06: keeper punt / drop-kick, goal-kick and throw-in run-ups (view only). */
class Anim06Test {

    private static ActionRecord release(ActionIntent intent, boolean handled) {
        ActionRecord r = new ActionRecord();
        r.outcome = ActionRecord.KICKED;
        r.intent = intent;
        r.handled = handled;
        r.targetX = 40;
        return r;
    }

    @Test
    void releasedKickCuesAreAppendedAndChosenBySimIntent() {
        assertEquals(Cue.PARRY.ordinal() + 1, Cue.PUNT.ordinal());
        assertEquals(Cue.PUNT.ordinal() + 1, Cue.DROPKICK.ordinal());
        assertEquals(Cue.PUNT, PoseCues.forAction(release(ActionIntent.CLEAR, true), true, 0));
        assertEquals(Cue.PUNT, PoseCues.forAction(release(ActionIntent.SHOT, true), true, 0));
        assertEquals(Cue.DROPKICK, PoseCues.forAction(release(ActionIntent.PASS, true), true, 0));
        // from the ground the keeper (or a man) kicks as before
        assertEquals(Cue.KICK, PoseCues.forAction(release(ActionIntent.CLEAR, false), true, 0));
        assertEquals(Cue.KICK, PoseCues.forAction(release(ActionIntent.CLEAR, false), false, 0));
    }

    @Test
    void puntPlaysFromContactAndEnds() {
        PoseCues cues = new PoseCues();
        cues.onAction(release(ActionIntent.CLEAR, true), true, 0, 0, 10.0);
        assertEquals(Cue.PUNT, cues.cue(0, 10.0));
        assertEquals(1.0 / Cue.PUNT.fps, cues.age(0, 10.0), 1e-9, "starts on the contact frame");
        assertEquals(Cue.NONE, cues.cue(0, 10.0 + Cue.PUNT.seconds()));
    }

    @Test
    void puntAndDropkickFramesAreBakedAndPlayed() {
        NoGl.install();
        RuntimeAtlas atlas = new RuntimeAtlas();
        try {
            IndexActorSprites sprites = new IndexActorSprites();
            sprites.load(atlas);
            ViewFrame frame = new ViewFrame(GraphicsQuality.load());
            frame.begin(0.1, 1, 0);
            sprites.begin(frame);
            for (Cue c : new Cue[] { Cue.PUNT, Cue.DROPKICK }) {
                ActorSprites.Pose p = new ActorSprites.Pose().clear();
                p.role = SpawnRole.HOME_PLAYER;
                p.index = 0;
                p.hasFacing = true;
                p.pixelsPerMetre = 10;
                p.cue = c;
                p.cueAge = 0.05;
                ActorSprites.Frame f = sprites.actor(p);
                assertEquals("keeper/" + c.anim, f.animation);
                assertNotNull(f.sprite);
                assertEquals(0, f.frame);
                p.cueAge = 0.25;
                assertEquals(2, sprites.actor(p).frame);
                p.cueAge = 5;
                assertEquals(3, sprites.actor(p).frame, "the last frame is held");
            }
        } finally {
            atlas.dispose();
            NoGl.uninstall();
        }
    }

    @Test
    void goalKickTakerStepsBackThenRunsUpAndMeetsTheSimSpotAtTheKick() {
        SetPieceRunUp ru = new SetPieceRunUp();
        long ready = 100;
        double spotX = -50;
        double spotY = 6;
        ru.update(RestartType.GOAL_KICK, spotX, spotY, ready, 2.7, 4, 0.4); // before the window: stands
        assertFalse(ru.drives(4));
        ru.update(RestartType.GOAL_KICK, spotX, spotY, ready, 2.5, 4, 0.4);
        assertTrue(ru.drives(4));
        assertEquals(0.1 / SetPieceRunUp.GK_BACK * SetPieceRunUp.GK_DIST, Math.hypot(ru.offsetX(), ru.offsetY()), 1e-9);
        assertEquals(Math.atan2(-ru.offsetY(), -ru.offsetX()), ru.facing(), 1e-9, "he faces the ball");
        ru.update(RestartType.GOAL_KICK, spotX, spotY, ready, 1.0, 4, 0.4); // paused 3-4 paces back
        assertEquals(SetPieceRunUp.GK_DIST, Math.hypot(ru.offsetX(), ru.offsetY()), 1e-9);
        assertEquals(0, ru.velocityX() + ru.velocityY(), 1e-9);
        assertTrue(Math.abs(ru.offsetY()) > 2, "back along the side, not into the goal");
        ru.update(RestartType.GOAL_KICK, spotX, spotY, ready, 0.45, 4, 0.4); // running up
        double mid = Math.hypot(ru.offsetX(), ru.offsetY());
        assertTrue(mid > 0 && mid < SetPieceRunUp.GK_DIST);
        assertEquals(SetPieceRunUp.GK_DIST / SetPieceRunUp.GK_RUN, Math.hypot(ru.velocityX(), ru.velocityY()), 1e-9);
        ru.update(RestartType.GOAL_KICK, spotX, spotY, ready, 0.0, 4, 0.4); // the kick tick
        assertFalse(ru.drives(4));
        assertEquals(0, ru.offsetX(), 0);
        assertEquals(0, ru.offsetY(), 0);
    }

    @Test
    void aLateTakerGetsNoRunUpAndPlayIsOnClears() {
        SetPieceRunUp ru = new SetPieceRunUp();
        ru.update(RestartType.GOAL_KICK, -50, 0, 7, 2.5, 3, 9.0); // far from the ball when the window opened
        ru.update(RestartType.GOAL_KICK, -50, 0, 7, 1.0, 3, 0.2);
        assertFalse(ru.drives(3));
        ru.update(RestartType.GOAL_KICK, -50, 0, 8, 2.0, 3, 0.2); // the next restart
        assertTrue(ru.drives(3));
        ru.update(RestartType.GOAL_KICK, -50, 0, 8, 1.0, -1, 0.2); // nobody named
        assertFalse(ru.drives(3));
        ru.update(RestartType.CORNER_KICK, -50, 0, 9, 1.0, 3, 0.2);
        assertEquals(-1, ru.man());
    }

    @Test
    void throwInTakerRunsInFromThePitchToTheLineThenHoldsTheThrow() {
        SetPieceRunUp ru = new SetPieceRunUp();
        double spotY = 34; // the north touchline
        ru.update(RestartType.THROW_IN, 10, spotY, 50, 2.0, 7, 0.3);
        assertTrue(ru.drives(7));
        assertTrue(ru.holdsReady(7), "no overhead pose while he walks off the line");
        ru.update(RestartType.THROW_IN, 10, spotY, 50, 1.2, 7, 0.3);
        assertEquals(0, ru.offsetX(), 1e-9);
        assertEquals(-SetPieceRunUp.TI_DIST, ru.offsetY(), 1e-9, "inside the pitch");
        ru.update(RestartType.THROW_IN, 10, spotY, 50, 0.6, 7, 0.3);
        assertTrue(ru.offsetY() < 0 && ru.offsetY() > -SetPieceRunUp.TI_DIST);
        assertTrue(ru.velocityY() > 0, "running toward the line");
        ru.update(RestartType.THROW_IN, 10, spotY, 50, SetPieceRunUp.TI_END - 0.01, 7, 0.3);
        assertFalse(ru.holdsReady(7), "at the line: the existing overhead pose, then the throw");
        assertEquals(0, ru.offsetY(), 0);
    }
}
