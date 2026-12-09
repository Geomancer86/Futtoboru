package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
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
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.BreadcrumbBar;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * UX-01: on the real game screen (the v0.6.1 autumn save), the trail under the top bar names the last pages
 * ("Home > Squad > J. Goodall > Preston North End"), a crumb click goes back to that page, Forward returns to the page
 * Back left, and a page opened after going back empties Forward. The trail stays inside the window at 1280x720,
 * 1920x1080 and 2560x1440, and at the large UI scale.
 */
@Tag("slow")
class BreadcrumbFlowTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    private static final int[][] SIZES = { { 1280, 720 }, { 1920, 1080 }, { 2560, 1440 } };

    private static Futtoboru application;
    private static SaveGame game;
    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void setUp() throws IOException {
        application = new Futtoboru(1888L);
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();

        String text;
        try (InputStream raw = BreadcrumbFlowTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
        UiScale.setSetting(UiScale.AUTO);
        if (loadedVisUi) {
            VisUI.dispose();
        }
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    private static void frame(MainGameScreen screen) {
        screen.render(1 / 60f);
    }

    /** Home, Squad, a player, the club: the trail of the task's example */
    private static MainMenuManager walk(MainGameScreen screen) {
        MainMenuManager menu = screen.menuManager;
        Club preston = game.getCurrentClub();
        Player man = preston.getPlayers().get(0);
        menu.openMenuEntry(GameScreenId.HOME);
        menu.setActiveMainScreen(GameScreenId.MAIN_SQUAD);
        EntityLink.openPlayer(menu, man);
        EntityLink.openClub(menu, preston);
        frame(screen);
        return menu;
    }

    private static BreadcrumbBar bar(MainGameScreen screen) {
        List<Actor> all = new ArrayList<>();
        collect(screen.stage().getRoot(), all);
        for (Actor a : all) {
            if (a instanceof BreadcrumbBar b) {
                return b;
            }
        }
        throw new AssertionError("no breadcrumb bar on the game screen");
    }

    private static Label crumb(BreadcrumbBar bar, int index) {
        return bar.findActor(BreadcrumbBar.CRUMB_PREFIX + index);
    }

    private static void click(Actor actor) {
        for (EventListener l : actor.getListeners()) {
            if (l instanceof ClickListener c) {
                c.clicked(null, 0, 0);
                return;
            }
        }
        throw new AssertionError("no click listener on " + actor.getName());
    }

    private static void press(MainGameScreen screen, String name) {
        List<Actor> all = new ArrayList<>();
        collect(screen.stage().getRoot(), all);
        for (Actor a : all) {
            if (name.equals(a.getName())) {
                for (EventListener l : a.getListeners()) {
                    if (l instanceof ChangeListener c) {
                        c.handle(new ChangeListener.ChangeEvent());
                        return;
                    }
                }
            }
        }
        throw new AssertionError("no button " + name);
    }

    private static void collect(Group group, List<Actor> out) {
        for (Actor child : group.getChildren()) {
            out.add(child);
            if (child instanceof Group g) {
                collect(g, out);
            }
        }
    }

    @Test
    void theTrailNamesThePagesAndTheEntityPagesNameTheirSubject() {
        application.getSession().navigation().reset();
        MainGameScreen screen = new MainGameScreen(application);
        try {
            screen.resize(1280, 720);
            MainMenuManager menu = walk(screen);
            BreadcrumbBar bar = bar(screen);
            Player man = game.getCurrentClub().getPlayers().get(0);
            String name = man.getPerson().getName() + " " + man.getPerson().getLastname();
            assertEquals(name, crumb(bar, 2).getText().toString(), "the player's page is titled with his name");
            assertEquals(game.getCurrentClub().getName(), crumb(bar, 3).getText().toString());
            assertNotNull(crumb(bar, 0), "the trail begins at the menu entry");
            assertTrue(menu.canGoBack());
        } finally {
            screen.dispose();
        }
    }

    @Test
    void aCrumbClickGoesBackAndForwardReturns() {
        application.getSession().navigation().reset();
        MainGameScreen screen = new MainGameScreen(application);
        try {
            screen.resize(1280, 720);
            MainMenuManager menu = walk(screen);
            BreadcrumbBar bar = bar(screen);
            Player man = game.getCurrentClub().getPlayers().get(0);

            click(crumb(bar, 2)); // back to the player's page
            frame(screen);
            assertEquals(GameScreenId.PLAYER_DETAIL, application.getSession().navigation().current());
            assertTrue(menu.canGoForward(), "the club page waits in Forward");
            assertSame(man, menu.getSelectedPlayer());

            press(screen, "nav-forward"); // the top bar's Forward
            frame(screen);
            assertEquals(GameScreenId.CLUB_DETAIL, application.getSession().navigation().current());
            assertFalse(menu.canGoForward());

            assertTrue(menu.goBack());
            assertTrue(menu.goBack());
            assertEquals(GameScreenId.MAIN_SQUAD, application.getSession().navigation().current());
            assertTrue(menu.goForward());
            assertEquals(GameScreenId.PLAYER_DETAIL, application.getSession().navigation().current());
            assertSame(man, menu.getSelectedPlayer(), "Forward selects the player again");
        } finally {
            screen.dispose();
        }
    }

    @Test
    void aPageOpenedAfterGoingBackEmptiesForward() {
        application.getSession().navigation().reset();
        MainGameScreen screen = new MainGameScreen(application);
        try {
            screen.resize(1280, 720);
            MainMenuManager menu = walk(screen);
            assertTrue(menu.goBack());
            assertTrue(menu.canGoForward());
            EntityLink.openClub(menu, game.getCurrentClub());
            frame(screen);
            assertFalse(menu.canGoForward());
        } finally {
            screen.dispose();
        }
    }

    @Test
    void theTrailStaysInsideTheWindowAtEverySizeAndAtLargeUiScale() {
        float[] scales = { UiScale.AUTO, 2f };
        for (float scale : scales) {
            for (int[] size : SIZES) {
                UiScale.setSetting(scale);
                graphics.set(size[0], size[1]);
                application.getSession().navigation().reset();
                MainGameScreen screen = new MainGameScreen(application);
                try {
                    screen.resize(size[0], size[1]);
                    walk(screen);
                    frame(screen);
                    BreadcrumbBar bar = bar(screen);
                    String where = size[0] + "x" + size[1] + " scale " + scale;
                    float stageW = screen.stage().getWidth();
                    Vector2 p = bar.localToStageCoordinates(new Vector2(0, 0));
                    assertTrue(p.x >= -1f && p.x + bar.getWidth() <= stageW + 1f, "the bar leaves the window at " + where);
                    for (int i = 0; i < 4; i++) {
                        Label c = crumb(bar, i);
                        assertNotNull(c, "crumb " + i + " at " + where);
                        Vector2 q = c.localToStageCoordinates(new Vector2(0, 0));
                        assertTrue(c.getWidth() > 0f, "crumb " + i + " has no width at " + where);
                        assertTrue(q.x >= -1f && q.x + c.getWidth() <= stageW + 1f, "crumb " + i + " is outside the window at " + where);
                    }
                    assertTrue(crumb(bar, 3).getWidth() > 20f, "the current page keeps room at " + where);
                } finally {
                    screen.dispose();
                    UiScale.setSetting(UiScale.AUTO);
                }
            }
        }
    }
}
