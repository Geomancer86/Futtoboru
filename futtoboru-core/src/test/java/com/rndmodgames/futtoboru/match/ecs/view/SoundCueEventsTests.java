package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * SND-04b: the whistle and the crowd triggers of the cue tap, read from the event log. A goal gives the goal whistle
 * 0.6 s later; full time is one touchline whistle in 1888 and three blasts in 1965; before 1891 only appeals given and
 * the ends of the halves are whistled; a foul and its free kick are one whistle; a replay of tick N re-emits the ring's
 * cues of N only; live capture waits while a replay plays; and a real match has the same state hash with the pass on
 * or off.
 */
class SoundCueEventsTests {

    private static ViewFrame frame() {
        ViewFrame f = new ViewFrame(GraphicsQuality.load());
        f.viewCamera().resize(1280, 720);
        return f;
    }

    private static SoundCuePass pass(ViewFrame f, boolean refereeOnField) {
        SoundCuePass p = new SoundCuePass(f);
        p.setRefereeOnField(refereeOnField);
        return p;
    }

    private static MatchEvent event(long tick, MatchEventType type, Team side, double x, int data) {
        return new MatchEvent(tick, 1, type, side, -1, -1, x, 0, data);
    }

    private static int given(boolean given) {
        return MatchEvent.appeal(1, 0, false, -1, given, 1);
    }

    private static int indexOf(SoundCues c, SoundCue cue) {
        for (int i = 0; i < c.size(); i++) {
            if (c.cue(i) == cue) {
                return i;
            }
        }
        return -1;
    }

    // ---- whistles -----------------------------------------------------------------------------------------------------

    @Test
    void aGoalGivesTheGoalWhistleSixTenthsOfASecondLater() {
        ViewFrame f = frame();
        SoundCuePass p = pass(f, true);
        p.beginTick(300);
        p.event(event(300, MatchEventType.GOAL, Team.HOME, 50, 0));
        SoundCues c = f.soundCues();
        int w = indexOf(c, SoundCue.WHISTLE_GOAL);
        assertTrue(w >= 0, "the goal whistle");
        assertEquals("whistle_goal", c.cue(w).id());
        assertEquals(300, c.tick(w));
        assertEquals(SoundCuePass.GOAL_WHISTLE_DELAY_S, c.delay(w), 1e-6);
        assertEquals(0.6, c.delay(w), 1e-6);
        assertEquals(SoundCue.Bus.WHISTLE, c.cue(w).bus());
        int roar = indexOf(c, SoundCue.CROWD_GOAL_HOME);
        assertTrue(roar >= 0, "the home crowd's trigger");
        assertTrue(c.home(roar));
        assertEquals(0, c.delay(roar), 1e-9);
        assertEquals(SoundCue.Bus.CROWD, c.cue(roar).bus());
    }

    @Test
    void fullTimeIsThreeBlastsIn1965AndOneTouchlineWhistleIn1888() {
        ViewFrame modern = frame();
        SoundCuePass p65 = pass(modern, true);
        p65.beginTick(5400);
        p65.event(event(5400, MatchEventType.FULL_TIME, null, 10, 0));
        SoundCues c = modern.soundCues();
        assertEquals(SoundCuePass.FULL_TIME_BLASTS, c.count(SoundCue.WHISTLE_FULL));
        assertEquals(3, c.size());
        for (int b = 0; b < 3; b++) {
            assertEquals(5400, c.tick(b));
            assertEquals(b * SoundCuePass.FULL_TIME_BLAST_GAP_S, c.delay(b), 1e-6, "blast " + b);
            assertFalse(c.touchline(b));
        }

        ViewFrame old = frame();
        SoundCuePass p88 = pass(old, false);
        p88.beginTick(5400);
        p88.event(event(5400, MatchEventType.FULL_TIME, null, 40, 0));
        SoundCues o = old.soundCues();
        assertEquals(1, o.size(), "one whistle before 1891");
        assertEquals(SoundCue.WHISTLE_FULL, o.cue(0));
        assertTrue(o.touchline(0), "blown from the touchline");
        assertEquals(0, o.x(0), 1e-6, "at halfway, not where the ball was");
        assertTrue(o.y(0) < -old.pitch().width() / 2, "off the pitch: " + o.y(0));
    }

