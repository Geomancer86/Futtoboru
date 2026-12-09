package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.audio.AudioCues;
import com.rndmodgames.futtoboru.audio.AudioManifest;
import com.rndmodgames.futtoboru.audio.CrowdEras;
import com.rndmodgames.futtoboru.audio.FakeAudioBackend;
import com.rndmodgames.futtoboru.audio.Mixer;
import com.rndmodgames.futtoboru.match.ecs.view.SoundCue;
import com.rndmodgames.futtoboru.match.ecs.view.SoundCues;
import com.rndmodgames.futtoboru.match.ecs.view.ViewFrame;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * SND-07: crowd playback on the fake backend. A danger ramp raises {@code bed_excite} within 0.5 s and it decays over
 * ~2.5 s; a home loss at full time boos, groans and fades the beds; pause holds the loops lowered and dispose stops
 * them; skip fades them out; an injury hushes the murmur; 1888 never plays the chant (1965 does); crowd one-shots
 * sound from their supporters' end.
 */
class MatchSoundsCrowdTests {

    private static final AudioManifest MANIFEST = AudioManifest.loadShipped();
    private static final CrowdEras ERAS = CrowdEras.loadShipped();
    private static final long FRAME_MS = 16;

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
        frame.setHomeAttackSign(1);
        frame.setBallView(0, 0);
        frame.setMatchState(0.3, 1, 0, 0, false);
    }

    private MatchSounds sounds(int season) {
        return new MatchSounds(mixer, MANIFEST, ERAS, season, 1965L, false, now::get);
    }

    private void run(MatchSounds s, long ms, boolean paused) {
        for (long t = 0; t < ms; t += FRAME_MS) {
            now.addAndGet(FRAME_MS);
            s.update(frame, paused);
        }
    }

    private void push(SoundCue cue, double strength, int flags) {
        frame.soundCues().push(cue, 1, strength, 0, 0, 0, flags, 5, 0);
    }

    @Test
    void theBedsLoopFromTheFirstFrame() {
        MatchSounds s = sounds(1965);
        run(s, 500, false);
        for (String bed : new String[] { AudioCues.BED_MURMUR, AudioCues.BED_EXCITE, AudioCues.BED_JEER,
                AudioCues.CHANT }) {
            long voice = s.bedVoice(bed);
            assertTrue(voice >= 0, bed + " loops");
            assertTrue(mixer.isPlaying(voice), bed);
        }
        assertEquals(4, backend.calls("loop").size(), "four loops, started once");
        assertEquals(4, backend.calls("openStream").size(), "streamed, not loaded");
        assertTrue(s.bedGain(AudioCues.BED_MURMUR) > 0.3f, "the murmur is up: " + s.bedGain(AudioCues.BED_MURMUR));
        assertTrue(backend.volumeOf(s.bedVoice(AudioCues.BED_MURMUR)) > 0f, "and reaches the backend");
        assertEquals(0f, s.bedGain(AudioCues.BED_JEER), 1e-6, "a content crowd does not jeer");
        assertTrue(s.bedGain(AudioCues.CHANT) > 0f, "1965: an idle crowd claps and hums");
    }

    @Test
    void aDangerRampRaisesTheExciteBedWithinHalfASecondAndItDecaysOverTwoAndAHalf() {
        MatchSounds s = sounds(1965);
        run(s, 500, false);
        float idle = s.bedGain(AudioCues.BED_EXCITE);
        assertEquals(0f, idle, 1e-3, "midfield, no danger");

        // the home side runs at the +x goal: the ball 20 m out and closing at 20 m/s
        double x = 32;
        float peak = 0f;
        for (long t = 0; t < 500; t += FRAME_MS) {
            x = Math.min(50, x + 20 * FRAME_MS / 1000.0);
            frame.setBallView(x, 0);
            now.addAndGet(FRAME_MS);
            s.update(frame, false);
            peak = s.bedGain(AudioCues.BED_EXCITE);
        }
        assertTrue(peak > 0.3f, "excite up within 0.5 s: " + peak);
        assertTrue(s.crowd().excitement() > 0.5f, "the envelope is high: " + s.crowd().excitement());

        frame.setBallView(0, 0); // cleared to halfway
        run(s, 1000, false);
        float after1 = s.bedGain(AudioCues.BED_EXCITE);
        assertTrue(after1 > 0.05f && after1 < peak, "still decaying after 1 s: " + after1);
        run(s, 1600, false);
        assertEquals(0f, s.bedGain(AudioCues.BED_EXCITE), 1e-3, "gone by ~2.5 s");
    }

    @Test
    void anAwayAttackIsHeardByTheAwayShareOnly() {
        MatchSounds s = sounds(1965);
        frame.setBallView(-45, 0); // the -x goal: the away side attacks it
        run(s, 800, false);
        float away = s.bedGain(AudioCues.BED_EXCITE);
        MatchSounds h = sounds(1965);
        frame.setBallView(45, 0);
        run(h, 800, false);
        float home = h.bedGain(AudioCues.BED_EXCITE);
        assertTrue(away > 0f && away < home * 0.5f, "away " + away + " home " + home);
    }

    @Test
    void aHomeLossAtFullTimeBoosGroansAndFades() {
        MatchSounds s = sounds(1965);
        frame.setMatchState(1.0, 2, 0, 2, false);
        run(s, 300, false);
        assertTrue(s.bedGain(AudioCues.BED_MURMUR) > 0.3f);
        push(SoundCue.WHISTLE_FULL, 1, 0);
        run(s, 600, false);
        assertTrue(s.playedCount(AudioCues.BOO) >= 1, "boos");
        assertTrue(s.playedCount(AudioCues.GROAN) >= 1, "a groan");
        assertEquals(0, s.playedCount(AudioCues.ROAR), "no home roar");
        float mid = s.bedGain(AudioCues.BED_MURMUR);
        run(s, 6000, false);
        assertEquals(0f, s.bedGain(AudioCues.BED_MURMUR), 1e-3, "the beds fade out over 6 s");
        assertTrue(mid > 0f, "fading, not cut: " + mid);
    }

    @Test
    void pauseHoldsTheLoopsLoweredAndDisposeStopsThem() {
        MatchSounds s = sounds(1965);
        run(s, 800, false);
        long murmur = s.bedVoice(AudioCues.BED_MURMUR);
        float level = s.bedGain(AudioCues.BED_MURMUR);

        run(s, 1000, true);
        assertTrue(mixer.isPlaying(murmur), "held, not stopped");
        assertEquals(level * MatchSounds.PAUSE_BED_GAIN, s.bedGain(AudioCues.BED_MURMUR), 1e-3, "20 %");
        assertFalse(backend.calls("stop").stream().anyMatch(c -> c.voice() == murmur));

        run(s, 500, false);
        assertEquals(level, s.bedGain(AudioCues.BED_MURMUR), 0.02, "back up on play");

        s.dispose();
        assertFalse(mixer.isPlaying(murmur), "dispose stops the loops");
        assertEquals(-1, s.bedVoice(AudioCues.BED_MURMUR));
        assertEquals(1, backend.calls("stopAll").size());
    }

    @Test
    void skipFadesTheBedsOutInHalfASecond() {
        MatchSounds s = sounds(1965);
        run(s, 800, false);
        long murmur = s.bedVoice(AudioCues.BED_MURMUR);
        float level = s.bedGain(AudioCues.BED_MURMUR);
        s.skipToEnd();
        run(s, 240, false);
        float mid = s.bedGain(AudioCues.BED_MURMUR);
        assertTrue(mid > 0f && mid < level * 0.7f, "fading: " + mid);
        run(s, 400, false);
        assertEquals(-1, s.bedVoice(AudioCues.BED_MURMUR));
        assertFalse(mixer.isPlaying(murmur), "stopped after the fade");
    }

    @Test
    void anInjuryHushesTheMurmurForFourSeconds() {
        MatchSounds s = sounds(1965);
        run(s, 800, false);
        float level = s.bedGain(AudioCues.BED_MURMUR);
        push(SoundCue.CROWD_INJURY, 0.5, SoundCues.HOME);
        run(s, 1000, false);
        assertEquals(level * 0.5f, s.bedGain(AudioCues.BED_MURMUR), 0.02, "hushed");
        run(s, 3500, false);
        assertEquals(level, s.bedGain(AudioCues.BED_MURMUR), 0.02, "back after the hush");

        push(SoundCue.CROWD_INJURY, 1, SoundCues.HOME);
        run(s, 600, false);
        assertTrue(s.playedCount(AudioCues.APPLAUSE) >= 1, "a man carried off is applauded");
    }

    @Test
    void eighteenEightyEightNeverPlaysTheChant() {
        MatchSounds s = sounds(1888);
        push(SoundCue.CROWD_GOAL_HOME, 1, SoundCues.HOME);
        run(s, 3000, false);
        assertEquals(-1, s.bedVoice(AudioCues.CHANT));
        assertEquals(0f, s.bedGain(AudioCues.CHANT));
        assertEquals(3, backend.calls("loop").size(), "murmur, excite, jeer");
        assertEquals(0, s.playedCount(AudioCues.CHANT));
        assertTrue(s.bedVoice(AudioCues.BED_MURMUR) >= 0, "the 1888 crowd murmurs");
    }

    @Test
    void crowdOneShotsSoundFromTheirSupportersEnd() {
        assertEquals(MatchSounds.PAN_LIMIT, MatchSounds.endPan(false, 50, false, 0, 30), 1e-6, "away pocket at +x");
        assertEquals(0f, MatchSounds.endPan(true, 50, false, 0, 30), 1e-6, "home all round");
        assertEquals(-MatchSounds.PAN_LIMIT, MatchSounds.endPan(true, 50, true, 0, 30), 1e-6, "neutral: home at -x");
        assertEquals(0.5f, MatchSounds.endPan(false, 50, false, 35, 30), 1e-6, "camera near the away end");

        MatchSounds s = sounds(1965);
        run(s, 100, false);
        push(SoundCue.CROWD_GOAL_AWAY, 1, 0);
        run(s, 600, false);
        MatchSounds.Played cheer = s.played().stream().filter(p -> p.cueId().equals(AudioCues.AWAY_CHEER))
                .findFirst().orElseThrow();
        assertTrue(cheer.pan() > 0f, "the away end's cheer from +x: " + cheer.pan());
        MatchSounds.Played groan = s.played().stream().filter(p -> p.cueId().equals(AudioCues.GROAN))
                .findFirst().orElseThrow();
        assertEquals(0f, groan.pan(), 1e-6, "the home groan all round");
    }
}
