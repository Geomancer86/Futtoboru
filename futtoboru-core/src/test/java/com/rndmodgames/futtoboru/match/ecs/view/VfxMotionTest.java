package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.Surface;

/** FUT-03 C-10 + C-09: slide, charge, shot, wet step and dive events; the crowd's tosses (never paper), era-gated. */
class VfxMotionTest {

    private static final LocalDateTime SEPT = LocalDateTime.of(1888, 9, 8, 15, 30);

    private static final VfxCatalog.Event[] NEW = { VfxCatalog.Event.SLIDE, VfxCatalog.Event.CHARGE,
            VfxCatalog.Event.SHOT, VfxCatalog.Event.STEP_WET, VfxCatalog.Event.SAVE_DIVE };

    private static MatchViewer viewer(Surface surface, double wetness, LocalDateTime kickOff, long seed) {
        return VfxParticlesTest.viewer(VfxParticlesTest.world(surface, wetness), kickOff, seed);
    }

    @Test
    void everyNewEventHasAnEmitterOnEveryGroundAndMudTurfAndWaterDiffer() {
        VfxCatalog c = VfxCatalog.load();
        for (VfxCatalog.Event e : NEW) {
            for (VfxCatalog.Ground g : VfxCatalog.Ground.values()) {
                assertFalse(c.emitter(e, g).ambient, e + " on " + g);
            }
        }
        assertEquals("turf_spray", c.emitter(VfxCatalog.Event.SLIDE, VfxCatalog.Ground.DRY).id);
        assertEquals("slide_mud", c.emitter(VfxCatalog.Event.SLIDE, VfxCatalog.Ground.WET).id);
        assertEquals("step_splash", c.emitter(VfxCatalog.Event.STEP_WET, VfxCatalog.Ground.WET).id);
        assertNotEquals(c.emitter(VfxCatalog.Event.SHOT, VfxCatalog.Ground.DRY).id,
                c.emitter(VfxCatalog.Event.SHOT, VfxCatalog.Ground.WET).id);
    }

    @Test
    void eachNewEventSpawnsItsEmitterForTheGroundAndTheSameSeedLooksTheSame() {
        String[][] want = { { "turf_spray", "slide_mud" }, { "thud_dust", "thud_mud" }, { "boot_dust", "boot_mud" },
                { "step_splash", "step_splash" }, { "dive_dust", "dive_splash" } };
        for (int k = 0; k < NEW.length; k++) {
            for (int g = 0; g < 2; g++) {
                String first = null;
                for (int pass = 0; pass < 2; pass++) {
                    MatchViewer v = viewer(g == 0 ? Surface.DRY : Surface.WET, g == 0 ? 0 : 0.7, SEPT, 3L);
                    v.frame(1.0 / 60);
                    v.view().vfx().push(NEW[k], 5, 3, 0.1, 1, 1, 0, 777L + k, v.view().viewSeconds());
                    v.frame(1.0 / 60);
                    ParticlePass p = v.world().engine().getSystem(ParticlePass.class);
                    int idx = -1;
                    for (VfxCatalog.Emitter e : p.catalog().emitters()) {
                        if (e.id.equals(want[k][g])) {
                            idx = e.index;
                        }
                    }
                    assertTrue(idx >= 0);
                    assertTrue(p.aliveByEmitter()[idx] > 0, NEW[k] + " throws " + want[k][g]);
                    String snap = p.alive() + ":" + p.aliveByEmitter()[idx];
                    if (first == null) {
                        first = snap;
                    } else {
                        assertEquals(first, snap, "same seed, same burst");
                    }
                }
            }
        }
    }

    @Test
    void theBrakeDetectorReadsAHardStopOnly() {
        assertEquals(0, MarksPass.brakeDrop(0.5, 0, 0, 0), "too slow to read");
        assertEquals(0, MarksPass.brakeDrop(6, 0, 5.5, 0), "a gentle ease is no brake");
        assertEquals(5, MarksPass.brakeDrop(6, 0, 1, 0), 1e-9);
        assertTrue(5 >= VfxEventPass.SLIDE_DROP);
    }

    @Test
    void aMatchRunsTheWholeFeedWithoutTouchingTheSimulation() {
        MatchViewer v = viewer(Surface.WET, 0.8, LocalDateTime.of(1888, 12, 22, 15, 0), 9L);
        while (v.world().tickCount() < 240) {
            v.frame(1.0 / 60);
        }
        assertTrue(v.view().vfx().pushed() > 0);
        long ticks = v.world().tickCount();
        long viewed = v.world().stateHash();
        MatchWorld plain = VfxParticlesTest.world(Surface.WET, 0.8);
        plain.runTicks((int) ticks);
        assertEquals(plain.stateHash(), viewed, "a world nobody watches ends in the same state");
    }

    // ---- C-09 tosses ------------------------------------------------------------------------------------------------

