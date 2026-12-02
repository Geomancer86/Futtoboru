package com.rndmodgames.futtoboru.tables.match.result;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.report.MatchVoices;
import com.rndmodgames.futtoboru.ui.Scoreboard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MD-01f / MD-01g, headless (a no-op GL and batch): the minute ticker of an instant match with the scoreboard strip
 * and the reporter's and crowd's lines, then the result screen's strip, in the game's content panel at 1280x720 and
 * 2560x1440 (UI scale 1 and 2). The strip and every line lie inside the panel; the lines arrive as their minute
 * comes; the same match reads the same; no raw key shows.
 */
class MatchResultTickerLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    /** width, height, UI scale */
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 2560, 1440, 2 }, { 2560, 1440, 1 } };

    private static boolean loadedVisUi;

    private EngineTestWorld world;
    private Club home;
    private Club away;
    private Match match;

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
        if (type == String.class) {
            return "";
        }
        return null;
    }

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 2);
        world.game.setSeed(1888L);
        home = world.club(0);
        away = world.club(1);
        home.setName("Preston North End Football and Athletic Club"); // a long name: the strip cuts it
        away.setName("Everton");
        name(home, "Goodall", "Ross", "Dewhurst");
        name(away, "Farmer", "Chadwick", "Holt");
        match = world.leagueMatch(home, away);
        match.setMatchDateTime(LocalDateTime.of(1888, 12, 8, 15, 0));
        EngineTestWorld.score(match, 2, 1);
        match.setAttendance(7000);
        match.getHomeScorerIds().add(home.getPlayers().get(0).getPerson().getId());
        match.getHomeScorerIds().add(home.getPlayers().get(1).getPerson().getId());
        match.getHomeGoalMinutes().add(12);
        match.getHomeGoalMinutes().add(67);
        match.getAwayScorerIds().add(away.getPlayers().get(0).getPerson().getId());
        match.getAwayGoalMinutes().add(40);
        home.getScheduledMatches().remove(match);
        away.getScheduledMatches().remove(match);
        home.getPlayedMatches().add(match);
        away.getPlayedMatches().add(match);
    }

    private static void name(Club club, String... surnames) {
        for (int i = 0; i < surnames.length; i++) {
            Player p = club.getPlayers().get(i);
            p.getPerson().setName("J.");
            p.getPerson().setLastname(surnames[i]);
        }
    }

    private MatchResultScreenTable screen(Stage stage, float[] size, boolean ticker) {
        ScreenViewport viewport = (ScreenViewport) stage.getViewport();
        viewport.setUnitsPerPixel(1f / size[2]);
        viewport.update((int) size[0], (int) size[1], true);
        MatchResultScreenTable screen = new MatchResultScreenTable(application);
        screen.setSelectedMatch(match);
        if (ticker) {
            screen.playTickerNext();
        }
        screen.updateDynamicComponents();
        float gap = UiTheme.size("game.gap");
        Table root = new Table();
        root.setFillParent(true);
        root.add(screen).grow().pad(gap).padLeft(UiTheme.size("game.nav.w") + 3 * gap);
        stage.addActor(root);
        settle(stage);
        return screen;
    }

    private static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        return new Stage(new ScreenViewport(), batch);
    }

    private static void settle(Stage stage) {
        for (int i = 0; i < 4; i++) {
            validate(stage.getRoot());
        }
    }

    @Test
    void theTickerShowsTheStripAndTheVoicesAndFitsAtBothSizes() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                MatchResultScreenTable screen = screen(stage, size, true);
                assertTrue(screen.tickerRunning(), where);
                Scoreboard board = screen.findActor("ticker-scoreboard");
                assertNotNull(board, where + ": the strip over the ticker");
                assertTrue(text(board).contains("0 - 0"), where + ": kick-off score " + text(board));
                assertTrue(text(board).contains("Everton"), where);
                assertFits(stage, screen, where + " at kick-off");

                // half way: the first goals and the interval are told, with their voices
                screen.advanceTicker(MinuteTicker.SECONDS / 2 + 0.05f);
                settle(stage);
                String all = text(screen);
                assertTrue(text(board).contains("1 - 1"), where + ": " + text(board));
                assertTrue(text(board).contains(LanguageModLoader.getValue("ticker_half_time"))
                        || text(board).contains("2nd half"), where + ": " + text(board));
                assertTrue(all.contains(LanguageModLoader.getValue("voices_label_reporter")), where);
                assertTrue(all.contains(LanguageModLoader.getValue("voices_label_crowd")), where);
                assertTrue(all.contains("Goodall"), where + ": the scorer is named");
                assertFalse(all.contains("Ross"), where + ": a goal not reached yet is not told");
                assertFalse(named(screen, "voice-line").isEmpty(), where);
                assertNoRawKeys(screen, where);
                assertFits(stage, screen, where + " at half time");

                // near the end: every line so far, the oldest rolled off, still inside the panel
                screen.advanceTicker(MinuteTicker.SECONDS * 0.45f);
                settle(stage);
                assertTrue(text(board).contains("2 - 1"), where + ": " + text(board));
                assertTrue(named(screen, "voice-line").size() <= MatchResultScreenTable.TICKER_LINES, where);
                assertFits(stage, screen, where + " late on");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theSameMatchReadsTheSameOnTheTicker() {
        List<String> first = linesAtFullTicker();
        List<String> second = linesAtFullTicker();
        assertEquals(first, second);
        assertFalse(first.isEmpty());
    }

    private List<String> linesAtFullTicker() {
        Stage stage = stage();
        try {
            MatchResultScreenTable screen = screen(stage, SIZES[0], true);
            screen.advanceTicker(MinuteTicker.SECONDS * 0.99f);
            List<String> out = new ArrayList<>();
            for (MatchVoices.Line l : screen.tickerLinesNow()) {
                out.add(l.minute() + " " + l.voice() + " " + l.text());
            }
            return out;
        } finally {
            stage.dispose();
        }
    }

    @Test
    void theResultScreenShowsTheStripAtFullTimeAndFits() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                MatchResultScreenTable screen = screen(stage, size, false);
                assertFalse(screen.tickerRunning(), where);
                assertNull(screen.findActor("ticker-scoreboard"), where);
                Scoreboard board = screen.findActor("result-scoreboard");
                assertNotNull(board, where + ": the strip on the result");
                assertTrue(text(board).contains("2 - 1"), where);
                assertTrue(text(board).contains(LanguageModLoader.getValue("scoreboard_full_time")), where);
                assertNoRawKeys(screen, where);
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void twoClubsWithNoKitSheetStillGetDistinctChips() {
        com.badlogic.gdx.graphics.Color[] chips = MatchResultScreenTable.chips(home, away, match);
        assertFalse(chips[0].equals(chips[1]), "home " + chips[0] + " away " + chips[1]);
    }

    @Test
    void theClockLineNamesTheHalf() {
        assertEquals(Scoreboard.clockText(10, false, false), MatchResultScreenTable.clockLine(10, 90));
        assertEquals(LanguageModLoader.getValue("ticker_half_time"), MatchResultScreenTable.clockLine(45, 90));
        assertEquals(Scoreboard.clockText(63, true, false), MatchResultScreenTable.clockLine(63, 90));
        assertEquals(LanguageModLoader.getValue("scoreboard_full_time"), MatchResultScreenTable.clockLine(90, 90));
    }

    // --------------------------------------------------------------------------------------------- checks

    /** the screen and every visible actor in it lie inside the stage and the content panel */
    private static void assertFits(Stage stage, MatchResultScreenTable screen, String where) {
        float[] panel = bounds(screen);
        assertTrue(panel[2] <= stage.getWidth() + EPS && panel[0] >= -EPS, where + ": the screen past the stage");
        for (Actor a : collect(screen, Actor.class)) {
            if (!a.isVisible() || a.getWidth() <= 0) {
                continue;
            }
            float[] b = bounds(a);
            assertTrue(b[0] >= panel[0] - EPS && b[2] <= panel[2] + EPS,
                    where + ": " + describe(a) + " spans " + b[0] + ".." + b[2] + " outside " + panel[0] + ".."
                            + panel[2]);
        }
        for (String name : new String[] { "ticker-scoreboard", "result-scoreboard" }) {
            Actor board = screen.findActor(name);
            if (board != null) {
                Actor card = board.getParent();
                assertTrue(((Layout) board).getPrefWidth() <= card.getWidth() + EPS,
                        where + ": the strip wants " + ((Layout) board).getPrefWidth() + " of " + card.getWidth());
            }
        }
        for (Actor row : named(screen, "voice-line")) {
            Actor lines = row.getParent();
            float[] b = bounds(row);
            float[] l = bounds(lines.getParent());
            assertTrue(b[2] <= l[2] + EPS, where + ": a voice line past its card");
        }
    }

    private static void assertNoRawKeys(Group root, String where) {
        for (Label l : collect(root, Label.class)) {
            String t = l.getText().toString();
            assertFalse(t.contains("voices_") || t.contains("scoreboard_") || t.contains("ticker_")
                    || t.contains("null") || t.matches(".*\\{\\d+\\}.*"), where + ": raw text '" + t + "'");
        }
    }

    private static String describe(Actor a) {
        if (a instanceof Label) {
            return "label '" + ((Label) a).getText() + "'";
        }
        return a.getClass().getSimpleName() + (a.getName() != null ? " " + a.getName() : "");
    }

    private static String text(Group root) {
        StringBuilder sb = new StringBuilder();
        for (Label l : collect(root, Label.class)) {
            sb.append(l.getText()).append('\n');
        }
        return sb.toString();
    }

    private static List<Actor> named(Group root, String name) {
        List<Actor> out = new ArrayList<>();
        for (Actor a : collect(root, Actor.class)) {
            if (name.equals(a.getName())) {
                out.add(a);
            }
        }
        return out;
    }

    private static <T> List<T> collect(Actor actor, Class<T> type) {
        List<T> out = new ArrayList<>();
        collect(actor, type, out);
        return out;
    }

    private static <T> void collect(Actor actor, Class<T> type, List<T> out) {
        if (type.isInstance(actor)) {
            out.add(type.cast(actor));
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                collect(child, type, out);
            }
        }
    }

    /** left, bottom, right, top in stage coordinates */
    private static float[] bounds(Actor actor) {
        Vector2 low = actor.localToStageCoordinates(new Vector2(0, 0));
        Vector2 high = actor.localToStageCoordinates(new Vector2(actor.getWidth(), actor.getHeight()));
        return new float[] { low.x, low.y, high.x, high.y };
    }

    private static void validate(Actor actor) {
        if (actor instanceof Layout) {
            ((Layout) actor).validate();
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                validate(child);
            }
        }
    }
}
