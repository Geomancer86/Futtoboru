package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchSystems;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallSystem;
import com.rndmodgames.futtoboru.match.ecs.body.ContactRecord;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * SND-04a: the cue tap. Scripted facts give the right cue with the right strength, pan, flags and seed; a real ball on
 * the post gives a woodwork cue on the tick of the strike; a ball rolling untouched is silent; speed thins the cues;
 * and the same seeded match has the same state hash with the pass on, off, or no viewer at all.
 */
@Tag("slow") // D111: 2.7 s, over the 2 s of a per-merge test
class SoundCuePassTests {

    private static SoundCuePass pass(ViewFrame f) {
        return new SoundCuePass(f);
    }

    private static ViewFrame frame() {
        return new ViewFrame(GraphicsQuality.load());
    }

    private static ActionRecord kicked(ActionIntent intent, double footSpeed, double x) {
        ActionRecord r = new ActionRecord();
        r.outcome = ActionRecord.KICKED;
        r.intent = intent;
        r.footSpeed = footSpeed;
        r.beforeX = x;
        return r;
    }

    private static ActionRecord record(int outcome, double incoming, boolean handled) {
        ActionRecord r = new ActionRecord();
        r.outcome = outcome;
        r.incomingSpeed = incoming;
        r.handled = handled;
        return r;
    }

    // ---- scripted facts -------------------------------------------------------------------------------------------

    @Test
    void aThirtyMetreShotIsOneShotCueAtNearlyFullStrength() {
        ViewFrame f = frame();
        SoundCuePass p = pass(f);
        p.beginTick(42);
        p.action(kicked(ActionIntent.SHOT, 30, 0));
        SoundCues cues = f.soundCues();
        assertEquals(1, cues.size());
        assertEquals(SoundCue.SHOT, cues.cue(0));
        assertEquals("shot", cues.cue(0).id());
        assertEquals(1.0, cues.strength(0), 0.1);
        assertEquals(42, cues.tick(0));
    }

    @Test
    void kicksArePassesShotsOrPlainKicksByIntent() {
        ViewFrame f = frame();
        SoundCuePass p = pass(f);
        p.beginTick(1);
        p.action(kicked(ActionIntent.PASS, 15, 0));
        p.action(kicked(ActionIntent.CROSS, 20, 0));
        p.action(kicked(ActionIntent.CLEAR, 24, 0));
        p.action(kicked(ActionIntent.NONE, 60, 0));
        SoundCues c = f.soundCues();
        assertEquals(4, c.size());
        assertEquals(SoundCue.PASS, c.cue(0));
        assertEquals(15 / SoundCuePass.PASS_FULL, c.strength(0), 1e-6);
        assertEquals(SoundCue.PASS, c.cue(1));
        assertEquals(SoundCue.KICK, c.cue(2));
        assertEquals(24 / SoundCuePass.KICK_FULL, c.strength(2), 1e-6);
        assertEquals(1.0, c.strength(3), 1e-9, "strength is clamped to 1");
    }

    @Test
    void headersTouchesBlocksAndKeepersEachHaveTheirCue() {
        ViewFrame f = frame();
        SoundCuePass p = pass(f);
        p.beginTick(5);
        ActionRecord header = record(ActionRecord.HEADED, 10, false);
        header.afterVx = 15;
        p.action(header);
        p.action(record(ActionRecord.TOUCHED, 5, false));
        p.action(record(ActionRecord.BLOCKED, 12.5, false));
        p.action(record(ActionRecord.TACKLED, 4, false));
        p.action(record(ActionRecord.CAUGHT, 20, true));
        p.action(record(ActionRecord.PARRIED, 25, true));
        p.action(record(ActionRecord.PUNCHED, 10, true));
        p.action(record(ActionRecord.CAUGHT, 20, false)); // not handled: no keeper sound
        p.action(record(ActionRecord.THROWN, 5, true)); // no cue
        SoundCues c = f.soundCues();
        assertEquals(7, c.size());
        assertEquals(SoundCue.HEADER, c.cue(0));
        assertEquals(15 / SoundCuePass.HEADER_FULL, c.strength(0), 1e-6, "the faster of in and out");
        assertEquals(SoundCue.TOUCH, c.cue(1));
        assertEquals(SoundCue.BLOCK, c.cue(2));
        assertEquals(0.5, c.strength(2), 1e-6);
        assertEquals(SoundCue.BLOCK, c.cue(3));
        assertEquals(SoundCue.KEEPER_CATCH, c.cue(4));
        assertEquals(SoundCue.KEEPER_PARRY, c.cue(5));
        assertEquals(1.0, c.strength(5), 1e-6);
        assertEquals(SoundCue.KEEPER_PUNCH, c.cue(6));
    }

