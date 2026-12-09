package com.rndmodgames.futtoboru;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.MemoryPreferences;
import com.rndmodgames.PreferencesManager;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.match.ecs.view.LabelPass;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.GameOptions.FollowMode;
import com.rndmodgames.futtoboru.system.GameOptions.StopRule;
import com.rndmodgames.futtoboru.system.GameOptions.TickerMode;
import com.rndmodgames.futtoboru.system.GameOptions.TickerSpeed;

/**
 * FIX-PREFS guard: tests never touch the machine's saved preferences. Option writes through the game's own paths
 * ({@link PreferencesManager} updates, {@link GameOptions}) leave the real preferences file byte-identical, and a
 * fresh game sees the game's defaults whatever the machine saved (an "ecs" engine, a ticker follow mode...).
 */
class TestPreferencesIsolationTest {

    private static Futtoboru application;
    /** the real file's bytes before the class ran; null when the machine has none */
    private static byte[] before;

    @BeforeAll
    static void start() throws IOException {
        assertTrue(PreferencesManager.inMemory(), "the test run must keep preferences in memory");
        before = realBytes();

        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        application = new Futtoboru(1888L);
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
    }

    @AfterAll
    static void stop() throws IOException {
        GameOptions.reset();
        MatchEngines.reset();
        assertArrayEquals(before, realBytes(), "the real preferences file changed during the test class");
    }

    private static byte[] realBytes() throws IOException {
        File file = PreferencesManager.preferencesFile();
        return file.exists() ? Files.readAllBytes(file.toPath()) : null;
    }

    @Test
    void realFileIsWhereTheBackendKeepsIt() {
        File backend = Gdx.files.external(PreferencesManager.PREFERENCES_DIR + PreferencesManager.PREFERENCES_NAME)
                .file();
        assertEquals(backend.getAbsoluteFile(), PreferencesManager.preferencesFile().getAbsoluteFile());
    }

    @Test
    void theGameAndTheDebugLogUseMemoryPreferences() {
        assertTrue(application.preferences.prefs instanceof MemoryPreferences);
        assertTrue(PreferencesManager.open() instanceof MemoryPreferences); // DebugLogManager's way in
    }

    @Test
    void optionWritesNeverReachTheRealFile() throws IOException {
        PreferencesManager prefs = application.preferences;
        prefs.updateFollowMode(FollowMode.RESULT);
        prefs.updateTickerMode(TickerMode.KEY);
        prefs.updateTickerSpeed(TickerSpeed.FAST);
        prefs.updateFeedLevel(MatchEventLevel.FULL);
        prefs.updateLabelMode(LabelPass.Mode.values()[LabelPass.Mode.values().length - 1]);
        prefs.updateShowFigures(true);
        prefs.updateStopRule(StopRule.INJURIES, false);
        prefs.updateMatchEngine("ecs");
        prefs.updateReducedMotion(true);
        prefs.updateUiScale(2f);
        prefs.updateScreenResolution("1920x1080");
        prefs.updateMasterSoundLevel(0.1f);
        GameOptions.setFollowMode(FollowMode.WATCH);
        GameOptions.setTickerSpeed(TickerSpeed.SLOW);
        prefs.saveUserPreferences();

        assertEquals(FollowMode.RESULT, prefs.getFollowMode(), "written to the memory preferences");
        assertArrayEquals(before, realBytes(), "a write reached the real preferences file");
        GameOptions.reset();
        MatchEngines.reset();
    }

    @Test
    void aFreshGameSeesTheDefaults() {
        application.preferences.updateFollowMode(FollowMode.RESULT); // an earlier test's leftover
        PreferencesManager fresh = new PreferencesManager();
        GameOptions.load(fresh);

        assertEquals(GameOptions.DEFAULT_FOLLOW_MODE, fresh.getFollowMode());
        assertEquals(GameOptions.DEFAULT_TICKER_MODE, fresh.getTickerMode());
        assertEquals(GameOptions.DEFAULT_TICKER_SPEED, fresh.getTickerSpeed());
        assertEquals(GameOptions.DEFAULT_FEED_LEVEL, fresh.getFeedLevel());
        assertEquals(LabelPass.Mode.BALL, fresh.getLabelMode());
        assertEquals("instant", fresh.getMatchEngine());
        assertFalse(fresh.getShowFigures());
        assertFalse(fresh.getReducedMotion());
        assertNull(fresh.prefs.getString(PreferencesManager.SETTINGS_UI_SCALE_PREF, null));
        for (StopRule rule : StopRule.values()) {
            assertTrue(fresh.getStopRule(rule.id()), rule.id());
        }
        assertEquals(GameOptions.DEFAULT_FOLLOW_MODE, GameOptions.followMode());
        assertEquals(GameOptions.DEFAULT_TICKER_SPEED, GameOptions.tickerSpeed());
        assertFalse(GameOptions.showFigures());
        GameOptions.reset();
    }
}
