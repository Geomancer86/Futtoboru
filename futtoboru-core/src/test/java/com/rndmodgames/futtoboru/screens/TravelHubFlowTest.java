package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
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
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.StandingOrder;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.tables.match.preview.CaptainOrders;
import com.rndmodgames.futtoboru.engine.morale.DressingRoomWord;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.match.preview.MatchHub;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewScreenTable;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MD-01a (D46): the match hub on the real game screen, headless, on the v0.6.1 save moved to the morning of Preston's
 * next match. The preview shows the four steps; the team sheet opens from step 2 with a "Back to the match" bar,
 * which returns to the hub, any number of times; Back (the mouse's Back button) does the same; the steps still coming
 * are disabled with a tooltip and open nothing; MD-01d: step 4 opens the word card in place; with nothing touched, Play match is one press away.
 */
/**
 * TRAVEL-01 (D46): the Travel strip on the match hub before an away match, on the real game screen, headless: shown
 * for an away match only, with the plan in force, its cost and a word and stars for how fresh the men arrive; opens a
 * card of plans, a press chooses one for this match, "the usual way" sets the club's policy; a home match has none.
 */
@Tag("slow")
class TravelHubFlowTest {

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
        try (InputStream raw = TravelHubFlowTest.class.getClassLoader().getResourceAsStream(SAVE)) {
            assertNotNull(raw, SAVE + " is missing");
            try (InputStream in = new GZIPInputStream(raw)) {
                text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        game = result.getGame();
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
        if (loadedVisUi) {
            VisUI.dispose();
        }
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    private static Match matchWhere(Club club, boolean away) {
        for (Match m : club.getScheduledMatches()) {
            if (m != null && m.getHomeClubId() != null && m.getAwayClubId() != null
                    && !Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null
                    && club.getId().equals(away ? m.getAwayClubId() : m.getHomeClubId())) {
                return m;
            }
        }
        return null;
    }

    private static MainGameScreen open(Match match) {
        game.setGameDate(match.getMatchDateTime().toLocalDate().atTime(8, 0));
        application.getSession().navigation().reset();
        MainGameScreen screen = new MainGameScreen(application);
        screen.resize(1280, 720);
        frame(screen);
        screen.menuManager.openMenuEntry(GameScreenId.HOME);
        screen.menuManager.showMatchPreview(match);
        frame(screen);
        return screen;
    }

    @Test
    void anAwayMatchHasATravelStripThatChoosesAPlan() {
        Club mine = game.getCurrentClub();
        Match match = matchWhere(mine, true);
        assertNotNull(match, "Preston have an away match to come");
        MainGameScreen screen = open(match);
        try {
            Group root = screen.stage().getRoot();
            assertNotNull(root.findActor("hub-travel-strip"), "the Travel strip");
            VisLabel line = root.findActor("hub-travel-line");
            assertNotNull(line);
            assertTrue(line.getText().toString().contains("hours on the road"), line.getText().toString());
            assertTrue(countStars(root) > 0, "stars on the strip");
            assertNull(root.findActor("hub-travel-card"), "closed at first");

            press(root.findActor("hub-travel"));
            frame(screen);
            assertNotNull(screen.stage().getRoot().findActor("hub-travel-card"), "the plans");
            assertNotNull(screen.stage().getRoot().findActor("hub-travel-third:day"));
            assertNotNull(screen.stage().getRoot().findActor("hub-travel-third:night"));

            press(screen.stage().getRoot().findActor("hub-travel-third:night"));
            frame(screen);
            assertEquals("third:night", match.getAwayTravel(), "kept on the match");
            assertNull(screen.stage().getRoot().findActor("hub-travel-card"), "card closed");
            line = screen.stage().getRoot().findActor("hub-travel-line");
            assertTrue(line.getText().toString().contains("the night before"), line.getText().toString());

            press(screen.stage().getRoot().findActor("hub-travel"));
            frame(screen);
            press(screen.stage().getRoot().findActor("hub-travel-standing"));
            frame(screen);
            assertEquals("third:night", mine.getTravelPolicy(), "the club's usual way");
            assertNotNull(screen.stage().getRoot().findActor("hub-travel-card"));
        } finally {
            match.setAwayTravel(null);
            mine.setTravelPolicy(null);
            screen.dispose();
        }
    }

    @Test
    void aHomeMatchHasNoTravelStrip() {
        Match match = matchWhere(game.getCurrentClub(), false);
        assertNotNull(match, "Preston have a home match to come");
        MainGameScreen screen = open(match);
        try {
            assertNull(screen.stage().getRoot().findActor("hub-travel-strip"));
            assertNotNull(screen.stage().getRoot().findActor(MatchPreviewScreenTable.HUB_STEP_NAME
                    + MatchHub.Step.TEAM_SHEET.name()), "the hub itself is there");
        } finally {
            screen.dispose();
        }
    }

    private static int countStars(Group group) {
        List<Actor> all = new ArrayList<>();
        collect(group, all);
        int n = 0;
        for (Actor a : all) {
            if (a instanceof com.rndmodgames.futtoboru.tables.recruitment.StarRating) {
                n++;
            }
        }
        return n;
    }

    private static void collect(Group group, List<Actor> out) {
        for (Actor child : group.getChildren()) {
            out.add(child);
            if (child instanceof Group) {
                collect((Group) child, out);
            }
        }
    }

    private static void press(Button button) {
        assertNotNull(button);
        if (!button.isDisabled()) {
            button.fire(new ChangeEvent());
        }
    }

    private static void frame(MainGameScreen screen) {
        screen.render(1 / 60f);
    }
}