    @Test
    void chargesFallsBouncesAndWoodwork() {
        ViewFrame f = frame();
        f.setSurface(Surface.WET);
        f.setWetness(0.8);
        SoundCuePass p = pass(f);
        p.beginTick(9);
        ContactRecord charge = new ContactRecord();
        charge.aCharged = true;
        charge.closingSpeed = 4;
        charge.bFall = ContactRecord.DOWN;
        p.contact(charge);
        p.contact(new ContactRecord()); // a brush: silent
        p.ballLanded(0, 0, 2.9); // too soft
        p.ballLanded(0, 0, 10);
        p.woodwork(50, 3.6, 12.5);
        SoundCues c = f.soundCues();
        assertEquals(4, c.size());
        assertEquals(SoundCue.CHARGE, c.cue(0));
        assertEquals(0.8, c.strength(0), 1e-6);
        assertEquals(SoundCue.FALL, c.cue(1));
        assertEquals(SoundCue.BOUNCE, c.cue(2));
        assertEquals(0.5, c.strength(2), 1e-6);
        assertTrue(c.wet(2), "a bounce on wet ground is the dull one");
        assertEquals(SoundCue.WOODWORK, c.cue(3));
        assertEquals(1.0, c.strength(3), 1e-6);
        assertFalse(c.wet(3));
    }

    @Test
    void panFollowsXAgainstTheCameraAndFarCuesAreFlagged() {
        ViewFrame f = frame();
        f.viewCamera().resize(1280, 720);
        SoundCuePass p = pass(f);
        p.beginTick(1);
        p.ballLanded(0, 0, 10);
        p.ballLanded(70, 0, 10);
        p.ballLanded(-70, 0, 10);
        p.ballLanded(4, 0, 10);
        SoundCues c = f.soundCues();
        assertEquals(0, c.pan(0), 1e-6);
        assertFalse(c.far(0));
        assertEquals(SoundCuePass.PAN_LIMIT, c.pan(1), 1e-6, "never hard right");
        assertTrue(c.far(1));
        assertEquals(-SoundCuePass.PAN_LIMIT, c.pan(2), 1e-6);
        assertTrue(c.pan(3) > 0 && c.pan(3) < SoundCuePass.PAN_LIMIT, "a little right: " + c.pan(3));
    }

    @Test
    void variantSeedsComeFromTheViewSeedTickAndOrderOnly() {
        long a = SoundCuePass.seedOf(7, 100, SoundCue.KICK, 0);
        assertEquals(a, SoundCuePass.seedOf(7, 100, SoundCue.KICK, 0));
        assertNotEquals(a, SoundCuePass.seedOf(8, 100, SoundCue.KICK, 0));
        assertNotEquals(a, SoundCuePass.seedOf(7, 101, SoundCue.KICK, 0));
        assertNotEquals(a, SoundCuePass.seedOf(7, 100, SoundCue.PASS, 0));
        assertNotEquals(a, SoundCuePass.seedOf(7, 100, SoundCue.KICK, 1));

        ViewFrame f = frame();
        f.setVfxSeed(7);
        SoundCuePass p = pass(f);
        p.beginTick(100);
        p.action(kicked(ActionIntent.NONE, 10, 0));
        assertEquals(a, f.soundCues().seed(0));
        int v = f.soundCues().variant(0, 3);
        assertTrue(v >= 0 && v < 3);
        assertEquals(0, f.soundCues().variant(0, 1));
    }

    @Test
    void speedThinsTheCuesButKeepsShotsAndWoodwork() {
        ViewFrame f = frame();
        SoundCuePass p = pass(f);
        for (double speed : new double[] { 1, 2, 4 }) {
            f.soundCues().clear();
            f.setMatchSpeed(speed);
            p.beginTick(3);
            p.action(record(ActionRecord.TOUCHED, 10, false));
            p.ballLanded(0, 0, 10);
            p.action(kicked(ActionIntent.PASS, 15, 0));
            p.action(kicked(ActionIntent.SHOT, 30, 0));
            p.woodwork(50, 3.6, 20);
            SoundCues c = f.soundCues();
            int expected = speed < 2 ? 5 : (speed < 4 ? 3 : 2);
            assertEquals(expected, c.size(), "at " + speed + "x");
            assertEquals(1, c.count(SoundCue.SHOT));
            assertEquals(1, c.count(SoundCue.WOODWORK));
            // the variant of a kept cue does not move when others are thinned
            assertEquals(SoundCuePass.seedOf(f.vfxSeed(), 3, SoundCue.SHOT, 3), c.seed(c.size() - 2));
        }
    }

    @Test
    void theRingNeverGrowsAndDropsTheOldest() {
        ViewFrame f = frame();
        SoundCuePass p = pass(f);
        p.beginTick(1);
        for (int k = 0; k < 3 * SoundCues.CAPACITY; k++) {
            p.action(kicked(ActionIntent.NONE, k, 0));
        }
        assertEquals(SoundCues.CAPACITY, f.soundCues().size());
        assertEquals(3L * SoundCues.CAPACITY, f.soundCues().pushed());
        assertEquals(Math.min(1, (2.0 * SoundCues.CAPACITY) / SoundCuePass.KICK_FULL), f.soundCues().strength(0), 1e-6);
    }

    // ---- a real ball ------------------------------------------------------------------------------------------------