    private static CrowdMoments.State state(double hats, double sticks, double hk, boolean big) {
        CrowdMoments.State s = new CrowdMoments.State();
        s.hatShare = hats;
        s.stickShare = sticks;
        s.handkerchiefShare = hk;
        s.bigGoal = big;
        return s;
    }

    @Test
    void sticksAndUmbrellasFlyOnlyOnBigGoalsHandkerchiefsOnlyInTheStands() {
        CrowdMoments.State plain = state(1, 1, 1, false);
        CrowdMoments.State big = state(1, 1, 1, true);
        assertEquals(CrowdMoments.TOSS_HAT, CrowdMoments.tossKind(plain, CrowdMoments.FAR, 0.05, 0));
        assertEquals(CrowdMoments.TOSS_STICK, CrowdMoments.tossKind(big, CrowdMoments.FAR, 0.05, 0));
        assertEquals(CrowdMoments.TOSS_UMBRELLA, CrowdMoments.tossKind(big, CrowdMoments.FAR, 0.15, 0));
        assertEquals(CrowdMoments.TOSS_HANDKERCHIEF, CrowdMoments.tossKind(plain, CrowdMoments.FAR, 0.45, 0));
        assertEquals(CrowdMoments.TOSS_HAT, CrowdMoments.tossKind(plain, CrowdMoments.END, 0.45, 0),
                "not on the open end");
        assertEquals(CrowdMoments.TOSS_HAT, CrowdMoments.tossKind(plain, CrowdMoments.NEAR, 0.9, 0));
    }

    @Test
    void aKindTheEraDoesNotAllowIsNotThrown() {
        CrowdMoments.State hatsOnly = state(1, 0, 0, true);
        assertEquals(CrowdMoments.TOSS_HAT, CrowdMoments.tossKind(hatsOnly, CrowdMoments.FAR, 0.05, 0.5),
                "a stick falls back to a hat");
        assertEquals(CrowdMoments.TOSS_HAT, CrowdMoments.tossKind(hatsOnly, CrowdMoments.FAR, 0.45, 0.5));
        CrowdMoments.State none = state(0, 0, 0, true);
        for (double pick = 0; pick < 1; pick += 0.05) {
            assertEquals(CrowdMoments.TOSS_NONE, CrowdMoments.tossKind(none, CrowdMoments.NEAR, pick, 0.5));
        }
        CrowdMoments.State half = state(0.5, 0, 0, false);
        assertEquals(CrowdMoments.TOSS_HAT, CrowdMoments.tossKind(half, CrowdMoments.NEAR, 0.9, 0.4));
        assertEquals(CrowdMoments.TOSS_NONE, CrowdMoments.tossKind(half, CrowdMoments.NEAR, 0.9, 0.6));
    }

    @Test
    void aBigGoalIsACupClimaxOrALateLevellerOrGoAhead() {
        CrowdMoments.State s = state(1, 1, 1, false);
        s.goalForHome = true;
        s.period = 1;
        s.progress = 0.2;
        s.homeGoals = 1;
        assertFalse(CrowdPass.bigGoal(s));
        s.period = 2;
        s.progress = 0.9;
        assertTrue(CrowdPass.bigGoal(s), "late go-ahead");
        s.homeGoals = 4;
        assertFalse(CrowdPass.bigGoal(s), "a late fourth is no drama");
        s.cupClimax = true;
        assertTrue(CrowdPass.bigGoal(s));
    }

    @Test
    void aThrowerThrowsAThingOfTheDayAndNeverPaper() throws IOException {
        CrowdMoments.State s = state(1, 1, 1, true);
        s.seed = 12L;
        s.toss = true;
        s.halfLength = 52.5;
        s.halfWidth = 34;
        s.goalAge = 0.9;
        s.goalForHome = true;
        boolean[] seen = new boolean[5];
        CrowdMoments.Pose pose = new CrowdMoments.Pose();
        for (int i = 0; i < 4000; i++) {
            CrowdMoments.pose(s, CrowdMoments.FAR, i, -20 + i * 0.01, 38, 1, pose);
            if (!Double.isNaN(pose.tossZ)) {
                assertTrue(pose.tossKind >= CrowdMoments.TOSS_HAT && pose.tossKind <= CrowdMoments.TOSS_HANDKERCHIEF);
                seen[pose.tossKind] = true;
            }
        }
        assertTrue(seen[CrowdMoments.TOSS_HAT] && seen[CrowdMoments.TOSS_STICK] && seen[CrowdMoments.TOSS_UMBRELLA]
                && seen[CrowdMoments.TOSS_HANDKERCHIEF], "all four kinds on a big goal");
        Path root = Path.of("src/main/java/com/rndmodgames/futtoboru/match/ecs/view");
        for (String f : new String[] { "CrowdPass.java", "CrowdMoments.java" }) {
            String src = Files.readString(root.resolve(f)).toLowerCase();
            assertFalse(src.contains("paper"), f + " must not toss paper (anachronistic)");
        }
    }
}
