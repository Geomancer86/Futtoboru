package com.rndmodgames.futtoboru.ui.shell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.MemoryPreferences;
import com.rndmodgames.PreferencesManager;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.GameOptions.AutosaveMode;

/**
 * SET-QOL: autosave, VSync, frame limit and the last watch speed survive a restart (a new manager over the same
 * preferences reads what the first saved), and damaged values fall back to the defaults.
 */
class SettingsQolRoundTripTests {

    @AfterEach
    void reset() {
        GameOptions.reset();
    }

    @Test
    void defaultsWhenNothingIsSaved() {
        PreferencesManager prefs = new PreferencesManager(new MemoryPreferences());
        assertEquals(AutosaveMode.MONTHLY, prefs.getAutosaveMode());
        assertTrue(prefs.getVSync());
        assertEquals("0", prefs.getFrameLimit());
        assertEquals(1.0, prefs.getWatchSpeed());
    }

    @Test
    void savedValuesAreReadBackAfterARestart() {
        MemoryPreferences store = new MemoryPreferences();
        PreferencesManager first = new PreferencesManager(store);
        first.updateAutosaveMode(AutosaveMode.WEEKLY);
        first.updateFrameRate(false, "30");
        first.updateWatchSpeed(4);
        assertEquals(AutosaveMode.WEEKLY, GameOptions.autosaveMode(), "in use at once");

        GameOptions.reset();
        PreferencesManager second = new PreferencesManager(store);
        GameOptions.load(second);
        assertEquals(AutosaveMode.WEEKLY, second.getAutosaveMode());
        assertEquals(AutosaveMode.WEEKLY, GameOptions.autosaveMode(), "loaded at start-up");
        assertFalse(second.getVSync());
        assertEquals("30", second.getFrameLimit());
        assertEquals(4.0, second.getWatchSpeed());

        second.updateAutosaveMode(AutosaveMode.OFF);
        assertEquals(AutosaveMode.OFF, new PreferencesManager(store).getAutosaveMode());
    }

    @Test
    void damagedValuesFallBack() {
        MemoryPreferences store = new MemoryPreferences();
        store.putString(PreferencesManager.GAME_AUTOSAVE_PREF, "hourly");
        store.putString(PreferencesManager.SETTINGS_FRAME_LIMIT_PREF, "75");
        store.putString(PreferencesManager.GAME_WATCH_SPEED_PREF, "3");
        store.putString(PreferencesManager.SETTINGS_VSYNC_PREF, "garbage");
        PreferencesManager prefs = new PreferencesManager(store);
        assertEquals(AutosaveMode.MONTHLY, prefs.getAutosaveMode());
        assertEquals("0", prefs.getFrameLimit());
        assertEquals(1.0, prefs.getWatchSpeed());
        assertTrue(prefs.getVSync());
        assertEquals(1.0, GameOptions.parseWatchSpeed("x"));
        assertEquals("2", GameOptions.watchSpeedValue(2));
        assertEquals("1", GameOptions.watchSpeedValue(3));
    }

    @Test
    void theFrameRateAskedFor() {
        assertEquals(30, DisplayOptions.foregroundFps("30", true, 144));
        assertEquals(120, DisplayOptions.foregroundFps("120", false, 60));
        assertEquals(144, DisplayOptions.foregroundFps("0", true, 144), "unlimited + VSync follows the monitor");
        assertEquals(0, DisplayOptions.foregroundFps("0", false, 144), "really unlimited");
        assertEquals(0, DisplayOptions.foregroundFps("0", true, 0), "no monitor rate known");
        assertEquals(144, DisplayOptions.foregroundFps(null, true, 144), "unknown = default unlimited");
        assertFalse(DisplayOptions.vsync("disabled"));
        assertFalse(DisplayOptions.vsync("false"));
        assertTrue(DisplayOptions.vsync("enabled"));
    }
}
