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
import com.rndmodgames.futtoboru.data.HurtCall;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.IntervalWord;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.StandingOrder;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.contracts.FollowAdviceTests;
import com.rndmodgames.futtoboru.engine.report.MatchVoices;
import com.rndmodgames.futtoboru.engine.simulation.GoalMinutes;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.engine.team.TeamSelector;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MATCH-02, headless (a no-op GL and batch): the secretary's match followed minute by minute stops at the change of
 * ends with the interval panel (score, captain and trainer, standing order, four words); a word resumes the ticker,
 * plays the second half on it and records the match; a skip leaves it to the standing order. MATCH-03: a man hurt in
 * the first half is asked about (keep on, wing, play short; the trainer's advice chosen) and the call acts.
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
        return stage(1280, 720);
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
        return playToInterval(stage, null);
    }

    /**
     * MATCH-03: as {@link #playToInterval(Stage)}, with the home side's men hurt in the match set to {@code hurt}
     * (null: as rolled) and nobody hurt on the away side, before the match is played
     */
    private MatchResultScreenTable playToInterval(Stage stage, List<MatchInjury> hurt) {
        FuttoboruGameEngine engine = world.engine;
        FuttoboruGameEngine.PlayerMatch pm = engine.startMatchResult();
        assertNotNull(pm, "the match of the day");
        if (hurt != null) {
            // the fixture reads the match's own lists: the engine plays with these men hurt
            match.getHomeInjuries().clear();
            match.getHomeInjuries().addAll(hurt);
            match.getAwayInjuries().clear();
        }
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

    /** the man the club's sheet has in place {@code slot} (the sheet frozen at kick-off is a copy of it) */
    private Player onSheet(int slot) {
        Long id = home.getTeamSheet().getPlayerId(slot);
        return home.getPlayers().stream().filter(p -> p.getId().equals(id)).findFirst().orElseThrow();
    }

    /** MATCH-03: the home back in place 2 hurt in minute 20 as a passenger, condition 70 (the trainer: the wing) */
    private MatchResultScreenTable playToIntervalWithHurtBack(Stage stage) {
        Player back = onSheet(2);
        back.setCondition(70.0);
        return playToInterval(stage,
                new ArrayList<>(List.of(new MatchInjury(back.getPerson().getId(), InjuryKind.PASSENGER, 20, null, 10))));
    }

    @Test
    void aManHurtInTheFirstHalfIsAskedAboutAndTheCallActs() {
        Stage stage = stage();
        try {
            Player back = onSheet(2);
            MatchResultScreenTable screen = playToIntervalWithHurtBack(stage);
            screen.advanceTicker(MinuteTicker.SECONDS);
            settle(stage);
            assertTrue(screen.atInterval());
            Actor panel = screen.findActor(MatchResultScreenTable.INTERVAL_PANEL_NAME);
            String shown = text(panel);
            String name = MatchVoices.surname(back);
            assertTrue(shown.contains(name), "the hurt man is named: " + shown);
            assertFalse(shown.contains("hurt_") || shown.contains("interval_"), "no raw key: " + shown);
            for (HurtCall c : HurtCall.values()) {
                if (c == HurtCall.SUBSTITUTE) {
                    assertNull(screen.findActor(MatchResultScreenTable.HURT_CALL_NAME + c.name()), "1888: none");
                } else {
                    assertNotNull(screen.findActor(MatchResultScreenTable.HURT_CALL_NAME + c.name()), c.name());
                }
            }
            assertEquals(HurtCall.WING, screen.hurtCall(), "the trainer's advice is chosen (condition 70)");
            assertTrue(shown.contains(LanguageModLoader.format("hurt_advice_wing", name)),
                    "the trainer gives his advice in words: " + shown);
            long homeFirst = firstHalfGoals(match.getHomeGoalMinutes());

            // the secretary overrules: play short, then the word
            VisTextButton shortSide = screen.findActor(MatchResultScreenTable.HURT_CALL_NAME + "SHORT");
            shortSide.setChecked(true);
            settle(stage);
            assertEquals(HurtCall.SHORT, screen.hurtCall());
            assertTrue(screen.atInterval(), "a call alone does not end the interval");
            VisTextButton silent = screen.findActor(MatchResultScreenTable.INTERVAL_WORD_NAME + "SILENT");
            silent.setChecked(true);
            settle(stage);
            assertNull(world.engine.matchAtInterval(), "the interval is over");
            assertTrue(home.getPlayedMatches().contains(match), "recorded with the call");
            MatchInjury after = match.getHomeInjuries().get(0);
            assertEquals("SHORT", after.getCall(), "the call is on the match's record");
            assertNull(after.getWorsenedMinute(), "off: no further risk");
            assertEquals(homeFirst, firstHalfGoals(match.getHomeGoalMinutes()), "the first half stands");
        } finally {
            stage.dispose();
        }
    }

    /** SUB-04: every actor of the panel inside the window */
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

    /** SUB-04: where the rules of the day allow one, the substitute is a call, advised by the trainer, and acts */
    @Test
    void theSubstituteIsOfferedWhereTheRulesAllowOne() {
        com.rndmodgames.futtoboru.engine.era.EraTestOverride.load(
                com.rndmodgames.futtoboru.engine.era.EraTestOverride.withSubstitutes(1, "INJURY"));
        try {
            for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
                world();
                java.time.LocalDateTime day = java.time.LocalDateTime.of(1965, 9, 4, 15, 0);
                world.game.setGameDate(day);
                match.setMatchDateTime(day);
                Stage stage = stage(size[0], size[1]);
                try {
                    Player back = onSheet(2);
                    MatchResultScreenTable screen = playToIntervalWithHurtBack(stage);
                    screen.advanceTicker(MinuteTicker.SECONDS);
                    settle(stage);
                    assertTrue(screen.atInterval());
                    Actor panel = screen.findActor(MatchResultScreenTable.INTERVAL_PANEL_NAME);
                    String shown = text(panel);
                    String name = MatchVoices.surname(back);
                    assertNotNull(screen.findActor(MatchResultScreenTable.HURT_CALL_NAME + "SUBSTITUTE"),
                            "the substitute is a call: " + shown);
                    assertEquals(HurtCall.SUBSTITUTE, screen.hurtCall(), "the trainer advises him");
                    assertTrue(shown.contains(LanguageModLoader.format("hurt_advice_substitute", name)), shown);
                    assertFalse(shown.contains(LanguageModLoader.getValue("interval_hurt_line").substring(0, 12))
                            && shown.contains("no substitutes"), "no 'no substitutes' line: " + shown);
                    assertFalse(shown.contains("hurt_") || shown.contains("interval_"), "no raw key: " + shown);
                    // GP-04: "hurt enough?": the trainer's read and the law before the call
                    assertNotNull(screen.findActor(MatchResultScreenTable.HURT_READ_NAME), "the trainer's read: " + shown);
                    assertNotNull(screen.findActor(MatchResultScreenTable.HURT_LAW_NAME), "the law line: " + shown);
                    assertFalse(shown.contains("hurt_read") || shown.contains("hurt_law"), "no raw key: " + shown);
                    inside(stage, panel);

                    VisTextButton silent = screen.findActor(MatchResultScreenTable.INTERVAL_WORD_NAME + "SILENT");
                    silent.setChecked(true);
                    settle(stage);
                    assertTrue(home.getPlayedMatches().contains(match), "recorded");
                    assertEquals("SUBSTITUTE", match.getHomeInjuries().get(0).getCall());
                    assertTrue(match.getSubstitutions().stream().anyMatch(s -> s.getClubId().equals(home.getId())
                            && s.getMinute() == GoalMinutes.HALF && s.getOffId().equals(back.getId())),
                            "he came on at the change of ends: " + match.getSubstitutions());
                } finally {
                    stage.dispose();
                    GameOptions.reset();
                }
            }
        } finally {
            com.rndmodgames.futtoboru.engine.era.EraTestOverride.clear();
        }
    }

    /** SUB-07: where the rules allow a substitute for any reason, the panel offers a tactical change, and it acts */
    @Test
    void aTacticalSubstituteIsOfferedUnderTheAnyRule() {
        com.rndmodgames.futtoboru.engine.era.EraTestOverride.load(
                com.rndmodgames.futtoboru.engine.era.EraTestOverride.withSubstitutes(1, "ANY"));
        try {
            for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
                world();
                java.time.LocalDateTime day = java.time.LocalDateTime.of(1966, 9, 3, 15, 0);
                world.game.setGameDate(day);
                match.setMatchDateTime(day);
                Stage stage = stage(size[0], size[1]);
                try {
                    MatchResultScreenTable screen = playToInterval(stage, new ArrayList<>());
                    screen.advanceTicker(MinuteTicker.SECONDS);
                    settle(stage);
                    assertTrue(screen.atInterval());
                    Actor panel = screen.findActor(MatchResultScreenTable.INTERVAL_PANEL_NAME);
                    String shown = text(panel);
                    assertTrue(screen.tactical().open(), "a tactical change is open: " + shown);
                    com.kotcrab.vis.ui.widget.VisSelectBox<?> off =
                            screen.findActor(MatchResultScreenTable.TACTICAL_OFF_NAME);
                    assertNotNull(off, "the choice of who goes off: " + shown);
                    assertFalse(shown.contains("sub_") || shown.contains("interval_"), "no raw key: " + shown);
                    assertTrue(shown.contains(LanguageModLoader.getValue(MatchVoices.Voice.TRAINER.labelKey)), shown);
                    inside(stage, panel);
                    assertNull(screen.tacticalOrder(), "the trainer's way until a man is picked");

                    // the secretary takes off the first man listed after the trainer / keep choices
                    off.setSelectedIndex(2);
                    Long offId = screen.tactical().field().get(0);
                    assertNotNull(screen.tacticalOrder());
                    assertEquals(offId, screen.tacticalOrder().offId());
                    VisTextButton silent = screen.findActor(MatchResultScreenTable.INTERVAL_WORD_NAME + "SILENT");
                    silent.setChecked(true);
                    settle(stage);
                    assertTrue(home.getPlayedMatches().contains(match), "recorded");
                    assertTrue(match.getSubstitutions().stream().anyMatch(s -> s.getClubId().equals(home.getId())
                            && s.getMinute() == GoalMinutes.HALF && s.getOffId().equals(offId)
                            && s.getReason() == com.rndmodgames.futtoboru.data.Substitution.Reason.TACTICAL),
                            "he came off at the change of ends: " + match.getSubstitutions());
                } finally {
                    stage.dispose();
                    GameOptions.reset();
                }
            }
        } finally {
            com.rndmodgames.futtoboru.engine.era.EraTestOverride.clear();
        }
    }

    /** FIX-SUBORDER: 3 Sep 1966 under one substitute for any reason, the clock set for the match */
    private void anyRuleDay() {
        java.time.LocalDateTime day = java.time.LocalDateTime.of(1966, 9, 3, 15, 0);
        world.game.setGameDate(day);
        match.setMatchDateTime(day);
    }

    /**
     * FIX-SUBORDER: one substitute allowed and him sent on for the hurt man: the tactical row is disabled and says why
     * (no change, the secretary's or the trainer's); another call opens it again.
     */
    @Test
    void theSubstituteForTheHurtManClosesTheTacticalRow() {
        com.rndmodgames.futtoboru.engine.era.EraTestOverride.load(
                com.rndmodgames.futtoboru.engine.era.EraTestOverride.withSubstitutes(1, "ANY"));
        try {
            for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
                world();
                anyRuleDay();
                Stage stage = stage(size[0], size[1]);
                try {
                    Player back = onSheet(2);
                    MatchResultScreenTable screen = playToIntervalWithHurtBack(stage);
                    screen.advanceTicker(MinuteTicker.SECONDS);
                    settle(stage);
                    assertTrue(screen.atInterval());
                    assertTrue(screen.tactical().open(), "a tactical change is open");
                    screen.chooseHurtCall(HurtCall.SUBSTITUTE);
                    settle(stage);
                    Actor panel = screen.findActor(MatchResultScreenTable.INTERVAL_PANEL_NAME);
                    String shown = text(panel);
                    assertTrue(screen.tacticalBlocked(), shown);
                    String line = LanguageModLoader.format("interval_sub_used_line", MatchVoices.surname(back));
                    assertTrue(shown.contains(line), "the why line: " + shown);
                    assertNotNull(screen.findActor(MatchResultScreenTable.TACTICAL_WHY_NAME));
                    com.kotcrab.vis.ui.widget.VisSelectBox<?> off =
                            screen.findActor(MatchResultScreenTable.TACTICAL_OFF_NAME);
                    assertTrue(off.isDisabled(), "the tactical row is disabled");
                    assertFalse(shown.contains("interval_sub_used"), "no raw key: " + shown);
                    inside(stage, panel);
                    off.setSelectedIndex(2);
                    assertNull(screen.tacticalOrder(), "no order while the substitute goes on for the hurt man");

                    // play short instead: the substitute is free again
                    screen.chooseHurtCall(HurtCall.SHORT);
                    settle(stage);
                    assertFalse(screen.tacticalBlocked());
                    assertFalse(off.isDisabled());
                    assertNull(screen.findActor(MatchResultScreenTable.TACTICAL_WHY_NAME));
                    assertFalse(text(panel).contains(line));

                    // back to the substitute, then the word: he comes on, no tactical change and nothing dropped
                    screen.chooseHurtCall(HurtCall.SUBSTITUTE);
                    settle(stage);
                    VisTextButton silent = screen.findActor(MatchResultScreenTable.INTERVAL_WORD_NAME + "SILENT");
                    silent.setChecked(true);
                    settle(stage);
                    assertTrue(home.getPlayedMatches().contains(match), "recorded");
                    assertFalse(match.getSubstitutions().stream().anyMatch(s -> s.getClubId().equals(home.getId())
                            && s.getReason() == com.rndmodgames.futtoboru.data.Substitution.Reason.TACTICAL),
                            "no tactical change: " + match.getSubstitutions());
                    assertTrue(match.getSubOrdersDropped().isEmpty(), "nothing ordered, nothing dropped");
                } finally {
                    stage.dispose();
                    GameOptions.reset();
                }
            }
        } finally {
            com.rndmodgames.futtoboru.engine.era.EraTestOverride.clear();
        }
    }

    /** FIX-SUBORDER: an order that reaches the engine with the one substitute used for the hurt man is reported */
    @Test
    void aTacticalOrderDroppedForTheHurtManIsReported() {
        com.rndmodgames.futtoboru.engine.era.EraTestOverride.load(
                com.rndmodgames.futtoboru.engine.era.EraTestOverride.withSubstitutes(1, "ANY"));
        try {
            anyRuleDay();
            Player back = onSheet(2);
            back.setCondition(70.0);
            FuttoboruGameEngine engine = world.engine;
            FuttoboruGameEngine.PlayerMatch pm = engine.startMatchResult();
            match.getHomeInjuries().clear();
            match.getHomeInjuries().add(new MatchInjury(back.getPerson().getId(), InjuryKind.PASSENGER, 20, null, 10));
            match.getAwayInjuries().clear();
            assertTrue(engine.playToInterval(pm));
            com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.TacticalAt at = engine.intervalTactical(0);
            assertTrue(at.open());
            Long offId = at.field().stream().filter(id -> !id.equals(back.getId())).findFirst().orElseThrow();
            Long onId = at.bench().get(0);
            engine.giveIntervalOrders(IntervalWord.SILENT, java.util.Map.of(back.getPerson().getId(),
                    HurtCall.SUBSTITUTE),
                    new com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes.Order(offId, onId));
            assertTrue(home.getPlayedMatches().contains(match));
            assertEquals(1, match.getSubOrdersDropped().size(), "the order was not carried out: "
                    + match.getSubstitutions());
            assertEquals(offId, match.getSubOrdersDropped().get(0).getOffId());
            List<String> lines = com.rndmodgames.futtoboru.engine.report.SubstituteWords.reportLines(world.game,
                    match, LanguageModLoader::getValue);
            assertTrue(lines.stream().anyMatch(l -> l.startsWith(home.getName() + " meant to send")
                    && l.contains("already gone on for the injured man")), lines.toString());
        } finally {
            com.rndmodgames.futtoboru.engine.era.EraTestOverride.clear();
        }
    }

    /** SUB-07: under the 1965-66 injury rule there is no tactical choice */
    @Test
    void noTacticalChoiceUnderTheInjuryRule() {
        com.rndmodgames.futtoboru.engine.era.EraTestOverride.load(
                com.rndmodgames.futtoboru.engine.era.EraTestOverride.withSubstitutes(1, "INJURY"));
        try {
            java.time.LocalDateTime day = java.time.LocalDateTime.of(1965, 9, 4, 15, 0);
            world.game.setGameDate(day);
            match.setMatchDateTime(day);
            Stage stage = stage();
            try {
                MatchResultScreenTable screen = playToInterval(stage, new ArrayList<>());
                screen.advanceTicker(MinuteTicker.SECONDS);
                settle(stage);
                assertTrue(screen.atInterval());
                assertNull(screen.findActor(MatchResultScreenTable.TACTICAL_OFF_NAME));
                assertFalse(screen.tactical().open());
            } finally {
                stage.dispose();
            }
        } finally {
            com.rndmodgames.futtoboru.engine.era.EraTestOverride.clear();
        }
    }

    @Test
    void aSkipFollowsTheTrainer() {
        Stage stage = stage();
        try {
            MatchResultScreenTable screen = playToIntervalWithHurtBack(stage);
            screen.advanceTicker(MinuteTicker.SECONDS);
            settle(stage);
            assertTrue(screen.atInterval());
            screen.skipTicker();
            assertTrue(home.getPlayedMatches().contains(match));
            assertEquals("WING", match.getHomeInjuries().get(0).getCall(), "the trainer's call stands");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void nobodyHurtAsksNothing() {
        Stage stage = stage();
        try {
            MatchResultScreenTable screen = playToInterval(stage, new ArrayList<>());
            screen.advanceTicker(MinuteTicker.SECONDS);
            settle(stage);
            assertTrue(screen.atInterval());
            assertNull(screen.findActor(MatchResultScreenTable.HURT_CALL_NAME + "KEEP"), "nobody hurt: no question");
            assertNull(screen.hurtCall());
        } finally {
            stage.dispose();
        }
    }

    /** TAC66-13b: the half-time panel of a 1965 match offers the modern steps, fits both sizes, and a pick acts */
    @Test
    @SuppressWarnings("unchecked")
    void theHalfTimePanelOffersTheModernStepsAndAPickReachesTheEngine() {
        for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
            world();
            java.time.LocalDateTime day = java.time.LocalDateTime.of(1965, 9, 4, 15, 0);
            world.game.setGameDate(day);
            match.setMatchDateTime(day);
            Stage stage = stage(size[0], size[1]);
            try {
                MatchResultScreenTable screen = playToInterval(stage);
                screen.advanceTicker(MinuteTicker.SECONDS);
                settle(stage);
                assertTrue(screen.atInterval());
                IntervalStepsPanel steps = screen.stepsPanel();
                assertNotNull(steps, "1965: the modern book's steps are offered");
                String shown = text(steps);
                assertFalse(shown.contains("interval_steps") || shown.contains("tac_"), "no raw key: " + shown);
                inside(stage, screen.findActor(MatchResultScreenTable.INTERVAL_PANEL_NAME));
                com.kotcrab.vis.ui.widget.VisSelectBox<Object> backs = steps.findActor(
                        com.rndmodgames.futtoboru.tables.tactics.ModernInstructionsPanel.PICK + "backs");
                assertNotNull(backs, "the backs drop-down");
                assertNotNull(steps.findActor(com.rndmodgames.futtoboru.tables.tactics.ModernInstructionsPanel.PICK
                        + "shape"), "TACUI-HT-B: the shape is offered at half-time");
                assertTrue(steps.codes().isEmpty(), "nothing ordered yet");
                String label = com.rndmodgames.futtoboru.engine.tactics.TacticWords.text(
                        com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.loadDefault()
                                .step("backs", "stayHome").labelKey(), true);
                for (Object item : backs.getItems()) {
                    if (item.toString().equals(label)) {
                        backs.setSelected(item);
                    }
                }
                assertEquals(List.of(com.rndmodgames.futtoboru.engine.tactics.TacticSteps.code("backs:stayHome")),
                        steps.codes());
                ((VisTextButton) screen.findActor(MatchResultScreenTable.INTERVAL_WORD_NAME + "SILENT"))
                        .setChecked(true);
                settle(stage);
                assertNull(world.engine.matchAtInterval(), "the word with the step ends the interval");
                assertTrue(home.getPlayedMatches().contains(match));
            } finally {
                stage.dispose();
            }
        }
    }

    /**
     * TACUI-HT: every setting the 1965 half-time grid offers (the shape group's centre half, wing halves and
     * interchange included) has a drop-down, picking the other step is an order that reaches the engine, and the panel
     * fits 960x540 and 1280x720.
     */
    @Test
    @SuppressWarnings("unchecked")
    void everyOfferedHalfTimeSettingHasADropDownAndItsPickIsAnOrder() {
        for (int[] size : new int[][] { { 960, 540 }, { 1280, 720 } }) {
            world();
            java.time.LocalDateTime day = java.time.LocalDateTime.of(1965, 9, 4, 15, 0);
            world.game.setGameDate(day);
            match.setMatchDateTime(day);
            Stage stage = stage(size[0], size[1]);
            try {
                MatchResultScreenTable screen = playToInterval(stage);
                screen.advanceTicker(MinuteTicker.SECONDS);
                settle(stage);
                IntervalStepsPanel steps = screen.stepsPanel();
                assertNotNull(steps);
                com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue cat =
                        com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.loadDefault();
                List<Integer> expected = new ArrayList<>();
                for (com.rndmodgames.futtoboru.engine.tactics.TacticSteps.Offer o
                        : com.rndmodgames.futtoboru.engine.tactics.TacticSteps.offered(cat, 1965, null, false)) {
                    com.kotcrab.vis.ui.widget.VisSelectBox<Object> box = steps.findActor(
                            com.rndmodgames.futtoboru.tables.tactics.ModernInstructionsPanel.PICK + o.setting().id());
                    assertNotNull(box, "a drop-down for " + o.setting().id());
                    com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step other = o.steps().stream()
                            .filter(st -> !st.id().equals(o.setting().defaultId())).findFirst().orElseThrow();
                    String label = com.rndmodgames.futtoboru.engine.tactics.TacticWords.text(other.labelKey(), true);
                    for (Object item : box.getItems()) {
                        if (item.toString().equals(label)) {
                            box.setSelected(item);
                        }
                    }
                    expected.add(com.rndmodgames.futtoboru.engine.tactics.TacticSteps.code(other));
                }
                assertEquals(expected, steps.codes(), "one order per offered setting");
                assertTrue(expected.size() >= 20, "the grid is the whole in-play sheet: " + expected.size());
                settle(stage);
                inside(stage, screen.findActor(MatchResultScreenTable.INTERVAL_PANEL_NAME));
                ((VisTextButton) screen.findActor(MatchResultScreenTable.INTERVAL_WORD_NAME + "SILENT"))
                        .setChecked(true);
                settle(stage);
                assertNull(world.engine.matchAtInterval(), "the word with the steps ends the interval");
                assertTrue(home.getPlayedMatches().contains(match));
            } finally {
                stage.dispose();
            }
        }
    }

    /** TACUI-HT-B: a shape pick and a passing pick at half-time are one order each, with a why line, and fit both sizes */
    @Test
    @SuppressWarnings("unchecked")
    void aShapePickAndAPassingPickAtHalfTimeAreOneOrderEachWithAWhyLine() {
        for (int[] size : new int[][] { { 960, 540 }, { 1280, 720 } }) {
            world();
            java.time.LocalDateTime day = java.time.LocalDateTime.of(1965, 9, 4, 15, 0);
            world.game.setGameDate(day);
            match.setMatchDateTime(day);
            Stage stage = stage(size[0], size[1]);
            try {
                MatchResultScreenTable screen = playToInterval(stage);
                screen.advanceTicker(MinuteTicker.SECONDS);
                settle(stage);
                IntervalStepsPanel steps = screen.stepsPanel();
                assertNotNull(steps);
                com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue cat =
                        com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.loadDefault();
                List<Integer> expected = new ArrayList<>();
                for (String id : new String[] { "shape", "passing" }) {
                    com.kotcrab.vis.ui.widget.VisSelectBox<Object> box = steps.findActor(
                            com.rndmodgames.futtoboru.tables.tactics.ModernInstructionsPanel.PICK + id);
                    assertNotNull(box, "a drop-down for " + id);
                    assertNotNull(steps.findActor(com.rndmodgames.futtoboru.tables.tactics.ModernInstructionsPanel.WHY + id),
                            "a why line for " + id);
                    com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting setting = cat.setting(id);
                    com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step held =
                            com.rndmodgames.futtoboru.engine.tactics.TacticSheetView.stepOf(
                                    sheetTactic(screen), setting, cat);
                    com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step other = null;
                    for (Object item : box.getItems()) {
                        for (com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step st : setting.steps()) {
                            if (item.toString().equals(com.rndmodgames.futtoboru.engine.tactics.TacticWords.text(st.labelKey(), true))
                                    && st != held && other == null) {
                                other = st;
                                box.setSelected(item);
                            }
                        }
                    }
                    assertNotNull(other, id);
                    expected.add(com.rndmodgames.futtoboru.engine.tactics.TacticSteps.code(other));
                }
                assertEquals(expected, steps.codes(), "one order each");
                inside(stage, screen.findActor(MatchResultScreenTable.INTERVAL_PANEL_NAME));
                ((VisTextButton) screen.findActor(MatchResultScreenTable.INTERVAL_WORD_NAME + "SILENT"))
                        .setChecked(true);
                settle(stage);
                assertNull(world.engine.matchAtInterval());
                assertTrue(home.getPlayedMatches().contains(match));
            } finally {
                stage.dispose();
            }
        }
    }

    private com.rndmodgames.futtoboru.data.Tactic sheetTactic(MatchResultScreenTable screen) {
        return home.getTeamSheet() != null ? home.getTeamSheet().getTactic() : null;
    }

    /** TAC66-13b: 1888 has no modern book: no step section */
    @Test
    void anOldBookHasNoStepSection() {
        Stage stage = stage();
        try {
            MatchResultScreenTable screen = playToInterval(stage);
            screen.advanceTicker(MinuteTicker.SECONDS);
            settle(stage);
            assertTrue(screen.atInterval());
            assertNull(screen.stepsPanel());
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
