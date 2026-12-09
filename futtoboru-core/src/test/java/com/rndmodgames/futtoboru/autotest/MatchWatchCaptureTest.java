package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.watch.MatchWatchView;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * MATCH-UX-0: a capture of the ECS watch screen for the UX audit (docs/design/MATCH_UX.md). A 1965-66 English career
 * (Liverpool, ECS) is played to 10 August 1965, then watches its next match headless on a no-op GL; at kick-off, mid-first-half, half-time, the first
 * goal and full time the stage's actor tree (class, name, bounds, visible, text) is written at 960x540 and 1920x1080
 * to {@code target/match-ux/<moment>_<w>x<h>.txt}. No PNG: there is no offscreen GL in a headless run. Asserts only
 * that every moment was reached and written; the audit reads the files.
 */
@Tag("slow")
class MatchWatchCaptureTest extends BaseTest {

    private static final int[][] SIZES = { { 960, 540 }, { 1280, 720 }, { 1920, 1080 } };
    private static final Path OUT = Path.of("target", "match-ux");
    private static boolean loadedVisUi;
    private static Career1965 run;
    private static boolean headlineSeen;

    private static Object dflt(Class<?> type) {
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
        return null;
    }

    /** a GL that does nothing but lets shaders compile and frame buffers complete */
    private static GL20 noOpGl() {
        return (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> {
                    switch (method.getName()) {
                    case "glCreateShader":
                    case "glCreateProgram":
                    case "glGenTexture":
                    case "glGenBuffer":
                    case "glGenFramebuffer":
                    case "glGenRenderbuffer":
                        return 1;
                    case "glCheckFramebufferStatus":
                        return GL20.GL_FRAMEBUFFER_COMPLETE;
                    case "glGetShaderiv":
                    case "glGetProgramiv":
                        int pname = (Integer) args[1];
                        if (pname == GL20.GL_COMPILE_STATUS || pname == GL20.GL_LINK_STATUS) {
                            ((IntBuffer) args[2]).put(0, 1);
                        }
                        return null;
                    case "glGetShaderInfoLog":
                    case "glGetProgramInfoLog":
                    case "glGetString":
                        return "";
                    case "glGetIntegerv":
                        if (args[1] instanceof IntBuffer) {
                            ((IntBuffer) args[1]).put(0, 4096);
                        }
                        return null;
                    default:
                        return dflt(method.getReturnType());
                    }
                });
    }

    @BeforeAll
    static void career() throws IOException {
        run = Career1965.start();
        GL20 gl = noOpGl();
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
        if (!UiTheme.isLoaded()) {
            UiTheme.loadDefault();
        }
        Files.createDirectories(OUT);
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
        if (loadedVisUi) {
            VisUI.dispose(false);
        }
        BaseTest.clearLeftoverGl();
    }

