package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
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
import com.rndmodgames.futtoboru.data.DarkGate;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.engine.finances.DarkGates;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.inbox.DarkGateLetterActions;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * POL-DARKGATE (D46 headless): the committee's letter about a stopped match's gate, on the v0.6.1 autumn save, builds
 * and fits at 1280x720 and 2560x1440: three costed choices with words and stars and the committee's default; choosing
 * goes through the engine and the rebuilt letter shows what was chosen.
 */
@Tag("slow")
class DarkGateLetterLayoutTest {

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
        try (InputStream raw = DarkGateLetterLayoutTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
    void theLetterShowsThreeCostedChoicesAndAChoiceIsRecorded() {
        for (int[] size : SIZES) {
            Match match = stoppedHomeMatch();
            Message letter = letterFor(match);
            Stage stage = stageOf(size);
            try {
                VisTable actions = DarkGateLetterActions.of(game, letter, () -> {
                });
                assertNotNull(actions, "the choices build");
                stage.addActor(actions);
                stage.act(0f);
                actions.validate();
                for (DarkGates.Policy p : DarkGates.Policy.values()) {
                    assertNotNull(actions.findActor(DarkGateLetterActions.BUTTON_NAME + p.name()), p + " is offered");
                }
                assertTrue(actions.getPrefWidth() <= stage.getWidth() + 1,
                        "the choices fit " + size[0] + ": " + actions.getPrefWidth() + " > " + stage.getWidth());
                assertNoRawKeys(actions);
                assertTrue(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()));

                actions.findActor(DarkGateLetterActions.BUTTON_NAME + "REFUND").fire(new ChangeListener.ChangeEvent());
                assertEquals("REFUND", match.getDarkGate().getPolicy());
                assertFalse(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()), "answered");
                VisTable done = DarkGateLetterActions.of(game, letter, () -> {
                });
                assertNotNull(done.findActor(DarkGateLetterActions.DONE_NAME), "the choice is shown");
                assertNull(done.findActor(DarkGateLetterActions.BUTTON_NAME + "KEEP"));
                assertNoRawKeys(done);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void otherLettersGetNoGateActions() {
        Message m = new Message();
        m.setMessageType("SOMETHING");
        assertNull(DarkGateLetterActions.of(game, m, () -> {
        }));
    }

    private static Match stoppedHomeMatch() {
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
        m.setMatchDateTime(game.getGameDate().plusDays(14));
        mine.getScheduledMatches().add(m);
        mine.getMatchIncomes().add(new MatchIncome(m.getId(), mine.getId(), new BigDecimal("74.50"), 3800,
                m.getMatchDateTime(), Match.LEAGUE_MATCH));
        m.setAttendance(3800);
        DarkGate gate = DarkGates.snapshot(m, mine);
        gate.setStoppedOn(game.getGameDate().toLocalDate().minusDays(1).atStartOfDay());
        gate.setReplyBy(game.getGameDate().toLocalDate().plusDays(1).atTime(23, 59, 59));
        m.setDarkGate(gate);
        return m;
    }

    private static Message letterFor(Match m) {
        Message letter = new Message();
        letter.setId(game.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.MATCH);
        letter.setMessageType(DarkGates.MSG_LETTER);
        letter.setTitle("The gate");
        letter.setMessageTime(game.getGameDate());
        letter.setActionData(m.getId());
        ReplyMarks.mark(letter, m.getDarkGate().getReplyBy().toLocalDate());
        m.getDarkGate().setLetterId(letter.getId());
        game.getAllMessages().add(letter);
        return letter;
    }

    private static void assertNoRawKeys(Actor a) {
        if (a instanceof Label l) {
            assertFalse(l.getText().toString().contains("darkgate_"), "raw key: " + l.getText());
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
