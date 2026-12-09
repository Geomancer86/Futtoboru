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
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.GroundCall;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.GroundCalls;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.match.GroundCallActions;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * WEATHER-01 (D46 headless): the ground letter on the v0.6.1 autumn save builds and fits at 1280x720 and 2560x1440:
 * three answers; playing goes through the engine and the rebuilt letter shows what was chosen.
 */
@Tag("slow")
class GroundCallLayoutTest {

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
        try (InputStream raw = GroundCallLayoutTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
    void theGroundLetterShowsThreeAnswersAndPlayingIsRecorded() {
        for (int[] size : SIZES) {
            GroundCall call = callOnAHomeMatch();
            Message letter = letterFor(call);
            Stage stage = stageOf(size);
            try {
                VisTable actions = GroundCallActions.of(game, letter, null, RandomSource.seeded(1), () -> {
                });
                assertNotNull(actions, "the answers build");
                stage.addActor(actions);
                stage.act(0f);
                actions.validate();
                for (GroundCalls.Answer a : GroundCalls.Answer.values()) {
                    assertNotNull(actions.findActor(GroundCallActions.BUTTON + a.name()), a + " is offered");
                }
                assertTrue(actions.getPrefWidth() <= stage.getWidth() + 1,
                        "the answers fit " + size[0] + ": " + actions.getPrefWidth() + " > " + stage.getWidth());
                assertNoRawKeys(actions);
                assertTrue(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()));

                actions.findActor(GroundCallActions.BUTTON + "PLAY").fire(new ChangeListener.ChangeEvent());
                assertEquals("PLAY", call.getAnswer());
                assertEquals("played", call.getResult());
                assertFalse(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()), "answered");
                VisTable done = GroundCallActions.of(game, letter, null, RandomSource.seeded(1), () -> {
                });
                assertNotNull(done.findActor(GroundCallActions.DONE), "the choice is shown");
                assertNull(done.findActor(GroundCallActions.BUTTON + "CALL_OFF"));
                assertNoRawKeys(done);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void otherLettersGetNoGroundActions() {
        Message m = new Message();
        m.setMessageType("SOMETHING");
        assertNull(GroundCallActions.of(game, m, null, RandomSource.seeded(1), () -> {
        }));
    }

    private static GroundCall callOnAHomeMatch() {
        Club mine = game.getCurrentClub();
        Club other = null;
        for (Club c : game.getAllClubs()) {
            if (c != null && !c.getId().equals(mine.getId())) {
                other = c;
                break;
            }
        }
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(mine.getId());
        m.setAwayClubId(other.getId());
        m.setMatchDateTime(game.getGameDate());
        mine.getScheduledMatches().add(m);
        GroundCall c = new GroundCall();
        c.setId(70000L + game.getGroundCalls().size());
        c.setMatchId(m.getId());
        c.setClubId(mine.getId());
        c.setCause("frost");
        c.setReplyBy(game.getGameDate().toLocalDate().atTime(23, 59, 59));
        game.getGroundCalls().add(c);
        return c;
    }

    private static Message letterFor(GroundCall c) {
        Message letter = new Message();
        letter.setId(game.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.MATCH);
        letter.setMessageType(GroundCalls.MSG_CALL);
        letter.setTitle("The ground");
        letter.setMessageTime(game.getGameDate());
        letter.setActionData(c.getId());
        ReplyMarks.mark(letter, game.getGameDate().toLocalDate());
        c.setLetterId(letter.getId());
        game.getAllMessages().add(letter);
        return letter;
    }

    private static void assertNoRawKeys(Actor a) {
        if (a instanceof Label l) {
            assertFalse(l.getText().toString().contains("ground_call_"), "raw key: " + l.getText());
        }
        if (a instanceof Group g) {
            for (Actor c : g.getChildren()) {
                assertNoRawKeys(c);
            }
        }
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
