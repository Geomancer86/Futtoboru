package com.rndmodgames.futtoboru.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;

/** SND-02 (MATCH_SOUND §3, §6): the mixer on the recording fake backend; time is driven by hand. */
class MixerTests {

    private static final float EPS = 1e-4f;

    private static final CueSpec KICK = CueSpec.of("kick", Bus.EFFECTS, 50, 3, 60, false);
    private static final CueSpec TOUCH = CueSpec.of("touch", Bus.EFFECTS, 10, 64, 0, false);
    private static final CueSpec BED = CueSpec.of("bed", Bus.CROWD, 80, 4, 0, false);
    private static final CueSpec WHISTLE = CueSpec.of("whistle", Bus.WHISTLE, 100, 2, 0, true);
    private static final CueSpec ROAR = CueSpec.of("roar", Bus.CROWD, 90, 1, 0, true).ducking(Bus.EFFECTS, -6f, 1500);

    private long now;
    private FakeAudioBackend backend;
    private Mixer mixer;
    private int handle;

    @BeforeEach
    void setUp() {
        now = 1000;
        backend = new FakeAudioBackend(() -> now);
        mixer = new Mixer(backend, () -> now);
        mixer.setMuted(false); // sound is off by default (SND-OFF, D103); these tests listen
        handle = backend.load("kick.ogg");
    }

    @Test
    void defaultsAreOffWithMasterSeventy() {
        mixer = new Mixer(backend, () -> now);
        assertTrue(mixer.isMuted(), "sound off by default (SND-OFF, D103)");
        assertFalse(mixer.isAudible());
        assertTrue(mixer.isMuteWhenUnfocused());
        assertEquals(70f, mixer.getMaster(), EPS);
        assertEquals(32, mixer.getVoiceBudget());
    }

    @Test
    void gainIsSquaredSliderTimesSquaredMaster() {
        assertEquals(0.25f, Mixer.curve(50), EPS);
        assertEquals(0f, Mixer.curve(-5), EPS);
        assertEquals(1f, Mixer.curve(140), EPS);
        mixer.setMaster(50);
        mixer.setLevel(Bus.EFFECTS, 80);
        long v = mixer.play(KICK, handle, 1f, 1f, 0f, 200);
        assertEquals(0.64f * 0.25f, backend.volumeOf(v), EPS);
        // the whistle rides the Effects slider
        assertEquals(80f, mixer.getLevel(Bus.WHISTLE), EPS);
        mixer.setLevel(Bus.EFFECTS, 100);
        assertEquals(0.25f, backend.volumeOf(v), EPS);
    }

    @Test
    void muteKeepsLevels() {
        mixer.setLevel(Bus.CROWD, 40);
        long v = mixer.loop(BED, handle, 1f, 1f, 0f);
        float before = backend.volumeOf(v);
        assertTrue(before > 0f);
        mixer.setMuted(true);
        assertEquals(0f, backend.volumeOf(v), EPS);
        assertEquals(40f, mixer.getLevel(Bus.CROWD), EPS);
        assertEquals(70f, mixer.getMaster(), EPS);
        mixer.setMuted(false);
        assertEquals(before, backend.volumeOf(v), EPS);
    }

    @Test
    void unfocusedWindowMutesOnlyWhenAsked() {
        boolean[] focused = { true };
        Mixer m = new Mixer(backend, () -> now, () -> focused[0], 32);
        m.setMuted(false);
        long v = m.loop(BED, handle, 1f, 1f, 0f);
        focused[0] = false;
        m.tick();
        assertEquals(0f, backend.volumeOf(v), EPS);
        m.setMuteWhenUnfocused(false);
        assertTrue(backend.volumeOf(v) > 0f);
        m.setMuteWhenUnfocused(true);
        focused[0] = true;
        m.tick();
        assertTrue(backend.volumeOf(v) > 0f);
    }

    @Test
    void thirtyThirdVoiceStealsLowestPriority() {
        List<Long> started = new ArrayList<>();
        long lowOldest = mixer.play(TOUCH, handle, 1f, 1f, 0f, 10_000);
        started.add(lowOldest);
        long lowNewer = mixer.play(TOUCH, handle, 1f, 1f, 0f, 10_000);
        started.add(lowNewer);
        for (int i = 0; i < 30; i++) {
            CueSpec c = CueSpec.of("mid" + i, Bus.EFFECTS, 50, 1, 0, false);
            started.add(mixer.play(c, handle, 1f, 1f, 0f, 10_000));
        }
        assertEquals(32, mixer.activeVoices());
        long newcomer = mixer.play(CueSpec.of("shot", Bus.EFFECTS, 60, 2, 0, false), handle, 1f, 1f, 0f, 10_000);
        assertTrue(newcomer >= 0);
        assertEquals(32, mixer.activeVoices());
        assertFalse(mixer.isPlaying(lowOldest), "lowest priority, oldest first");
        assertTrue(mixer.isPlaying(lowNewer));
        assertEquals(1, backend.calls("stop").size());
        assertEquals(lowOldest, backend.calls("stop").get(0).voice());
    }

