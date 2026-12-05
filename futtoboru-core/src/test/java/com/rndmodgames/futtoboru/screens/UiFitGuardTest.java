package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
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
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.ui.UiFit;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * QOL2-U2 guard: the data tables of the club browser, retained list, squad (players and team sheet), candidates, match
 * history and the league detail (the reference) are built headless on the v0.6.1 save at 1280x720 (UI scale Auto) and
 * 2560x1440 at 1x. For every scroll pane on the screen, no cell may lie outside the pane's viewport horizontally (a
 * pane that scrolls sideways must be open at its left edge, and the actors it marks with {@link UiFit#SCROLLS} are the
 * columns that scroll on purpose). Fix a finding with {@link UiFit}, never with a per-label patch.
 */
@Tag("slow")
class UiFitGuardTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    private static final float[][] SIZES = { { UiScale.AUTO, 1f, 1280, 720 }, { 1f, 1f, 2560, 1440 } };
    private static final float TOLERANCE = 1.5f;

    private static Futtoboru application;
    private static SaveGame game;
    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void setUp() throws IOException {
        application = new Futtoboru();
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
        String text;
        try (InputStream raw = UiFitGuardTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
    void noCellLiesOutsideItsViewport() {
        List<String> findings = new ArrayList<>();
        for (float[] size : SIZES) {
            String config = (int) size[2] + "x" + (int) size[3] + " ";
            UiScale.setSetting(size[0]);
            UiScale.setSystemScale(size[1]);
            graphics.set((int) size[2], (int) size[3]);
            MainGameScreen screen = new MainGameScreen(application);
            try {
                screen.resize((int) size[2], (int) size[3]);
                screen.render(1 / 60f);
                check(findings, config + "league detail (reference)", screen,
                        m -> m.setActiveMainScreen(GameScreenId.LEAGUE_DETAIL));
                check(findings, config + "club browser", screen, m -> m.setActiveMainScreen(GameScreenId.CLUB_BROWSER));
                check(findings, config + "retained list", screen, m -> m.setActiveMainScreen(GameScreenId.RETAINED_LIST));
                check(findings, config + "squad players", screen, m -> m.openMenuEntry(GameScreenId.MAIN_SQUAD));
                check(findings, config + "team sheet", screen, MainMenuManager::openTeamSheet);
                check(findings, config + "candidates", screen, m -> m.setActiveMainScreen(GameScreenId.CANDIDATES));
                check(findings, config + "match history", screen, m -> m.setActiveMainScreen(GameScreenId.MATCH_HISTORY));
            } finally {
                screen.dispose();
            }
        }
        if (!findings.isEmpty()) {
            fail(findings.size() + " finding(s):\n  " + String.join("\n  ", findings));
        }
    }

    private static void check(List<String> findings, String label, MainGameScreen screen,
            Consumer<MainMenuManager> how) {
        how.accept(screen.menuManager);
        screen.render(1 / 60f);
        screen.render(1 / 60f);
        List<ScrollPane> panes = new ArrayList<>();
        panes(screen.stage().getRoot(), panes);
        if (panes.isEmpty()) {
            findings.add(label + ": no scroll pane on the screen (is it open?)");
        }
        for (ScrollPane pane : panes) {
            Actor widget = pane.getActor();
            if (widget == null) {
                continue;
            }
            float viewport = pane.getScrollWidth();
            if (pane.getScrollX() > 0.5f) {
                findings.add(label + ": a pane opened scrolled sideways (" + pane.getScrollX() + ")");
            }
            List<String> outside = new ArrayList<>();
            walk(widget, widget, viewport, outside);
            for (String o : outside.subList(0, Math.min(5, outside.size()))) {
                findings.add(label + ": " + o);
            }
            if (outside.size() > 5) {
                findings.add(label + ": ... and " + (outside.size() - 5) + " more");
            }
        }
    }

    /** the visible scroll panes, outermost first (a nested pane is its own viewport) */
    private static void panes(Actor a, List<ScrollPane> out) {
        if (!a.isVisible()) {
            return;
        }
        if (a instanceof ScrollPane) {
            out.add((ScrollPane) a);
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                panes(c, out);
            }
        }
    }

    private static void walk(Actor a, Actor widget, float viewport, List<String> out) {
        if (!a.isVisible() || UiFit.SCROLLS.equals(a.getName())) {
            return;
        }
        if (a != widget && a.getWidth() > 0.5f) {
            Vector2 v = a.localToAscendantCoordinates(widget, new Vector2(0, 0));
            float left = v.x;
            float right = v.x + a.getWidth();
            if (left < -TOLERANCE || right > viewport + TOLERANCE) {
                out.add(a.getClass().getSimpleName() + " " + describe(a) + " x " + Math.round(left) + ".."
                        + Math.round(right) + " of " + Math.round(viewport));
                return; // its children are as far out: one line for it
            }
        }
        if (a instanceof ScrollPane && a != widget) {
            return; // nested pane: clipped by itself, checked on its own
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                walk(c, widget, viewport, out);
            }
        }
    }

    private static String describe(Actor a) {
        if (a instanceof com.badlogic.gdx.scenes.scene2d.ui.Label) {
            return "\"" + ((com.badlogic.gdx.scenes.scene2d.ui.Label) a).getText() + "\"";
        }
        if (a instanceof com.badlogic.gdx.scenes.scene2d.ui.TextButton) {
            return "\"" + ((com.badlogic.gdx.scenes.scene2d.ui.TextButton) a).getText() + "\"";
        }
        return a.getName() == null ? "" : a.getName();
    }
}
