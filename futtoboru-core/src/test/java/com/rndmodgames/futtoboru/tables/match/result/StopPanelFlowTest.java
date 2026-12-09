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
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.contracts.FollowAdviceTests;
import com.rndmodgames.futtoboru.engine.era.EraTestOverride;
import com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.engine.team.TeamSelector;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SUB-INSTANT-STOP, headless: with "Ask me at 60 and 75 minutes" on and a rule that lets any man be changed, the
 * followed instant result stops again at 60 and 75 with a short pause row (the trainer's change, who goes off, three
 * ways on); the row fits 1280x720 and 960x540; the order acts at its minute; off, the flow is the interval alone.
 */
class StopPanelFlowTest extends BaseTest {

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
            c.setClubBalance(java.math.BigDecimal.valueOf(1_000_000)); // the unused bench is paid at the whistle
            c.setSeasonExpenditure(java.math.BigDecimal.ZERO);
            c.setMonthExpenditure(java.math.BigDecimal.ZERO);
        }
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(home.getId());
        world.game.setOwner(owner);
        match = world.leagueMatch(home, away);
        java.time.LocalDateTime day = java.time.LocalDateTime.of(1966, 9, 3, 15, 0);
        world.game.setGameDate(day);
        match.setMatchDateTime(day);
    }

    @AfterEach
    void options() {
        GameOptions.reset();
        EraTestOverride.clear();
    }

    private static Stage stage(int width, int height) {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        stage.getViewport().update(width, height, true);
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

    private static String text(Actor actor) {
        List<String> out = new ArrayList<>();
        texts(actor, out);
        return String.join(" | ", out);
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

    private static void inside(Stage stage, Actor actor) {
        if (actor.isVisible() && actor.getWidth() > 0) {
            com.badlogic.gdx.math.Vector2 low = actor.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(0, 0));
            assertTrue(low.x >= -0.5f && low.x + actor.getWidth() <= stage.getWidth() + 0.5f,
                    "inside the window: " + actor + " at " + low.x + " width " + actor.getWidth());
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                inside(stage, child);
            }
        }
    }

    private MatchResultScreenTable play(Stage stage, boolean ask) {
        FuttoboruGameEngine engine = world.engine;
        FuttoboruGameEngine.PlayerMatch pm = engine.startMatchResult();
        assertNotNull(pm, "the match of the day");
        assertTrue(engine.playToInterval(pm, ask), "the instant result stops at the change of ends");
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

    @Test
    void theClockStopsAt60And75ForTheChangeAndTheOrderActsAtItsMinute() {
        EraTestOverride.load(EraTestOverride.withSubstitutes(2, "ANY"));
        for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
            world();
            Stage stage = stage(size[0], size[1]);
            try {
                MatchResultScreenTable screen = play(stage, true);
                assertTrue(world.engine.stagedMatch());
                screen.advanceTicker(MinuteTicker.SECONDS);
                settle(stage);
                assertTrue(screen.atInterval(), "the interval first");
                assertEquals(45, world.engine.stopMinute());
                VisTextButton silent = screen.findActor(MatchResultScreenTable.INTERVAL_WORD_NAME + "SILENT");
                silent.setChecked(true);
                settle(stage);

                // the clock runs on and stops at 60 with the pause row
                assertSame(match, world.engine.matchAtInterval(), "not recorded before the last stop");
                assertEquals(60, world.engine.stopMinute());
                screen.advanceTicker(MinuteTicker.SECONDS);
                settle(stage);
                assertTrue(screen.atInterval(), "held at 60");
                Actor panel = screen.findActor(MatchResultScreenTable.INTERVAL_PANEL_NAME);
                String shown = text(panel);
                assertTrue(screen.stopChoice().open(), shown);
                assertNotNull(screen.findActor(MatchResultScreenTable.STOP_OFF_NAME), shown);
                assertNotNull(screen.findActor(MatchResultScreenTable.STOP_CARRY_NAME));
                assertNotNull(screen.findActor(MatchResultScreenTable.STOP_KEEP_NAME));
                assertNotNull(screen.findActor(MatchResultScreenTable.STOP_MAKE_NAME));
                assertFalse(shown.contains("stop_sub_") || shown.contains("sub_choice"), "no raw key: " + shown);
                assertTrue(shown.contains(LanguageModLoader.format("stop_sub_title", 60)), shown);
                inside(stage, panel);

                // make a change at 60: it acts at that minute and the match goes on to 75
                Long offId = screen.stopChoice().field().get(0);
                VisTextButton make = screen.findActor(MatchResultScreenTable.STOP_MAKE_NAME);
                make.setChecked(true);
                settle(stage);
                assertEquals(75, world.engine.stopMinute(), "a second substitute is allowed: the 75' stop follows");
                screen.advanceTicker(MinuteTicker.SECONDS);
                settle(stage);
                assertTrue(screen.atInterval(), "held at 75");
                inside(stage, screen.findActor(MatchResultScreenTable.INTERVAL_PANEL_NAME));
                VisTextButton carry = screen.findActor(MatchResultScreenTable.STOP_CARRY_NAME);
                carry.setChecked(true);
                settle(stage);
                assertTrue(home.getPlayedMatches().contains(match), "recorded after the last stop");
                assertTrue(match.getSubstitutions().stream().anyMatch(s -> s.getClubId().equals(home.getId())
                        && s.getMinute() == 60 && s.getOffId().equals(offId)
                        && s.getReason() == Substitution.Reason.TACTICAL), "" + match.getSubstitutions());
            } finally {
                stage.dispose();
                GameOptions.reset();
            }
        }
    }

    @Test
    void withTheOptionOffTheMatchRunsFromTheIntervalToTheWhistle() {
        EraTestOverride.load(EraTestOverride.withSubstitutes(2, "ANY"));
        Stage stage = stage(1280, 720);
        try {
            MatchResultScreenTable screen = play(stage, false);
            assertFalse(world.engine.stagedMatch());
            assertEquals(0, world.engine.stopMinute());
            screen.advanceTicker(MinuteTicker.SECONDS);
            settle(stage);
            VisTextButton silent = screen.findActor(MatchResultScreenTable.INTERVAL_WORD_NAME + "SILENT");
            silent.setChecked(true);
            settle(stage);
            assertTrue(home.getPlayedMatches().contains(match), "recorded at the word");
            assertNull(world.engine.matchAtInterval());
            assertFalse(GameOptions.askAtStops(), "off by default");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void injuryOnlyErasNeverStop() {
        EraTestOverride.load(EraTestOverride.withSubstitutes(1, "INJURY"));
        FuttoboruGameEngine.PlayerMatch pm = world.engine.startMatchResult();
        assertNotNull(pm);
        assertTrue(world.engine.playToInterval(pm, true));
        assertFalse(world.engine.stagedMatch(), "the rule lets only an injured man be changed: no stops");
        assertSame(InstantSubstitutes.TacticalAt.NONE, world.engine.stopTactical());
    }
}
