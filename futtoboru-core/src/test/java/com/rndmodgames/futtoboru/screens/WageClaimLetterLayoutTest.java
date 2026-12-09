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
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.WageClaim;
import com.rndmodgames.futtoboru.engine.contracts.WageRush;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.contracts.WageClaimLetterActions;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * TRF-17 (D46 headless): a man's claim for new terms after the maximum wage went. Accept / Negotiate / Refuse build
 * and fit at 1280x720 and 960x540; Refuse goes through the engine and the rebuilt letter shows the outcome with its
 * why line instead of the buttons; another letter gets no buttons.
 */
@Tag("slow")
class WageClaimLetterLayoutTest {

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

    /** A new game with one of the manager's men writing for new terms on 19 January 1961. */
    private static Message claimLetter(SaveGame game) {
        Club mine = game.getCurrentClub();
        Player p = null;
        for (Player x : mine.getPlayers()) {
            if (mine.getContractForPlayer(x.getId()) != null && !mine.getContractForPlayer(x.getId()).isAmateur()) {
                p = x;
                break;
            }
        }
        assertNotNull(p, "a professional");
        WageClaim w = new WageClaim();
        w.setId(1L);
        w.setClubId(mine.getId());
        w.setPlayerId(p.getId());
        w.setDueOn(LocalDateTime.of(1961, 1, 19, 12, 0));
        w.setAskedPence(Signings.pence(mine.getContractForPlayer(p.getId()).getWeeklyWage()) + 24);
        game.getWageClaims().add(w);
        LocalDateTime day = LocalDateTime.of(1961, 1, 19, 4, 0);
        game.setGameDate(day);
        WageRush.daily(game, day, Futtoboru.randomOf(application), application.getGameEngine().getMessageManager());
        for (Message m : game.getAllMessages()) {
            if (WageRush.MSG_CLAIM.equals(m.getMessageType())) {
                return m;
            }
        }
        return null;
    }

    @Test
    void theButtonsFitAt1280And960AndRefuseShowsTheOutcomeWithAWhy() {
        SaveGame game = NewGameFixture.newGame(application);
        Message letter = claimLetter(game);
        assertNotNull(letter, "the manager's man writes");
        for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
            Stage stage = stageOf(size[0], size[1]);
            try {
                VisTable actions = WageClaimLetterActions.of(game, letter, null, Futtoboru.randomOf(application), null);
                assertNotNull(actions, "the letter's buttons build");
                stage.addActor(actions);
                stage.act(0f);
                for (WageRush.Answer a : new WageRush.Answer[] { WageRush.Answer.ACCEPT, WageRush.Answer.NEGOTIATE,
                        WageRush.Answer.REFUSE }) {
                    assertNotNull(actions.findActor(WageClaimLetterActions.BUTTON_NAME + a.name()), a + " offered");
                }
                assertTrue(actions.getPrefWidth() <= stage.getWidth() + 1,
                        "the buttons fit " + size[0] + ": " + actions.getPrefWidth() + " > " + stage.getWidth());
            } finally {
                stage.dispose();
            }
        }
        assertTrue(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()));
        Stage stage = stageOf(960, 540);
        try {
            VisTable actions = WageClaimLetterActions.of(game, letter, null, Futtoboru.randomOf(application), null);
            stage.addActor(actions);
            stage.act(0f);
            Actor refuse = actions.findActor(WageClaimLetterActions.BUTTON_NAME + WageRush.Answer.REFUSE.name());
            refuse.fire(new ChangeListener.ChangeEvent());
            WageClaim w = WageRush.ofLetter(game, letter);
            assertEquals("REFUSE", w.getAnswer());
            assertFalse(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()), "answered");
            VisTable done = WageClaimLetterActions.of(game, letter, null, Futtoboru.randomOf(application), null);
            done.setWidth(stage.getWidth());
            stage.addActor(done);
            stage.act(0f);
            done.layout();
            assertNotNull(done.findActor(WageClaimLetterActions.DONE_NAME), "the outcome replaces the buttons");
            assertNull(done.findActor(WageClaimLetterActions.BUTTON_NAME + WageRush.Answer.ACCEPT.name()));

            Message other = new Message();
            other.setMessageType("MATCH_RESULT");
            assertNull(WageClaimLetterActions.of(game, other, null, null, null), "not a claim");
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
