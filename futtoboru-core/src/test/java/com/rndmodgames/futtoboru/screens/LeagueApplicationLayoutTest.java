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
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.inbox.ApplicationLetterActions;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * ALL-01d (D46 headless): "Apply to the League?" in the inbox on the v0.6.1 autumn save: Apply and Not this year
 * build and fit at 1280x720; Apply records the answer through the engine and the rebuilt letter shows it; a League
 * loser's result letter offers "Seek a place"; another letter gets no buttons.
 */
@Tag("slow")
class LeagueApplicationLayoutTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";

    private static Futtoboru application;
    private static SaveGame game;
    private static CompetitionEdition edition;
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
        try (InputStream raw = LeagueApplicationLayoutTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
        League fl = Leagues.topOf(game, Leagues.ENGLAND_FL);
        assertNotNull(fl, "the save has the League");
        edition = fl.getEditions().get(fl.getEditions().size() - 1);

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
        edition.setReElection(null);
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
    void applyAndNotThisYearFitAt1280AndApplyIsRecorded() {
        Message letter = letter(ReElectionManager.MSG_APPLY);
        Stage stage = stageOf(1280, 720);
        try {
            VisTable actions = ApplicationLetterActions.of(game, letter, () -> {
            });
            assertNotNull(actions, "the letter's buttons build");
            stage.addActor(actions);
            stage.act(0f);
            Actor apply = actions.findActor(ApplicationLetterActions.BUTTON_NAME + ReElection.APPLY);
            assertNotNull(apply, "Apply is offered");
            assertNotNull(actions.findActor(ApplicationLetterActions.BUTTON_NAME + ReElection.DECLINE), "Not this year");
            assertTrue(actions.getPrefWidth() <= stage.getWidth() + 1, "the buttons fit 1280");
            assertTrue(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()));

            apply.fire(new ChangeListener.ChangeEvent());
            assertEquals(ReElection.APPLY, edition.getReElection().getOwnAnswer());
            assertTrue(edition.getReElection().getApplicantIds().contains(game.getCurrentClub().getId()));
            assertFalse(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()), "answered");
            VisTable done = ApplicationLetterActions.of(game, letter, () -> {
            });
            assertNotNull(done.findActor(ApplicationLetterActions.DONE_NAME), "the answer replaces the buttons");
            assertNull(done.findActor(ApplicationLetterActions.BUTTON_NAME + ReElection.APPLY));
        } finally {
            stage.dispose();
        }
    }

    @Test
    void aLosersResultLetterOffersSeekAPlaceAndOtherLettersGetNoButtons() {
        Message letter = letter(ReElectionManager.MSG_RESULT);
        Stage stage = stageOf(1280, 720);
        try {
            VisTable actions = ApplicationLetterActions.of(game, letter, () -> {
            });
            stage.addActor(actions);
            stage.act(0f);
            VisTable seek = actions;
            assertNotNull(seek.findActor(ApplicationLetterActions.BUTTON_NAME + ReElection.APPLY), "Seek a place");
            assertTrue(actions.getPrefWidth() <= stage.getWidth() + 1);
            Message other = new Message();
            other.setId(game.getIdAllocator().nextId());
            other.setMessageType(ReElectionManager.MSG_RESULT);
            assertNull(ApplicationLetterActions.of(game, other, null), "a result letter without an offer");
        } finally {
            stage.dispose();
        }
    }

    /** A pending vote that asks the player's club, and its letter. */
    private static Message letter(String type) {
        Club mine = game.getCurrentClub();
        ReElection vote = new ReElection();
        vote.setPlaces(4);
        vote.setMeeting(game.getGameDate().plusDays(7));
        vote.setOwnClubId(mine.getId());
        vote.setOwnDefault(ReElection.APPLY);
        Message letter = new Message();
        letter.setId(game.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.AUTHORITY);
        letter.setMessageType(type);
        letter.setTitle("Apply to the Football League? (1888-89)");
        letter.setActionData(mine.getId());
        letter.setMessageTime(game.getGameDate());
        ReplyMarks.mark(letter, game.getGameDate().plusDays(6).toLocalDate());
        vote.setOwnLetterId(letter.getId());
        edition.setReElection(vote);
        game.getAllMessages().add(letter);
        return letter;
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
