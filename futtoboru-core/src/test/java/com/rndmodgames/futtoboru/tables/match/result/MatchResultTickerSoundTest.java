package com.rndmodgames.futtoboru.tables.match.result;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.audio.AudioCues;
import com.rndmodgames.futtoboru.audio.FakeAudioBackend;
import com.rndmodgames.futtoboru.audio.GameAudio;
import com.rndmodgames.futtoboru.audio.Mixer;
import com.rndmodgames.futtoboru.audio.SoundLevels;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.system.GameOptions;

/**
 * SND-11, headless (a no-op GL, a recording audio backend): the result screen's minute ticker plays the kick-off
 * whistle as it starts and the full-time whistle on Skip; "Result only" (no ticker) plays nothing (D77 Q5 A).
 */
class MatchResultTickerSoundTest extends BaseTest {

    private static boolean loadedVisUi;

    private FakeAudioBackend backend;
    private Mixer mixer;
    private Match match;
    private final long[] now = { 0 };

    @BeforeAll
    static void noOpGl() {
        GL20 gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void dropGl() {
        if (loadedVisUi) {
            VisUI.dispose(false);
        }
        Gdx.gl = null;
        Gdx.gl20 = null;
    }

    private static Object defaultOf(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == float.class) {
            return 0f;
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == double.class) {
            return 0d;
        }
        return type == String.class ? "" : null;
    }

    @BeforeEach
    void world() {
        GameOptions.reset();
        backend = new FakeAudioBackend(() -> now[0]);
        mixer = GameAudio.start(backend, () -> now[0], () -> true, SoundLevels.defaults());
        application.setSeed(1888L);
        EngineTestWorld world = new EngineTestWorld(application, 2);
        world.game.setSeed(1888L);
        Club home = world.club(0);
        Club away = world.club(1);
        match = world.leagueMatch(home, away);
        match.setMatchDateTime(LocalDateTime.of(1888, 12, 8, 15, 0));
        EngineTestWorld.score(match, 1, 0);
        match.getHomeScorerIds().add(home.getPlayers().get(0).getPerson().getId());
        match.getHomeGoalMinutes().add(30);
        home.getScheduledMatches().remove(match);
        away.getScheduledMatches().remove(match);
        home.getPlayedMatches().add(match);
        away.getPlayedMatches().add(match);
    }

    @AfterEach
    void stop() {
        GameAudio.stop();
        GameOptions.reset();
    }

    private MatchResultScreenTable screen(boolean ticker) {
        MatchResultScreenTable screen = new MatchResultScreenTable(application);
        screen.setSelectedMatch(match);
        if (ticker) {
            screen.playTickerNext();
        }
        screen.updateDynamicComponents();
        return screen;
    }

    @Test
    void theTickerStartsWithTheKickOffWhistleAndSkipBlowsFullTime() {
        MatchResultScreenTable screen = screen(true);
        assertTrue(screen.tickerRunning());
        assertEquals(1, mixer.activeVoices(AudioCues.WHISTLE_SHORT), "the kick-off whistle");
        assertEquals(1, backend.calls("play").size());

        now[0] += 5000; // the kick-off whistle is over
        screen.skipTicker();
        assertFalse(screen.tickerRunning());
        assertEquals(1, mixer.activeVoices(AudioCues.WHISTLE_FULL), "the full-time whistle on Skip");
        assertEquals(2, backend.calls("play").size(), "no roar for the goal Skip jumped over");

        now[0] += 5000;
        screen.updateDynamicComponents(); // the report: no more sounds
        screen.act(1f);
        assertEquals(2, backend.calls("play").size());
    }

    @Test
    void resultOnlyPlaysNothing() {
        MatchResultScreenTable screen = screen(false);
        screen.act(1f);
        assertFalse(screen.tickerRunning());
        assertTrue(backend.calls("play").isEmpty());
    }
}