    @Test
    void capturesTheWatchScreenAtEachMoment() throws Exception {
        // the league draws are read and the summer passes the way Continue goes; the first match after it is watched
        run.playTo(java.time.LocalDate.of(1965, 8, 10));
        assertTrue(run.problems.isEmpty(), run.problems.toString());
        // the summer ran on the instant result (fast); the watched match is the ECS engine's, the game's default
        run.game.getWorld().put(com.rndmodgames.futtoboru.system.newgame.WorldOptions.MATCH_ENGINE,
                com.rndmodgames.futtoboru.engine.simulation.MatchEngine.ECS);
        Match first = run.game.getCurrentClub().getScheduledMatches().stream()
                .filter(m -> m.getMatchDateTime() != null && !Boolean.TRUE.equals(m.getIsPlayed()))
                .min(Comparator.comparing(Match::getMatchDateTime)).orElseThrow();
        run.game.setGameDate(first.getMatchDateTime());
        FuttoboruGameEngine.WatchSession session = run.engine.startWatch();
        assertNotNull(session, "the first match of 1965-66 can be watched on the ECS engine");
        MatchWatchView view = new MatchWatchView(run.app, session, () -> {
        });
        EcsMatchEngine.Live live = session.watched().live();
        Stage stage = stageOf(view);
        List<String> written = new ArrayList<>();
        String header = first.getMatchDateTime() + " " + session.prepared().homeClub().getName() + " v "
                + session.prepared().awayClub().getName();

        // the pre-match card, then kick-off
        frames(view, 3);
        written.addAll(capture(view, stage, live, "0_prematch", header));
        view.skipIntro();
        frames(view, 30);
        written.addAll(capture(view, stage, live, "1_kickoff", header));
        assertReplayIncident(view, live, written, header);
        // MATCH-UX-7: a long headline (the real goal comes with the half-time panel up, which hides it) at every size
        Object head = field(view, "headline");
        java.lang.reflect.Method show = head.getClass().getDeclaredMethod("show", String.class, double.class);
        show.setAccessible(true);
        show.invoke(head, "GOAL! Wilkinson-Featherstonehaugh, 89 min", shownSeconds(view, live));
        written.addAll(capture(view, stage, live, "1b_headline", header));

        boolean mid = false;
        boolean goal = false;
        boolean half = false;
        // MATCH-UX-13: the test steps the engine only to the 43rd minute; the break is the screen's own (it starts its
        // half-time scene when its engine turns about: a test that ticked through the break would have it only replayed)
        while (!live.finished() && !(mid && goal) && live.events().minuteOf(live.world().tickCount()) < 43) {
            live.tick();
            int minute = live.events().minuteOf(live.world().tickCount());
            if (!mid && minute >= 22) {
                mid = true;
                frames(view, 10);
                written.addAll(capture(view, stage, live, "2_mid_first_half", header));
                // MATCH-UX-R: the overlays open, captured at every size for the after-report
                view.openOrders();
                frames(view, 3);
                written.addAll(capture(view, stage, live, "2b_orders_popout", header));
                view.closeOrders();
                view.toggleSheets();
                frames(view, 3);
                written.addAll(capture(view, stage, live, "2c_team_sheets", header));
                view.toggleSheets();
                view.openKeys();
                frames(view, 3);
                written.addAll(capture(view, stage, live, "2d_keys_overlay", header));
                view.closeKeys();
                frames(view, 3);
                sheetsFit(view, stage); // MATCH-UX-4: the live team sheets (key T) inside the window at every size
                assertKeysOverlayFits(view, stage);
                assertOrdersPopFits(view, stage);
            }
            if (!goal && live.events().count(MatchEventType.GOAL) > 0) {
                goal = true;
                frames(view, 10);
                written.addAll(capture(view, stage, live, "4_goal", header));
            }
        }
        if (!live.finished()) {
            {
                half = true;
                // MATCH-UX-R: the screen plays on to its own half-time card (the test's ticks run ahead of what is shown)
                // (skip() would pass the scene by: a skipped match shows no half-time scene); the screen runs at 4x to its break
                view.setPaused(false);
                view.setSpeed(4);
                // the break shows as the scene (live play) and then the card, or as the card alone (a run-ahead clip): wait for either
                boolean scene = false;
                for (int i = 0; i < 60000 && !view.statsShown(); i++) {
                    frames(view, 1);
                    if (view.halfTimeActive() && !scene) {
                        scene = true;
                        frames(view, 10);
                        written.addAll(capture(view, stage, live, "3a_half_time_scene", header));
                        view.skipHalfTime();
                    }
                }
                // MATCH-UX-13: it is the screen's own half-time state we capture (the card), and it fits (assertFits at each size)
                assertTrue(view.statsShown(), "the screen reached its own half-time card: ticks " + live.ticksDone() + "/"
                        + live.totalTicks() + " second half " + live.inSecondHalf() + " skipping " + view.skipping()
                        + " replaying " + view.replaying());
                frames(view, 5);
                written.addAll(capture(view, stage, live, "3b_half_time_panel", header));
                if (view.statsShown()) {
                    view.toggleStats(); // back to the second half
                }
                frames(view, 3);
            }
        }
        view.skip();
        for (int i = 0; i < 20000 && !live.finished(); i++) {
            frames(view, 1);
        }
        frames(view, 10);
        written.addAll(capture(view, stage, live, "5a_full_time_scene", header));
        view.skipOutro();
        frames(view, 10);
        written.addAll(capture(view, stage, live, "5b_full_time_panel", header));
        view.dispose();

        assertTrue(headlineSeen, "the goal's headline was up at some size");
        assertTrue(mid && half, "mid-first-half and half-time reached");
        assertTrue(live.finished(), "full time reached");
        for (String name : written) {
            assertTrue(Files.size(OUT.resolve(name)) > 0, name);
        }
    }

