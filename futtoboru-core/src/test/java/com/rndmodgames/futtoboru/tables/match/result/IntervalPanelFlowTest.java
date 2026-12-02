package com.rndmodgames.futtoboru.tables.match.result;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.IntervalWord;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.StandingOrder;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.contracts.FollowAdviceTests;
import com.rndmodgames.futtoboru.engine.simulation.GoalMinutes;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.engine.team.TeamSelector;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * MATCH-02, headless (a no-op GL and batch): the secretary's match followed minute by minute stops at the change of
 * ends with the interval panel (score, captain and trainer, standing order, four words); a word resumes the ticker,
 * plays the second half on it and records the match; a skip leaves it to the standing order.
 */
class IntervalPanelFlowTest extends BaseTest {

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
        MatchEngines.reset();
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
        GameOptions.reset();
        MatchEngines.reset();
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 2);
        world.game.setSeed(1888L);
        home = world.club(0);
        away = world.club(1);
        FollowAdviceTests.squad(world, home, 14);
        FollowAdviceTests.squad(world, away, 14);
        for (Club c : List.of(home, away)) {
            c.setTeamSheet(TeamSelector.bestSheet(c.getId(), TeamSheets.available(c), null));
        }
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(home.getId());
        world.game.setOwner(owner);
        match = world.leagueMatch(home, away);
    }

    @AfterEach
    void options() {
        GameOptions.reset();
    }

    private static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        stage.getViewport().update(1280, 720, true);
        return stage;
    }

    private static void settle(Stage stage) {
        for (int i = 0; i < 4; i++) {
            validate(stage.getRoot());
        }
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

    private static void texts(Actor actor, List<String> out) {
        if (actor instanceof Label) {
            out.add(((Label) actor).getText().toString());
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                texts(child, out);
            }
        }
    }

    private static String text(Actor actor) {
        List<String> out = new ArrayList<>();
        texts(actor, out);
        return String.join(" | ", out);
    }

    /** the secretary plays his match minute by minute: it stops at the interval; the screen tells it */
    private MatchResultScreenTable playToInterval(Stage stage) {
        FuttoboruGameEngine engine = world.engine;
        FuttoboruGameEngine.PlayerMatch pm = engine.startMatchResult();
        assertNotNull(pm, "the match of the day");
        assertTrue(engine.playToInterval(pm), "the instant result stops at the change of ends");
        assertSame(match, engine.matchAtInterval());
        assertFalse(home.getPlayedMatches().contains(match), "not recorded before the word");
        MatchResultScreenTable screen = new MatchResultScreenTable(application);
        screen.playTickerNext();
        screen.updateDynamicComponents();
        Table root = new Table();
        root.setFillParent(true);
        root.add(screen).grow().pad(UiTheme.size("game.gap"));
        stage.addActor(root);
        settle(stage);
        assertTrue(screen.tickerRunning());
        return screen;
    }

    private static long firstHalfGoals(List<Integer> minutes) {
        return minutes.stream().filter(m -> m <= GoalMinutes.HALF).count();
    }

    @Test
    void theTickerStopsAtTheIntervalAndAWordResumesItAndActs() {
        home.getTeamSheet().setStandingOrder(StandingOrder.AHEAD_TIGHT);
        Stage stage = stage();
        try {
            MatchResultScreenTable screen = playToInterval(stage);
            assertFalse(screen.atInterval(), "kick-off");
            Actor panel = screen.findActor(MatchResultScreenTable.INTERVAL_PANEL_NAME);
            assertNotNull(panel);
            assertTrue(text(panel).isEmpty(), "the panel is empty before the change of ends");

            // the clock runs to the change of ends and stops there, however long it is given
            screen.advanceTicker(MinuteTicker.SECONDS);
            settle(stage);
            assertTrue(screen.atInterval(), "the ticker waits at half time");
            assertTrue(screen.tickerRunning());
            String shown = text(panel);
            assertTrue(shown.contains(home.getName()) && shown.contains(away.getName()), shown);
            assertFalse(shown.contains("interval_") || shown.contains("standing_order_"), "no raw key: " + shown);
            for (IntervalWord w : IntervalWord.values()) {
                assertNotNull(screen.findActor(MatchResultScreenTable.INTERVAL_WORD_NAME + w.name()), w.name());
            }
            long homeFirst = firstHalfGoals(match.getHomeGoalMinutes());
            long awayFirst = firstHalfGoals(match.getAwayGoalMinutes());

            // the word: Go at them
            VisTextButton attack = screen.findActor(MatchResultScreenTable.INTERVAL_WORD_NAME + "ATTACK");
            attack.setChecked(true);
            settle(stage);
            assertNull(world.engine.matchAtInterval(), "the interval is over");
            assertTrue(home.getPlayedMatches().contains(match), "recorded with the word");
            assertEquals("ATTACK", match.getHomeIntervalWord(), "the word acted on the second half");
            assertEquals(homeFirst, firstHalfGoals(match.getHomeGoalMinutes()), "the first half stands");
            assertEquals(awayFirst, firstHalfGoals(match.getAwayGoalMinutes()), "the first half stands");
            assertTrue(screen.tickerRunning(), "the ticker goes on");
            assertFalse(screen.atInterval(), "no second stop");
            assertTrue(text(screen.findActor("ticker-scoreboard")).contains((homeFirst) + " - " + (awayFirst)),
                    "it resumes at the change of ends");

            screen.advanceTicker(MinuteTicker.SECONDS);
            settle(stage);
            assertFalse(screen.tickerRunning(), "full time: the report");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void aSkipAtTheIntervalLeavesItToTheStandingOrder() {
        home.getTeamSheet().setStandingOrder(StandingOrder.LEVEL_ATTACK);
        Stage stage = stage();
        try {
            MatchResultScreenTable screen = playToInterval(stage);
            screen.advanceTicker(MinuteTicker.SECONDS);
            settle(stage);
            assertTrue(screen.atInterval());
            int homeHalf = (int) firstHalfGoals(match.getHomeGoalMinutes());
            int awayHalf = (int) firstHalfGoals(match.getAwayGoalMinutes());
            screen.skipTicker();
            assertNull(world.engine.matchAtInterval());
            assertTrue(home.getPlayedMatches().contains(match), "recorded on the standing order");
            IntervalWord expected = StandingOrder.LEVEL_ATTACK.resolve(homeHalf, awayHalf);
            assertEquals(expected != null ? expected.name() : null, match.getHomeIntervalWord());
            assertFalse(screen.tickerRunning());
        } finally {
            stage.dispose();
        }
    }

    @Test
    void theDayMovingOnRecordsAMatchLeftAtTheInterval() {
        FuttoboruGameEngine.PlayerMatch pm = world.engine.startMatchResult();
        assertTrue(world.engine.playToInterval(pm));
        world.engine.settleInterval();
        assertNull(world.engine.matchAtInterval());
        assertTrue(home.getPlayedMatches().contains(match));
        assertEquals(1, home.getPlayedMatches().size(), "recorded once");
        world.engine.settleInterval();
        assertEquals(1, home.getPlayedMatches().size(), "a second settle does nothing");
    }
}
