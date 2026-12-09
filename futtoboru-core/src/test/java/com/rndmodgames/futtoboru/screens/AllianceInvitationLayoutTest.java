package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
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
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.LeagueFounding;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.season.AllianceFounding;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.inbox.AllianceLetterActions;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * ALL-01b (D46 headless): the Alliance invitation's buttons in the inbox on the v0.6.1 autumn save build and fit at
 * 1280x720 and 2560x1440; "Join the Alliance" records the answer through the engine and the rebuilt letter shows it;
 * a club not on the list is offered "Stand for a place"; another letter gets no buttons.
 */
@Tag("slow")
class AllianceInvitationLayoutTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    private static final int[][] SIZES = { { 1280, 720 }, { 2560, 1440 } };

    private static Futtoboru application;
    private static SaveGame game;
    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void setUp() throws IOException {
        application = new Futtoboru();
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
        String text;
        try (InputStream raw = AllianceInvitationLayoutTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
    }

    @AfterAll
    static void tearDown() {
        game.setAllianceFounding(null);
        if (loadedVisUi) {
            VisUI.dispose();
        }
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    @Test
    void theInvitationShowsJoinAndDeclineAndJoinIsRecorded() {
        for (int[] size : SIZES) {
            Message letter = invitation(true);
            Stage stage = stageOf(size);
            try {
                VisTable actions = AllianceLetterActions.of(game, letter, () -> {
                });
                assertNotNull(actions, "the invitation's buttons build");
                stage.addActor(actions);
                stage.act(0f);
                Actor join = actions.findActor(AllianceLetterActions.BUTTON_NAME + LeagueFounding.JOIN);
                assertNotNull(join, "Join is offered");
                assertNotNull(actions.findActor(AllianceLetterActions.BUTTON_NAME + LeagueFounding.DECLINE));
                assertTrue(actions.getPrefWidth() <= stage.getWidth() + 1, "the buttons fit " + size[0]);
                assertTrue(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()));

                join.fire(new ChangeListener.ChangeEvent());
                assertEquals(LeagueFounding.JOIN, game.getAllianceFounding().getPlayerAnswer());
                assertFalse(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()), "answered");
                VisTable done = AllianceLetterActions.of(game, letter, () -> {
                });
                assertNotNull(done.findActor(AllianceLetterActions.DONE_NAME), "the answer replaces the buttons");
                assertNull(done.findActor(AllianceLetterActions.BUTTON_NAME + LeagueFounding.JOIN));
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void aClubNotOnTheListMayStandForAPlaceAndOtherLettersGetNoButtons() {
        Message letter = invitation(false);
        Stage stage = stageOf(SIZES[0]);
        try {
            VisTable actions = AllianceLetterActions.of(game, letter, () -> {
            });
            stage.addActor(actions);
            stage.act(0f);
            assertNotNull(actions.findActor(AllianceLetterActions.BUTTON_NAME + LeagueFounding.JOIN), "Stand");
            assertTrue(actions.getPrefWidth() <= stage.getWidth() + 1);
            Message other = new Message();
            other.setMessageType("LEAGUE_COMPLETE");
            assertNull(AllianceLetterActions.of(game, other, null));
        } finally {
            stage.dispose();
        }
    }

    /** An open founding that asks the player's club, and its letter. */
    private static Message invitation(boolean invited) {
        Club mine = game.getCurrentClub();
        LeagueFounding f = new LeagueFounding();
        f.setDataId("football-alliance");
        f.setYear(game.getGameDate().getYear());
        f.setState(LeagueFounding.OPEN);
        f.setOpened(game.getGameDate());
        f.setMeeting(game.getGameDate().plusDays(7));
        f.setPlayerClubId(mine.getId());
        f.setPlayerInvited(invited);
        Message letter = new Message();
        letter.setId(game.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.AUTHORITY);
        letter.setMessageType(AllianceFounding.MSG_INVITATION);
        letter.setTitle("An invitation: the Football Alliance");
        letter.setActionData(mine.getId());
        letter.setMessageTime(game.getGameDate());
        ReplyMarks.mark(letter, game.getGameDate().plusDays(6).toLocalDate());
        f.setLetterId(letter.getId());
        game.setAllianceFounding(f);
        game.getAllMessages().add(letter);
        return letter;
    }

    private static Stage stageOf(int[] size) {
        UiScale.setSetting(size[0] <= 1280 ? UiScale.AUTO : 1f);
        UiScale.setSystemScale(1f);
        graphics.set(size[0], size[1]);
        Stage stage = new Stage(UiScale.newViewport());
        stage.getViewport().update(size[0], size[1], true);
        return stage;
    }
}
