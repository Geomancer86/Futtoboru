package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchSystems;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallSystem;
import com.rndmodgames.futtoboru.ui.gfx.ArtGuard;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * VFX-01: the particle catalogue, the event feed and the fixed pool. Mud on a wet December pitch, breath on a cold
 * day, the same match always looks the same, the pool never grows, the switch (and low quality) turns it all off,
 * and drawing it leaves the simulation alone.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class VfxParticlesTest {

    private static final LocalDateTime DECEMBER = LocalDateTime.of(1888, 12, 22, 15, 0);
    private static final LocalDateTime SEPTEMBER = LocalDateTime.of(1888, 9, 8, 15, 30);

    @AfterEach
    void reset() {
        ArtGuard.forbid(false);
    }

    /** 22 players, a lofted ball that lands and bounces, three officials, on the given ground. */
    static MatchWorld world(Surface surface, double wetness) {
        MatchWorld w = new MatchWorld(new PhysicsParams(), new UniformPitch(surface, wetness),
                RandomSource.seeded(1888L).fork("match:vfx"));
        MatchSystems.installSimulation(w);
        for (int i = 0; i < 22; i++) {
            w.spawn(i < 11 ? SpawnRole.HOME_PLAYER : SpawnRole.AWAY_PLAYER);
        }
        BallComponent b = BallComponent.atRest(0, 0, w.params().ballDryMassKg);
        w.spawn(SpawnRole.BALL).add(b);
        for (int i = 0; i < 3; i++) {
            w.spawn(SpawnRole.OFFICIAL);
        }
        w.engine().getSystem(BallSystem.class).physics().kick(b, 14.0, Math.toRadians(40), Math.toRadians(10), 3);
        return w;
    }

    static MatchViewer viewer(MatchWorld w, LocalDateTime kickOff, long seed) {
        ViewFrame frame = new ViewFrame(GraphicsQuality.load());
        MatchViewer v = new MatchViewer(w, frame, new ViewerClock(w.tickSeconds(), 16, 60, 1.0, () -> 0L),
                new StandInPlayers(w, frame.pitch().halfLength(), frame.pitch().halfWidth()));
        v.view().viewCamera().resize(1280, 720);
        v.view().setDaylight(kickOff, Double.NaN, Double.NaN);
        v.view().setVfxSeed(seed);
        return v;
    }

    private static ParticlePass particles(MatchViewer v) {
        return v.world().engine().getSystem(ParticlePass.class);
    }

    private static int emitter(ParticlePass p, String id) {
        for (VfxCatalog.Emitter e : p.catalog().emitters()) {
            if (e.id.equals(id)) {
                return e.index;
            }
        }
        throw new AssertionError("no emitter " + id);
    }

    /** Runs frames until {@code ticks} ticks have run, remembering the most particles alive at once per emitter. */
    private static int[] run(MatchViewer v, int ticks) {
        ParticlePass p = particles(v);
        int[] most = new int[p.catalog().emitters().size()];
        while (v.world().tickCount() < ticks) {
            v.frame(1.0 / 60);
            int[] now = p.aliveByEmitter();
            for (int i = 0; i < most.length; i++) {
                most[i] = Math.max(most[i], now[i]);
            }
        }
        return most;
    }

    // ---- catalogue ------------------------------------------------------------------------------------------------

    @Test
    void theShippedCatalogueCoversEveryEventOnEveryGround() {
        VfxCatalog c = VfxCatalog.load();
        for (VfxCatalog.Event e : VfxCatalog.Event.values()) {
            for (VfxCatalog.Ground g : VfxCatalog.Ground.values()) {
                assertNotNull(c.emitter(e, g), e + " on " + g);
            }
        }
        assertEquals("mud", c.emitter(VfxCatalog.Event.BOUNCE, VfxCatalog.Ground.WET).id);
        assertEquals("dust", c.emitter(VfxCatalog.Event.BOUNCE, VfxCatalog.Ground.DRY).id);
        assertTrue(c.emitter(VfxCatalog.Event.BREATH, VfxCatalog.Ground.DRY).ambient);
        assertTrue(c.emitters().size() < 128, "emitter index fits a byte");
    }

    @Test
    void unknownIdsInTheCatalogueFail() {
        String emitter = "\"e\":{\"count\":2,\"speed\":[0,1],\"up\":[0,1],\"life\":[0.5,1],\"size\":[0.1,0.2],"
                + "\"gravity\":1,\"drag\":0,\"grow\":0,\"alpha\":0.5,\"rgb\":\"FFFFFF\",\"owner\":\"gameplay\"}";
        String all = "\"BOUNCE\":{\"dry\":\"e\",\"wet\":\"e\",\"frozen\":\"e\"},"
                + "\"HEADER\":{\"dry\":\"e\",\"wet\":\"e\",\"frozen\":\"e\"},"
                + "\"BREATH\":{\"dry\":\"e\",\"wet\":\"e\",\"frozen\":\"e\"},"
                + "\"WOODWORK\":{\"dry\":\"e\",\"wet\":\"e\",\"frozen\":\"e\"},"
                + "\"PUDDLE\":{\"dry\":\"e\",\"wet\":\"e\",\"frozen\":\"e\"},"
                + "\"SLIDE\":{\"dry\":\"e\",\"wet\":\"e\",\"frozen\":\"e\"},"
                + "\"CHARGE\":{\"dry\":\"e\",\"wet\":\"e\",\"frozen\":\"e\"},"
                + "\"SHOT\":{\"dry\":\"e\",\"wet\":\"e\",\"frozen\":\"e\"},"
                + "\"STEP_WET\":{\"dry\":\"e\",\"wet\":\"e\",\"frozen\":\"e\"},"
                + "\"SAVE_DIVE\":{\"dry\":\"e\",\"wet\":\"e\",\"frozen\":\"e\"}";
        VfxCatalog ok = VfxCatalog.parse("{\"schemaVersion\":1,\"emitters\":{" + emitter + "},\"events\":{" + all + "}}");
        assertEquals(1, ok.emitters().size());
        assertThrows(IllegalArgumentException.class, () -> VfxCatalog.parse("{\"schemaVersion\":1,\"emitters\":{"
                + emitter + "},\"events\":{" + all + ",\"SPLASH\":{\"dry\":\"e\",\"wet\":\"e\",\"frozen\":\"e\"}}}"));
        assertThrows(IllegalArgumentException.class, () -> VfxCatalog.parse("{\"schemaVersion\":1,\"emitters\":{"
                + emitter + "},\"events\":{" + all.replace("\"wet\":\"e\"", "\"wet\":\"nope\"") + "}}"));
        assertThrows(IllegalArgumentException.class, () -> VfxCatalog.parse("{\"schemaVersion\":1,\"emitters\":{"
                + emitter + "},\"events\":{" + all.replace("\"frozen\"", "\"icy\"") + "}}"));
        assertThrows(IllegalArgumentException.class, () -> VfxCatalog.parse("{\"schemaVersion\":1,\"emitters\":{"
                + emitter + "},\"events\":{\"BOUNCE\":{\"dry\":\"e\",\"wet\":\"e\",\"frozen\":\"e\"}}}"),
                "every event needs an entry");
    }

    @Test
    void groundAndColdComeFromThePitchAndTheDate() {
        assertEquals(VfxCatalog.Ground.WET, VfxCatalog.Ground.of(Surface.WET, 0.1));
        assertEquals(VfxCatalog.Ground.WET, VfxCatalog.Ground.of(Surface.MUDDY, 0.9));
        assertEquals(VfxCatalog.Ground.WET, VfxCatalog.Ground.of(Surface.DRY, 0.5), "a soaked firm pitch");
        assertEquals(VfxCatalog.Ground.DRY, VfxCatalog.Ground.of(Surface.DRY, 0.0));
        assertEquals(VfxCatalog.Ground.FROZEN, VfxCatalog.Ground.of(Surface.FROZEN, 0.0));
        assertEquals(1.0, VfxEventPass.coldness(DECEMBER, Surface.WET, 0.7));
        assertEquals(0.0, VfxEventPass.coldness(SEPTEMBER, Surface.DRY, 0.0));
        assertEquals(1.0, VfxEventPass.coldness(SEPTEMBER, Surface.FROZEN, 0.0), "frozen ground is cold any month");
        assertEquals(0.0, VfxEventPass.coldness(null, Surface.DRY, 0.0));
    }

    // ---- the match ------------------------------------------------------------------------------------------------

    @Test
    void aWetDecemberMatchThrowsUpMudAndBreath() {
        MatchViewer v = viewer(world(Surface.WET, 0.7), DECEMBER, 42L);
        int[] most = run(v, 240);
        ParticlePass p = particles(v);
        assertTrue(most[emitter(p, "mud")] > 0, "the landing ball throws up mud");
        assertEquals(0, most[emitter(p, "dust")], "no dust on a wet pitch");
        assertTrue(most[emitter(p, "breath")] > 0, "breath hangs in the cold air");
        assertTrue(v.world().engine().getSystem(VfxEventPass.class).cold() > 0);
    }

    @Test
    void aDrySeptemberMatchThrowsUpDustAndNoBreath() {
        MatchViewer v = viewer(world(Surface.DRY, 0.0), SEPTEMBER, 42L);
        int[] most = run(v, 240);
        ParticlePass p = particles(v);
        assertTrue(most[emitter(p, "dust")] > 0, "dust off a dry pitch");
        assertEquals(0, most[emitter(p, "mud")]);
        assertEquals(0, most[emitter(p, "breath")], "no breath on a mild day");
    }

    @Test
    void theSameSeedGivesTheSameParticlesAndAnotherSeedOthers() {
        long[] prints = new long[3];
        long[] spawned = new long[3];
        long[] seeds = { 7L, 7L, 8L };
        for (int k = 0; k < 3; k++) {
            MatchViewer v = viewer(world(Surface.WET, 0.7), DECEMBER, seeds[k]);
            run(v, 200);
            prints[k] = particles(v).fingerprint();
            spawned[k] = particles(v).spawned();
        }
        assertTrue(spawned[0] > 0);
        assertEquals(prints[0], prints[1], "same match, same seed: same particles");
        assertEquals(spawned[0], spawned[1]);
        assertNotEquals(prints[0], prints[2], "another match seed scatters them otherwise");
    }

    @Test
    void thePoolNeverGrowsAndRecyclesTheOldest() {
        MatchViewer v = viewer(world(Surface.WET, 0.7), DECEMBER, 1L);
        ParticlePass p = particles(v);
        assertEquals(ParticlePass.POOL, p.poolLength());
        v.view().quality().select(GraphicsQuality.MEDIUM);
        v.frame(1.0 / 60);
        int cap = p.cap();
        assertEquals(1000, cap);
        for (int f = 0; f < 60; f++) {
            for (int k = 0; k < VfxEvents.CAPACITY; k++) {
                v.view().vfx().push(VfxCatalog.Event.WOODWORK, 0, 0, 2.4, 1, 1, 0, k + 1000L * f,
                        v.view().viewSeconds());
            }
            v.frame(1.0 / 60);
            assertTrue(p.alive() <= cap, "alive " + p.alive() + " within the cap");
        }
        assertEquals(cap, p.alive(), "a flood fills the ring and recycles the oldest");
        assertEquals(ParticlePass.POOL, p.poolLength(), "the pool never grows");
        // more events in a frame than the queue holds: the oldest are dropped, never a bigger queue
        for (int k = 0; k < 3 * VfxEvents.CAPACITY; k++) {
            v.view().vfx().push(VfxCatalog.Event.HEADER, 0, 0, 2, 1, 0, 0, k, v.view().viewSeconds());
        }
        assertEquals(VfxEvents.CAPACITY, v.view().vfx().size());
    }

    @Test
    void theSwitchOffAndLowQualityGiveNone() {
        MatchViewer low = viewer(world(Surface.WET, 0.7), DECEMBER, 3L);
        low.view().quality().select(GraphicsQuality.LOW);
        run(low, 200);
        assertEquals(0, particles(low).spawned(), "off at low quality");
        assertEquals(0, particles(low).alive());

        MatchViewer off = viewer(world(Surface.WET, 0.7), DECEMBER, 3L);
        run(off, 120);
        assertTrue(particles(off).alive() > 0);
        off.view().quality().switches().setModule(ParticlePass.MODULE, false);
        off.frame(1.0 / 60);
        assertEquals(0, particles(off).alive(), "the switch clears them at once");
        long before = particles(off).spawned();
        run(off, 240);
        assertEquals(before, particles(off).spawned(), "and spawns none while off");
        assertEquals(0, off.view().vfx().size());
    }

    @Test
    void theWoodworkSpraysAndTheFrameShudders() {
        MatchViewer v = viewer(world(Surface.WET, 0.7), SEPTEMBER, 5L);
        v.frame(1.0 / 60);
        double now = v.view().viewSeconds();
        double goalX = v.view().pitch().halfLength();
        v.view().vfx().push(VfxCatalog.Event.WOODWORK, goalX, 0, 2.4, 1, 1, 0, 99L, now);
        v.frame(1.0 / 60);
        ParticlePass p = particles(v);
        assertTrue(p.aliveByEmitter()[emitter(p, "woodwork_spray")] > 0, "a wet bar sprays");
        boolean shook = false;
        for (double t = 0; t < VfxEvents.SHUDDER_S; t += 0.01) {
            shook |= v.view().vfx().shudder(goalX, now + t) != 0;
            assertEquals(0, v.view().vfx().shudder(-goalX, now + t), "the other goal stays still");
        }
        assertTrue(shook, "the struck frame shudders");
        assertEquals(0, v.view().vfx().shudder(goalX, now + VfxEvents.SHUDDER_S + 0.01), "and settles");
    }

    @Test
    void drawingParticlesTwiceGivesTheSameFramesAndLeavesTheSimulationAlone() {
        NoGl.install();
        try {
            MatchWorld headless = world(Surface.WET, 0.7);
            headless.runTicks(200);
            int[] draws = new int[2];
            long[] prints = new long[2];
            float[] dusk = new float[2];
            for (int k = 0; k < 2; k++) {
                MatchWorld viewed = world(Surface.WET, 0.7);
                SpriteViewerTest.Recorder recorder = new SpriteViewerTest.Recorder();
                MatchViewer v = viewer(viewed, LocalDateTime.of(1888, 12, 22, 15, 45), 11L);
                v.view().setBatch(recorder.batch);
                v.view().setCrowdMood(0.8);
                viewed.setDrawGuard(true);
                int drawn = 0;
                while (viewed.tickCount() < 200) {
                    v.frame(1.0 / 60);
                    drawn = Math.max(drawn, particles(v).drawn());
                }
                assertEquals(headless.stateHash(), viewed.stateHash(), "particles drawn: same match");
                assertEquals(recorder.begins, recorder.ends);
                assertTrue(drawn > 0, "particles reach the batch");
                draws[k] = recorder.draws;
                prints[k] = particles(v).fingerprint();
                dusk[k] = viewed.engine().getSystem(LightPass.class).alpha();
                v.dispose();
            }
            assertEquals(draws[0], draws[1], "A/A: the same draw calls");
            assertEquals(prints[0], prints[1], "A/A: the same particles");
            assertEquals(dusk[0], dusk[1], "the dusk grade still washes over them alike");
        } finally {
            NoGl.uninstall();
        }
    }
}
