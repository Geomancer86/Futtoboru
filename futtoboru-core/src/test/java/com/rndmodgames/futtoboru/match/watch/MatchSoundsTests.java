package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.rndmodgames.futtoboru.audio.AudioCues;
import com.rndmodgames.futtoboru.audio.AudioManifest;
import com.rndmodgames.futtoboru.audio.CrowdEras;
import com.rndmodgames.futtoboru.audio.FakeAudioBackend;
import com.rndmodgames.futtoboru.audio.Mixer;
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
import com.rndmodgames.futtoboru.match.ecs.view.MatchViewer;
import com.rndmodgames.futtoboru.match.ecs.view.SoundCue;
import com.rndmodgames.futtoboru.match.ecs.view.SoundCuePass;
import com.rndmodgames.futtoboru.match.ecs.view.SoundCues;
import com.rndmodgames.futtoboru.match.ecs.view.ViewFrame;
import com.rndmodgames.futtoboru.match.ecs.view.ViewerClock;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * SND-05: the watched match's sound flow on the fake backend. The kick-off whistle is played (and logged), a kick
 * plays its by-strength layer, pause stops every one-shot and holds the delayed ones, skip gives exactly one full-time
 * whistle, dispose stops every voice, a home goal plays the roar, 1888 whistles from the touchline and 1965 has the
 * referee's whistle, replays are quieter, and a real ECS match through the viewer is heard.
 */
class MatchSoundsTests {

    private static final AudioManifest MANIFEST = AudioManifest.loadShipped();
    private static final CrowdEras ERAS = CrowdEras.loadShipped();

    private AtomicLong now;
    private FakeAudioBackend backend;
    private Mixer mixer;
    private ViewFrame frame;

    @BeforeEach
    void setUp() {
        now = new AtomicLong(10_000);
        backend = new FakeAudioBackend(now::get);
        mixer = new Mixer(backend, now::get);
        mixer.setMuted(false);
        frame = new ViewFrame(GraphicsQuality.load());
        frame.viewCamera().resize(1280, 720);
        frame.setCrowdSize(20_000);
        frame.setCrowdCapacity(30_000);
    }

    private MatchSounds sounds(int season) {
        return new MatchSounds(mixer, MANIFEST, ERAS, season, 1965L, false, now::get);
    }

    private void push(SoundCue cue, double strength, int flags, long seed, double delay) {
        frame.soundCues().push(cue, 1, strength, 0.1, 0, 0, flags, seed, delay);
    }

    private void step(MatchSounds s, long ms, boolean paused) {
        now.addAndGet(ms);
        s.update(frame, paused);
    }

    private static List<String> files(MatchSounds s, String cue) {
        return s.played().stream().filter(p -> p.cueId().equals(cue)).map(MatchSounds.Played::file).toList();
    }

    @Test
    void theKickOffWhistleAndAKickArePlayed() {
        MatchSounds s = sounds(1965);
        push(SoundCue.WHISTLE_SHORT, 1, 0, 7, 0);
        push(SoundCue.KICK, 0.95, 0, 8, 0);
        step(s, 16, false);
        assertEquals(List.of("sfx/whistle_short.ogg"), files(s, AudioCues.WHISTLE_SHORT), "the referee's kick-off");
        assertEquals(List.of("sfx/kick_hard.ogg"), files(s, AudioCues.KICK), "a hard kick plays the hard layer");
        assertEquals(2, backend.calls("play").size());
        assertEquals(0, frame.soundCues().size(), "the queue is drained");
        assertTrue(s.played().stream().allMatch(p -> p.voice() >= 0));

        push(SoundCue.KICK, 0.05, 0, 9, 0);
        step(s, 100, false);
        assertEquals("sfx/kick_soft.ogg", files(s, AudioCues.KICK).get(1), "a soft touch, the soft layer");
    }

    @Test
    void theEraPicksTheWhistle() {
        MatchSounds old = sounds(1888);
        push(SoundCue.WHISTLE_FULL, 1, SoundCues.TOUCHLINE, 3, 0);
        step(old, 16, false);
        assertEquals(List.of("sfx/whistle_touchline.ogg"), files(old, AudioCues.WHISTLE_FULL), "1888: the touchline");
        old.dispose();

        MatchSounds modern = sounds(1965);
        push(SoundCue.WHISTLE_FULL, 1, 0, 3, 0);
        step(modern, 16, false);
        assertEquals(List.of("sfx/whistle_full.ogg"), files(modern, AudioCues.WHISTLE_FULL), "1965: the referee");
    }

    @Test
    void aDelayedCueWaitsForItsTime() {
        MatchSounds s = sounds(1965);
        push(SoundCue.WHISTLE_GOAL, 1, 0, 1, 0.6);
        step(s, 16, false);
        assertEquals(0, s.playedCount(AudioCues.WHISTLE_GOAL));
        assertEquals(1, s.waiting());
        step(s, 300, false);
        assertEquals(0, s.playedCount(AudioCues.WHISTLE_GOAL));
        step(s, 300, false);
        assertEquals(1, s.playedCount(AudioCues.WHISTLE_GOAL), "0.6 s after the goal");
    }

