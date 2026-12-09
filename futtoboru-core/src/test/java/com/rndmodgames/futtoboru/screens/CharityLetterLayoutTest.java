package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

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
import com.rndmodgames.futtoboru.data.CharityRecord;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.cup.CharityCups;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.inbox.CharityLetterActions;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * CHARITY-01 (D46 headless): the invitation to a charity cup in the inbox. Accept and Decline build and fit at
 * 1280x720; Decline records the answer through the engine (a little goodwill lost) and the rebuilt letter shows the
 * answer instead of the buttons; a letter that is not an invitation gets no buttons.
 */
@Tag("slow")
class CharityLetterLayoutTest {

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

    /** A new game in March 1889 with the year's invitations out; the manager's club (Preston) is in the Lancashire cup. */
    private static SaveGame gameWithInvitation() {
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(LocalDateTime.of(1889, 3, 10, 12, 0));
        CharityCups.daily(game, DatabaseLoader.getInstance().getGameData(),
                application.getGameEngine().getMessageManager(), Futtoboru.randomOf(application));
        return game;
    }

    private static Message invitation(SaveGame game) {
        for (Message m : game.getAllMessages()) {
            if (CharityCups.MSG_INVITATION.equals(m.getMessageType())) {
                return m;
            }
        }
        return null;
    }

    @Test
    void acceptAndDeclineFitAt1280AndDeclineIsRecordedWithALittleGoodwillLost() {
        SaveGame game = gameWithInvitation();
        Message letter = invitation(game);
        assertNotNull(letter, "the manager's club is invited");
        assertTrue(letter.getPlainTextMessage().contains("first round") || letter.getPlainTextMessage().length() > 40);
        Stage stage = stageOf(1280, 720);
        try {
            VisTable actions = CharityLetterActions.of(game, letter, () -> {
            });
            assertNotNull(actions, "the letter's buttons build");
            stage.addActor(actions);
            stage.act(0f);
            assertNotNull(actions.findActor(CharityLetterActions.BUTTON_NAME + "accept"), "Accept is offered");
            Actor decline = actions.findActor(CharityLetterActions.BUTTON_NAME + "decline");
            assertNotNull(decline, "Decline is offered");
            assertTrue(actions.getPrefWidth() <= stage.getWidth() + 1, "the buttons fit 1280");
            assertTrue(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()));

            int mood = Supporters.of(game.getCurrentClub()).getMood();
            decline.fire(new ChangeListener.ChangeEvent());
            assertEquals(Boolean.FALSE, CharityCups.answerOf(game, letter));
            assertTrue(Supporters.of(game.getCurrentClub()).getMood() < mood, "a little goodwill lost");
            assertFalse(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()), "answered");
            VisTable done = CharityLetterActions.of(game, letter, () -> {
            });
            assertNotNull(done.findActor(CharityLetterActions.DONE_NAME), "the answer replaces the buttons");
            assertNull(done.findActor(CharityLetterActions.BUTTON_NAME + "accept"));
        } finally {
            stage.dispose();
        }
    }

    @Test
    void acceptEntersTheCupAndOtherLettersGetNoButtons() {
        SaveGame game = gameWithInvitation();
        Message letter = invitation(game);
        Stage stage = stageOf(1280, 720);
        try {
            VisTable actions = CharityLetterActions.of(game, letter, () -> {
            });
            stage.addActor(actions);
            stage.act(0f);
            actions.findActor(CharityLetterActions.BUTTON_NAME + "accept").fire(new ChangeListener.ChangeEvent());
            CharityRecord rec = CharityCups.ofLetter(game, letter);
            assertTrue(rec.getAccepted().contains(game.getCurrentClub().getId()));
            Message other = new Message();
            other.setId(game.getIdAllocator().nextId());
            other.setMessageType("MATCH_RESULT");
            assertNull(CharityLetterActions.of(game, other, null), "not an invitation");
        } finally {
            stage.dispose();
        }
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
