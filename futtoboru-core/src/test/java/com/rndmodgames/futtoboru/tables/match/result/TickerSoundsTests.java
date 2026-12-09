package com.rndmodgames.futtoboru.tables.match.result;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.audio.AudioCues;
import com.rndmodgames.futtoboru.audio.AudioManifest;
import com.rndmodgames.futtoboru.audio.CrowdEras;
import com.rndmodgames.futtoboru.audio.FakeAudioBackend;
import com.rndmodgames.futtoboru.audio.Mixer;

/** SND-11 (MATCH_SOUND §5): the minute ticker's sounds, a pure mapping on {@link MinuteTicker}. */
class TickerSoundsTests {

    private static final float STEP = 0.05f;

    /** Runs the ticker to the end in small steps, collecting every cue. */
    private static List<String> runToEnd(MinuteTicker ticker, TickerSounds sounds) {
        List<String> all = new ArrayList<>(sounds.poll());
        while (!ticker.finished()) {
            ticker.advance(STEP);
            all.addAll(sounds.poll());
        }
        all.addAll(sounds.poll());
        return all;
    }

    private static long count(List<String> cues, String id) {
        return cues.stream().filter(id::equals).count();
    }

    @Test
    void theKickOffWhistleSoundsAtMinuteZero() {
        MinuteTicker ticker = new MinuteTicker(List.of());
        TickerSounds sounds = new TickerSounds(ticker);
        assertEquals(0, ticker.minute());
        assertEquals(List.of(AudioCues.WHISTLE_SHORT), sounds.poll());
        assertTrue(sounds.poll().isEmpty(), "the kick-off whistle sounds once");
    }

    @Test
    void aHomeGoalRoarsAndAnAwayGoalGroansWithTheAwayCheer() {
        MinuteTicker ticker = new MinuteTicker(List.of(new MinuteTicker.Goal(12, true, "Goodall"),
                new MinuteTicker.Goal(60, false, "Chadwick")));
        TickerSounds sounds = new TickerSounds(ticker);
        sounds.poll();
        List<String> upTo12 = new ArrayList<>();
        while (ticker.minute() < 12) {
            ticker.advance(STEP);
            upTo12.addAll(sounds.poll());
        }
        assertEquals(List.of(AudioCues.ROAR), upTo12, "the player's (home) goal: the roar, at its minute");
        List<String> rest = runToEnd(ticker, sounds);
        assertEquals(0, count(rest, AudioCues.ROAR));
        assertEquals(1, count(rest, AudioCues.GROAN));
        assertEquals(1, count(rest, AudioCues.AWAY_CHEER));
    }

    @Test
    void theLongWhistleSoundsAtTheHoldAndTheFullTimeWhistleAtTheEnd() {
        MinuteTicker ticker = new MinuteTicker(List.of());
        ticker.holdAt(MinuteTicker.HALF);
        TickerSounds sounds = new TickerSounds(ticker);
        sounds.poll();
        List<String> first = new ArrayList<>();
        for (int i = 0; i < 1000 && !ticker.held(); i++) {
            ticker.advance(STEP);
            first.addAll(sounds.poll());
        }
        assertTrue(ticker.held());
        assertEquals(List.of(AudioCues.WHISTLE_HALF), first);
        ticker.advance(5f); // held: the clock stands
        assertTrue(sounds.poll().isEmpty(), "the long whistle sounds once while held");
        ticker.release();
        List<String> second = runToEnd(ticker, sounds);
        assertEquals(List.of(AudioCues.WHISTLE_FULL), second);
        assertTrue(sounds.poll().isEmpty(), "nothing after the full-time whistle");
    }

    @Test
    void skipGoesStraightToTheFullTimeWhistleWithoutTheGoalsItJumps() {
        MinuteTicker ticker = new MinuteTicker(List.of(new MinuteTicker.Goal(70, true, "Ross"),
                new MinuteTicker.Goal(80, false, "Holt")));
        TickerSounds sounds = new TickerSounds(ticker);
        sounds.poll();
        ticker.advance(1f);
        sounds.poll();
        assertEquals(List.of(AudioCues.WHISTLE_FULL), sounds.skip());
        assertTrue(ticker.finished());
        assertTrue(sounds.poll().isEmpty());
    }

