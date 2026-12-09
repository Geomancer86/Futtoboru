package com.rndmodgames.futtoboru.match.ecs.view.perf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * E-21k: the deterministic benchmark scene under {@link NoGl} and the draw-call ceiling. The ceilings are the
 * measured per-frame draw calls of the 1280 x 720 scene (9000 crowd, baked sprites, camera path normal / wide /
 * magnification 2) plus about 25 percent margin; raise one only with a reason in the commit (a new pass, more crowd).
 * Draw calls here are the {@link BatchCounts} estimate by the SpriteBatch flush rules, exact for a given scene; the
 * real GL numbers come from {@link ViewerBenchmarkApp}.
 */
@Tag("slow")
class ViewerBenchmarkTest {

    static final int WARMUP = 60;
    static final int FRAMES = 600;

    /**
     * Mean draw calls per frame, per group (measured 6 / 2 / 2 / 2 and about 15 in all with the match atlas on one 4096 page, plus margin;
     * VIEW-DRAWCALLS: on 2048 pages the actors' kit and head-overlay sheets sat on different pages and alternated, 52).
     * Per pass, measured: Skyline, Pitch, Marks, Shadow, Buildings, Crowd, Crowd.Near, Fog 1 each, Touchline 1,
     * ActorPass 1; Interpolation,
     * Camera, Label, Weather 0.
     */
    static final double CEILING_PITCH = 7;
    static final double CEILING_CROWD = 3;
    static final double CEILING_ACTORS = 4;
    static final double CEILING_OVERLAYS = 2;
    static final double CEILING_TOTAL = 22;
    /** per pass unless listed in {@link #passCeiling} */
    static final double CEILING_PASS = 2;

    static double passCeiling(String pass) {
        return switch (pass) {
            case "ActorPass" -> 3;
            default -> CEILING_PASS;
        };
    }

    private static ViewerBenchmark run(BatchCounts counts, long[] hash) {
        ViewerBenchmark bench = ViewerBenchmark.headless(counts);
        hash[0] = bench.run(WARMUP, FRAMES);
        return bench;
    }

    @Test
    void sameSeedSameHashAndSameDrawNumbers() {
        NoGl.install();
        try {
            BatchCounts c1 = new BatchCounts();
            BatchCounts c2 = new BatchCounts();
            long[] h1 = new long[1];
            long[] h2 = new long[1];
            ViewerBenchmark b1 = run(c1, h1);
            ViewerBenchmark b2 = run(c2, h2);
            assertEquals(h1[0], h2[0], "the scripted match is deterministic");
            assertEquals(c1.drawCalls(), c2.drawCalls());
            assertEquals(c1.vertices(), c2.vertices());
            assertEquals(FRAMES, b1.profile().frames());
            assertTrue(b1.world().tickCount() > FRAMES / 2, "ticks ran: " + b1.world().tickCount());
            assertNotNull(b1.profile().slot("PitchPass"));
            b1.dispose();
            b2.dispose();
        } finally {
            NoGl.uninstall();
        }
    }

    @Test
    void drawCallsStayUnderTheCeiling() {
        NoGl.install();
        try {
            BatchCounts counts = new BatchCounts();
            long[] hash = new long[1];
            ViewerBenchmark bench = run(counts, hash);
            FrameProfile p = bench.profile();
            assertTrue(p.groupCallsPerFrame(FrameProfile.PITCH) <= CEILING_PITCH, "pitch " + p.report());
            assertTrue(p.groupCallsPerFrame(FrameProfile.CROWD) <= CEILING_CROWD, "crowd " + p.report());
            assertTrue(p.groupCallsPerFrame(FrameProfile.ACTORS) <= CEILING_ACTORS, "actors " + p.report());
            assertTrue(p.groupCallsPerFrame(FrameProfile.OVERLAYS) <= CEILING_OVERLAYS, "overlays " + p.report());
            for (FrameProfile.Slot slot : p.slots()) {
                assertTrue(p.callsPerFrame(slot) <= passCeiling(slot.name()), slot.name() + " " + p.report());
            }
            assertTrue(p.totalCallsPerFrame() <= CEILING_TOTAL, "total " + p.report());
            assertTrue(p.totalCallsPerFrame() > 0, "something was drawn");
            bench.dispose();
        } finally {
            NoGl.uninstall();
        }
    }
}
