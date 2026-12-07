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
import com.rndmodgames.futtoboru.tables.inbox.BallotLetterActions;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * ER66-07 (D46 headless): the voting member's ballot letter on the v0.6.1 autumn save: a button per candidate and
 * "Leave it to the committee" build and fit at 1280x720 and 960x540; backing a club records through the engine and
 * the rebuilt letter says so; another letter gets no buttons.
 */
@Tag("slow")
class BallotLetterLayoutTest {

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
        try (InputStream raw = BallotLetterLayoutTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
    void theBallotFitsAt1280And960AndBackingAClubIsRecorded() {
        for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
            Message letter = letter();
            Stage stage = stageOf(size[0], size[1]);
            try {
                VisTable actions = BallotLetterActions.of(game, letter, () -> {
                });
                assertNotNull(actions, "the letter's buttons build");
                stage.addActor(actions);
                stage.act(0f);
                ReElection vote = edition.getReElection();
                for (Long id : vote.candidates()) {
                    assertNotNull(actions.findActor(BallotLetterActions.BUTTON_NAME + id), "a button for club " + id);
                }
                Actor committee = actions.findActor(BallotLetterActions.BUTTON_NAME + "committee");
                assertNotNull(committee, "leave it to the committee");
                // WrapLabel text wraps to the width, so the button rows are what must fit
                assertTrue(actions.getPrefWidth() <= stage.getWidth() + 1,
                        "the ballot fits " + size[0] + ": " + actions.getPrefWidth());
                assertTrue(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()));

                Long backed = vote.candidates().get(0);
                actions.findActor(BallotLetterActions.BUTTON_NAME + backed).fire(new ChangeListener.ChangeEvent());
                assertEquals(backed, vote.getOwnBackedId());
                assertFalse(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()), "answered");
                VisTable done = BallotLetterActions.of(game, letter, () -> {
                });
                assertNotNull(done.findActor(BallotLetterActions.DONE_NAME), "the answer replaces the buttons");
                assertNull(done.findActor(BallotLetterActions.BUTTON_NAME + "committee"));
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void leavingItToTheCommitteeAndOtherLettersGetNoCandidateButtons() {
        Message letter = letter();
        VisTable actions = BallotLetterActions.of(game, letter, null);
        actions.findActor(BallotLetterActions.BUTTON_NAME + "committee").fire(new ChangeListener.ChangeEvent());
        assertNull(edition.getReElection().getOwnBackedId());
        assertTrue(edition.getReElection().isOwnBallotDone());
        Message other = new Message();
        other.setId(game.getIdAllocator().nextId());
        other.setMessageType(ReElectionManager.MSG_CANVASS);
        assertNull(BallotLetterActions.of(game, other, null));
    }

    /** A pending vote with seven candidates that gives the player's club a vote, and its letter. */
    private static Message letter() {
        Club mine = game.getCurrentClub();
        ReElection vote = new ReElection();
        vote.setPlaces(4);
        vote.setMeeting(game.getGameDate().plusDays(7));
        int n = 0;
        for (Club c : game.getAllClubs()) {
            if (c != null && !c.getId().equals(mine.getId()) && n < 7) {
                (n < 4 ? vote.getRetiringIds() : vote.getApplicantIds()).add(c.getId());
                n++;
            }
        }
        Message letter = new Message();
        letter.setId(game.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.AUTHORITY);
        letter.setMessageType(ReElectionManager.MSG_BALLOT);
        letter.setTitle("Your vote at the annual meeting (1969-70)");
        letter.setMessageTime(game.getGameDate());
        ReplyMarks.mark(letter, game.getGameDate().plusDays(6).toLocalDate());
        vote.setOwnBallotLetterId(letter.getId());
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

