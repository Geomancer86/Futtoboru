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