    @Test
    void pauseStopsOneShotsAndHoldsTheDelayedOnes() {
        MatchSounds s = sounds(1965);
        push(SoundCue.SHOT, 1, 0, 2, 0);
        push(SoundCue.WHISTLE_GOAL, 1, 0, 3, 0.6);
        step(s, 16, false);
        assertEquals(1, s.sounding(), "the shot sounds");
        long shotVoice = s.played().get(0).voice();

        step(s, 16, true);
        assertEquals(0, s.sounding(), "pause stops the one-shots");
        assertTrue(backend.calls("stop").stream().anyMatch(c -> c.voice() == shotVoice), "the shot was stopped");
        push(SoundCue.KICK, 1, 0, 4, 0);
        step(s, 5_000, true);
        assertEquals(0, s.playedCount(AudioCues.KICK), "nothing is heard while paused");
        assertEquals(0, s.playedCount(AudioCues.WHISTLE_GOAL), "the goal whistle is held");

        step(s, 16, false);
        assertEquals(0, s.playedCount(AudioCues.WHISTLE_GOAL), "its delay goes on from where it stopped");
        step(s, 600, false);
        assertEquals(1, s.playedCount(AudioCues.WHISTLE_GOAL));
    }

    @Test
    void skipGivesExactlyOneFullTimeWhistle() {
        MatchSounds s = sounds(1965);
        push(SoundCue.SHOT, 1, 0, 2, 0);
        push(SoundCue.WHISTLE_GOAL, 1, 0, 3, 0.6);
        step(s, 16, false);
        s.skipToEnd();
        assertEquals(1, s.sounding(), "the shot stopped, only the whistle sounds");
        assertEquals(0, s.waiting(), "what waited is dropped");
        // the rest of the match is run: its full-time blasts and everything else are dropped
        for (int b = 0; b < 3; b++) {
            push(SoundCue.WHISTLE_FULL, 1, 0, 10 + b, b * 0.45);
        }
        push(SoundCue.CROWD_GOAL_HOME, 1, SoundCues.HOME, 20, 0);
        for (int k = 0; k < 10; k++) {
            step(s, 500, false);
        }
        s.skipToEnd();
        assertEquals(1, s.playedCount(AudioCues.WHISTLE_FULL), "exactly one full-time whistle");
        assertEquals(0, s.playedCount(AudioCues.WHISTLE_GOAL));
        assertEquals(0, s.playedCount(AudioCues.ROAR));
    }

    @Test
    void skipAfterFullTimeAddsNoWhistle() {
        MatchSounds s = sounds(1888);
        push(SoundCue.WHISTLE_FULL, 1, SoundCues.TOUCHLINE, 3, 0);
        step(s, 16, false);
        s.skipToEnd();
        assertEquals(1, s.playedCount(AudioCues.WHISTLE_FULL));
    }

    @Test
    void disposeStopsEveryVoice() {
        MatchSounds s = sounds(1965);
        push(SoundCue.SHOT, 1, 0, 2, 0);
        step(s, 16, false);
        s.dispose();
        assertEquals(1, backend.calls("stopAll").size());
        assertEquals(0, mixer.activeVoices());
        s.dispose();
        assertEquals(1, backend.calls("stopAll").size(), "once");
        push(SoundCue.SHOT, 1, 0, 2, 0);
        step(s, 16, false);
        assertEquals(1, backend.calls("play").size(), "nothing after dispose");
    }

    @Test
    void aHomeGoalPlaysTheRoar() {
        MatchSounds s = sounds(1965);
        push(SoundCue.CROWD_GOAL_HOME, 1, SoundCues.HOME, 5, 0);
        step(s, 16, false);
        assertEquals(0, s.playedCount(AudioCues.ROAR), "a crowd reacts, it does not predict");
        step(s, 450, false);
        assertEquals(1, s.playedCount(AudioCues.ROAR));
        assertEquals("crowd/roar.ogg", files(s, AudioCues.ROAR).get(0));
        assertTrue(s.playedCount(AudioCues.GROAN) <= 1, "the away end's groan, small or none");
        step(s, 10_000, false);
        assertTrue(s.playedCount(AudioCues.APPLAUSE) >= 1, "applause after the roar");
    }

    @Test
    void anAwayGoalGroansAndABigSaveOohs() {
        MatchSounds s = sounds(1965);
        push(SoundCue.CROWD_GOAL_AWAY, 1, 0, 5, 0);
        push(SoundCue.CROWD_SAVE, 1, SoundCues.HOME, 6, 0);
        step(s, 16, false);
        step(s, 450, false);
        assertEquals(0, s.playedCount(AudioCues.ROAR));
        assertEquals(1, s.playedCount(AudioCues.GROAN));
        assertEquals(1, s.playedCount(AudioCues.OOH), "the away attackers' ooh at the home keeper's save");
    }

