package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.watch.MatchWatchView;

/** ANIM-05: the half-time scene's timeline, the meeting with the simulation's positions at the restart, skip. */
class HalfTimeSceneTest {

    private final PitchGeometry pitch = new PitchGeometry(PitchParams.defaults1888());

    private HalfTimeScene scene() {
        HalfTimeScene s = new HalfTimeScene(pitch);
        s.setHomeSide(-1);
        return s;
    }

    private PostMatchScene.Placement at(HalfTimeScene s, SpawnRole who, int slot, double t) {
        PostMatchScene.Placement p = new PostMatchScene.Placement();
        s.place(who, slot, 12, -7, t, p);
        return p;
    }

    @Test
    void phasesRunInOrderAndTheSceneEnds() {
        HalfTimeScene s = scene();
        assertEquals(HalfTimeScene.Phase.GATHER, s.phase());
        s.advance(HalfTimeScene.talkStart() + 0.01);
        assertEquals(HalfTimeScene.Phase.TALK, s.phase());
        s.advance(HalfTimeScene.changeStart() - s.time() + 0.01);
        assertEquals(HalfTimeScene.Phase.CHANGE_ENDS, s.phase());
        s.advance(HalfTimeScene.totalSeconds());
        assertFalse(s.active());
        assertEquals(HalfTimeScene.Phase.DONE, s.phase());
        assertTrue(HalfTimeScene.totalSeconds() < 10, "a few seconds");
    }

    @Test
    void menStartWhereTheMirrorLeftThemAndEndOnTheSimulationPositions() {
        HalfTimeScene s = scene();
        for (SpawnRole who : new SpawnRole[] { SpawnRole.HOME_PLAYER, SpawnRole.AWAY_PLAYER }) {
            for (int slot = 0; slot < 11; slot++) {
                PostMatchScene.Placement a = at(s, who, slot, 0);
                assertEquals(-12, a.x, 1e-9, "starts on the mirror of the second-half spot");
                assertEquals(7, a.y, 1e-9);
                PostMatchScene.Placement z = at(s, who, slot, HalfTimeScene.totalSeconds());
                assertEquals(12, z.x, 1e-9, "no teleport at the restart");
                assertEquals(-7, z.y, 1e-9);
                assertEquals(0, z.vx + z.vy, 0);
            }
        }
        PostMatchScene.Placement ref = at(s, SpawnRole.OFFICIAL, 0, HalfTimeScene.totalSeconds());
        assertEquals(12, ref.x, 1e-9);
        assertEquals(-7, ref.y, 1e-9);
    }

    @Test
    void theSidesGatherAtTheTouchlineAndTrainersJoinThem() {
        HalfTimeScene s = scene();
        double mid = HalfTimeScene.talkStart() + 0.5;
        PostMatchScene.Placement h = at(s, SpawnRole.HOME_PLAYER, 5, mid);
        PostMatchScene.Placement a = at(s, SpawnRole.AWAY_PLAYER, 5, mid);
        assertTrue(Math.abs(h.y) > pitch.halfWidth() && Math.abs(a.y) > pitch.halfWidth(), "at the touchline");
        assertTrue(h.x < 0 && a.x > 0, "two knots");
        PostMatchScene.Placement t = new PostMatchScene.Placement();
        s.placeTrainer(0, 3, pitch.halfWidth() + 1, mid, t);
        assertTrue(t.x < 0 && Math.abs(t.y) > pitch.halfWidth() - 2, "the home trainer is at the home knot");
        s.placeTrainer(0, 3, pitch.halfWidth() + 1, HalfTimeScene.totalSeconds(), t);
        assertEquals(3, t.x, 1e-9);
        assertEquals(pitch.halfWidth() + 1, t.y, 1e-9);
    }

    @Test
    void skipEndsTheSceneAtOnceAndOverridesStop() {
        HalfTimeScene s = scene();
        s.advance(1);
        assertTrue(s.active());
        s.skip();
        assertFalse(s.active());
        s.advance(1);
        assertFalse(s.active());
        assertEquals(HalfTimeScene.totalSeconds(), s.time(), 0);
        assertFalse(s.override(0, new ActorSprites.Pose()));
    }

    @Test
    void theSceneStartsOnceAtTheBreakAndNeverWhileSkippingOrRunningAhead() {
        assertTrue(MatchWatchView.halfTimeDue(false, false, true));
        assertFalse(MatchWatchView.halfTimeDue(true, false, true), "only once");
        assertFalse(MatchWatchView.halfTimeDue(false, true, true), "skipping to the result");
        assertFalse(MatchWatchView.halfTimeDue(false, false, false), "not while a clip runs ahead");
    }

    @Test
    void theSceneNeverTicksTheSimulationNorTouchesTheReplayBuffer() {
        MatchWorld shown = MatchViewerTest.kickedOff();
        MatchViewer viewer = new MatchViewer(shown, MatchViewerTest.frame(), MatchViewerTest.clock(shown));
        viewer.frame(0.2);
        int recorded = viewer.recorder().size();
        long hash = shown.stateHash();
        long tick = shown.tickCount();
        HalfTimeScene s = new HalfTimeScene(pitch);
        viewer.setHalfTime(s);
        int ticks = 0;
        for (int i = 0; i < 60 && s.active(); i++) {
            ticks += viewer.frame(0.5);
        }
        assertFalse(s.active());
        assertEquals(0, ticks, "no tick runs while the scene plays");
        assertEquals(tick, shown.tickCount());
        assertEquals(hash, shown.stateHash());
        assertEquals(recorded, viewer.recorder().size(), "nothing is recorded while it plays");
    }
}