    @Test
    void before1891OnlyAppealsGivenAndTheEndsOfTheHalvesAreWhistled() {
        ViewFrame f = frame();
        SoundCuePass p = pass(f, false);
        p.beginTick(10);
        p.event(event(10, MatchEventType.KICK_OFF, Team.HOME, 0, 1));
        p.event(event(100, MatchEventType.FREE_KICK, Team.HOME, 0, 0));
        p.event(event(200, MatchEventType.CORNER, Team.HOME, 0, 0));
        p.event(event(300, MatchEventType.GOAL, Team.AWAY, 0, 0));
        assertEquals(0, f.soundCues().count(SoundCue.WHISTLE_SHORT) + f.soundCues().count(SoundCue.WHISTLE_GOAL),
                "no whistle for kick-offs, restarts or goals with the referee off the pitch");
        p.event(event(400, MatchEventType.OFFSIDE_APPEAL, Team.HOME, 0, given(false)));
        assertEquals(0, f.soundCues().count(SoundCue.WHISTLE_SHORT), "an appeal refused is silent");
        p.event(event(500, MatchEventType.FOUL, Team.HOME, 0, given(true)));
        p.event(event(2700, MatchEventType.HALF_TIME, null, 0, 0));
        SoundCues c = f.soundCues();
        assertEquals(1, c.count(SoundCue.WHISTLE_SHORT), "the foul given");
        assertEquals(1, c.count(SoundCue.WHISTLE_HALF));
        for (int i = 0; i < c.size(); i++) {
            if (c.cue(i).bus() == SoundCue.Bus.WHISTLE) {
                assertTrue(c.touchline(i), c.cue(i) + " from the touchline");
            }
        }
    }

    @Test
    void aPenaltyAwardIsWhistledOnItsTickOnItsOwnAndOnceWithItsFoul() {
        ViewFrame f = frame();
        SoundCuePass p = pass(f, true);
        p.beginTick(400);
        p.event(event(400, MatchEventType.PENALTY_AWARDED, Team.AWAY, -45, 5)); // PEN-WHISTLE: no FOUL event needed
        SoundCues c = f.soundCues();
        assertEquals(1, c.count(SoundCue.WHISTLE_SHORT), "the award alone is whistled");
        assertEquals(400, c.tick(indexOf(c, SoundCue.WHISTLE_SHORT)));
        assertFalse(c.touchline(indexOf(c, SoundCue.WHISTLE_SHORT)));
        p.event(event(2000, MatchEventType.FOUL, Team.HOME, -45, given(true)));
        p.event(event(2000, MatchEventType.PENALTY_AWARDED, Team.AWAY, -45, 5));
        assertEquals(2, c.count(SoundCue.WHISTLE_SHORT), "a foul and its award: one whistle");
    }

    @Test
    void from1891KickOffsRestartsAndAppealsAreWhistledButAFoulAndItsFreeKickOnce() {
        ViewFrame f = frame();
        SoundCuePass p = pass(f, true);
        p.beginTick(0);
        p.event(event(0, MatchEventType.KICK_OFF, Team.HOME, 0, 1));
        p.event(event(300, MatchEventType.FOUL, Team.HOME, 20, given(true)));
        p.event(event(301, MatchEventType.FREE_KICK, Team.AWAY, 20, 0)); // its free kick: no second whistle
        p.event(event(900, MatchEventType.CORNER, Team.AWAY, 50, 0));
        p.event(event(1500, MatchEventType.SUBSTITUTION, Team.AWAY, 0, 0));
        p.event(event(2700, MatchEventType.HALF_TIME, null, 0, 0));
        SoundCues c = f.soundCues();
        assertEquals(4, c.count(SoundCue.WHISTLE_SHORT));
        assertEquals(1, c.count(SoundCue.WHISTLE_HALF));
        for (int i = 0; i < c.size(); i++) {
            assertFalse(c.touchline(i));
        }
    }

    // ---- crowd triggers -----------------------------------------------------------------------------------------------