    private static MatchWorld ballOnly(double x, double y, double vx) {
        PhysicsParams p = new PhysicsParams();
        MatchWorld w = new MatchWorld(p, new UniformPitch(Surface.DRY, 0), RandomSource.seeded(3).fork("match:sound"));
        MatchSystems.installSimulation(w);
        BallComponent b = BallComponent.atRest(x, y, p.ballDryMassKg);
        b.vx = vx;
        b.state = BallComponent.ROLLING;
        w.spawn(SpawnRole.BALL).add(b);
        return w;
    }

    private static MatchViewer viewer(MatchWorld w) {
        ViewFrame frame = new ViewFrame(GraphicsQuality.load());
        MatchViewer v = new MatchViewer(w, frame, new ViewerClock(w.tickSeconds(), 16, 60, 1.0, () -> 0L));
        v.view().viewCamera().resize(1280, 720);
        return v;
    }

    @Test
    void aBallOnThePostGivesWoodworkOnTheTickOfTheStrike() {
        PitchGeometry g = new PitchGeometry(PitchParams.defaults1888());
        // the headless twin finds the tick of the strike
        MatchWorld twin = ballOnly(g.halfLength() - 10, g.postCentreY(), 20);
        BallSystem balls = twin.engine().getSystem(BallSystem.class);
        long strike = -1;
        for (int t = 0; t < 60 && strike < 0; t++) {
            twin.runTicks(1);
            if (balls.frameContactThisTick()) {
                strike = twin.tickCount();
            }
        }
        assertTrue(strike > 0, "the ball reached the post");

        MatchWorld w = ballOnly(g.halfLength() - 10, g.postCentreY(), 20);
        MatchViewer v = viewer(w);
        SoundCues cues = v.view().soundCues();
        while (w.tickCount() < strike + 5) {
            v.frame(1.0 / 60);
        }
        assertEquals(1, cues.count(SoundCue.WOODWORK), "one strike, one knock");
        for (int i = 0; i < cues.size(); i++) {
            if (cues.cue(i) == SoundCue.WOODWORK) {
                assertEquals(strike, cues.tick(i), "on the tick of the strike");
                assertTrue(cues.strength(i) > 0.9, "a 20 m/s strike is loud: " + cues.strength(i));
            }
        }
        v.dispose();
    }

    @Test
    void aBallRollingUntouchedIsSilent() {
        MatchWorld w = ballOnly(-10, 5, 6);
        MatchViewer v = viewer(w);
        while (w.tickCount() < 120) {
            v.frame(1.0 / 60);
        }
        assertEquals(0, v.view().soundCues().pushed(), "no cue while the ball rolls untouched");
        v.dispose();
    }

    @Test
    void fastForwardStillHearsEveryTick() {
        PitchGeometry g = new PitchGeometry(PitchParams.defaults1888());
        MatchWorld w = ballOnly(g.halfLength() - 10, g.postCentreY(), 20);
        ViewFrame frame = new ViewFrame(GraphicsQuality.load());
        MatchViewer v = new MatchViewer(w, frame, new ViewerClock(w.tickSeconds(), 64, 128, 1.0, () -> 0L));
        v.setSpeed(8);
        while (w.tickCount() < 60) {
            v.frame(1.0 / 60);
        }
        assertEquals(1, frame.soundCues().count(SoundCue.WOODWORK), "the strike is caught even when many ticks run a frame");
        v.dispose();
    }

    // ---- output only --------------------------------------------------------------------------------------------------

    @Test
    void theSameMatchHasTheSameStateHashWithThePassOnOffOrNoViewer() {
        NoGl.install();
        try {
            MatchWorld headless = VfxParticlesTest.world(Surface.WET, 0.7);
            headless.runTicks(240);
            long[] hashes = new long[2];
            long heard = 0;
            for (int k = 0; k < 2; k++) {
                MatchWorld viewed = VfxParticlesTest.world(Surface.WET, 0.7);
                MatchViewer v = VfxParticlesTest.viewer(viewed, LocalDateTime.of(1888, 12, 22, 15, 0), 11L);
                SpriteViewerTest.Recorder recorder = new SpriteViewerTest.Recorder();
                v.view().setBatch(recorder.batch);
                SoundCuePass sounds = viewed.engine().getSystem(SoundCuePass.class);
                assertNotNull(sounds, "the viewer installs the cue tap");
                if (k == 1) {
                    viewed.engine().removeSystem(sounds);
                }
                viewed.setDrawGuard(true);
                while (viewed.tickCount() < 240) {
                    v.frame(1.0 / 60);
                }
                hashes[k] = viewed.stateHash();
                if (k == 0) {
                    heard = v.view().soundCues().pushed();
                } else {
                    assertEquals(0, v.view().soundCues().pushed(), "pass off: no cues");
                }
                v.dispose();
            }
            assertTrue(heard > 0, "the pass heard the match");
            assertEquals(headless.stateHash(), hashes[0], "pass on: same match");
            assertEquals(hashes[0], hashes[1], "pass on and off: same match");
        } finally {
            NoGl.uninstall();
        }
    }
}