    @Test
    void neverACrowdCueWithoutAStoredGoal() {
        MinuteTicker ticker = new MinuteTicker(List.of());
        List<String> all = runToEnd(ticker, new TickerSounds(ticker));
        assertEquals(List.of(AudioCues.WHISTLE_SHORT, AudioCues.WHISTLE_HALF, AudioCues.WHISTLE_FULL), all);
        for (String crowd : List.of(AudioCues.ROAR, AudioCues.GROAN, AudioCues.AWAY_CHEER)) {
            assertFalse(all.contains(crowd), crowd);
        }
        // three goals: exactly three reactions
        MinuteTicker scored = new MinuteTicker(List.of(new MinuteTicker.Goal(5, true, "a"),
                new MinuteTicker.Goal(50, true, "b"), new MinuteTicker.Goal(89, false, "c")));
        List<String> cues = runToEnd(scored, new TickerSounds(scored));
        assertEquals(2, count(cues, AudioCues.ROAR));
        assertEquals(1, count(cues, AudioCues.GROAN));
    }

    @Test
    void aTickerRebuiltAtTheChangeOfEndsRestartsWithoutRepeatingTheFirstHalf() {
        MinuteTicker ticker = new MinuteTicker(List.of(new MinuteTicker.Goal(10, true, "a")));
        ticker.resumeFrom(MinuteTicker.SECONDS / 2);
        TickerSounds sounds = new TickerSounds(ticker);
        assertEquals(List.of(AudioCues.WHISTLE_SHORT), sounds.poll(), "the second-half restart only");
    }

    @Test
    void theWhistlePatternFollowsTheEra() {
        AudioManifest manifest = AudioManifest.loadShipped();
        AudioManifest.Entry victorian = manifest.entry(AudioCues.WHISTLE_FULL, 1888);
        AudioManifest.Entry sixties = manifest.entry(AudioCues.WHISTLE_FULL, 1965);
        assertNotNull(victorian);
        assertNotNull(sixties);
        assertEquals("sfx/whistle_touchline.ogg", victorian.files().get(0).file(), "1888: one touchline whistle");
        assertEquals("sfx/whistle_full.ogg", sixties.files().get(0).file(), "1965: the three-blast whistle");
        assertTrue(sixties.files().get(0).durationMs() > 3 * victorian.files().get(0).durationMs() / 2);
        CrowdEras eras = CrowdEras.loadShipped();
        assertEquals(1, eras.forSeason(1888).fullTimeBlasts());
        assertTrue(eras.forSeason(1888).whistleFromTouchline());
        assertEquals(3, eras.forSeason(1965).fullTimeBlasts());

        long[] now = { 0 };
        for (int year : new int[] { 1888, 1965 }) {
            FakeAudioBackend backend = new FakeAudioBackend(() -> now[0]);
            Mixer mixer = new Mixer(backend, () -> now[0]);
            mixer.setMuted(false);
            assertEquals(1, TickerSounds.play(List.of(AudioCues.WHISTLE_FULL), mixer, manifest, year), "" + year);
            assertEquals(1, backend.calls("load").size());
            assertEquals(1, backend.calls("play").size());
        }
    }

    @Test
    void aCueWithoutAFileStaysSilent() {
        AudioManifest manifest = AudioManifest.parse("{\"roar\":[{\"files\":[],\"bus\":\"crowd\"}]}", "[]");
        long[] now = { 0 };
        FakeAudioBackend backend = new FakeAudioBackend(() -> now[0]);
        Mixer mixer = new Mixer(backend, () -> now[0]);
        assertEquals(0, TickerSounds.play(List.of(AudioCues.ROAR, AudioCues.WHISTLE_FULL), mixer, manifest, 1888));
        assertTrue(backend.calls("play").isEmpty());
    }
}