    @Test
    void crowdTriggersForGoalsNearMissesFoulsAgainstHomeAndSaves() {
        ViewFrame f = frame();
        SoundCuePass p = pass(f, true);
        p.beginTick(1);
        p.event(event(1, MatchEventType.GOAL, Team.AWAY, -50, 0));
        p.event(event(2, MatchEventType.NEAR_MISS, Team.HOME, 50, 0));
        p.event(event(3, MatchEventType.WOODWORK, Team.AWAY, -50, 0));
        p.event(event(4, MatchEventType.FOUL, Team.AWAY, 0, given(false))); // an away man fouls: boo
        p.event(event(5, MatchEventType.FOUL, Team.HOME, 0, given(false))); // a home man fouls: no boo
        p.event(event(6, MatchEventType.CHARGE, Team.AWAY, 0, MatchEvent.CHARGE_FORBIDDEN));
        p.event(event(7, MatchEventType.CHARGE, Team.AWAY, 0, MatchEvent.CHARGE_FAIR));
        p.event(event(8, MatchEventType.SAVE, Team.HOME, 50, MatchEvent.BIG_SAVE));
        p.event(event(9, MatchEventType.SAVE, Team.AWAY, -50, 0));
        SoundCues c = f.soundCues();
        assertEquals(1, c.count(SoundCue.CROWD_GOAL_AWAY));
        assertFalse(c.home(indexOf(c, SoundCue.CROWD_GOAL_AWAY)));
        assertEquals(0, c.count(SoundCue.CROWD_GOAL_HOME));
        assertEquals(2, c.count(SoundCue.CROWD_NEAR_MISS));
        assertTrue(c.home(indexOf(c, SoundCue.CROWD_NEAR_MISS)), "home attacked");
        assertEquals(2, c.count(SoundCue.CROWD_FOUL_HOME), "the away foul and the forbidden charge");
        assertEquals(2, c.count(SoundCue.CROWD_SAVE));
        int big = indexOf(c, SoundCue.CROWD_SAVE);
        assertEquals(1.0, c.strength(big), 1e-6);
        assertTrue(c.home(big));
        assertEquals(SoundCuePass.SAVE_STRENGTH, c.strength(big + 1), 1e-6);
        assertFalse(c.home(big + 1));
        for (int i = 0; i < c.size(); i++) {
            assertTrue(c.cue(i).heardAt(4), "crowd and whistles are never thinned");
        }
    }

    @Test
    void anInjuryIsACrowdTriggerAndCarriedOffIsFullStrength() {
        ViewFrame f = frame();
        SoundCuePass p = pass(f, true);
        p.beginTick(10);
        p.event(event(10, MatchEventType.INJURY, Team.HOME, 0, MatchEvent.KNOCK));
        p.event(event(11, MatchEventType.INJURY, Team.AWAY, 0, MatchEvent.CARRIED_OFF));
        SoundCues c = f.soundCues();
        assertEquals(2, c.count(SoundCue.CROWD_INJURY));
        int knock = indexOf(c, SoundCue.CROWD_INJURY);
        assertTrue(c.home(knock));
        assertEquals(SoundCuePass.INJURY_STRENGTH, c.strength(knock), 1e-6);
        assertFalse(c.home(knock + 1));
        assertEquals(1.0, c.strength(knock + 1), 1e-6);
        assertEquals(SoundCue.Bus.CROWD, c.cue(knock).bus());
    }

    // ---- replay -----------------------------------------------------------------------------------------------------

    @Test
    void aReplayOfTickNReEmitsTheRingCuesOfTickNOnly() {
        ViewFrame f = frame();
        SoundCuePass p = pass(f, true);
        SoundCueRing ring = new SoundCueRing();
        p.setRing(ring);
        for (long t = 99; t <= 101; t++) {
            p.beginTick(t);
            p.woodwork(50, 3.6, 10);
            p.event(event(t, MatchEventType.GOAL, Team.HOME, 50, 0));
        }
        assertEquals(9, ring.size(), "every live cue is kept");
        long seedAt100 = f.soundCues().seed(3);
        f.soundCues().clear();

        assertEquals(3, p.replay(99, 100));
        SoundCues c = f.soundCues();
        assertEquals(3, c.size());
        for (int i = 0; i < c.size(); i++) {
            assertEquals(100, c.tick(i), "tick N only");
            assertTrue(c.replayed(i));
        }
        assertEquals(seedAt100, c.seed(0), "the same variant as live");
        assertEquals(SoundCue.WHISTLE_GOAL, c.cue(1));
        assertEquals(SoundCuePass.GOAL_WHISTLE_DELAY_S, c.delay(1), 1e-6, "the delay is kept");
        assertEquals(0, p.replay(100, 100), "nothing new on the same tick");
        assertEquals(9, ring.size(), "a replay keeps nothing new");
    }

