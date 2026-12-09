package com.rndmodgames.futtoboru.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.MemoryPreferences;
import com.rndmodgames.PreferencesManager;

/** SND-10: the sound settings round-trip through the preferences, and the game's mixer starts at the saved levels. */
class SoundLevelsTests {

    @Test
    void soundOffMigrationRunsOnce() {
        assertTrue(new PreferencesManager(new MemoryPreferences()).getSoundLevels().muted(), "fresh prefs: off");

        MemoryPreferences old = new MemoryPreferences();
        old.putString(SoundLevels.MUTE_PREF, "false");
        PreferencesManager legacy = new PreferencesManager(old);
        assertTrue(legacy.getSoundLevels().muted(), "old prefs, sound on, no key: off once");

        legacy.updateSoundLevels(legacy.getSoundLevels().withMuted(false));
        assertFalse(legacy.getSoundLevels().muted(), "key present, sound on: kept on");
    }

    @AfterEach
    void forgetMixer() {
        GameAudio.stop();
    }

    @Test
    void defaultsAreSoundOffMasterSeventy() {
        SoundLevels d = SoundLevels.read(key -> null);
        assertEquals(SoundLevels.defaults(), d);
        assertEquals(70, d.master());
        assertTrue(d.muted());
        assertTrue(d.muteUnfocused());
    }

    @Test
    void preferencesRoundTrip() {
        PreferencesManager prefs = new PreferencesManager(new MemoryPreferences());
        assertEquals(SoundLevels.defaults(), prefs.getSoundLevels(), "nothing saved: the defaults");
        SoundLevels picked = new SoundLevels(35, 12, 88, 0, true, false);
        prefs.updateSoundLevels(picked);
        assertEquals(picked, prefs.getSoundLevels());
        assertEquals(35f, prefs.getMasterSoundLevel(), "one master: the old accessor reads the same key");
        prefs.updateMasterSoundLevel(50f);
        assertEquals(50, prefs.getSoundLevels().master());
    }

    @Test
    void anOldFloatMasterAndBadValuesAreRead() {
        Map<String, String> saved = new HashMap<>();
        saved.put(SoundLevels.MASTER_PREF, "42.6");
        saved.put(SoundLevels.CROWD_PREF, "loud");
        saved.put(SoundLevels.EFFECTS_PREF, "250");
        saved.put(SoundLevels.MUTE_PREF, "true");
        SoundLevels s = SoundLevels.read(saved::get);
        assertEquals(43, s.master());
        assertEquals(SoundLevels.defaults().crowd(), s.crowd(), "unreadable: the default");
        assertEquals(100, s.effects(), "clamped to 100");
        assertTrue(s.muted());
    }

    @Test
    void theGameMixerStartsAtTheSavedLevels() {
        PreferencesManager prefs = new PreferencesManager(new MemoryPreferences());
        prefs.updateSoundLevels(new SoundLevels(40, 20, 90, 10, false, false));
        long[] now = { 0 };
        Mixer mixer = GameAudio.start(new FakeAudioBackend(() -> now[0]), () -> now[0], () -> true,
                prefs.getSoundLevels());
        assertSame(mixer, GameAudio.mixer());
        assertEquals(40f, mixer.getMaster());
        assertEquals(20f, mixer.getLevel(Bus.CROWD));
        assertEquals(90f, mixer.getLevel(Bus.EFFECTS));
        assertEquals(90f, mixer.getLevel(Bus.WHISTLE), "the whistle rides Effects");
        assertEquals(10f, mixer.getLevel(Bus.INTERFACE));
        assertFalse(mixer.isMuted());
        assertFalse(mixer.isMuteWhenUnfocused());
    }

    @Test
    void mutedSaveStartsSilentAndKeepsTheSliders() {
        long[] now = { 0 };
        Mixer mixer = GameAudio.start(new FakeAudioBackend(() -> now[0]), () -> now[0], () -> true,
                new SoundLevels(80, 80, 80, 80, true, true));
        assertTrue(mixer.isMuted());
        assertFalse(mixer.isAudible());
        assertEquals(80f, mixer.getMaster());
    }

    @Test
    void withoutStartTheMixerIsSilentDefaults() {
        Mixer mixer = GameAudio.mixer();
        assertEquals(70f, mixer.getMaster());
        assertEquals(AudioSettings.DEFAULT_CROWD, mixer.getLevel(Bus.CROWD));
    }
}