    @Test
    void replaysAreQuieterAndTheCrowdDoesNotReactAgain() {
        MatchSounds s = sounds(1965);
        push(SoundCue.SHOT, 1, 0, 2, 0);
        step(s, 16, false);
        push(SoundCue.SHOT, 1, SoundCues.REPLAY, 2, 0);
        push(SoundCue.CROWD_GOAL_HOME, 1, SoundCues.HOME | SoundCues.REPLAY, 5, 0);
        step(s, 1_000, false);
        step(s, 1_000, false);
        List<MatchSounds.Played> shots = s.played().stream().filter(p -> p.cueId().equals(AudioCues.SHOT)).toList();
        assertEquals(2, shots.size());
        assertFalse(shots.get(0).replay());
        assertTrue(shots.get(1).replay());
        assertEquals(shots.get(0).volume() * MatchSounds.REPLAY_GAIN, shots.get(1).volume(), 1e-5);
        assertEquals(shots.get(0).pitch(), shots.get(1).pitch(), 1e-6, "the same seed, the same pitch");
        assertEquals(0, s.playedCount(AudioCues.ROAR), "no roar for a replayed goal");
    }

    @Test
    void farCuesAreQuieterAndPanIsClamped() {
        MatchSounds s = sounds(1965);
        frame.soundCues().push(SoundCue.HEADER, 1, 1, 1.0, 0, 0, 0, 4);
        frame.soundCues().push(SoundCue.HEADER, 2, 1, -1.0, 0, 0, SoundCues.FAR, 4);
        step(s, 16, false);
        step(s, 1_000, false);
        List<MatchSounds.Played> h = s.played().stream().filter(p -> p.cueId().equals(AudioCues.HEADER)).toList();
        assertEquals(2, h.size(), h.toString());
        assertEquals(MatchSounds.PAN_LIMIT, h.get(0).pan(), 1e-6);
        assertEquals(-MatchSounds.PAN_LIMIT, h.get(1).pan(), 1e-6);
        assertEquals(h.get(0).volume() * Mixer.dbToGain(MatchSounds.FAR_DB), h.get(1).volume(), 1e-5);
    }

    @Test
    void theMixerLoadsEachFileOnce() {
        MatchSounds s = sounds(1965);
        for (int k = 0; k < 3; k++) {
            push(SoundCue.SHOT, 1, 0, k, 0);
            step(s, 1_000, false);
        }
        assertEquals(3, s.playedCount(AudioCues.SHOT));
        assertEquals(1, backend.calls("load").size(), "one load for the three shots");
        assertEquals(mixer.load("audio/sfx/kick_hard.ogg"), mixer.load("audio/sfx/kick_hard.ogg"));
    }

    // ---- a real match through the viewer -----------------------------------------------------------------------

    private static Batch nullBatch() {
        return (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> {
                    Class<?> type = method.getReturnType();
                    if (type == boolean.class) {
                        return false;
                    }
                    if (type == float.class) {
                        return 0f;
                    }
                    if (type == int.class) {
                        return 0;
                    }
                    return null;
                });
    }

    @Test
    void aRealMatchIsHeardThroughTheViewer() {
        NoGl.install();
        try {
            EcsMatchInput input = new EcsMatchInput("snd05", new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0,
                    1, new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE), TeamStyle.DRIBBLING),
                    new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE), TeamStyle.DRIBBLING));
            EcsMatchEngine.Live live = new EcsMatchEngine(new PhysicsParams()).start(input,
                    RandomSource.seeded(1965L).fork("match:snd05"));
            MatchViewer v = new MatchViewer(live.world(), frame,
                    new ViewerClock(live.world().tickSeconds(), 16, 60, 1.0, () -> 0L), live::tick);
            v.setEventLog(live.events());
            // the stub plays 1888 laws; the 1965 referee stands on the pitch and blows the kick-off
            live.world().engine().getSystem(SoundCuePass.class).setRefereeOnField(true);
            frame.setBatch(nullBatch());
            MatchSounds s = sounds(1965);
            for (int k = 0; k < 900 && !live.finished(); k++) {
                v.frame(1.0 / 60);
                step(s, 16, false);
            }
            assertTrue(s.playedCount(AudioCues.WHISTLE_SHORT) >= 1, "the kick-off whistle: " + s.played());
            int kicks = s.playedCount(AudioCues.KICK) + s.playedCount(AudioCues.PASS) + s.playedCount(AudioCues.SHOT);
            assertTrue(kicks >= 1, "the ball is kicked: " + s.played());
            s.skipToEnd();
            while (!live.finished()) {
                live.tick();
            }
            for (int k = 0; k < 30; k++) { // the screen draws the frozen pitch: the tap reads the run-out's events
                v.setPaused(true);
                v.frame(1.0 / 60);
                v.setPaused(false);
                step(s, 16, false);
            }
            assertTrue(v.view().soundCues().pushed() > 0, "the run-out was tapped");
            assertEquals(1, s.playedCount(AudioCues.WHISTLE_FULL), "skip: one full-time whistle");
            s.dispose();
            v.dispose();
            assertEquals(1, backend.calls("stopAll").size());
        } finally {
            NoGl.uninstall();
        }
    }
}
