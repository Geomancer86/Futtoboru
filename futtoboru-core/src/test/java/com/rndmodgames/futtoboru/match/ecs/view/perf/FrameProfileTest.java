package com.rndmodgames.futtoboru.match.ecs.view.perf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.EntitySystem;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.rndmodgames.futtoboru.match.ecs.DrawPass;
import com.rndmodgames.futtoboru.match.ecs.FrameContext;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;

/** E-21k: the frame profile times and counts per pass, costs nothing off, and the batch counter follows SpriteBatch. */
class FrameProfileTest {

    /** A pass that advances a fake clock and a fake counter by fixed amounts. */
    static final class Fake extends EntitySystem implements DrawPass {
        final AtomicLong clock;
        final long nanos;
        final long[] calls;
        final long add;

        Fake(int priority, AtomicLong clock, long nanos, long[] calls, long add) {
            super(priority);
            this.clock = clock;
            this.nanos = nanos;
            this.calls = calls;
            this.add = add;
        }

        @Override
        public void draw(FrameContext frame) {
            clock.addAndGet(nanos);
            calls[0] += add;
        }
    }

    @Test
    void timesAndCountsEachPassAndSumsGroups() {
        AtomicLong clock = new AtomicLong();
        long[] calls = new long[1];
        FrameProfile p = new FrameProfile(clock::get);
        p.setCounter(new RenderCounter() {
            public long drawCalls() {
                return calls[0];
            }

            public long textureBinds() {
                return calls[0];
            }

            public long vertices() {
                return calls[0] * 4;
            }
        });
        MatchWorld w = new MatchWorld(new PhysicsParams(), new UniformPitch(Surface.DRY, PitchConditions.DAMP),
                RandomSource.seeded(1L).fork("t"));
        w.setDrawObserver(p);
        w.addDrawPass(new Fake(SystemPriority.DRAW_DEBUG, clock, 2_000_000, calls, 3));
        w.addDrawPass(new Fake(SystemPriority.DRAW_DEBUG + 1, clock, 500_000, calls, 1));
        for (int i = 0; i < 4; i++) {
            w.draw(0.5);
            p.frameDone();
        }
        assertEquals(4, p.frames());
        assertEquals(1, p.slots().size());
        FrameProfile.Slot a = p.slots().get(0);
        assertEquals("FrameProfileTest.Fake", a.name());
        assertEquals(FrameProfile.OTHER, a.group());
        assertEquals(8, a.runs());
        // both passes share a class, hence one slot: 4 frames x (2.0 + 0.5) ms and (3 + 1) calls
        assertEquals(2.5, p.totalMsPerFrame(), 1e-9);
        assertEquals(4.0, p.totalCallsPerFrame(), 1e-9);
        assertEquals(64, a.vertices());
        assertTrue(p.report().contains("TOTAL over 4 frames"));
        p.reset();
        assertEquals(0, p.frames());
        assertEquals(0, p.totalMsPerFrame());
    }

    @Test
    void groupsFollowTheViewerPassNames() {
        assertEquals(FrameProfile.PITCH, FrameProfile.groupOf("PitchPass"));
        assertEquals(FrameProfile.PITCH, FrameProfile.groupOf("TouchlinePass.Buildings"));
        assertEquals(FrameProfile.CROWD, FrameProfile.groupOf("CrowdPass.Near"));
        assertEquals(FrameProfile.ACTORS, FrameProfile.groupOf("ActorPass"));
        assertEquals(FrameProfile.OVERLAYS, FrameProfile.groupOf("FogPass"));
        assertEquals(FrameProfile.OTHER, FrameProfile.groupOf("CameraPass"));
    }

    @Test
    void offRecordsNothingAndSectionsAreTimedByName() {
        AtomicLong clock = new AtomicLong();
        FrameProfile p = new FrameProfile(clock::get);
        p.setEnabled(false);
        p.begin("stats", FrameProfile.HUD);
        clock.addAndGet(1000);
        p.end();
        p.frameDone();
        assertEquals(0, p.slots().size());
        assertEquals(0, p.frames());
        p.setEnabled(true);
        p.begin("stats", FrameProfile.HUD);
        clock.addAndGet(3_000_000);
        p.end();
        p.begin("stats", FrameProfile.HUD);
        clock.addAndGet(1_000_000);
        p.end();
        p.frameDone();
        assertNotNull(p.slot("stats"));
        assertNull(p.slot("nope"));
        assertEquals(4.0, p.groupMsPerFrame(FrameProfile.HUD), 1e-9);
        assertEquals(3.0, p.slot("stats").maxMs(), 1e-9);
    }

    @Test
    void batchCountsIgnoreDrawsWithoutATextureAndFlushWithoutDrawsIsFree() {
        BatchCounts c = new BatchCounts();
        var batch = c.batch();
        batch.draw(new TextureRegion(), 0, 0);
        batch.begin();
        batch.flush();
        batch.end();
        assertEquals(0, c.sprites());
        assertEquals(0, c.drawCalls());
        assertEquals(0, c.vertices());
    }
}