    private static EcsMatchInput input() {
        return new EcsMatchInput("snd04b", new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, 1,
                new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE), TeamStyle.DRIBBLING),
                new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE), TeamStyle.DRIBBLING));
    }

    private static EcsMatchEngine.Live live() {
        return new EcsMatchEngine(new PhysicsParams()).start(input(), RandomSource.seeded(1888L).fork("match:snd04b"));
    }

    private static MatchViewer viewer(EcsMatchEngine.Live live) {
        ViewFrame frame = frame();
        MatchViewer v = new MatchViewer(live.world(), frame,
                new ViewerClock(live.world().tickSeconds(), 16, 60, 1.0, () -> 0L), live::tick);
        v.setEventLog(live.events());
        SpriteViewerTest.Recorder recorder = new SpriteViewerTest.Recorder();
        frame.setBatch(recorder.batch);
        return v;
    }

    @Test
    void liveCaptureWaitsWhileAReplayPlays() {
        NoGl.install();
        try {
            EcsMatchEngine.Live live = live();
            MatchViewer v = viewer(live);
            v.runAhead(300, live::finished);
            SoundCues cues = v.view().soundCues();
            assertTrue(v.soundRing().size() > 0, "the ring kept the live cues");
            ReplayBuffer clip = new ReplayBuffer(ReplayBuffer.DEFAULT_TICKS);
            clip.copyFrom(v.recorder());
            v.startReplay(clip);
            cues.clear();
            long tick = live.world().tickCount();
            int ringBefore = v.soundRing().size();
            for (int k = 0; k < 120; k++) {
                v.frame(1.0 / 60);
            }
            assertEquals(tick, live.world().tickCount(), "no ticks while replaying");
            assertTrue(cues.size() > 0, "the replay plays its cues");
            for (int i = 0; i < cues.size(); i++) {
                assertTrue(cues.replayed(i), "only replayed cues while replaying");
                assertTrue(cues.tick(i) <= tick);
            }
            assertEquals(ringBefore, v.soundRing().size(), "nothing live kept while replaying");
            v.stopReplay();
            cues.clear();
            v.runAhead(300, live::finished);
            for (int i = 0; i < cues.size(); i++) {
                assertFalse(cues.replayed(i), "live again after the replay");
            }
            v.dispose();
        } finally {
            NoGl.uninstall();
        }
    }

    // ---- output only ------------------------------------------------------------------------------------------------

    @Test
    void aWholeMatchHasTheSameStateHashAndEventsWithThePassOnOrOff() {
        NoGl.install();
        try {
            EcsMatchEngine.Live headless = live();
            while (!headless.finished()) {
                headless.tick();
            }
            long[] hashes = new long[2];
            for (int k = 0; k < 2; k++) {
                EcsMatchEngine.Live viewed = live();
                MatchViewer v = viewer(viewed);
                SoundCuePass sounds = viewed.world().engine().getSystem(SoundCuePass.class);
                assertFalse(sounds.refereeOnField(), "1888 rules: the referee off the pitch");
                if (k == 1) {
                    viewed.world().engine().removeSystem(sounds);
                }
                while (!viewed.finished()) {
                    v.runAhead(600, viewed::finished);
                }
                hashes[k] = viewed.world().stateHash();
                assertEquals(headless.events(), viewed.events(), "the same events, pass " + (k == 0 ? "on" : "off"));
                SoundCues c = v.view().soundCues();
                if (k == 0) {
                    assertEquals(1, c.count(SoundCue.WHISTLE_FULL), "one full-time whistle in 1888");
                    assertTrue(c.touchline(indexOf(c, SoundCue.WHISTLE_FULL)));
                } else {
                    assertEquals(0, c.pushed(), "pass off: no cues");
                }
                v.dispose();
            }
            assertEquals(headless.world().stateHash(), hashes[0], "pass on: same match");
            assertEquals(hashes[0], hashes[1], "pass on and off: same match");
        } finally {
            NoGl.uninstall();
        }
    }
}
