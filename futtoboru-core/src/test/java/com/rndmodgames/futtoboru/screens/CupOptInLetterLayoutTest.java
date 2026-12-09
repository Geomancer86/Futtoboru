package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.cup.CupOptIn;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.inbox.CupOptInLetterActions;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * START65-12 (D46 headless): the League Cup's opt-in letter in the inbox. Enter and Decline build and fit at 1280x720
 * and 800x600; Decline takes the club out of the edition's draw, Enter keeps it; the answer replaces the buttons; a
 * letter that is not an opt-in letter (or an FA Cup in 1888) gets none.
 */
@Tag("slow")
class CupOptInLetterLayoutTest {

    private static Futtoboru application;
    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void setUp() {
        application = new Futtoboru(1888L);
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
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

    private static SaveGame gameWithLetter(Message[] out) {
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(LocalDateTime.of(1965, 9, 1, 12, 0));
        Competition cup = new Competition();
        cup.setId(game.getIdAllocator().nextId());
        cup.setName("League Cup");
        CompetitionEdition edition = new CompetitionEdition();
        edition.setId(game.getIdAllocator().nextId());
        edition.setName("1965-66 League Cup");
        edition.setParticipantClubsIds(new ArrayList<>(List.of(game.getCurrentClub().getId(), -7L)));
        edition.setExemptClubsIds(new ArrayList<>());
        cup.getEditions().add(edition);
        game.getAllCups().add(cup);
        Message letter = CupOptIn.letter(edition, game.getCurrentClub(), LocalDate.of(1966, 1, 5));
        letter.setId(game.getIdAllocator().nextId());
        out[0] = letter;
        return game;
    }

    @Test
    void enterAndDeclineFitAndDeclineTakesTheClubOutOfTheDraw() {
        for (int[] size : new int[][] { { 1280, 720 }, { 800, 600 } }) {
            Message[] holder = new Message[1];
            SaveGame game = gameWithLetter(holder);
            Message letter = holder[0];
            CompetitionEdition edition = CupOptIn.editionOf(game, letter);
            assertNotNull(edition);
            assertTrue(letter.getPlainTextMessage().contains("\n\n"), "the why line follows the question");
            Stage stage = stageOf(size[0], size[1]);
            try {
                VisTable actions = CupOptInLetterActions.of(game, letter, () -> {
                });
                assertNotNull(actions);
                stage.addActor(actions);
                stage.act(0f);
                assertNotNull(actions.findActor(CupOptInLetterActions.BUTTON_NAME + "enter"));
                Actor decline = actions.findActor(CupOptInLetterActions.BUTTON_NAME + "decline");
                assertNotNull(decline);
                actions.pack();
                assertTrue(actions.getPrefWidth() <= stage.getWidth() + 1, "the buttons fit " + size[0]);
                assertTrue(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()));

                decline.fire(new ChangeListener.ChangeEvent());
                assertEquals(Boolean.FALSE, CupOptIn.answerOf(letter));
                assertFalse(edition.getParticipantClubsIds().contains(game.getCurrentClub().getId()),
                        "declined: out of the draw");
                assertEquals(1, edition.getParticipantClubsIds().size(), "the others stay");
                assertFalse(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()), "answered");
                VisTable done = CupOptInLetterActions.of(game, letter, () -> {
                });
                assertNotNull(done.findActor(CupOptInLetterActions.DONE_NAME), "the answer replaces the buttons");
                assertNull(done.findActor(CupOptInLetterActions.BUTTON_NAME + "enter"));
                assertFalse(CupOptIn.answer(game, letter, true), "answered once");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void enterKeepsTheClubInTheDraw() {
        Message[] holder = new Message[1];
        SaveGame game = gameWithLetter(holder);
        VisTable actions = CupOptInLetterActions.of(game, holder[0], null);
        actions.findActor(CupOptInLetterActions.BUTTON_NAME + "enter").fire(new ChangeListener.ChangeEvent());
        assertEquals(Boolean.TRUE, CupOptIn.answerOf(holder[0]));
        assertTrue(CupOptIn.editionOf(game, holder[0]).getParticipantClubsIds().contains(game.getCurrentClub().getId()));
    }

    @Test
    void aLetterThatIsNotAnOptInGetsNoButtonsAndAnOldDayLapses() {
        Message[] holder = new Message[1];
        SaveGame game = gameWithLetter(holder);
        Message other = new Message();
        other.setId(game.getIdAllocator().nextId());
        assertNull(CupOptInLetterActions.of(game, other, null), "not an opt-in letter");
        game.setGameDate(LocalDateTime.of(1966, 2, 1, 12, 0));
        assertFalse(CupOptIn.canAnswer(game, holder[0]), "after the draw day the question has lapsed");
        assertNotNull(CupOptInLetterActions.of(game, holder[0], null).findActor(CupOptInLetterActions.DONE_NAME));
    }

    private static Stage stageOf(int width, int height) {
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        graphics.set(width, height);
        Stage stage = new Stage(UiScale.newViewport());
        stage.getViewport().update(width, height, true);
        return stage;
    }
}