    /** MATCH-UX-4: the team sheets overlay opens, shows both XIs, and lies inside the window over the pitch at each size */
    private static void sheetsFit(MatchWatchView view, Stage stage) throws ReflectiveOperationException {
        view.toggleSheets();
        assertTrue(view.sheetsShown(), "key T opens the team sheets");
        Actor overlay = (Actor) field(view, "sheetsOverlay");
        for (int[] size : SIZES) {
            view.resize(size[0], size[1]);
            view.render(0f);
            view.render(0f);
            String where = "team sheets at " + size[0] + "x" + size[1];
            float w = stage.getWidth();
            float colX = w - UiTheme.size("ticker.w");
            Vector2 lo = overlay.localToStageCoordinates(new Vector2(0, 0));
            assertTrue(overlay.getWidth() > 0 && overlay.getHeight() > 0, where + ": has a size");
            assertTrue(lo.x >= -0.5f && lo.x + overlay.getWidth() <= colX + 0.5f
                    && lo.y >= UiTheme.size("transport.h") - 0.5f
                    && lo.y + overlay.getHeight() <= stage.getHeight() + 0.5f,
                    where + ": outside the pitch area: " + lo + " " + overlay.getWidth() + "x" + overlay.getHeight()
                            + " window " + w + "x" + stage.getHeight());
            List<Label> names = new ArrayList<>();
            labelsNamed(overlay, com.rndmodgames.futtoboru.match.watch.TeamSheetsOverlay.ROW_NAME, names);
            assertTrue(names.size() >= 20, where + ": both XIs listed, rows " + names.size());
        }
        view.toggleSheets();
        assertTrue(!view.sheetsShown(), "key T closes them again");
    }

