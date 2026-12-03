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
import com.rndmodgames.futtoboru.data.DisciplineCase;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.discipline.DisciplineCases;
import com.rndmodgames.futtoboru.engine.discipline.DrinkHabits;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.discipline.DisciplineLetterActions;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * VH-5a (D46 headless): the drink choice letter on the v0.6.1 autumn save builds and fits at 1280x720 and 2560x1440:
 * four choices, each with its price, weeks out and why line, relapse risk in words and stars for the pledge and the
 * retreat; taking the pledge goes through the engine and the rebuilt letter shows it; the old three buttons stay for a
 * plain case.
 */
@Tag("slow")
class DrinkLetterLayoutTest {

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
        try (InputStream raw = DrinkLetterLayoutTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
    void theChoiceLetterShowsFourChoicesAndThePledgeIsTaken() {
        int man = 0;
        for (int[] size : SIZES) {
            Club mine = game.getCurrentClub();
            Player p = mine.getPlayers().get(man++);
            p.setDrinkHabit(70.0);
            DisciplineCase c = drinkCase(mine, p, true);
            Message letter = letterFor(c);
            Stage stage = stageOf(size);
            try {
                VisTable actions = DisciplineLetterActions.of(game, letter, null, () -> {
                });
                assertNotNull(actions, "the choices build");
                stage.addActor(actions);
                stage.act(0f);
                actions.validate();
                for (DrinkHabits.Choice choice : DrinkHabits.Choice.values()) {
                    assertNotNull(actions.findActor(DisciplineLetterActions.DRINK_BUTTON + choice.name()),
                            choice + " is offered");
                }
                assertEquals(2, count(actions, StarRating.class), "stars for the pledge and the retreat");
                assertTrue(actions.getPrefWidth() <= stage.getWidth() + 1,
                        "the choices fit " + size[0] + ": " + actions.getPrefWidth() + " > " + stage.getWidth());
                assertNoRawKeys(actions);
                assertTrue(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()));

                Actor pledge = actions.findActor(DisciplineLetterActions.DRINK_BUTTON + "PLEDGE");
                pledge.fire(new ChangeListener.ChangeEvent());
                assertEquals("PLEDGE", c.getAnswer());
                assertNotNull(p.getPledgeOn());
                assertFalse(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()), "answered");
                VisTable done = DisciplineLetterActions.of(game, letter, null, () -> {
                });
                assertNotNull(done.findActor(DisciplineLetterActions.DRINK_DONE), "the answer is shown");
                assertNull(done.findActor(DisciplineLetterActions.DRINK_BUTTON + "RETREAT"));
                assertNoRawKeys(done);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void aPlainCaseKeepsTheThreeButtons() {
        Club mine = game.getCurrentClub();
        DisciplineCase c = drinkCase(mine, mine.getPlayers().get(5), false);
        VisTable actions = DisciplineLetterActions.of(game, letterFor(c), null, () -> {
        });
        assertNotNull(actions);
        assertNull(actions.findActor(DisciplineLetterActions.DRINK_BUTTON + "PLEDGE"));
        assertEquals(3, actions.getCells().size);
    }

    private static DisciplineCase drinkCase(Club mine, Player p, boolean choice) {
        DisciplineCase c = new DisciplineCase();
        c.setId(50000L + game.getDisciplineCases().size());
        c.setClubId(mine.getId());
        c.setPlayerId(p.getId());
        c.setKind(DisciplineCases.DRINK);
        c.setOffenceDate(game.getGameDate().minusDays(1));
        c.setFine(new BigDecimal("0.50"));
        c.setDrinkChoice(choice ? Boolean.TRUE : null);
        c.setReplyBy(game.getGameDate().plusDays(4));
        game.getDisciplineCases().add(c);
        return c;
    }

    private static Message letterFor(DisciplineCase c) {
        Message letter = new Message();
        letter.setId(game.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.MATCH);
        letter.setMessageType(DisciplineCases.MSG_CASE);
        letter.setTitle("Drink");
        letter.setMessageTime(game.getGameDate());
        letter.setActionData(c.getId());
        ReplyMarks.mark(letter, c.getReplyBy().toLocalDate());
        c.setLetterId(letter.getId());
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

    private static void assertNoRawKeys(Actor a) {
        if (a instanceof Label l) {
            assertFalse(l.getText().toString().contains("drink_"), "raw key: " + l.getText());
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
