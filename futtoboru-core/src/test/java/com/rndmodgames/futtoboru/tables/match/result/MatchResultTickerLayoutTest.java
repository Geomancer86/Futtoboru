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
import org.junit.jupiter.api.AfterEach;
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
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.morale.DressingRoomWord;
import com.rndmodgames.futtoboru.engine.report.MatchWhy;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.report.MatchVoices;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.match.watch.MatchStatsTable;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.kotcrab.vis.ui.widget.VisTextButton;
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
        GameOptions.reset(); // the defaults (tests keep the preferences in memory, FIX-PREFS)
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

    @AfterEach
    void options() {
        GameOptions.reset();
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

    /**
     * MD-01h: the secretary's own match, his captain (Dewhurst) given orders and a word, a man (Drummond) carried off
     * before the break and a tired eleven: at the half-time minute the ticker shows the score, the change-of-ends mark,
     * the captain and the trainer; after the whistle the result screen carries their last word.
     */
    private void secretarysMatch() {
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(home.getId());
        world.game.setOwner(owner);
        home.getPlayers().get(5).getPerson().setLastname("Drummond");
        TeamSheet sheet = new TeamSheet(home.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        for (int i = 0; i < 11; i++) {
            Player p = home.getPlayers().get(i);
            p.setId(world.game.getIdAllocator().nextId());
            sheet.setPlayerId(i, p.getId());
        }
        sheet.setCaptainId(home.getPlayers().get(2).getId());
        sheet.recordOrders(match.getId());
        match.setHomeSheet(sheet);
        match.setHomeWhy(List.of(MatchWhy.JADED));
        match.setHomeWord(DressingRoomWord.TOWN);
        match.getHomeInjuries().add(new MatchInjury(home.getPlayers().get(5).getPerson().getId(),
                InjuryKind.CARRIED_OFF, 30, null, 21));
    }

    @Test
    void theHalfTimeBlockShowsTheEndsTheCaptainAndTheTrainerAndFits() {
        secretarysMatch();
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                MatchResultScreenTable screen = screen(stage, size, true);
                assertTrue(named(screen, "ticker-ends").isEmpty(), where + ": no mark before the interval");
                assertFalse(text(screen).contains(LanguageModLoader.getValue("voices_label_captain")), where);

                screen.advanceTicker(MinuteTicker.SECONDS / 2 + 0.05f);
                settle(stage);
                Scoreboard board = screen.findActor("ticker-scoreboard");
                assertTrue(text(board).contains("1 - 1"), where + ": " + text(board));
                List<Actor> ends = named(screen, "ticker-ends");
                assertEquals(1, ends.size(), where + ": one change-of-ends mark");
                String mark = text((Group) ends.get(0));
                assertTrue(mark.contains("Everton") && mark.contains("1"), where + ": the half-time score " + mark);
                assertTrue(mark.contains(LanguageModLoader.getValue("voices_label_interval")), where + ": " + mark);
                List<String> half = new ArrayList<>();
                for (MatchVoices.Line l : screen.tickerLinesNow()) {
                    if (l.minute() == MinuteTicker.HALF) {
                        half.add(l.voice().name());
                    }
                }
                assertEquals(List.of("INTERVAL", "REPORTER", "CAPTAIN", "CAPTAIN", "TRAINER"), half, where);
                String all = text(screen);
                assertTrue(all.contains(LanguageModLoader.getValue("voices_label_captain")), where);
                assertTrue(all.contains(LanguageModLoader.getValue("voices_label_trainer")), where);
                assertTrue(all.contains("Dewhurst: "), where + ": the captain speaks under his name");
                assertTrue(all.contains("Drummond"), where + ": the trainer names the man carried off");
                assertNoRawKeys(screen, where);
                assertFits(stage, screen, where + " at the interval");
                for (Actor row : ends) {
                    assertTrue(bounds(row)[2] <= bounds(row.getParent().getParent())[2] + EPS,
                            where + ": the mark past its card");
                }
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theResultScreenCarriesTheCaptainAndTheTrainerAtTheWhistle() {
        secretarysMatch();
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                MatchResultScreenTable screen = screen(stage, size, true);
                screen.skipTicker();
                settle(stage);
                assertFalse(screen.tickerRunning(), where);
                Group whistle = screen.findActor("result-whistle");
                assertNotNull(whistle, where + ": the whistle block");
                String words = text(whistle);
                assertTrue(words.contains("Dewhurst: "), where + ": " + words);
                assertTrue(words.contains("Drummond"), where + ": laid up after the match: " + words);
                assertEquals(3, named(whistle, "whistle-line").size(), where + ": result, word, trainer");
                assertNoRawKeys(screen, where);
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
        // not the secretary's match: no captain or trainer speak for another club
        world.game.getOwner().setCurrentClubId(null);
        Stage stage = stage();
        try {
            MatchResultScreenTable screen = screen(stage, SIZES[0], false);
            assertNull(screen.findActor("result-whistle"));
        } finally {
            stage.dispose();
        }
    }

    /**
     * CMP-02: an instant match whose stronger home side (Preston) won the second half against a tired Everton: the
     * ticker tells the reporter's period sentences (the kick-off, who pressed, the ground, tired legs, the referee
     * at the whistle) as their minute comes, with no raw key, inside the panel at both sizes.
     */
    @Test
    void anInstantMatchTellsTheReportersPeriodSentencesAndFits() {
        match.setHomeWhy(List.of(MatchWhy.STRONGER));
        match.setAwayWhy(List.of(MatchWhy.WEAKER, MatchWhy.JADED));
        MatchVoices.Input in = MatchVoices.inputOf(world.game, match, null);
        assertNotNull(in.press(), "an instant match carries the reporter's facts");
        List<MatchVoices.Line> press = new ArrayList<>(MatchVoices.lines(in));
        press.removeAll(MatchVoices.lines(in.withPress(null)));
        assertTrue(press.size() >= 4, "kick-off, pressed, ground, tired legs, whistle: " + press);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                MatchResultScreenTable screen = screen(stage, size, true);
                List<MatchVoices.Line> seen = new ArrayList<>();
                boolean shown = false;
                for (int step = 0; step < 88; step++) {
                    screen.advanceTicker(MinuteTicker.SECONDS / 90f);
                    settle(stage);
                    for (MatchVoices.Line l : screen.tickerLinesNow()) {
                        if (!seen.contains(l)) {
                            seen.add(l);
                        }
                    }
                    String all = text(screen);
                    for (MatchVoices.Line l : press) {
                        shown |= all.contains(l.text());
                    }
                    if (step % 22 == 0) {
                        assertNoRawKeys(screen, where + " step " + step);
                        assertFits(stage, screen, where + " step " + step);
                    }
                }
                assertTrue(shown, where + ": a period sentence is on the screen");
                for (MatchVoices.Line l : press) {
                    if (l.minute() < 85) {
                        assertTrue(seen.contains(l), where + ": told at its minute: " + l);
                    }
                }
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

    /**
     * WHY-ECS: the why card of an ECS match won by the side weaker on paper names Goodall's goals first, then "On
     * paper" the men short, with no raw key and inside the panel at 1280x720 and 2560x1440.
     */
    @Test
    void theWhyCardOfAnEcsMatchLeadsWithThePlayAndFits() {
        for (Player p : home.getPlayers()) {
            p.setId(world.game.getIdAllocator().nextId());
        }
        Long goodall = home.getPlayers().get(0).getId();
        match.setHomeWhy(List.of(MatchWhy.PLAYED, MatchWhy.GOALS + ":" + goodall + "," + goodall,
                MatchWhy.CHANCES + ":9:4", MatchWhy.SHORT + ":3", MatchWhy.WEAKER));
        match.setAwayWhy(List.of(MatchWhy.PLAYED, MatchWhy.GOALS + ":og", MatchWhy.STRONGER));
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                MatchResultScreenTable screen = screen(stage, size, false);
                Group why = screen.findActor("result-why");
                assertNotNull(why, where + ": the why card");
                String t = text(why);
                String goals = LanguageModLoader.format("match_why_goals",
                        LanguageModLoader.format("match_why_goal_brace", "J. Goodall", "2"));
                String paper = LanguageModLoader.format("match_why_paper_only", "").trim();
                assertTrue(t.contains(goals), where + ": " + t);
                assertTrue(t.indexOf(goals) < t.indexOf(paper), where + ": the play before the paper: " + t);
                assertTrue(t.contains(LanguageModLoader.getValue("match_why_own_goal_one")), where + ": " + t);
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

    /** MD-01i: a press of a toggle on the ticker (its listener runs as on a click) */
    private static void press(MatchResultScreenTable screen, String name) {
        VisTextButton b = screen.findActor(name);
        assertNotNull(b, name);
        b.setProgrammaticChangeEvents(true);
        b.setChecked(true);
        b.setProgrammaticChangeEvents(false);
    }

    /**
     * MD-01i: the secretary's match told in "All voices", switched in play to "Key events" (goals, the man carried
     * off, the change of ends, half time) and back; the switch and the speed sit inside the ticker card at every size.
     */
    @Test
    void theTwoModesSwitchInPlayAndFit() {
        secretarysMatch();
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                MatchResultScreenTable screen = screen(stage, size, true);
                assertNotNull(screen.findActor("ticker-controls"), where);
                assertTrue(((VisTextButton) screen.findActor("ticker-mode-ALL")).isChecked(), where + ": the default");
                assertTrue(((VisTextButton) screen.findActor("ticker-speed-NORMAL")).isChecked(), where);
                screen.advanceTicker(MinuteTicker.SECONDS / 2 + 0.05f);
                settle(stage);
                String all = text(screen);
                assertTrue(all.contains(LanguageModLoader.getValue("voices_label_crowd")), where);
                assertTrue(all.contains(LanguageModLoader.getValue("voices_label_captain")), where);
                int allRows = named(screen, "voice-line").size() + named(screen, "ticker-ends").size();
                assertFits(stage, screen, where + " all voices");

                press(screen, "ticker-mode-KEY");
                settle(stage);
                assertEquals(GameOptions.TickerMode.KEY, GameOptions.tickerMode(), where + ": remembered");
                assertTrue(screen.tickerRunning(), where + ": the switch does not stop the match");
                List<String> kinds = new ArrayList<>();
                for (MatchVoices.Line l : screen.tickerLinesNow()) {
                    assertTrue(l.key(), where + ": not a key event " + l);
                    kinds.add(l.minute() + " " + l.voice());
                }
                assertEquals(List.of("12 REPORTER", "30 REPORTER", "40 REPORTER", "45 INTERVAL", "45 REPORTER"), kinds,
                        where + ": goal, the man carried off, goal, the change of ends, half time");
                String key = text(screen);
                assertFalse(key.contains(LanguageModLoader.getValue("voices_label_crowd")), where);
                assertFalse(key.contains(LanguageModLoader.getValue("voices_label_captain")), where);
                assertTrue(key.contains("Drummond"), where + ": the reporter tells the man hurt");
                assertTrue(key.contains("Goodall"), where);
                int keyRows = named(screen, "voice-line").size() + named(screen, "ticker-ends").size();
                assertEquals(5, keyRows, where);
                assertTrue(keyRows < allRows, where);
                assertNoRawKeys(screen, where);
                assertFits(stage, screen, where + " key events");

                press(screen, "ticker-mode-ALL");
                settle(stage);
                assertTrue(text(screen).contains(LanguageModLoader.getValue("voices_label_crowd")), where + ": back");
                assertEquals(GameOptions.TickerMode.ALL, GameOptions.tickerMode(), where);
            } finally {
                stage.dispose();
            }
        }
    }

    /** MD-01i: the remembered mode is the one the next match starts in; Fast ends the match in half the time. */
    @Test
    void theRememberedModeAndSpeedCarryToTheNextMatch() {
        GameOptions.setTickerMode(GameOptions.TickerMode.KEY);
        Stage stage = stage();
        try {
            MatchResultScreenTable screen = screen(stage, SIZES[0], true);
            assertTrue(((VisTextButton) screen.findActor("ticker-mode-KEY")).isChecked());
            press(screen, "ticker-speed-FAST");
            assertEquals(GameOptions.TickerSpeed.FAST, GameOptions.tickerSpeed());
            screen.advanceTicker(MinuteTicker.SECONDS / 4 + 0.05f);
            settle(stage);
            assertTrue(screen.tickerRunning());
            assertTrue(screen.tickerLinesNow().stream().allMatch(MatchVoices.Line::key));
            assertTrue(screen.tickerLinesNow().stream().anyMatch(l -> l.minute() == MinuteTicker.HALF),
                    "a quarter of the normal time at Fast is half time");
            screen.advanceTicker(MinuteTicker.SECONDS / 4 + 0.05f);
            settle(stage);
            assertFalse(screen.tickerRunning(), "full time at Fast in half the normal time");
            assertNotNull(screen.findActor("result-scoreboard"));
        } finally {
            stage.dispose();
        }
    }

    /**
     * MD-01i: an instant match's full-time panel: the goals and the men hurt counted, every other row named once with
     * "the reporter kept no count", never a dash; the weather and the gate among the facts.
     */
    @Test
    void theFullTimePanelOfAnInstantMatchIsHonest() {
        match.getAwayInjuries().add(new MatchInjury(away.getPlayers().get(2).getPerson().getId(), InjuryKind.KNOCK,
                70, null, 0));
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                MatchResultScreenTable screen = screen(stage, size, false);
                Group panel = screen.findActor("result-full-time");
                assertNotNull(panel, where);
                String t = text(panel);
                assertTrue(t.contains(LanguageModLoader.getValue("stats_goals")), where);
                assertTrue(t.contains(LanguageModLoader.getValue("stats_injuries")), where + ": the men hurt are known");
                Label note = screen.findActor(MatchStatsTable.NO_COUNT);
                assertNotNull(note, where + ": the rows with no count are named");
                String n = note.getText().toString();
                assertTrue(n.contains(LanguageModLoader.getValue("stats_shots")), where + ": " + n);
                assertTrue(n.contains(LanguageModLoader.getValue("stats_possession")), where + ": " + n);
                assertFalse(n.contains(LanguageModLoader.getValue("stats_goals") + ","), where + ": goals are counted");
                assertTrue(n.endsWith(LanguageModLoader.format("stats_no_count", "")
                        .substring(LanguageModLoader.format("stats_no_count", "").indexOf(':'))), where + ": " + n);
                assertNoBareDash(screen, where);
                String all = text(screen);
                assertTrue(all.contains(LanguageModLoader.getValue("match_weather")), where + ": the weather");
                assertTrue(all.contains(LanguageModLoader.getValue("match_attendance")), where + ": the gate");
                assertTrue(all.contains("7,000") || all.contains("7.000") || all.contains("7000"), where);
                assertNoRawKeys(screen, where);
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    /**
     * MD-01i: an ECS match fills the panel from its stored stats ({@code T3:}, PASS-WHY: long balls apart): every row
     * counted, no note, and the why line under the passes.
     */
    @Test
    void theFullTimePanelOfAnEcsMatchIsFilledFromItsStats() {
        match.setStats("T3:55,2,9,5,4,3,2,1,2,3,0,120,80,67,6,4,90,25,45,1,6,3,2,2,3,2,1,3,1,100,60,60,5,3,80,20");
        assertFalse(MatchStats.of(match).goalsOnly());
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                MatchResultScreenTable screen = screen(stage, size, false);
                Group panel = screen.findActor("result-full-time");
                assertNotNull(panel, where);
                assertNull(screen.findActor(MatchStatsTable.NO_COUNT), where + ": every row has its count");
                assertNotNull(screen.findActor(MatchStatsTable.PASS_WHY), where + ": the pass why line");
                String t = text(panel);
                for (MatchStats.Row row : MatchStats.rows(1888)) {
                    if (row == MatchStats.Row.SUBS) {
                        continue; // INST-PAR: the substitutes line shows only once one came on
                    }
                    assertTrue(t.contains(LanguageModLoader.getValue(row.labelKey())), where + ": " + row);
                }
                assertTrue(t.contains("55%") && t.contains("45%"), where + ": possession " + t);
                assertTrue(t.contains("120") && t.contains("67%"), where + ": passes " + t);
                assertNoBareDash(screen, where);
                assertNoRawKeys(screen, where);
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
        // an older ECS save (T1:) lacks the pass rows: those are named, never dashed
        match.setStats("T1:55,2,9,5,4,3,2,1,2,3,0,45,1,6,3,2,2,3,2,1,3,1");
        Stage stage = stage();
        try {
            MatchResultScreenTable screen = screen(stage, SIZES[0], false);
            Label note = screen.findActor(MatchStatsTable.NO_COUNT);
            assertNotNull(note);
            assertTrue(note.getText().toString().contains(LanguageModLoader.getValue("stats_passes")));
            assertFalse(note.getText().toString().contains(LanguageModLoader.getValue("stats_shots")));
            assertNoBareDash(screen, "T1");
        } finally {
            stage.dispose();
        }
    }

    /**
     * ECS-PARITY: a match the ECS engine played ({@code EcsParityTests.playedByEcs}): the ticker tells its own shots,
     * saves, corners, fouls, offsides and the man hurt at their minutes beside the goals; "Key events" keeps the goals
     * and the man hurt but no shot; the full-time panel shows the counts of its log; all inside the panel at every size.
     */
    @Test
    void theTickerAndThePanelOfAnEcsMatchTellItsOwnEventsAndFit() {
        com.rndmodgames.futtoboru.engine.report.EcsParityTests.playedByEcs(world.game, match, home, away);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                MatchResultScreenTable screen = screen(stage, size, true);
                float minute = MinuteTicker.SECONDS / MinuteTicker.MINUTES;
                screen.advanceTicker(7 * minute + 0.01f);
                settle(stage);
                List<MatchVoices.Line> now = screen.tickerLinesNow();
                assertTrue(now.stream().anyMatch(l -> l.minute() == 4 && l.text().contains("Ross")),
                        where + ": the shot is told " + now);
                assertTrue(now.stream().anyMatch(l -> l.minute() == 4 && l.text().contains("Smalley")),
                        where + ": the keeper's save is told " + now);
                assertTrue(now.stream().anyMatch(l -> l.minute() == 6 && l.text().contains("Preston")),
                        where + ": the corner is told " + now);
                assertFalse(now.stream().anyMatch(l -> l.minute() > 7), where + ": nothing later yet");
                assertNoRawKeys(screen, where);
                assertFits(stage, screen, where + " early on");

                screen.advanceTicker(24 * minute);
                settle(stage);
                now = screen.tickerLinesNow();
                assertTrue(now.stream().anyMatch(l -> l.minute() == 30 && l.text().contains("Holt")),
                        where + ": the man hurt is told " + now);
                assertTrue(now.stream().anyMatch(l -> l.minute() == 21), where + ": the offside is told " + now);
                assertNoRawKeys(screen, where);
                assertFits(stage, screen, where + " at the half hour");

                press(screen, "ticker-mode-KEY");
                settle(stage);
                for (MatchVoices.Line l : screen.tickerLinesNow()) {
                    assertTrue(l.key(), where + ": not a key event " + l);
                }
                assertTrue(screen.tickerLinesNow().stream().anyMatch(l -> l.minute() == 30), where + ": the man hurt");
                assertFits(stage, screen, where + " key events");
                press(screen, "ticker-mode-ALL");

                screen.skipTicker();
                settle(stage);
                Group panel = screen.findActor("result-full-time");
                assertNotNull(panel, where);
                assertNull(screen.findActor(MatchStatsTable.NO_COUNT), where + ": every row has its count");
                MatchStats stats = MatchStats.of(match);
                assertEquals(2, stats.value(MatchStats.Row.CORNERS, true), where);
                assertEquals(3, stats.value(MatchStats.Row.SHOTS, true), where);
                assertNoBareDash(screen, where);
                assertNoRawKeys(screen, where);
                assertFits(stage, screen, where + " at full time");
            } finally {
                stage.dispose();
            }
        }
    }

    /**
     * REF-01: the referee takes charge on the ticker at the kick-off; the result's facts name him and both umpires in
     * words and stars, and the report says who refereed; all inside the panel at every size.
     */
    @Test
    void theOfficialsAreOnTheTickerTheFactsAndTheReport() {
        com.rndmodgames.futtoboru.engine.officials.MatchOfficials.Crew crew =
                com.rndmodgames.futtoboru.engine.officials.MatchOfficials.of(world.game, match);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                MatchResultScreenTable screen = screen(stage, size, true);
                screen.advanceTicker(0.05f);
                settle(stage);
                MatchVoices.Line first = screen.tickerLinesNow().stream()
                        .filter(l -> l.voice() == MatchVoices.Voice.REFEREE).findFirst().orElse(null);
                assertNotNull(first, where + ": the referee at the kick-off");
                assertEquals(0, first.minute(), where);
                assertTrue(first.text().contains(crew.referee().surname()), where + ": " + first.text());
                assertTrue(text(screen).contains(LanguageModLoader.getValue("voices_label_referee")), where);
                assertNoRawKeys(screen, where);
                screen.skipTicker();
                settle(stage);
                Label report = screen.findActor(MatchResultScreenTable.OFFICIALS_REPORT_NAME);
                assertNotNull(report, where + ": the report's officials");
                String r = report.getText().toString();
                assertTrue(r.contains(crew.referee().name()) && r.contains(crew.homeUmpire().name())
                        && r.contains(crew.awayUmpire().name()), where + ": " + r);
                List<Actor> lines = named(screen, com.rndmodgames.futtoboru.tables.match.preview.OfficialsCard.LINE_NAME);
                assertEquals(3, lines.size(), where + ": referee and two umpires in the facts");
                for (Actor l : lines) {
                    assertFalse(collect((Group) l, com.rndmodgames.futtoboru.tables.recruitment.StarRating.class)
                            .isEmpty(), where + ": stars on each official");
                }
                assertTrue(text(screen).contains(LanguageModLoader.getValue(
                        com.rndmodgames.futtoboru.engine.officials.MatchOfficials.mannerKey(crew.referee()))), where);
                assertNoRawKeys(screen, where);
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    /**
     * REF-01: a match that recorded its officials at the whistle shows those men (not today's) in the report, the
     * facts and the referee's kick-off line, inside the panel at every size.
     */
    @Test
    void theRecordedOfficialsAreTheOnesShown() {
        match.setOfficials("O1|W. Pierce-Dix|Bolton|H. Stoodley|A. Fairclough");
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                MatchResultScreenTable screen = screen(stage, size, true);
                screen.advanceTicker(0.05f);
                settle(stage);
                MatchVoices.Line first = screen.tickerLinesNow().stream()
                        .filter(l -> l.voice() == MatchVoices.Voice.REFEREE).findFirst().orElse(null);
                assertNotNull(first, where);
                assertTrue(first.text().contains("Pierce-Dix") && first.text().contains("Stoodley"),
                        where + ": " + first.text());
                screen.skipTicker();
                settle(stage);
                Label report = screen.findActor(MatchResultScreenTable.OFFICIALS_REPORT_NAME);
                String r = report.getText().toString();
                assertTrue(r.contains("W. Pierce-Dix") && r.contains("H. Stoodley") && r.contains("A. Fairclough"),
                        where + ": " + r);
                String all = text(screen);
                assertTrue(all.contains("Stoodley") && all.contains("Fairclough"), where + ": in the facts");
                assertNoRawKeys(screen, where);
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    /**
     * UX-D9b: the result header names both clubs as links and carries the ground, weather and gate in one line; the
     * scorers of both sides are links where the player is on the books; every wrapped label has a width (no vertical
     * text) and nothing is clipped, at 1280x720 and 2560x1440.
     */
    @Test
    void theResultHeaderCarriesTheClubLinksTheGroundLineAndLinkedScorersAndFits() {
        // a real menu manager, so EntityLink is built (without one the names fall back to plain labels)
        com.rndmodgames.futtoboru.menu.MainMenuManager menu = new com.rndmodgames.futtoboru.menu.MainMenuManager(
                application, world.game, new com.kotcrab.vis.ui.widget.VisTable(), null);
        application.getGameEngine().setMainMenuManager(menu);
        boolean linked = true;
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                MatchResultScreenTable screen = screen(stage, size, false);
                Actor homeLink = screen.findActor("result-club-home");
                Actor awayLink = screen.findActor("result-club-away");
                assertNotNull(homeLink, where);
                assertNotNull(awayLink, where);
                assertEquals(linked, homeLink instanceof com.rndmodgames.futtoboru.tables.widgets.EntityLink, where);
                assertEquals(linked, awayLink instanceof com.rndmodgames.futtoboru.tables.widgets.EntityLink, where);
                assertTrue(homeLink.getWidth() > 0 && awayLink.getWidth() > 0, where);
                Label ground = screen.findActor("result-ground-line");
                assertNotNull(ground, where);
                String g = ground.getText().toString();
                assertTrue(g.contains("7,000") || g.contains("7.000") || g.contains("7000"), where + ": the gate " + g);
                assertTrue(ground.getWrap() && ground.getWidth() > 50, where + ": the line wraps with a width");
                List<Actor> scorers = named(screen, "result-scorer");
                assertEquals(3, scorers.size(), where + ": the three goals");
                for (Actor s : scorers) {
                    assertEquals(linked, s instanceof com.rndmodgames.futtoboru.tables.widgets.EntityLink, where);
                }
                for (Label l : collect(screen, Label.class)) {
                    if (l.getWrap()) {
                        assertTrue(l.getWidth() > 40, where + ": wrapped label without a width '" + l.getText() + "'");
                    }
                }
                assertNoRawKeys(screen, where);
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theScorerIsFoundBySurnameAndTheGroundLineDropsWhatIsUnknown() {
        assertNotNull(MatchResultScreenTable.scorerOf(home, "Goodall"));
        assertNull(MatchResultScreenTable.scorerOf(home, "Nobody"));
        assertNull(MatchResultScreenTable.scorerOf(home, null));
        home.getPlayers().get(1).getPerson().setLastname("Goodall"); // two Goodalls: not told apart, no link
        assertNull(MatchResultScreenTable.scorerOf(home, "Goodall"));
        // the fallback: two Goodalls on the books are plain text, the unambiguous away scorer stays a link
        application.getGameEngine().setMainMenuManager(new com.rndmodgames.futtoboru.menu.MainMenuManager(
                application, world.game, new com.kotcrab.vis.ui.widget.VisTable(), null));
        Stage stage = stage();
        try {
            MatchResultScreenTable screen = screen(stage, SIZES[0], false);
            int links = 0;
            for (Actor a : named(screen, "result-scorer")) {
                String t = ((Label) a).getText().toString();
                boolean link = a instanceof com.rndmodgames.futtoboru.tables.widgets.EntityLink;
                assertEquals(!t.contains("Goodall"), link, t);
                links += link ? 1 : 0;
            }
            assertEquals(1, links);
        } finally {
            stage.dispose();
        }
        assertEquals("Deepdale. Rain. Gate 7,000.", MatchResultScreenTable.groundLine("Deepdale", "Rain", "7,000"));
        assertEquals("Deepdale. Rain.", MatchResultScreenTable.groundLine("Deepdale", "Rain", null));
        assertEquals("Deepdale. Gate 7,000.", MatchResultScreenTable.groundLine("Deepdale", null, "7,000"));
        assertEquals("Deepdale", MatchResultScreenTable.groundLine("Deepdale", null, null));
    }

    /** MD-01i: no label on the screen is a bare dash */
    private static void assertNoBareDash(Group root, String where) {
        for (Label l : collect(root, Label.class)) {
            String t = l.getText().toString().trim();
            assertFalse(t.equals("\u2014") || t.equals("-") || t.equals("\u2013"), where + ": a bare dash");
        }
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
