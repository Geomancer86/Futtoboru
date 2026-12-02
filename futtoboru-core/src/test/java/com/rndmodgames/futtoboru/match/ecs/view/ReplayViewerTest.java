package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.MatchWorld;

/** E-21j goal replay, headless: the view ring wraps, a replay never touches the simulation, live resumes on the same tick. */
class ReplayViewerTest {

    private static void run(MatchViewer viewer, MatchWorld w, int ticks) {
        long target = w.tickCount() + ticks;
        while (w.tickCount() < target) {
            viewer.frame(1.0 / 30);
        }
    }

    @Test
    void ringKeepsTheLastFramesInOrderWhenItWraps() {
        MatchWorld w = MatchViewerTest.kickedOff();
        MatchViewer viewer = new MatchViewer(w, MatchViewerTest.frame(), MatchViewerTest.clock(w));
        run(viewer, w, ReplayBuffer.DEFAULT_TICKS + 137);
        ReplayBuffer ring = viewer.recorder();
        assertEquals(ReplayBuffer.DEFAULT_TICKS, ring.size());
        assertEquals(w.tickCount(), ring.tickAt(ring.size() - 1));
        for (int k = 1; k < ring.size(); k++) {
            assertEquals(ring.tickAt(k - 1) + 1, ring.tickAt(k));
        }
        ReplayBuffer copy = new ReplayBuffer(ReplayBuffer.DEFAULT_TICKS);
        copy.copyFrom(ring);
        assertEquals(ring.size(), copy.size());
        assertEquals(ring.tickAt(0), copy.tickAt(0));
        assertEquals(ring.at(5, 0, 0), copy.at(5, 0, 0));
    }

    /** MD-02d: a lead-in copies only the last frames; run-ahead ticks are recorded; a paused viewer holds a replay. */
    @Test
    void leadInCopiesTheLastFramesAndHoldsWhilePaused() {
        MatchWorld w = MatchViewerTest.kickedOff();
        MatchViewer viewer = new MatchViewer(w, MatchViewerTest.frame(), MatchViewerTest.clock(w));
        int[] calls = { 0 };
        assertEquals(40, viewer.runAhead(40, () -> ++calls[0] >= 1000));
        assertEquals(25, viewer.runAhead(100, () -> ++calls[0] >= 65), "stops after the tick that answers true");
        assertEquals(65, w.tickCount());
        assertEquals(65, viewer.recorder().size(), "run-ahead ticks are recorded");
        ReplayBuffer clip = new ReplayBuffer(ReplayBuffer.DEFAULT_TICKS);
        clip.copyLast(viewer.recorder(), 20);
        assertEquals(20, clip.size());
        assertEquals(46, clip.tickAt(0));
        assertEquals(65, clip.tickAt(19));
        viewer.startReplay(clip, true);
        assertEquals(46, viewer.shownTick());
        viewer.setPaused(true);
        viewer.frame(0.5);
        assertTrue(viewer.replaying());
        assertEquals(46, viewer.shownTick(), "held while paused");
        viewer.setPaused(false);
        viewer.setSpeed(4);
        viewer.frame(0.07); // 0.07 s at 4x = 8.4 ticks of the clip
        assertEquals(54, viewer.shownTick());
        assertEquals(65, w.tickCount());
    }

    @Test
    void replayLeavesTheStateHashAndResumesOnTheSameTick() {
        MatchWorld w = MatchViewerTest.kickedOff();
        MatchViewer viewer = new MatchViewer(w, MatchViewerTest.frame(), MatchViewerTest.clock(w));
        w.setDrawGuard(true);
        run(viewer, w, 200);
        ReplayBuffer clip = new ReplayBuffer(ReplayBuffer.DEFAULT_TICKS);
        clip.copyFrom(viewer.recorder());
        long tick = w.tickCount();
        long hash = w.stateHash();
        float liveBallX = viewer.interpolation().get(0).x;

        viewer.startReplay(clip);
        assertTrue(viewer.replaying());
        int frames = 0;
        while (viewer.replaying()) {
            viewer.frame(1.0 / 60);
            frames++;
            assertTrue(frames < 200 * 2 + 10, "the replay must end");
            if (viewer.replaying() && frames == 3) {
                // an early replay frame shows the past, not the live ball
                assertNotEquals(liveBallX, viewer.interpolation().get(0).x);
            }
            assertEquals(tick, w.tickCount());
            assertEquals(hash, w.stateHash());
        }
        assertFalse(viewer.replaying());
        run(viewer, w, 30);
        assertEquals(tick + 30, w.tickCount());
        // the ticks after the replay match a world that never replayed
        MatchWorld ref = MatchViewerTest.kickedOff();
        for (int t = 0; t < tick + 30; t++) {
            ref.tick();
        }
        assertEquals(ref.stateHash(), w.stateHash());
    }
}