    private static void labelsNamed(Actor a, String name, List<Label> out) {
        if (a instanceof Label && name.equals(a.getName())) {
            out.add((Label) a);
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                labelsNamed(c, name, out);
            }
        }
    }

    /** MATCH-UX-11: the keys overlay lies inside the window at every size, then closes */
    private static void assertKeysOverlayFits(MatchWatchView view, Stage stage) throws ReflectiveOperationException {
        for (int[] size : SIZES) {
            view.resize(size[0], size[1]);
            view.render(0f);
            view.openKeys();
            view.render(0f);
            assertTrue(view.keysOverlayShown(), "the keys overlay opens at " + size[0] + "x" + size[1]);
            Actor overlay = (Actor) field(view, "keysOverlay");
            Vector2 lo = overlay.localToStageCoordinates(new Vector2(0, 0));
            String where = "keys overlay " + size[0] + "x" + size[1] + " at " + lo + " " + overlay.getWidth() + "x"
                    + overlay.getHeight();
            assertTrue(lo.x >= -0.5f && lo.y >= -0.5f && lo.x + overlay.getWidth() <= stage.getWidth() + 0.5f
                    && lo.y + overlay.getHeight() <= stage.getHeight() + 0.5f, where + " outside the window");
            view.closeKeys();
            assertTrue(!view.keysOverlayShown(), "the keys overlay closes");
        }
        view.resize(SIZES[0][0], SIZES[0][1]);
        view.render(0f);
    }

    /** MATCH-UX-2: the Orders pop-out holds the shapes grid and lies inside the window at every size, then closes */
    private static void assertOrdersPopFits(MatchWatchView view, Stage stage) throws ReflectiveOperationException {
        for (int[] size : SIZES) {
            view.resize(size[0], size[1]);
            view.render(0f);
            view.openOrders();
            view.render(0f);
            assertTrue(view.ordersPopShown(), "the orders pop-out opens at " + size[0] + "x" + size[1]);
            Actor pop = (Actor) field(view, "ordersPop");
            Vector2 lo = pop.localToStageCoordinates(new Vector2(0, 0));
            String where = "orders pop-out " + size[0] + "x" + size[1] + " at " + lo + " " + pop.getWidth() + "x"
                    + pop.getHeight();
            assertTrue(lo.x >= -0.5f && lo.y >= -0.5f && lo.x + pop.getWidth() <= stage.getWidth() + 0.5f
                    && lo.y + pop.getHeight() <= stage.getHeight() + 0.5f, where + " outside the window");
            List<TextButton> inside = new ArrayList<>();
            buttons(pop, inside);
            assertTrue(inside.size() >= 8, where + ": the shapes and instructions are in it, " + inside.size());
            view.closeOrders();
            assertTrue(!view.ordersPopShown(), "the orders pop-out closes");
        }
        view.resize(SIZES[0][0], SIZES[0][1]);
        view.render(0f);
    }

    /** the match seconds the screen has got to (what the headline's clock reads) */
    private static double shownSeconds(MatchWatchView view, EcsMatchEngine.Live live) throws ReflectiveOperationException {
        java.lang.reflect.Method m = MatchWatchView.class.getDeclaredMethod("shownTickLimit");
        m.setAccessible(true);
        return ((Number) m.invoke(view)).doubleValue() * live.world().tickSeconds();
    }

    private static void frames(MatchWatchView view, int n) {
        for (int i = 0; i < n; i++) {
            view.render(1f / 30f);
        }
    }

    private static Stage stageOf(MatchWatchView view) throws ReflectiveOperationException {
        Field f = MatchWatchView.class.getDeclaredField("stage");
        f.setAccessible(true);
        return (Stage) f.get(view);
    }

    private static List<String> capture(MatchWatchView view, Stage stage, EcsMatchEngine.Live live, String moment,
            String header) throws Exception {
        List<String> names = new ArrayList<>();
        for (int[] size : SIZES) {
            view.resize(size[0], size[1]);
            view.render(0f);
            view.render(0f);
            StringBuilder out = new StringBuilder();
            out.append("# MATCH-UX-0 capture: ").append(moment).append(" at ").append(size[0]).append('x')
                    .append(size[1]).append('\n');
            out.append("# ").append(header).append(", minute ")
                    .append(live.events().minuteOf(live.world().tickCount())).append(", events ")
                    .append(live.events().size()).append('\n');
            out.append("# stage world ").append(fmt(stage.getWidth())).append('x').append(fmt(stage.getHeight()))
                    .append(", paused/stats/menu/halftime/outro: ").append(view.statsShown()).append('/')
                    .append(view.pauseMenuShown()).append('/').append(view.halfTimeActive()).append('/')
                    .append(view.outroActive()).append('\n');
            out.append("# depth class name [x,y w x h] visible text\n");
            dump(stage.getRoot(), 0, true, out);
            String name = moment + "_" + size[0] + "x" + size[1] + ".txt";
            Files.writeString(OUT.resolve(name), out.toString(), StandardCharsets.UTF_8); // before the asserts: a failure leaves its dump
            assertFits(view, stage, moment + " " + size[0] + "x" + size[1]);
            assertStageSound(view, stage, moment + " " + size[0] + "x" + size[1]);
            names.add(name);
        }
        return names;
    }

    /** MATCH-UX-1: every control of the dock inside the 320 column and the window, the commentary has height, the panel fits */
    private static void assertFits(MatchWatchView view, Stage stage, String where) throws ReflectiveOperationException {
        float w = stage.getWidth();
        float h = stage.getHeight();
        float colX = w - UiTheme.size("ticker.w");
        Actor dock = (Actor) field(view, "dock");
        Actor scroll = (Actor) field(view, "scroll");
        List<TextButton> buttons = new ArrayList<>();
        buttons(dock, buttons);
        assertTrue(!buttons.isEmpty(), where + ": the dock has buttons");
        for (TextButton b : buttons) {
            Vector2 lo = b.localToStageCoordinates(new Vector2(0, 0));
            assertTrue(lo.x >= colX - 0.5f && lo.x + b.getWidth() <= w + 0.5f, where + ": '" + b.getText()
                    + "' outside the column at " + lo.x + " w " + b.getWidth());
        }
        // MATCH-UX-3: the transport bar's buttons are inside the window and below the pitch (the pitch ends above the bar)
        Actor bar = (Actor) field(view, "transportBar");
        List<TextButton> barButtons = new ArrayList<>();
        buttons(bar, barButtons);
        assertTrue(barButtons.size() >= 6, where + ": the transport bar has its buttons (Skip goes at full time)");
        float barTop = bar.localToStageCoordinates(new Vector2(0, bar.getHeight())).y;
        assertTrue(barTop <= UiTheme.size("transport.h") + 0.5f, where + ": the bar is under the pitch, top at " + barTop);
        for (TextButton b : barButtons) {
            Vector2 lo = b.localToStageCoordinates(new Vector2(0, 0));
            assertTrue(lo.x >= -0.5f && lo.x + b.getWidth() <= colX + 0.5f && lo.y >= -0.5f
                    && lo.y + b.getHeight() <= UiTheme.size("transport.h") + 0.5f, where + ": '" + b.getText()
                    + "' outside the window or over the pitch: " + lo + " " + b.getWidth() + "x" + b.getHeight());
        }
        // MATCH-UX-6: the stats strip sits under the scoreboard, inside the window, clear of the pitch's centre
        Actor strip = (Actor) field(view, "strip");
        Actor board = (Actor) field(view, "scoreboard");
        if (strip.isVisible()) {
            Vector2 lo = strip.localToStageCoordinates(new Vector2(0, 0));
            assertTrue(lo.x >= -0.5f && lo.x + strip.getWidth() <= colX + 0.5f && lo.y >= -0.5f
                    && lo.y + strip.getHeight() <= h + 0.5f, where + ": the stats strip outside the window over the pitch: "
                    + lo + " " + strip.getWidth() + "x" + strip.getHeight());
            assertTrue(lo.y + strip.getHeight() <= board.getY() + 0.5f, where + ": the strip is under the scoreboard");
            assertTrue(lo.y >= h / 2f, where + ": the strip is in the top half, off the pitch's centre: " + lo.y);
        }
        // MATCH-UX-7: the headline, when up, lies inside the pitch area and clear of the scoreboard, timeline and strip
        Actor head = (Actor) field(view, "headlineLabel");
        if (head.isVisible()) {
            Vector2 lo = head.localToStageCoordinates(new Vector2(0, 0));
            assertTrue(lo.x >= -0.5f && lo.x + head.getWidth() <= colX + 0.5f && lo.y >= -0.5f
                    && lo.y + head.getHeight() <= h + 0.5f, where + ": the headline outside the pitch area: " + lo + " "
                    + head.getWidth() + "x" + head.getHeight());
            Actor line = (Actor) field(view, "timeline");
            assertTrue(lo.y + head.getHeight() <= board.getY() + 0.5f && lo.y + head.getHeight() <= line.getY() + 0.5f,
                    where + ": the headline overlaps the scoreboard or the timeline");
            if (strip.isVisible()) {
                assertTrue(lo.y + head.getHeight() <= strip.getY() + 0.5f, where + ": the headline overlaps the strip");
            }
            headlineSeen = true;
        }
        // MATCH-UX-8: the scoreboard ends left of the ticker column
        assertTrue(board.getX() >= -0.5f && board.getX() + board.getWidth() <= colX + 0.5f, where
                + ": the scoreboard reaches into the ticker column: right edge " + (board.getX() + board.getWidth())
                + " column " + colX);
        assertTrue(scroll.getHeight() > 0, where + ": the commentary has height");
        Actor stats = (Actor) field(view, "statsPanel");
        if (stats.isVisible()) {
            Vector2 lo = stats.localToStageCoordinates(new Vector2(0, 0));
            assertTrue(lo.x >= -0.5f && lo.x + stats.getWidth() <= colX + 0.5f && lo.y >= -0.5f
                    && lo.y + stats.getHeight() <= h + 0.5f, where + ": the stats panel outside the window over the pitch: " + lo + " " + stats.getWidth() + "x" + stats.getHeight() + " window " + w + "x" + h);
        }
    }

    /** MATCH-UX-12: an incident tick still in the ring replays (a goal row's click is this call); a tick long gone does not */
    private static void assertReplayIncident(MatchWatchView view, EcsMatchEngine.Live live, List<String> written,
            String header) throws Exception {
        frames(view, 1500); // 50 s of play: the ring (the last 20 s) no longer reaches back to the first tick
        assertTrue(!view.replayIncident(-1), "a negative tick starts nothing");
        // the feed plays clips (Extended): a click, like the R key, only replays from live play, never while the world
        // runs ahead or a lead-in waits on its minute card; where frame 1500 lands depends on the seeded match's events
        com.rndmodgames.futtoboru.match.watch.ClipPlayback playback =
                (com.rndmodgames.futtoboru.match.watch.ClipPlayback) field(view, "playback");
        for (int i = 0; i < 3000 && (playback.phase() != com.rndmodgames.futtoboru.match.watch.ClipPlayback.Phase.LIVE
                || view.replaying()); i++) {
            frames(view, 1);
        }
        if (view.replaying()) {
            view.toggleReplay();
        }
        // the test steps the engine itself, so the viewer's ring may start after the goal: then a tick inside the ring stands in
        com.rndmodgames.futtoboru.match.ecs.view.ReplayBuffer ring = ((com.rndmodgames.futtoboru.match.ecs.view.MatchViewer) field(
                view, "viewer")).recorder();
        assertTrue(ring.size() >= 2, "the ring holds frames");
        long inRing = ring.tickAt(ring.size() / 2);
        assertTrue(view.replayIncident(inRing), "an incident tick in the ring replays (ring " + ring.size() + " frames, from "
                + ring.tickAt(0) + ", replaying " + view.replaying() + ", skipping " + view.skipping() + ", phase "
                + playback.phase() + ", level " + playback.level() + ", world tick " + live.world().tickCount() + ")");
        assertTrue(view.replaying(), "the replay runs");
        frames(view, 5);
        written.addAll(capture(view, stageOf(view), live, "1c_replay", header));
        view.toggleReplay();
        assertTrue(!view.replaying(), "the replay ends");
        assertTrue(ring.tickAt(0) > 1, "the ring has moved on, from " + ring.tickAt(0));
        assertTrue(!view.replayIncident(ring.tickAt(0) - 1), "an expired tick (gone from the ring, never kept) starts nothing");
        frames(view, 3);
    }

    /** the top-level panels of the screen that may never overlap one another */
    private static final String[] PANELS = { "scoreboard", "strip", "headlineLabel", "transportBar", "dock" };
    /** modal overlays: they may lie over the panels, but never outside the window */
    private static final String[] MODALS = { "statsPanel", "pauseMenu", "ordersPop", "keysOverlay", "sheetsOverlay" };

    /**
     * MATCH-UX-12: one generic guard at every captured moment and size. Every visible button and label with a size lies
     * inside the window; the dock's widgets inside the dock; no two top-level panels overlap (a modal overlay may lie
     * over them). Widgets inside a scroll pane are clipped by it and are not tested one by one; the pane itself is.
     */
    private static void assertStageSound(MatchWatchView view, Stage stage, String where) throws ReflectiveOperationException {
        List<String> bad = new ArrayList<>();
        float w = stage.getWidth();
        float h = stage.getHeight();
        List<Actor> all = new ArrayList<>();
        controls(stage.getRoot(), true, all);
        for (Actor a : all) {
            Rectangle r = bounds(a);
            if (r.x < -0.5f || r.y < -0.5f || r.x + r.width > w + 0.5f || r.y + r.height > h + 0.5f) {
                bad.add(where + ": " + describe(a) + " outside the window " + r + " window " + w + "x" + h);
            }
        }
        Actor dock = (Actor) field(view, "dock");
        if (shownChain(dock)) {
            Rectangle d = bounds(dock);
            List<Actor> kids = new ArrayList<>();
            controls(dock, true, kids);
            for (Actor a : kids) {
                Rectangle r = bounds(a);
                if (r.x < d.x - 0.5f || r.y < d.y - 0.5f || r.x + r.width > d.x + d.width + 0.5f
                        || r.y + r.height > d.y + d.height + 0.5f) {
                    bad.add(where + ": " + describe(a) + " outside the dock " + r + " dock " + d);
                }
            }
        }
        List<String> shown = new ArrayList<>();
        List<Rectangle> rects = new ArrayList<>();
        for (String name : PANELS) {
            Actor a = (Actor) field(view, name);
            if (a != null && a.getStage() != null && shownChain(a) && a.getWidth() > 0 && a.getHeight() > 0) {
                shown.add(name);
                rects.add(bounds(a));
            }
        }
        for (int i = 0; i < rects.size(); i++) {
            for (int j = i + 1; j < rects.size(); j++) {
                Rectangle a = rects.get(i);
                Rectangle b = rects.get(j);
                float ox = Math.min(a.x + a.width, b.x + b.width) - Math.max(a.x, b.x);
                float oy = Math.min(a.y + a.height, b.y + b.height) - Math.max(a.y, b.y);
                if (ox > 1f && oy > 1f) {
                    bad.add(where + ": panels " + shown.get(i) + " " + a + " and " + shown.get(j) + " " + b + " overlap");
                }
            }
        }
        assertEssentials(view, stage, where, bad);
        assertTrue(bad.isEmpty(), String.join("\n", bad));
    }

    /**
     * MATCH-UX-13: no visible label or button text is cut (a one-line label's preferred width is inside its cell; the
     * ellipsis labels of the team sheets cut on purpose); the dock's essentials show without scrolling; the commentary
     * keeps its minimum; the scoreboard is centred over the pitch.
     */
    private static void assertEssentials(MatchWatchView view, Stage stage, String where, List<String> bad)
            throws ReflectiveOperationException {
        List<Label> labels = new ArrayList<>();
        textLabels(stage.getRoot(), true, labels);
        for (Label l : labels) {
            if (l.getWrap() || ellipsis(l) || l.getWidth() <= 0) {
                continue;
            }
            if (l.getPrefWidth() > l.getWidth() + 0.5f) {
                bad.add(where + ": label \"" + l.getText() + "\" is cut, wants " + l.getPrefWidth() + " has " + l.getWidth());
            }
        }
        Actor dock = (Actor) field(view, "dock");
        com.badlogic.gdx.scenes.scene2d.ui.ScrollPane dockPane = (com.badlogic.gdx.scenes.scene2d.ui.ScrollPane) field(view,
                "dockPane");
        if (shownChain(dock)) {
            if (dockPane.getMaxY() > 0.5f) {
                bad.add(where + ": the dock scrolls (" + dockPane.getMaxY() + " px under the fold)");
            }
            Rectangle pane = bounds(dockPane);
            List<TextButton> inDock = new ArrayList<>();
            buttons(dock, inDock);
            for (TextButton b : inDock) {
                Rectangle r = bounds(b);
                if (r.y < pane.y - 0.5f || r.y + r.height > pane.y + pane.height + 0.5f) {
                    bad.add(where + ": dock button '" + b.getText() + "' below the fold " + r + " pane " + pane);
                }
            }
        }
        Actor scroll = (Actor) field(view, "scroll");
        if (scroll.getHeight() < UiTheme.size("col.short") * 3 - 0.5f) {
            bad.add(where + ": the commentary is under its minimum: " + scroll.getHeight());
        }
        Actor board = (Actor) field(view, "scoreboard");
        float centre = board.getX() + board.getWidth() / 2f;
        float pitchCentre = (stage.getWidth() - UiTheme.size("ticker.w")) / 2f;
        if (Math.abs(centre - pitchCentre) > 1.5f) {
            bad.add(where + ": the scoreboard is off the pitch's centre: " + centre + " vs " + pitchCentre);
        }
    }

    private static boolean ellipsis(Label l) {
        try {
            Field f = Label.class.getDeclaredField("ellipsis");
            f.setAccessible(true);
            return f.get(l) != null;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** visible one-line labels, those inside buttons and scroll panes too */
    private static void textLabels(Actor a, boolean parentShown, List<Label> out) {
        boolean shown = parentShown && a.isVisible();
        if (!shown) {
            return;
        }
        if (a instanceof Label) {
            out.add((Label) a);
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                textLabels(c, shown, out);
            }
        }
    }

    private static Rectangle bounds(Actor a) {
        Vector2 lo = a.localToStageCoordinates(new Vector2(0, 0));
        return new Rectangle(lo.x, lo.y, a.getWidth(), a.getHeight());
    }

    private static boolean shownChain(Actor a) {
        for (Actor x = a; x != null; x = x.getParent()) {
            if (!x.isVisible()) {
                return false;
            }
        }
        return true;
    }

    private static String describe(Actor a) {
        String text = a instanceof Label ? ((Label) a).getText().toString()
                : a instanceof TextButton ? ((TextButton) a).getText().toString() : "";
        return a.getClass().getSimpleName() + " '" + a.getName() + "' \"" + text + "\"";
    }

    /** visible buttons, labels and scroll panes with a size; not looking inside buttons or scroll panes */
    private static void controls(Actor a, boolean parentShown, List<Actor> out) {
        boolean shown = parentShown && a.isVisible();
        if (!shown) {
            return;
        }
        boolean pane = a instanceof com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
        if ((a instanceof Label || a instanceof TextButton || pane) && a.getWidth() > 0 && a.getHeight() > 0) {
            out.add(a);
        }
        if (a instanceof Group && !(a instanceof TextButton) && !pane) {
            for (Actor c : ((Group) a).getChildren()) {
                controls(c, shown, out);
            }
        }
    }

    private static Object field(MatchWatchView view, String name) throws ReflectiveOperationException {
        Field f = MatchWatchView.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(view);
    }

    private static void buttons(Actor a, List<TextButton> out) {
        if (a instanceof TextButton) {
            if (a.isVisible()) {
                out.add((TextButton) a);
            }
            return;
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                buttons(c, out);
            }
        }
    }

    private static void dump(Actor a, int depth, boolean parentShown, StringBuilder out) {
        boolean shown = parentShown && a.isVisible();
        Vector2 low = a.localToStageCoordinates(new Vector2(0, 0));
        out.append("  ".repeat(depth)).append(a.getClass().getSimpleName().isEmpty() ? a.getClass().getName()
                : a.getClass().getSimpleName());
        if (a.getName() != null) {
            out.append(" '").append(a.getName()).append('\'');
        }
        out.append(" [").append(fmt(low.x)).append(',').append(fmt(low.y)).append(' ').append(fmt(a.getWidth()))
                .append('x').append(fmt(a.getHeight())).append(']');
        out.append(shown ? " shown" : " hidden");
        String text = a instanceof Label ? ((Label) a).getText().toString()
                : a instanceof TextButton ? ((TextButton) a).getText().toString() : null;
        if (text != null && !text.isEmpty()) {
            out.append(" \"").append(text.replace("\n", "\\n")).append('"');
        }
        out.append('\n');
        if (a instanceof Group && !(a instanceof TextButton)) {
            for (Actor c : ((Group) a).getChildren()) {
                dump(c, depth + 1, shown, out);
            }
        }
    }

    private static String fmt(float v) {
        return String.format(Locale.ROOT, "%.0f", v);
    }
}
