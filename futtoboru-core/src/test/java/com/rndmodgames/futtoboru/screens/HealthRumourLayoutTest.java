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
import com.rndmodgames.futtoboru.data.DrinkRumour;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.discipline.DrinkRumours;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.discipline.DrinkRumourActions;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * VH-6b (D46 headless): the health-rumour letter on the v0.6.1 autumn save builds and fits at 1280x720 and 2560x1440: three answers,
 * the source's trust in words and stars; having a word goes through the engine and the rebuilt letter shows it.
 */
@Tag("slow")
class HealthRumourLayoutTest {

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
        try (InputStream raw = HealthRumourLayoutTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
    void theRumourLetterShowsTrustStarsAndThreeAnswersAndTheWordIsHad() {
        int man = 0;
        for (int[] size : SIZES) {
            Club mine = game.getCurrentClub();
            Player p = mine.getPlayers().get(man++);
            p.setHiddenComplaint("illness", game.getGameDate());
            DrinkRumour d = rumour(mine, p);
            Message letter = letterFor(d);
            Stage stage = stageOf(size);
            try {
                VisTable actions = DrinkRumourActions.of(game, letter, null, () -> {
                });
                assertNotNull(actions, "the answers build");
                stage.addActor(actions);
                stage.act(0f);
                actions.validate();
                for (DrinkRumours.Answer a : DrinkRumours.Answer.values()) {
                    assertNotNull(actions.findActor(DrinkRumourActions.BUTTON + a.name()), a + " is offered");
                }
                assertEquals(1, count(actions, StarRating.class), "stars for how far to trust the source");
                assertTrue(actions.getPrefWidth() <= stage.getWidth() + 1,
                        "the answers fit " + size[0] + ": " + actions.getPrefWidth() + " > " + stage.getWidth());
                assertNoRawKeys(actions);
                assertTrue(hasText(actions, com.rndmodgames.localization.LanguageModLoader.getValue("health_rumour_why_ignore")),
                        "the health why lines are shown");
                assertTrue(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()));

                actions.findActor(DrinkRumourActions.BUTTON + "WORD").fire(new ChangeListener.ChangeEvent());
                assertEquals("WORD", d.getAnswer());
                assertFalse(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()), "answered");
                VisTable done = DrinkRumourActions.of(game, letter, null, () -> {
                });
                assertNotNull(done.findActor(DrinkRumourActions.DONE), "the answer is shown");
                assertNull(done.findActor(DrinkRumourActions.BUTTON + "WATCH"));
                assertNoRawKeys(done);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void otherLettersGetNoRumourActions() {
        Message m = new Message();
        m.setMessageType("SOMETHING");
        assertNull(DrinkRumourActions.of(game, m, null, () -> {
        }));
    }

    private static DrinkRumour rumour(Club mine, Player p) {
        DrinkRumour d = new DrinkRumour();
        d.setId(60000L + game.getDrinkRumours().size());
        d.setClubId(mine.getId());
        d.setPlayerId(p.getId());
        d.setSource(DrinkRumours.COMMITTEE);
        d.setSourceName("Mr Hargreaves");
        d.setTrust(4);
        d.setReal(Boolean.TRUE);
        d.setKind("health");
        d.setSymptom("cough");
        d.setHeardOn(game.getGameDate());
        d.setReplyBy(game.getGameDate().plusDays(5));
        game.getDrinkRumours().add(d);
        return d;
    }

    private static Message letterFor(DrinkRumour d) {
        Message letter = new Message();
        letter.setId(game.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.MATCH);
        letter.setMessageType(DrinkRumours.MSG_RUMOUR);
        letter.setTitle("Rumour");
        letter.setMessageTime(game.getGameDate());
        letter.setActionData(d.getId());
        ReplyMarks.mark(letter, d.getReplyBy().toLocalDate());
        d.setLetterId(letter.getId());
        game.getAllMessages().add(letter);
        return letter;
    }

    private static int count(Actor a, Class<?> type) {
        int n = type.isInstance(a) ? 1 : 0;
        if (a instanceof Group g) {
            for (Actor c : g.getChildren()) {
                n += count(c, type);
            }
        }
        return n;
    }

    private static boolean hasText(Actor a, String text) {
        if (a instanceof Label l && l.getText().toString().equals(text)) {
            return true;
        }
        if (a instanceof Group g) {
            for (Actor c : g.getChildren()) {
                if (hasText(c, text)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void assertNoRawKeys(Actor a) {
        if (a instanceof Label l) {
            assertFalse(l.getText().toString().contains("rumour_") || l.getText().toString().contains("health_"), "raw key: " + l.getText());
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
