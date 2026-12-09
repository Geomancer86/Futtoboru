package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;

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

    /** E-21j-FIX: a replay draws each man's recorded facing, not the live one; recording allocates nothing per frame. */
    @Test
    void replayDrawsTheRecordedFacingNotTheLiveOne() {
        MatchWorld w = MatchViewerTest.kickedOff();
        Entity e = w.engine().getEntities().get(0);
        BodyComponent body = new BodyComponent(Team.HOME, 3, 0.4, 75, 10, 10, 0);
        e.add(body);
        MatchViewer viewer = new MatchViewer(w, MatchViewerTest.frame(), MatchViewerTest.clock(w));
        run(viewer, w, 5);
        ViewTransform man = viewer.interpolation().of(e);
        int idx = man.liveIndex;
        // the man turns between recorded ticks
        body.face(0.4);
        run(viewer, w, 1);
        body.face(2.6);
        run(viewer, w, 1);
        body.face(-1.9);
        run(viewer, w, 1);
        ReplayBuffer ring = viewer.recorder();
        int n = ring.size();
        float r0 = ring.viewAt(n - 3, idx, ReplayBuffer.FACING);
        float r1 = ring.viewAt(n - 2, idx, ReplayBuffer.FACING);
        assertNotEquals(r0, r1, "the man turned between recorded frames");
        ReplayBuffer clip = new ReplayBuffer(ReplayBuffer.DEFAULT_TICKS);
        clip.copyLast(ring, 3);
        body.face(1.0); // live facing now differs from every recorded one
        viewer.startReplay(clip);
        ActorPass actors = w.engine().getSystem(ActorPass.class);
        IdentityComponent id = e.getComponent(IdentityComponent.class);
        viewer.frame(0); // replayAt 0
        assertEquals(r0, (float) actors.pose(man, id, 1, 10).facing);
        viewer.frame(1.0 / 30); // one tick later
        assertTrue(viewer.replaying());
        assertEquals(r1, (float) actors.pose(man, id, 1, 10).facing);
        assertNotEquals((float) body.facing(), (float) actors.pose(man, id, 1, 10).facing);

        // no allocation recording a frame once the buffers exist
        com.sun.management.ThreadMXBean mx = (com.sun.management.ThreadMXBean) java.lang.management.ManagementFactory
                .getThreadMXBean();
        ReplayBuffer ring2 = new ReplayBuffer(64);
        ViewFrame vf = MatchViewerTest.frame();
        long tid = Thread.currentThread().getId();
        // warm up record() and the probe itself (the probe's first calls allocate and the JIT is still tiering)
        for (int i = 0; i < 3000; i++) {
            ring2.record(viewer.interpolation(), 100 + i, vf);
        }
        for (int i = 0; i < 100; i++) {
            mx.getThreadAllocatedBytes(tid);
        }
        // per-thread counter; a real allocation shows in EVERY round, one-off probe/JIT noise does not -> take the min
        long min = Long.MAX_VALUE;
        for (int round = 0; round < 7; round++) {
            long before = mx.getThreadAllocatedBytes(tid);
            for (int i = 0; i < 200; i++) {
                ring2.record(viewer.interpolation(), 5000 + round * 200 + i, vf);
            }
            min = Math.min(min, mx.getThreadAllocatedBytes(tid) - before);
        }
        assertEquals(0, min, "record allocates nothing");
    }
}
