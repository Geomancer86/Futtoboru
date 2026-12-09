package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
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
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.CommitteeMotion;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.committee.TabledMotions;
import com.rndmodgames.futtoboru.engine.messages.PressLetters;
import com.rndmodgames.futtoboru.engine.messages.PressRelations;
import com.rndmodgames.futtoboru.engine.messages.PressRules;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.inbox.TabledPressLetterActions;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * DEPTH-PRESS (D46 headless): the committee's tabled motion (Support / Oppose / Amend) and the reporter's letter
 * (Answer / Tip / Refuse / Letter to the editor) build and fit at 1280x720; a click records the answer through the
 * engine and the rebuilt letter shows the outcome instead of the buttons.
 */
@Tag("slow")
class TabledPressLetterLayoutTest {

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

    private static Message letterOf(SaveGame game, String type) {
        for (Message m : game.getAllMessages()) {
            if (type.equals(m.getMessageType())) {
                return m;
            }
        }
        return null;
    }

    @Test
    void theTabledMotionsButtonsFitAndSupportRecordsTheVote() {
        SaveGame game = NewGameFixture.newGame(application);
        LocalDateTime day = LocalDateTime.of(1888, 10, 15, 9, 0);
        game.setGameDate(day);
        Club club = game.getCurrentClub();
        ClubCommittee c = CommitteeManager.ensure(game, club, application.random());
        c.setTabledOpen(null);
        c.setConfidence(70);
        for (CommitteeMember m : c.getMembers()) {
            m.setGenerosity(1.0);
        }
        club.setClubBalance(new BigDecimal("5000"));
        assertNotNull(TabledMotions.table(game, club, CommitteeMotion.ADMISSION, day,
                application.getGameEngine().getMessageManager()));
        Message letter = letterOf(game, TabledMotions.MSG_TABLED);
        assertNotNull(letter, "the letter reaches the inbox");
        assertFalse(letter.getPlainTextMessage().contains("tabled_"), "no raw key: " + letter.getPlainTextMessage());
        assertTrue(ReplyMarks.awaiting(game, letter, day.toLocalDate()));
        Stage stage = stageOf(1280, 720);
        try {
            VisTable actions = TabledPressLetterActions.of(game, letter,
                    application.getGameEngine().getMessageManager(), () -> {
                    });
            assertNotNull(actions);
            stage.addActor(actions);
            stage.act(0f);
            for (String s : new String[] { "SUPPORT", "OPPOSE", "AMEND" }) {
                assertNotNull(actions.findActor(TabledPressLetterActions.TABLED_BUTTON + s), s);
            }
            assertTrue(actions.getPrefWidth() <= stage.getWidth() + 1, "the buttons fit 1280");
            Actor support = actions.findActor(TabledPressLetterActions.TABLED_BUTTON + "SUPPORT");
            support.fire(new ChangeListener.ChangeEvent());
            assertEquals(110, c.getAdmissionPercent());
            assertFalse(ReplyMarks.awaiting(game, letter, day.toLocalDate()), "answered");
            assertNotNull(letterOf(game, TabledMotions.MSG_RESULT), "the result comes by letter");
            VisTable done = TabledPressLetterActions.of(game, letter, null, null);
            assertNotNull(done.findActor(TabledPressLetterActions.DONE_NAME), "the outcome replaces the buttons");
            assertNull(done.findActor(TabledPressLetterActions.TABLED_BUTTON + "SUPPORT"));
        } finally {
            stage.dispose();
        }
    }

    @Test
    void theReportersLetterOffersFourAnswersAndATipClosesIt() {
        SaveGame game = NewGameFixture.newGame(application);
        LocalDateTime sunday = LocalDateTime.of(1888, 10, 7, 9, 0);
        game.setGameDate(sunday);
        Club club = game.getCurrentClub();
        CommitteeManager.ensure(game, club, application.random());
        Club other = null;
        for (Club o : game.getAllClubs()) {
            if (o != club) {
                other = o;
                break;
            }
        }
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(other.getId());
        m.setAwayClubId(club.getId());
        m.setMatchDateTime(sunday.minusDays(1).withHour(15));
        m.setHomeGoals(2);
        m.setAwayGoals(0);
        m.setIsPlayed(true);
        club.getPlayedMatches().add(m);
        PressLetters.daily(game, PressRules.currentPress(), sunday, PressRules.current(),
                application.getGameEngine().getMessageManager());
        Message letter = letterOf(game, PressLetters.MSG_REPORTER);
        assertNotNull(letter, "the paper writes the day after a defeat");
        assertFalse(letter.getPlainTextMessage().contains("press_"), "no raw key: " + letter.getPlainTextMessage());
        Stage stage = stageOf(1280, 720);
        try {
            VisTable actions = TabledPressLetterActions.of(game, letter, null, () -> {
            });
            stage.addActor(actions);
            stage.act(0f);
            for (String s : PressLetters.ANSWERS) {
                VisTextButton b = actions.findActor(TabledPressLetterActions.REPORTER_BUTTON + s);
                assertNotNull(b, s);
                assertFalse(b.isDisabled(), s + " is open after a defeat");
            }
            assertTrue(actions.getPrefWidth() <= stage.getWidth() + 1, "the answers fit 1280");
            actions.findActor(TabledPressLetterActions.REPORTER_BUTTON + PressRelations.LEAK_RUMOUR)
                    .fire(new ChangeListener.ChangeEvent());
            assertFalse(ReplyMarks.awaiting(game, letter, sunday.toLocalDate()), "answered");
            VisTable done = TabledPressLetterActions.of(game, letter, null, null);
            assertNotNull(done.findActor(TabledPressLetterActions.DONE_NAME));
            Message other2 = new Message();
            other2.setId(game.getIdAllocator().nextId());
            other2.setMessageType("MATCH_RESULT");
            assertNull(TabledPressLetterActions.of(game, other2, null, null), "other letters get no buttons");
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
