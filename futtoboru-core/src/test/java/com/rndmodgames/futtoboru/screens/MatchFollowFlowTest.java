package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.GameOptions.FollowMode;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewScreenTable;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * MD-01e (D46): the hub's main button offers how to follow the match, on the real game screen, headless, on the
 * v0.6.1 save. The remembered way is offered first; Result only goes straight to the report, Minute by minute starts
 * the ticker, Watch is disabled with a why on the instant engine and opens the match screen on the new one; each
 * press is remembered; the top bar's Match Result (Space) is one press that uses the remembered way.
 */
@Tag("slow")
class MatchFollowFlowTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";

    private static Futtoboru application;
    private static SaveGame game;
    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void setUp() throws IOException {
        // POST-01: a forced seed, so a frozen or waterlogged ground never postpones a match at random (tests that sweep seeds call setSeed)
        application = new Futtoboru(1888L);
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();

        String text;
        try (InputStream raw = MatchFollowFlowTest.class.getClassLoader().getResourceAsStream(SAVE)) {
            assertNotNull(raw, SAVE + " is missing");
            try (InputStream in = new GZIPInputStream(raw)) {
                text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        game = result.getGame();
        // E06-FLIP: the old fixture switched to ECS on load (D53 C-6); pinned back to the instant result, whose
        // disabled Watch step 1 checks (step 4 selects the ECS engine itself)
        NewGameFixture.pinInstant(game);
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();

        GdxNativesLoader.load();
        previousGl = Gdx.gl;
        previousGraphics = Gdx.graphics;
        GL20 gl = HeadlessGl.fineGl();
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        Gdx.graphics = graphics;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        graphics.set(1280, 720);
    }

    @AfterAll
    static void tearDown() {
        MatchEngines.reset();
        GameOptions.reset();
        if (loadedVisUi) {
            VisUI.dispose();
        }
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    /** the club's next match to play (the one Play match plays: the earliest scheduled), on its morning */
    private static Match toMatchDay(Club club) {
        Match next = club.getScheduledMatches().stream()
                .filter(m -> m != null && m.getMatchDateTime() != null && !Boolean.TRUE.equals(m.getIsPlayed()))
                .min(Comparator.comparing(Match::getMatchDateTime)).orElse(null);
        assertNotNull(next, "a match to come");
        assertNotNull(next.getHomeClubId(), "both sides known");
        assertNotNull(next.getAwayClubId(), "both sides known");
        game.setGameDate(next.getMatchDateTime().toLocalDate().atTime(8, 0));
        return next;
    }

    @Test
    void eachWayToFollowOpensItsScreen() {
        MatchEngines.select(MatchEngine.INSTANT);
        GameOptions.setFollowMode(FollowMode.RESULT);
        Club club = game.getCurrentClub();
        MainGameScreen screen = new MainGameScreen(application);
        try {
            screen.resize(1280, 720);
            frame(screen);
            MainMenuManager menu = screen.menuManager;

            // 1. Result only, remembered: offered first; Watch disabled with a why on the instant engine
            Match first = toMatchDay(club);
            openHub(screen, first);
            assertFirst(screen, FollowMode.RESULT);
            Button watch = follow(screen, FollowMode.WATCH);
            assertTrue(watch.isDisabled(), "Watch needs the New (beta) engine");
            assertTrue(hasTooltip(watch), "and says why");
            press(watch);
            frame(screen);
            assertEquals(GameScreenId.MATCH_PREVIEW, current(), "a disabled Watch opens nothing");
            assertFalse(screen.watching());

            press(follow(screen, FollowMode.RESULT));
            frame(screen);
            assertTrue(Boolean.TRUE.equals(first.getIsPlayed()), "the match is played");
            assertEquals(GameScreenId.MATCH_RESULT, current(), "Result only: the report");
            assertFalse(menu.skipMatchTicker(), "no ticker");
            assertEquals(FollowMode.RESULT, GameOptions.followMode());

            // 2. Minute by minute: the ticker, and it is remembered (offered first next time)
            Match second = toMatchDay(club);
            openHub(screen, second);
            assertFirst(screen, FollowMode.RESULT);
            press(follow(screen, FollowMode.TICKER));
            frame(screen);
            assertTrue(Boolean.TRUE.equals(second.getIsPlayed()));
            assertEquals(GameScreenId.MATCH_RESULT, current(), "Minute by minute: the result screen");
            assertTrue(menu.skipMatchTicker(), "with the ticker running");
            assertEquals(FollowMode.TICKER, GameOptions.followMode(), "remembered");

            // 3. the top bar's Match Result (Space) is one press, the remembered way: minute by minute
            Match third = toMatchDay(club);
            openHub(screen, third);
            assertFirst(screen, FollowMode.TICKER);
            menu.getTopMenu().matchPreview(); // the bar's main action is Match Result now
            frame(screen);
            assertTrue(menu.getTopMenu().pressPrimary(), "Space plays the match");
            frame(screen);
            assertTrue(Boolean.TRUE.equals(third.getIsPlayed()));
            assertEquals(GameScreenId.MATCH_RESULT, current());
            assertTrue(menu.skipMatchTicker(), "the remembered way: minute by minute");

            // 4. Watch on the new engine: offered and live, opens the match screen, remembered
            MatchEngines.select(MatchEngine.ECS);
            Match fourth = toMatchDay(club);
            openHub(screen, fourth);
            assertFirst(screen, FollowMode.TICKER);
            Button live = follow(screen, FollowMode.WATCH);
            assertFalse(live.isDisabled(), "Watch with the New (beta) engine");
            press(live);
            frame(screen);
            assertTrue(screen.watching(), "Watch: the match screen");
            assertEquals(FollowMode.WATCH, GameOptions.followMode(), "remembered");
        } finally {
            screen.dispose();
            MatchEngines.reset();
        }
    }

    private static void openHub(MainGameScreen screen, Match match) {
        application.getSession().navigation().reset();
        screen.menuManager.openMenuEntry(GameScreenId.HOME);
        screen.menuManager.showMatchPreview(match);
        frame(screen);
        assertEquals(GameScreenId.MATCH_PREVIEW, current(), "the hub");
    }

    /** {@code mode} is the hub's first choice: before the others in its row */
    private static void assertFirst(MainGameScreen screen, FollowMode mode) {
        Actor firstChoice = follow(screen, mode);
        int at = firstChoice.getParent().getChildren().indexOf(firstChoice, true);
        for (FollowMode other : FollowMode.values()) {
            if (other != mode) {
                Actor b = follow(screen, other);
                assertTrue(at < b.getParent().getChildren().indexOf(b, true), mode + " before " + other);
            }
        }
    }

    private static Button follow(MainGameScreen screen, FollowMode mode) {
        Button b = screen.stage().getRoot().findActor(MatchPreviewScreenTable.FOLLOW_NAME + mode.name());
        assertNotNull(b, "the hub offers " + mode);
        return b;
    }

    private static GameScreenId current() {
        return application.getSession().navigation().current();
    }

    /** a press as the player makes it: a disabled button does nothing */
    private static void press(Button button) {
        assertNotNull(button);
        if (button.isDisabled()) {
            return;
        }
        button.fire(new ChangeEvent());
    }

    private static boolean hasTooltip(Actor actor) {
        for (EventListener listener : actor.getListeners()) {
            if (listener.getClass().getName().contains("Tooltip")) {
                return true;
            }
        }
        return false;
    }

    private static void frame(MainGameScreen screen) {
        screen.render(1 / 60f);
    }
}
