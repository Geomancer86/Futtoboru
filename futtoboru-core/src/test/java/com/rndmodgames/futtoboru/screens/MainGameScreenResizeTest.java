package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.nio.IntBuffer;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.backends.headless.mock.graphics.MockGraphics;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * PT1-03: the real game screen, built headless (a GL that answers "fine" to everything), resized 1280x720 to
 * 2560x1440 and back, a maximized 2560x1377 and 1920x1080, with UI scale Auto (100% and 200% monitors) and fixed 1x
 * and 2x: the window table fills the stage and the top bar, the menu and the content panel stay inside it, at its
 * edges. A skin made stale by a new scale is rebuilt the way the game does it (a new screen).
 */
@Tag("slow")
class MainGameScreenResizeTest {

    private static final int[][] SIZES = { { 1280, 720 }, { 2560, 1440 }, { 1280, 720 }, { 2560, 1377 },
            { 1920, 1080 }, { 2560, 1440 }, { 1280, 720 } };

    private static Futtoboru application;
    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final SizedGraphics graphics = new SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void setUp() {
        application = new Futtoboru();
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
        NewGameFixture.newGame(application);

        GdxNativesLoader.load();
        previousGl = Gdx.gl;
        previousGraphics = Gdx.graphics;
        GL20 gl = fineGl();
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        Gdx.graphics = graphics;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void tearDown() {
        if (loadedVisUi) {
            VisUI.dispose();
        }
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    @Test
    void autoOnAHundredPercentMonitorFillsEveryWindow() {
        walk(UiScale.AUTO, 1f);
    }

    @Test
    void autoOnATwoHundredPercentMonitorFillsEveryWindow() {
        walk(UiScale.AUTO, 2f);
    }

    @Test
    void fixedOneXFillsEveryWindow() {
        walk(1f, 1f);
    }

    @Test
    void fixedTwoXFillsEveryWindow() {
        walk(2f, 1f);
    }

    @Test
    void aWindowSizeThatNeverReachedResizeIsStillRefitted() {
        UiScale.setSetting(1f);
        UiScale.setSystemScale(1f);
        graphics.set(1280, 720);
        MainGameScreen screen = new MainGameScreen(application);
        try {
            screen.resize(1280, 720);
            screen.render(1 / 60f);
            graphics.set(2400, 1300); // maximized, the host never called resize
            assertTrue(MainGameScreen.needsRefit(screen.stage(), 2400, 1300));
            assertFalse(MainGameScreen.needsRefit(screen.stage(), 0, 0), "minimized never counts");
            screen.render(1 / 60f);
            assertFalse(MainGameScreen.needsRefit(screen.stage(), 2400, 1300));
            assertFits(screen, 2400, 1300, "never resized");
        } finally {
            screen.dispose();
        }
    }

    /** FIX-PERC-NAV: a screen built anew opens on Home, not on a man's page whose subject only the old screen held */
    @Test
    void aNewScreenOpensOnHomeNotOnTheOldScreensPlayerPage() {
        UiScale.setSetting(1f);
        UiScale.setSystemScale(1f);
        graphics.set(1280, 720);
        com.rndmodgames.futtoboru.system.SaveGame game = application.getSession().getGame();
        MainGameScreen first = new MainGameScreen(application);
        try {
            first.menuManager.setSelectedPlayer(game.getCurrentClub().getPlayers().get(0));
            first.menuManager.setActiveMainScreen(com.rndmodgames.futtoboru.menu.GameScreenId.PLAYER_DETAIL);
            assertEquals(com.rndmodgames.futtoboru.menu.GameScreenId.PLAYER_DETAIL,
                    application.getSession().navigation().current());
        } finally {
            first.dispose();
        }
        graphics.set(1920, 1080);
        MainGameScreen second = new MainGameScreen(application);
        try {
            assertEquals(com.rndmodgames.futtoboru.menu.GameScreenId.HOME,
                    application.getSession().navigation().current(), "no page of the old screen's subject");
            second.resize(1920, 1080);
            second.render(1 / 60f);
        } finally {
            second.dispose();
        }
        assertEquals(com.rndmodgames.futtoboru.menu.GameScreenId.HOME, com.rndmodgames.futtoboru.menu.MenuEntries
                .openingScreen(com.rndmodgames.futtoboru.menu.GameScreenId.PLAYER_DETAIL));
        assertEquals(com.rndmodgames.futtoboru.menu.GameScreenId.MAIN_SQUAD, com.rndmodgames.futtoboru.menu.MenuEntries
                .openingScreen(com.rndmodgames.futtoboru.menu.GameScreenId.MAIN_SQUAD));
    }

    private void walk(float setting, float systemScale) {
        UiScale.setSetting(setting);
        UiScale.setSystemScale(systemScale);
        graphics.set(SIZES[0][0], SIZES[0][1]);
        MainGameScreen screen = new MainGameScreen(application);
        try {
            for (int[] size : SIZES) {
                String where = size[0] + "x" + size[1] + " setting " + setting + " monitor " + systemScale;
                graphics.set(size[0], size[1]);
                screen.resize(size[0], size[1]);
                if (screen.isStale()) {
                    // what the posted rebuild does: a new game screen with the skin of the new scale
                    screen.dispose();
                    screen = new MainGameScreen(application);
                    screen.resize(size[0], size[1]);
                }
                screen.render(1 / 60f);
                assertFits(screen, size[0], size[1], where);
            }
        } finally {
            screen.dispose();
        }
    }

    private static void assertFits(MainGameScreen screen, int width, int height, String where) {
        Stage stage = screen.stage();
        float scale = UiScale.currentScale();
        assertTrue(width / scale >= UiScale.MIN_WIDTH && height / scale >= UiScale.MIN_HEIGHT,
                where + ": scale " + scale + " leaves less than 1280x720");
        assertEquals(width / scale, stage.getWidth(), 0.5f, where + ": stage width");
        assertEquals(height / scale, stage.getHeight(), 0.5f, where + ": stage height");

        Actor[] parts = screen.windowParts();
        float[] root = bounds(parts[0]);
        assertEquals(0f, root[0], 0.5f, where + ": root x");
        assertEquals(0f, root[1], 0.5f, where + ": root y");
        assertEquals(stage.getWidth(), root[2], 0.5f, where + ": root right");
        assertEquals(stage.getHeight(), root[3], 0.5f, where + ": root top");

        String[] names = { "root", "top bar", "menu", "content" };
        for (int i = 1; i < parts.length; i++) {
            float[] b = bounds(parts[i]);
            assertTrue(b[0] >= -0.5f && b[1] >= -0.5f && b[2] <= stage.getWidth() + 0.5f
                    && b[3] <= stage.getHeight() + 0.5f, where + ": " + names[i] + " past an edge " + java.util.Arrays.toString(b)
                    + " in " + stage.getWidth() + "x" + stage.getHeight());
            assertTrue(b[2] > b[0] && b[3] > b[1], where + ": " + names[i] + " has no size");
        }
        // the parts reach the window's edges (inside the window padding)
        float gap = UiTheme.size("game.gap");
        float[] top = bounds(parts[1]);
        float[] menu = bounds(parts[2]);
        float[] content = bounds(parts[3]);
        assertEquals(stage.getHeight() - gap, top[3], 1f, where + ": top bar at the top");
        assertEquals(stage.getWidth() - gap, top[2], 1f, where + ": top bar across");
        assertEquals(gap, menu[0], 1f, where + ": menu at the left");
        assertEquals(stage.getWidth() - gap, content[2], 1f, where + ": content to the right edge");
        assertEquals(gap, content[1], 1f, where + ": content to the bottom edge");
    }

    /** left, bottom, right, top in stage coordinates */
    private static float[] bounds(Actor actor) {
        Vector2 low = actor.localToStageCoordinates(new Vector2(0, 0));
        Vector2 high = actor.localToStageCoordinates(new Vector2(actor.getWidth(), actor.getHeight()));
        return new float[] { low.x, low.y, high.x, high.y };
    }

    /** headless graphics with a window size (the mock answers 0) */
    private static final class SizedGraphics extends MockGraphics {
        private int width;
        private int height;

        void set(int w, int h) {
            width = w;
            height = h;
        }

        @Override
        public int getWidth() {
            return width;
        }

        @Override
        public int getHeight() {
            return height;
        }

        @Override
        public int getBackBufferWidth() {
            return width;
        }

        @Override
        public int getBackBufferHeight() {
            return height;
        }
    }

    /** a GL that does nothing and says yes: shaders compile and link, objects get a name, no errors */
    private static GL20 fineGl() {
        return (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> {
                    String name = method.getName();
                    if (("glGetShaderiv".equals(name) || "glGetProgramiv".equals(name)) && args[2] instanceof IntBuffer) {
                        int pname = (Integer) args[1];
                        ((IntBuffer) args[2]).put(0,
                                pname == GL20.GL_COMPILE_STATUS || pname == GL20.GL_LINK_STATUS ? 1 : 0);
                        return null;
                    }
                    if ("glGetIntegerv".equals(name) && args[1] instanceof IntBuffer) {
                        IntBuffer out = (IntBuffer) args[1];
                        out.put(0, 4096);
                        return null;
                    }
                    Class<?> type = method.getReturnType();
                    if (type == boolean.class) {
                        return false;
                    }
                    if (type == int.class) {
                        if ("glGetError".equals(name)) {
                            return 0;
                        }
                        if ("glCheckFramebufferStatus".equals(name)) {
                            return GL20.GL_FRAMEBUFFER_COMPLETE;
                        }
                        return 1;
                    }
                    if (type == float.class) {
                        return 0f;
                    }
                    if (type == String.class) {
                        return "";
                    }
                    return null;
                });
    }
}
