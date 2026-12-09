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
import com.rndmodgames.futtoboru.engine.fans.Derbies;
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
@Tag("slow")
class MatchHubFlowTest {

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
        try (InputStream raw = MatchHubFlowTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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

    /** the club's next match with both sides known, not played */
    private static Match nextMatch(Club club) {
        for (Match m : club.getScheduledMatches()) {
            if (m != null && m.getHomeClubId() != null && m.getAwayClubId() != null
                    && !Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null) {
                return m;
            }
        }
        return null;
    }

    /** WEAR-01 (D46): the preview header has a pitch line (word and stars), a worn turf reads poorer, at both sizes. */
    @Test
    void thePreviewHeaderShowsThePitchLineAtBothSizes() {
        Match match = nextMatch(game.getCurrentClub());
        assertNotNull(match, "Preston have a match to come");
        game.setGameDate(match.getMatchDateTime().toLocalDate().atTime(8, 0));
        com.rndmodgames.futtoboru.data.Stadium venue = com.rndmodgames.futtoboru.engine.cup.NeutralVenues.stadiumOf(match, game);
        assertNotNull(venue);
        float[] keep = venue.getTurf();
        try {
            for (float[] size : new float[][] { { 1280, 720 }, { 2560, 1440 } }) {
                graphics.set((int) size[0], (int) size[1]);
                for (boolean worn : new boolean[] { false, true }) {
                    venue.setTurf(null);
                    for (int i = 0; worn && i < 12; i++) {
                        com.rndmodgames.futtoboru.engine.grounds.Turf.afterMatch(venue,
                                com.rndmodgames.futtoboru.match.ecs.Surface.MUDDY, 1.0);
                    }
                    application.getSession().navigation().reset();
                    MainGameScreen screen = new MainGameScreen(application);
                    try {
                        screen.resize((int) size[0], (int) size[1]);
                        frame(screen);
                        screen.menuManager.openMenuEntry(GameScreenId.HOME);
                        screen.menuManager.showMatchPreview(match);
                        frame(screen);
                        Actor line = screen.stage().getRoot().findActor(MatchPreviewScreenTable.PITCH_LINE_NAME);
                        assertNotNull(line, "the pitch line");
                        assertTrue(line.getWidth() > 0 && line.getX() >= 0, "laid out");
                        StringBuilder text = new StringBuilder();
                        collect(line, text);
                        assertTrue(text.toString().contains("Pitch"), text.toString());
                        assertEquals(worn, !text.toString().contains("Fine"), "worn reads poorer: " + text);
                    } finally {
                        screen.dispose();
                    }
                }
            }
        } finally {
            venue.setTurf(keep);
            graphics.set(1280, 720);
        }
    }

    /** PITCH-01a (D46): the preview header names the pitch's size and slope under the "Pitch:" line, on screen at both sizes. */
    @Test
    void thePreviewHeaderShowsThePitchSizeAndSlopeAtBothSizes() {
        Match match = nextMatch(game.getCurrentClub());
        assertNotNull(match, "Preston have a match to come");
        game.setGameDate(match.getMatchDateTime().toLocalDate().atTime(8, 0));
        try {
            for (float[] size : new float[][] { { 1280, 720 }, { 2560, 1440 } }) {
                graphics.set((int) size[0], (int) size[1]);
                application.getSession().navigation().reset();
                MainGameScreen screen = new MainGameScreen(application);
                try {
                    screen.resize((int) size[0], (int) size[1]);
                    frame(screen);
                    screen.menuManager.openMenuEntry(GameScreenId.HOME);
                    screen.menuManager.showMatchPreview(match);
                    frame(screen);
                    Actor pitch = screen.stage().getRoot().findActor(MatchPreviewScreenTable.PITCH_LINE_NAME);
                    Actor shape = screen.stage().getRoot().findActor(MatchPreviewScreenTable.PITCH_SHAPE_NAME);
                    assertNotNull(pitch, "the Pitch: line");
                    assertNotNull(shape, "the size and slope line");
                    StringBuilder text = new StringBuilder();
                    collect(shape, text);
                    assertTrue(text.toString().contains("yds"), text.toString());
                    assertTrue(text.toString().contains("level") || text.toString().contains("slopes to the"), text.toString());
                    com.badlogic.gdx.math.Vector2 at = shape.localToStageCoordinates(new com.badlogic.gdx.math.Vector2());
                    assertTrue(shape.getWidth() > 0 && at.x >= 0 && at.x + shape.getWidth() <= size[0],
                            "inside the window: x " + at.x + " w " + shape.getWidth());
                    com.badlogic.gdx.math.Vector2 above = pitch.localToStageCoordinates(new com.badlogic.gdx.math.Vector2());
                    assertTrue(at.y < above.y, "the size line sits under the Pitch: line");
                } finally {
                    screen.dispose();
                }
            }
        } finally {
            graphics.set(1280, 720);
        }
    }

    private static void collect(Actor a, StringBuilder out) {
        if (a instanceof com.badlogic.gdx.scenes.scene2d.ui.Label l) {
            out.append(l.getText()).append('|');
        }
        if (a instanceof com.badlogic.gdx.scenes.scene2d.Group g) {
            for (Actor c : g.getChildren()) {
                collect(c, out);
            }
        }
    }

    @Test
    void hubToEachStepAndBack() {
        Match match = nextMatch(game.getCurrentClub());
        assertNotNull(match, "Preston have a match to come");
        game.setGameDate(match.getMatchDateTime().toLocalDate().atTime(8, 0)); // match day: the preview can play
        application.getSession().navigation().reset();

        MainGameScreen screen = new MainGameScreen(application);
        try {
            screen.resize(1280, 720);
            frame(screen);
            MainMenuManager menu = screen.menuManager;
            menu.openMenuEntry(GameScreenId.HOME);
            menu.showMatchPreview(match);
            frame(screen);
            assertHub(screen, "first showing");

            // nothing touched: Play match is one press away
            assertNotNull(screen.stage().getRoot().findActor(MatchPreviewScreenTable.FOLLOW_NAME + "RESULT"),
                    "Play match on the hub");

            // MD-01b step 1: the other side opens in place and comes back, by its bar and by Back; read, it is done
            assertEquals(LanguageModLoader.getValue("hub_state_to_do"), stateText(screen, MatchHub.Step.OTHER_SIDE),
                    "step 1 is to do until its card is read");
            for (int round = 1; round <= 2; round++) {
                press(stepButton(screen, MatchHub.Step.OTHER_SIDE));
                frame(screen);
                assertEquals(GameScreenId.MATCH_PREVIEW, current(), "round " + round + ": the card is in place");
                Actor card = screen.stage().getRoot().findActor(MatchPreviewScreenTable.OPPOSITION_NAME);
                assertNotNull(card, "round " + round + ": the opposition card");
                assertNull(stepButton(screen, MatchHub.Step.OTHER_SIDE), "the card replaces the hub");
                assertTrue(countStars((Group) card) >= 11, "a word and stars for each of their eleven");
                if (round == 1) {
                    press((Button) screen.stage().getRoot().findActor(MatchPreviewScreenTable.OPPOSITION_BACK_NAME));
                } else {
                    assertTrue(menu.goBack(), "Back closes the card");
                }
                frame(screen);
                assertHub(screen, "round " + round + " back from the other side");
                assertNull(screen.stage().getRoot().findActor(MatchPreviewScreenTable.OPPOSITION_NAME));
                assertEquals(LanguageModLoader.getValue("hub_state_done"),
                        stateText(screen, MatchHub.Step.OTHER_SIDE), "read: step 1 is done");
            }

            // the steps still coming: disabled with a tooltip, a press opens nothing
            for (MatchHub.Step step : MatchHub.Step.values()) {
                if (!step.coming()) {
                    continue;
                }
                Button b = stepButton(screen, step);
                assertTrue(b.isDisabled(), step + " is disabled");
                assertTrue(hasTooltip(b), step + " says why");
                press(b);
                frame(screen);
                assertEquals(GameScreenId.MATCH_PREVIEW, current(), step + " opened nothing");
            }

            // step 2: the team sheet and back, any number of times, by the bar
            for (int round = 1; round <= 3; round++) {
                press(stepButton(screen, MatchHub.Step.TEAM_SHEET));
                frame(screen);
                assertEquals(GameScreenId.MAIN_SQUAD, current(), "round " + round + ": the team sheet");
                Actor bar = screen.stage().getRoot().findActor(MainMenuManager.BACK_TO_MATCH_NAME);
                assertNotNull(bar, "round " + round + ": the Back to the match bar");
                assertTrue(bar.isVisible());
                press((Button) bar);
                frame(screen);
                assertHub(screen, "round " + round + " after the bar");
            }

            // and by Back (the mouse's Back button and Esc call goBack)
            press(stepButton(screen, MatchHub.Step.TEAM_SHEET));
            frame(screen);
            assertEquals(GameScreenId.MAIN_SQUAD, current());
            assertTrue(menu.goBack());
            frame(screen);
            assertHub(screen, "after Back");
            assertTrue(menu.goBack(), "and Back again to Home");
            frame(screen);
            assertEquals(GameScreenId.HOME, current());
            assertNull(screen.stage().getRoot().findActor(MainMenuManager.BACK_TO_MATCH_NAME), "no bar on Home");
        } finally {
            screen.dispose();
        }
    }

    /**
     * MD-01c: step 3 opens the orders card in place; changing the style and shape there changes the club's team sheet
     * itself, the captain answers each choice; no captain shows the warning on the step; Give the orders closes the
     * card and the step is done.
     */
    @Test
    @SuppressWarnings("unchecked")
    void ordersToTheCaptain() {
        Club club = game.getCurrentClub();
        Match match = nextMatch(club);
        assertNotNull(match, "Preston have a match to come");
        game.setGameDate(match.getMatchDateTime().toLocalDate().atTime(8, 0));

        MainGameScreen screen = new MainGameScreen(application);
        try {
            screen.resize(1280, 720);
            frame(screen);
            MainMenuManager menu = screen.menuManager;
            menu.openMenuEntry(GameScreenId.HOME);
            menu.showMatchPreview(match);
            frame(screen);
            Group root = screen.stage().getRoot();
            Button step = stepButton(screen, MatchHub.Step.CAPTAIN_ORDERS);
            assertFalse(step.isDisabled(), "step 3 is live");
            assertNull(root.findActor(MatchPreviewScreenTable.ORDERS_CARD_NAME), "the card is folded at first");

            press(step);
            frame(screen);
            assertEquals(GameScreenId.MATCH_PREVIEW, current(), "the card opens in place, on the hub");
            assertNotNull(root.findActor(MatchPreviewScreenTable.ORDERS_CARD_NAME), "the orders card");

            TeamSheet sheet = club.getTeamSheet();
            assertNotNull(sheet, "the standing sheet");
            Long captain = sheet.getCaptainId();
            if (captain == null) { // name one so the answers are all there
                captain = sheet.selectedIds().get(0);
                sheet.setCaptainId(captain);
                menu.showMatchPreview(match);
                frame(screen);
            }
            ClubStyle other = sheet.getStyle() == ClubStyle.DRIBBLING ? ClubStyle.COMBINATION : ClubStyle.DRIBBLING;
            ((VisSelectBox<ClubStyle>) root.findActor(MatchPreviewScreenTable.ORDERS_STYLE_NAME)).setSelected(other);
            frame(screen);
            assertEquals(other, club.getTeamSheet().getStyle(), "the card changes the team sheet itself");
            assertEquals(LanguageModLoader.getValue(CaptainOrders.styleAnswerKey(other)),
                    ((VisLabel) root.findActor(MatchPreviewScreenTable.ORDERS_ANSWER_NAME + 1)).getText().toString(),
                    "the captain answers the style");

            TeamShape had = sheet.getShape();
            TeamShape shape = sheet.getShape() == TeamShape.TWO_TWO_SIX ? TeamShape.TWO_THREE_FIVE
                    : TeamShape.TWO_TWO_SIX;
            int men = sheet.selectedCount();
            ((VisSelectBox<TeamShape>) root.findActor(MatchPreviewScreenTable.ORDERS_SHAPE_NAME)).setSelected(shape);
            frame(screen);
            assertEquals(shape, club.getTeamSheet().getShape(), "the shape on the sheet");
            assertEquals(men, club.getTeamSheet().selectedCount(), "nobody dropped");
            assertEquals(LanguageModLoader.getValue(CaptainOrders.shapeAnswerKey(shape)),
                    ((VisLabel) root.findActor(MatchPreviewScreenTable.ORDERS_ANSWER_NAME + 0)).getText().toString(),
                    "the captain answers the shape");
            // and back to the shape it had
            ((VisSelectBox<TeamShape>) root.findActor(MatchPreviewScreenTable.ORDERS_SHAPE_NAME)).setSelected(had);
            frame(screen);
            assertEquals(had, club.getTeamSheet().getShape());

            // TAC-04: the boxes edit the tactic in force; the card names it and opens the tactic sheet
            assertEquals(had, com.rndmodgames.futtoboru.engine.tactics.TacticLibrary.active(club).getShape(),
                    "the tactic in force follows the shape box");
            assertEquals(other, com.rndmodgames.futtoboru.engine.tactics.TacticLibrary.active(club).legacyStyle(),
                    "and the style box");
            assertNotNull(root.findActor(MatchPreviewScreenTable.ORDERS_TACTIC_NAME), "the tactic box");
            press((Button) root.findActor(MatchPreviewScreenTable.ORDERS_TACTIC_SHEET_NAME));
            frame(screen);
            assertEquals(GameScreenId.TACTICS, current(), "the tactic sheet opens from the orders card");
            assertNotNull(root.findActor(com.rndmodgames.futtoboru.tables.tactics.TacticSheetScreenTable.NAME));
            menu.showMatchPreview(match);
            frame(screen);
            if (root.findActor(MatchPreviewScreenTable.ORDERS_CARD_NAME) == null) {
                press(stepButton(screen, MatchHub.Step.CAPTAIN_ORDERS));
                frame(screen);
            }

            // MATCH-02: the standing order for the change of ends, kept on the sheet, the captain answers it
            ((VisSelectBox<StandingOrder>) root.findActor(MatchPreviewScreenTable.ORDERS_STANDING_NAME))
                    .setSelected(StandingOrder.AHEAD_TIGHT);
            frame(screen);
            assertEquals(StandingOrder.AHEAD_TIGHT, club.getTeamSheet().getStandingOrder(), "kept on the sheet");
            assertEquals(LanguageModLoader.getValue(CaptainOrders.standingAnswerKey(StandingOrder.AHEAD_TIGHT)),
                    ((VisLabel) root.findActor(MatchPreviewScreenTable.ORDERS_ANSWER_NAME + "standing")).getText()
                            .toString(), "the captain answers the standing order");
            assertFalse(CaptainOrders.changedSince(club.getTeamSheet(), match), "a separate instruction");
            ((VisSelectBox<StandingOrder>) root.findActor(MatchPreviewScreenTable.ORDERS_STANDING_NAME))
                    .setSelected(StandingOrder.NONE);
            frame(screen);
            assertEquals(StandingOrder.NONE, club.getTeamSheet().getStandingOrder());

            // no captain: the warning on the step
            club.getTeamSheet().setCaptainId(null);
            menu.showMatchPreview(match);
            frame(screen);
            assertEquals(LanguageModLoader.getValue("hub_state_warning"),
                    stateOf(screen, MatchHub.Step.CAPTAIN_ORDERS));
            club.getTeamSheet().setCaptainId(captain);
            // the committee's best eleven for the shape (everyone in position), so the step can be done
            TeamSheets.accept(club, TeamSheets.bestSuggestion(club));
            menu.showMatchPreview(match);
            frame(screen);
            TeamSheets.Check before = TeamSheets.check(club.getTeamSheet(), club);
            assertEquals(LanguageModLoader.getValue("hub_state_to_do"), stateOf(screen, MatchHub.Step.CAPTAIN_ORDERS),
                    "a sheet with nothing to look at: the orders are still to give " + before);

            // give the orders: the card folds, the step is done (or warns for a man out of position)
            if (root.findActor(MatchPreviewScreenTable.ORDERS_CARD_NAME) == null) {
                press(stepButton(screen, MatchHub.Step.CAPTAIN_ORDERS));
                frame(screen);
            }
            press((Button) root.findActor(MatchPreviewScreenTable.ORDERS_CONFIRM_NAME));
            frame(screen);
            assertNull(root.findActor(MatchPreviewScreenTable.ORDERS_CARD_NAME), "the card folds");
            assertTrue(CaptainOrders.confirmed(club.getTeamSheet(), match), "the orders are given for this match");
            assertEquals(LanguageModLoader.getValue("hub_state_done"), stateOf(screen, MatchHub.Step.CAPTAIN_ORDERS),
                    "the orders are given: step 3 is done");

            // a change in the team sheet editor undoes them: the step is to do again, with a line that says why
            press(stepButton(screen, MatchHub.Step.TEAM_SHEET));
            frame(screen);
            assertEquals(GameScreenId.MAIN_SQUAD, current());
            VisSelectBox<TeamShape> editorShape = null;
            List<Actor> all = new ArrayList<>();
            collect(root, all);
            for (Actor a : all) {
                if (a instanceof VisSelectBox && ((VisSelectBox<?>) a).getSelected() instanceof TeamShape) {
                    editorShape = (VisSelectBox<TeamShape>) a;
                }
            }
            assertNotNull(editorShape, "the editor's shape box");
            TeamShape ordered = club.getTeamSheet().getShape();
            editorShape.setSelected(ordered == TeamShape.ONE_TWO_SEVEN ? TeamShape.TWO_THREE_FIVE
                    : TeamShape.ONE_TWO_SEVEN);
            awaitPosted(); // the editor rebuilds on the app thread (postRunnable): let it finish first
            frame(screen);
            assertTrue(ordered != club.getTeamSheet().getShape(), "the editor changed the sheet");
            press((Button) root.findActor(MainMenuManager.BACK_TO_MATCH_NAME));
            frame(screen);
            assertEquals(GameScreenId.MATCH_PREVIEW, current());
            assertEquals(LanguageModLoader.getValue("hub_state_to_do"), stateOf(screen, MatchHub.Step.CAPTAIN_ORDERS),
                    "the orders changed since: to do");
            assertTrue(CaptainOrders.changedSince(club.getTeamSheet(), match));
            String changedLine = LanguageModLoader.getValue("hub_orders_changed").split("\\{")[0];
            assertNotNull(labelStartingWith(root, changedLine), "the step says the orders changed since");
            club.getTeamSheet().reshape(ordered);
        } finally {
            screen.dispose();
        }
    }

    /** waits until the runnables posted to the app thread so far have run */
    private static void awaitPosted() {
        java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
        Gdx.app.postRunnable(done::countDown);
        try {
            assertTrue(done.await(10, java.util.concurrent.TimeUnit.SECONDS), "the app thread ran the posts");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }

    private static VisLabel labelStartingWith(Group root, String start) {
        List<Actor> all = new ArrayList<>();
        collect(root, all);
        for (Actor a : all) {
            if (a instanceof VisLabel && ((VisLabel) a).getText().toString().startsWith(start)) {
                return (VisLabel) a;
            }
        }
        return null;
    }

    /** the state word on a step's card */
    private static String stateOf(MainGameScreen screen, MatchHub.Step step) {
        Group card = stepButton(screen, step).getParent();
        assertNotNull(card);
        for (Actor a : card.getChildren()) {
            if (a instanceof VisLabel) {
                return ((VisLabel) a).getText().toString();
            }
        }
        return null;
    }

    /**
     * MD-01d: step 4 opens the word card in place with the four words, each with its line, and the honest line; a
     * press chooses the word for this match, closes the card and marks the step done with the word named.
     */
    @Test
    void aWordToTheMen() {
        Club preston = game.getCurrentClub();
        Match match = nextMatch(preston);
        assertNotNull(match, "Preston have a match to come");
        game.setGameDate(match.getMatchDateTime().toLocalDate().atTime(8, 0));
        application.getSession().navigation().reset();
        MainGameScreen screen = new MainGameScreen(application);
        try {
            screen.resize(1280, 720);
            frame(screen);
            MainMenuManager menu = screen.menuManager;
            menu.openMenuEntry(GameScreenId.HOME);
            menu.showMatchPreview(match);
            frame(screen);
            assertNull(DressingRoomWord.wordOf(match, preston));
            assertNotNull(labelWithText(screen.stage().getRoot(), LanguageModLoader.getValue("hub_word_none")),
                    "nothing said yet");
            assertNull(screen.stage().getRoot().findActor(MatchPreviewScreenTable.WORD_CARD_NAME));

            Button step = stepButton(screen, MatchHub.Step.WORD_TO_MEN);
            assertFalse(step.isDisabled(), "step 4 is live");
            press(step);
            frame(screen);
            assertEquals(GameScreenId.MATCH_PREVIEW, current(), "opens in place");
            assertNotNull(screen.stage().getRoot().findActor(MatchPreviewScreenTable.WORD_CARD_NAME), "the card");
            assertNotNull(labelWithText(screen.stage().getRoot(), LanguageModLoader.getValue("word_card_honest")),
                    "the honest line: spirits, not the play");
            for (String kind : DressingRoomWord.KINDS) {
                assertNotNull(screen.stage().getRoot().findActor(MatchPreviewScreenTable.WORD_CHOICE_NAME + kind),
                        kind);
                assertNotNull(labelStartingWith(screen.stage().getRoot(),
                        LanguageModLoader.getValue(DressingRoomWord.effectKey(kind))), kind + " says what it does");
            }

            press(screen.stage().getRoot().findActor(MatchPreviewScreenTable.WORD_CHOICE_NAME
                    + DressingRoomWord.STEADY));
            frame(screen);
            assertEquals(DressingRoomWord.STEADY, DressingRoomWord.wordOf(match, preston), "kept on the match");
            assertNull(screen.stage().getRoot().findActor(MatchPreviewScreenTable.WORD_CARD_NAME), "card closed");
            assertEquals(LanguageModLoader.getValue("hub_state_done"), stateOf(screen, MatchHub.Step.WORD_TO_MEN),
                    "step 4 done");
            assertNotNull(labelWithText(screen.stage().getRoot(), LanguageModLoader.format("hub_word_said",
                    LanguageModLoader.getValue("word_name_steady"))), "the word named on the hub");
            assertNotNull(screen.stage().getRoot().findActor(MatchPreviewScreenTable.FOLLOW_NAME + "RESULT"),
                    "Play match still one press away");

            // opened again: the chosen word is marked, and another can be chosen
            press(stepButton(screen, MatchHub.Step.WORD_TO_MEN));
            frame(screen);
            VisTextButton steady = screen.stage().getRoot().findActor(MatchPreviewScreenTable.WORD_CHOICE_NAME
                    + DressingRoomWord.STEADY);
            assertTrue(steady.getText().toString().endsWith(LanguageModLoader.getValue("word_chosen")));
            press(screen.stage().getRoot().findActor(MatchPreviewScreenTable.WORD_CHOICE_NAME
                    + DressingRoomWord.NOTHING));
            frame(screen);
            assertEquals(DressingRoomWord.NOTHING, DressingRoomWord.wordOf(match, preston));
        } finally {
            match.setHomeWord(null);
            match.setAwayWord(null);
            screen.dispose();
        }
    }

    /**
     * RIV-01b: on a derby the word card offers a fifth word, "for the town", and a press keeps it on the match; on a
     * match that is no derby the card keeps its four words and no derby button.
     */
    @Test
    void theDerbyWordIsOnTheCardOnlyOnADerby() {
        Club preston = game.getCurrentClub();
        Match derby = null;
        for (Match m : preston.getScheduledMatches()) {
            if (m != null && m.getHomeClubId() != null && m.getAwayClubId() != null && m.getMatchDateTime() != null
                    && !Boolean.TRUE.equals(m.getIsPlayed()) && Derbies.isDerby(game, m)) {
                derby = m;
                break;
            }
        }
        assertNotNull(derby, "Preston have a derby to come");
        Match plain = nextMatch(preston);
        for (Match m : new Match[] { derby, plain }) {
            boolean isDerby = m == derby;
            game.setGameDate(m.getMatchDateTime().toLocalDate().atTime(8, 0));
            application.getSession().navigation().reset();
            MainGameScreen screen = new MainGameScreen(application);
            try {
                screen.resize(1280, 720);
                frame(screen);
                MainMenuManager menu = screen.menuManager;
                menu.openMenuEntry(GameScreenId.HOME);
                menu.showMatchPreview(m);
                frame(screen);
                press(stepButton(screen, MatchHub.Step.WORD_TO_MEN));
                frame(screen);
                assertNotNull(screen.stage().getRoot().findActor(MatchPreviewScreenTable.WORD_CARD_NAME), "the card");
                Button town = screen.stage().getRoot().findActor(MatchPreviewScreenTable.WORD_CHOICE_NAME
                        + DressingRoomWord.DERBY);
                if (!isDerby) {
                    assertNull(town, "no derby word on a plain match");
                    continue;
                }
                assertNotNull(town, "the derby word");
                assertNotNull(labelStartingWith(screen.stage().getRoot(),
                        LanguageModLoader.getValue(DressingRoomWord.effectKey(DressingRoomWord.DERBY))),
                        "it says what it does");
                press(town);
                frame(screen);
                assertEquals(DressingRoomWord.DERBY, DressingRoomWord.wordOf(m, preston));
                assertNotNull(labelWithText(screen.stage().getRoot(), LanguageModLoader.format("hub_word_said",
                        LanguageModLoader.getValue("word_name_derby"))), "named on the hub");
            } finally {
                m.setHomeWord(null);
                m.setAwayWord(null);
                screen.dispose();
            }
        }
    }

    private static Actor labelWithText(Group root, String text) {
        List<Actor> all = new ArrayList<>();
        collect(root, all);
        for (Actor a : all) {
            if (a instanceof VisLabel && a.isVisible() && text.equals(((VisLabel) a).getText().toString())) {
                return a;
            }
        }
        return null;
    }

    /**
     * Playtest 4 Dec (sitting 3, bug 12): maximised, the hub's step cards 1-4 had their buttons and lines running past
     * the card and the window. Every step button, and every actor in its card, lies inside its card and the stage.
     */
    @Test
    void theStepCardsFitAtBothSizes() {
        Match match = nextMatch(game.getCurrentClub());
        assertNotNull(match);
        game.setGameDate(match.getMatchDateTime().toLocalDate().atTime(8, 0));
        try {
            for (float[] size : new float[][] { { 1280, 720 }, { 2560, 1440 } }) {
                graphics.set((int) size[0], (int) size[1]);
                application.getSession().navigation().reset();
                MainGameScreen screen = new MainGameScreen(application);
                try {
                    screen.resize((int) size[0], (int) size[1]);
                    frame(screen);
                    screen.menuManager.openMenuEntry(GameScreenId.HOME);
                    screen.menuManager.showMatchPreview(match);
                    frame(screen);
                    frame(screen);
                    float stageW = screen.stage().getWidth();
                    for (MatchHub.Step step : MatchHub.Step.values()) {
                        Button b = stepButton(screen, step);
                        assertNotNull(b, step.name());
                        Group card = b.getParent();
                        com.badlogic.gdx.math.Vector2 c0 = card.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(0, 0));
                        String where = (int) size[0] + "x" + (int) size[1] + " step " + step;
                        assertTrue(c0.x >= -0.5f && c0.x + card.getWidth() <= stageW + 0.5f,
                                where + ": card " + c0.x + "+" + card.getWidth() + " past the stage " + stageW);
                        for (Actor a : card.getChildren()) {
                            assertTrue(a.getX() >= -0.5f && a.getX() + a.getWidth() <= card.getWidth() + 0.5f,
                                    where + ": " + a + " " + a.getX() + "+" + a.getWidth() + " past its card "
                                            + card.getWidth());
                        }
                    }
                } finally {
                    screen.dispose();
                }
            }
        } finally {
            graphics.set(1280, 720);
        }
    }

    /** TB-10b: the orders card holds the shared board over the standing sheet, inside the window at both sizes. */
    @Test
    void theOrdersCardHoldsTheBoardAtBothSizes() {
        Match match = nextMatch(game.getCurrentClub());
        assertNotNull(match);
        game.setGameDate(match.getMatchDateTime().toLocalDate().atTime(8, 0));
        try {
            for (float[] size : new float[][] { { 1280, 720 }, { 960, 540 } }) {
                graphics.set((int) size[0], (int) size[1]);
                application.getSession().navigation().reset();
                MainGameScreen screen = new MainGameScreen(application);
                try {
                    screen.resize((int) size[0], (int) size[1]);
                    frame(screen);
                    screen.menuManager.openMenuEntry(GameScreenId.HOME);
                    screen.menuManager.showMatchPreview(match);
                    frame(screen);
                    press(stepButton(screen, MatchHub.Step.CAPTAIN_ORDERS));
                    frame(screen);
                    frame(screen);
                    Actor board = screen.stage().getRoot().findActor(MatchPreviewScreenTable.ORDERS_BOARD_NAME);
                    String where = (int) size[0] + "x" + (int) size[1];
                    assertNotNull(board, where + ": the board in the orders card");
                    assertNotNull(screen.stage().getRoot().findActor(
                            com.rndmodgames.futtoboru.ui.TacticBoardPanel.NAME), where + ": the shared panel");
                    com.badlogic.gdx.math.Vector2 at = board.localToStageCoordinates(
                            new com.badlogic.gdx.math.Vector2(0, 0));
                    assertTrue(at.x >= -0.5f && at.x + board.getWidth() <= screen.stage().getWidth() + 0.5f,
                            where + ": board " + at.x + "+" + board.getWidth());
                } finally {
                    screen.dispose();
                }
            }
        } finally {
            graphics.set(1280, 720);
        }
    }

    private static void assertHub(MainGameScreen screen, String when) {
        assertEquals(GameScreenId.MATCH_PREVIEW, current(), when + ": the hub");
        for (MatchHub.Step step : MatchHub.Step.values()) {
            assertNotNull(stepButton(screen, step), when + ": step " + step);
        }
        assertNull(screen.stage().getRoot().findActor(MainMenuManager.BACK_TO_MATCH_NAME),
                when + ": no back bar on the hub itself");
    }

    private static GameScreenId current() {
        return application.getSession().navigation().current();
    }

    private static Button stepButton(MainGameScreen screen, MatchHub.Step step) {
        return screen.stage().getRoot().findActor(MatchPreviewScreenTable.HUB_STEP_NAME + step.name());
    }

    private static String stateText(MainGameScreen screen, MatchHub.Step step) {
        Actor a = screen.stage().getRoot().findActor(MatchPreviewScreenTable.HUB_STATE_NAME + step.name());
        assertNotNull(a, "state of " + step);
        return ((com.kotcrab.vis.ui.widget.VisLabel) a).getText().toString();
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

    /** a press as the player makes it: a disabled button does nothing */
    private static void press(Button button) {
        assertNotNull(button);
        if (button.isDisabled()) {
            return;
        }
        ChangeEvent event = new ChangeEvent();
        button.fire(event);
    }

    private static boolean hasTooltip(Actor actor) {
        for (EventListener listener : actor.getListeners()) {
            if (listener.getClass().getName().contains("Tooltip")) {
                return true;
            }
        }
        return false;
    }

    private static VisTextButton buttonWithText(Group root, String text) {
        List<Actor> all = new ArrayList<>();
        collect(root, all);
        for (Actor a : all) {
            if (a instanceof VisTextButton && a.isVisible() && text.equals(((VisTextButton) a).getText().toString())) {
                return (VisTextButton) a;
            }
        }
        return null;
    }

    private static void collect(Group group, List<Actor> out) {
        for (Actor child : group.getChildren()) {
            out.add(child);
            if (child instanceof Group) {
                collect((Group) child, out);
            }
        }
    }

    private static void frame(MainGameScreen screen) {
        screen.render(1 / 60f);
    }
}