    @Test
    void protectedVoicesAreNeverStolenAndLowerCueIsDropped() {
        for (int i = 0; i < 32; i++) {
            mixer.play(CueSpec.of("w" + i, Bus.WHISTLE, 100, 1, 0, true), handle, 1f, 1f, 0f, 10_000);
        }
        assertEquals(-1, mixer.play(KICK, handle, 1f, 1f, 0f, 200));
        assertEquals(32, mixer.activeVoices());
        assertTrue(backend.calls("stop").isEmpty());

        mixer.stopAll();
        for (int i = 0; i < 32; i++) {
            mixer.play(CueSpec.of("m" + i, Bus.EFFECTS, 50, 1, 0, false), handle, 1f, 1f, 0f, 10_000);
        }
        assertEquals(-1, mixer.play(TOUCH, handle, 1f, 1f, 0f, 200), "a cue below every voice is dropped");
    }

    @Test
    void finishedOneShotsFreeTheirVoice() {
        mixer.play(KICK, handle, 1f, 1f, 0f, 200);
        assertEquals(1, mixer.activeVoices());
        now += 200;
        mixer.tick();
        assertEquals(0, mixer.activeVoices());
    }

    @Test
    void roarDucksEffectsSixDbForOneAndAHalfSeconds() {
        long kick = mixer.play(KICK, handle, 1f, 1f, 0f, 10_000);
        long whistle = mixer.play(WHISTLE, handle, 1f, 1f, 0f, 10_000);
        float kickFull = backend.volumeOf(kick);
        float whistleFull = backend.volumeOf(whistle);
        mixer.play(ROAR, handle, 1f, 1f, 0f, 3000);
        float sixDb = Mixer.dbToGain(-6f);
        assertEquals(0.501f, sixDb, 1e-3f);
        assertEquals(kickFull * sixDb, backend.volumeOf(kick), EPS);
        assertEquals(whistleFull, backend.volumeOf(whistle), EPS, "the whistle is never ducked");
        now += 1499;
        mixer.tick();
        assertEquals(kickFull * sixDb, backend.volumeOf(kick), EPS);
        now += 1;
        mixer.tick();
        assertEquals(kickFull, backend.volumeOf(kick), EPS);
    }

    @Test
    void secondKickWithinCooldownIsDropped() {
        assertTrue(mixer.play(KICK, handle, 1f, 1f, 0f, 200) >= 0);
        now += 30;
        assertEquals(-1, mixer.play(KICK, handle, 1f, 1f, 0f, 200));
        assertEquals(1, backend.calls("play").size());
        now += 30;
        assertTrue(mixer.play(KICK, handle, 1f, 1f, 0f, 200) >= 0, "60 ms later the kick plays again");
    }

    @Test
    void cueAtItsMaxVoicesReplacesItsOldest() {
        long first = mixer.play(KICK, handle, 1f, 1f, 0f, 10_000);
        for (int i = 0; i < 3; i++) {
            now += 100;
            mixer.play(KICK, handle, 1f, 1f, 0f, 10_000);
        }
        assertEquals(3, mixer.activeVoices("kick"));
        assertFalse(mixer.isPlaying(first));
    }

    @Test
    void missingHandleIsSilent() {
        assertEquals(-1, mixer.play(KICK, -1, 1f, 1f, 0f, 200));
        assertTrue(backend.calls("play").isEmpty());
    }

    @Test
    void nullBackendWhenNoAudioDevice() {
        if (!GdxAudioBackend.hasDevice(Gdx.audio)) {
            assertTrue(GdxAudioBackend.create() instanceof NullAudioBackend);
        }
        assertFalse(GdxAudioBackend.hasDevice(null));
        Mixer silent = new Mixer(new NullAudioBackend(), () -> now);
        int h = new NullAudioBackend().load("x.ogg");
        assertTrue(silent.play(KICK, h, 1f, 1f, 0f, 100) >= 0);
        assertEquals(1, silent.activeVoices());
    }

    /** Output only: the simulation and the engine never import the audio package. */
    @Test
    void simulationNeverImportsAudio() throws IOException {
        Path root = Paths.get("src", "main", "java", "com", "rndmodgames", "futtoboru");
        if (!Files.isDirectory(root)) {
            return; // not run from the module directory
        }
        List<String> hits = new ArrayList<>();
        for (String dir : new String[] { "engine", "match/ecs", "game" }) {
            Path base = root.resolve(dir);
            if (!Files.isDirectory(base)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(base)) {
                for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                    if (f.toString().replace('\\', '/').contains("match/ecs/view/")) {
                        continue;
                    }
                    // SND-10: the application class is the composition root; it only starts and stops GameAudio
                    if (f.toString().replace('\\', '/').endsWith("game/Futtoboru.java")) {
                        continue;
                    }
                    if (Files.readString(f).contains("com.rndmodgames.futtoboru.audio")) {
                        hits.add(root.relativize(f).toString());
                    }
                }
            }
        }
        assertTrue(hits.isEmpty(), "audio is output only; found in " + hits);
    }
}
