package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * ARG67R-13 (D31): a manager dismissed with no club can still open the player page, the match hub and the team sheet
 * from it (they used to throw on the missing club).
 */
@Tag("slow")
class NoClubScreensTest {

    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static Futtoboru application;
    private static String saveText;

    @BeforeAll
    static void setUp() throws Exception {
        application = new Futtoboru(1888L);
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
        try (InputStream raw = NoClubScreensTest.class.getClassLoader()
                .getResourceAsStream("saves/v0.6.1_1888-89_autumn.json.gz");
                InputStream in = new GZIPInputStream(raw)) {
            saveText = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        GdxNativesLoader.load();
        GL20 gl = HeadlessGl.fineGl();
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        Gdx.graphics = graphics;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
        }
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        graphics.set(1280, 720);
    }

    @AfterAll
    static void tearDown() {
        MatchEngines.reset();
    }

    @Test
    void playerPageMatchHubAndTeamSheetOpenWithNoClub() {
        SaveGame game = SaveCodec.decode(saveText).getGame();
        NewGameFixture.pinInstant(game);
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
        Club preston = game.getCurrentClub();
        Match match = preston.getScheduledMatches().stream()
                .filter(m -> m != null && m.getHomeClubId() != null && m.getAwayClubId() != null
                        && m.getMatchDateTime() != null)
                .findFirst().orElseThrow();
        Player player = preston.getPlayers().get(0);
        game.getOwner().setCurrentClubId(null);
        assertNull(game.getCurrentClub(), "dismissed: no club");
        MainGameScreen screen = new MainGameScreen(application);
        try {
            screen.resize(1280, 720);
            screen.render(1 / 60f);
            MainMenuManager menu = screen.menuManager;
            assertDoesNotThrow(() -> {
                menu.setSelectedPlayer(player);
                menu.setActiveMainScreen(GameScreenId.PLAYER_DETAIL);
                screen.render(1 / 60f);
            }, "player page");
            assertDoesNotThrow(() -> {
                menu.showMatchPreview(match);
                screen.render(1 / 60f);
            }, "match hub");
            assertDoesNotThrow(() -> {
                menu.showMatchPreview(null); // no club, no next match of his own
                screen.render(1 / 60f);
            }, "match hub with no fixture");
            assertDoesNotThrow(() -> {
                menu.openTeamSheet();
                screen.render(1 / 60f);
            }, "team sheet from the match hub");
            assertDoesNotThrow(() -> {
                menu.openMenuEntry(GameScreenId.MAIN_SQUAD);
                screen.render(1 / 60f);
            }, "squad");
            assertNotNull(screen.stage());
        } finally {
            screen.dispose();
        }
    }
}
