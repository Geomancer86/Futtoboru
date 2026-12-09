package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DisciplineCase;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.SupportersMood;
import com.rndmodgames.futtoboru.engine.discipline.DisciplineCases;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.engine.fans.SupportersPetitions;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.inbox.InboxDelegationActions;
import com.rndmodgames.futtoboru.tables.inbox.PetitionLetterActions;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * DEL-01a (docs/design/INBOX_DELEGATION.md §6.4): headless on the v0.6.1 autumn save, the flow of a delegated
 * discipline letter: the "Hand to…" picker builds and fits at 1280x720 and 2560x1440, a click on a delegate answers
 * the case through the engine, and the rebuilt letter shows the stamp and his one-line reason; a supporters' petition
 * shows its three answers and can be handed to a delegate too.
 */
@Tag("slow")
class InboxDelegationDisciplineFlowTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    private static final int[][] SIZES = { { 1280, 720 }, { 2560, 1440 } };

    private static Futtoboru application;
    private static SaveGame game;
    private static RandomSource root;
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
        try (InputStream raw = InboxDelegationDisciplineFlowTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
        root = application.random();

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
        GameOptions.setShowFigures(false);
    }

    @AfterAll
    static void tearDown() {
        GameOptions.reset();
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
    void aDisciplineLetterIsHandedToADelegateAndShowsWhatHeAnsweredAndWhy() {
        Club mine = game.getCurrentClub();
        Message letter = drinkLetter(mine);
        DisciplineCase c = DisciplineCases.ofLetter(game, letter);
        for (int[] size : SIZES) {
            Stage stage = stageOf(size);
            try {
                VisTable picker = InboxDelegationActions.of(game, letter, root, null, () -> {
                });
                assertNotNull(picker, size[0] + "x" + size[1] + ": the picker builds");
                stage.addActor(picker);
                stage.act(0f);
                assertNotNull(picker.findActor(InboxDelegationActions.HAND_TO_NAME), "the Hand to… header");
                assertTrue(picker.getPrefWidth() <= stage.getWidth() + 1, "the picker fits the window");
            } finally {
                stage.dispose();
            }
        }

        // the click: the first delegate answers the case
        Stage stage = stageOf(SIZES[0]);
        try {
            VisTable picker = InboxDelegationActions.of(game, letter, root, null, () -> {
            });
            stage.addActor(picker);
            Actor button = findPrefix(picker, InboxDelegationActions.DELEGATE_NAME);
            assertNotNull(button, "a delegate to hand the drink letter to");
            button.fire(new ChangeListener.ChangeEvent());
            assertFalse(c.isOpen(), "the case was answered through DisciplineCases.answer");
            assertFalse(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()), "nothing left to answer");

            VisTable answered = InboxDelegationActions.of(game, letter, root, null, () -> {
            });
            assertNotNull(answered, "the answered letter shows the stamp");
            stage.addActor(answered);
            stage.act(0f);
            VisLabel stamp = (VisLabel) findPrefix(answered, InboxDelegationActions.STAMP_NAME);
            VisLabel why = (VisLabel) findPrefix(answered, InboxDelegationActions.WHY_NAME);
            assertNotNull(stamp, "who answered, and what");
            assertNotNull(why, "his one-line reason");
            assertFalse(why.getText().toString().contains("{"), "every word filled: " + why.getText());
            assertTrue(findPrefix(answered, InboxDelegationActions.DELEGATE_NAME) == null,
                    "no picker once it is answered");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void aPetitionShowsItsAnswersAndCanBeHandedOn() {
        Club mine = game.getCurrentClub();
        Message letter = petitionLetter(mine);
        Stage stage = stageOf(SIZES[0]);
        try {
            VisTable actions = PetitionLetterActions.of(game, letter, null, () -> {
            });
            assertNotNull(actions, "the petition's buttons build");
            stage.addActor(actions);
            stage.act(0f);
            for (SupportersPetitions.Answer a : new SupportersPetitions.Answer[] { SupportersPetitions.Answer.HEAR,
                    SupportersPetitions.Answer.PROMISE, SupportersPetitions.Answer.STAND }) {
                assertNotNull(actions.findActor(PetitionLetterActions.BUTTON_NAME + a.name()), a + " is offered");
            }
            assertTrue(actions.getPrefWidth() <= stage.getWidth() + 1, "the buttons fit the window");
            VisTable picker = InboxDelegationActions.of(game, letter, root, null, () -> {
            });
            assertNotNull(picker, "the petition can be handed to a committee man");
            Actor button = findPrefix(picker, InboxDelegationActions.DELEGATE_NAME);
            assertNotNull(button, "a committee man to hand it to");
            button.fire(new ChangeListener.ChangeEvent());
            assertTrue(SupportersPetitions.answered(game, letter), "he answered the petition");
            VisTable done = PetitionLetterActions.of(game, letter, null, () -> {
            });
            assertTrue(findPrefix(done, PetitionLetterActions.BUTTON_NAME) == null, "the answer replaces the buttons");
        } finally {
            stage.dispose();
            Supporters.of(mine).setMood(SupportersMood.EVEN);
        }
    }

    // ------------------------------------------------------------------------------------------- helpers

    private static Actor findPrefix(Group g, String prefix) {
        for (Actor a : g.getChildren()) {
            if (a.getName() != null && a.getName().startsWith(prefix)) {
                return a;
            }
            if (a instanceof Group) {
                Actor found = findPrefix((Group) a, prefix);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static Stage stageOf(int[] size) {
        UiScale.setSetting(size[0] <= 1280 ? UiScale.AUTO : 1f);
        UiScale.setSystemScale(1f);
        graphics.set(size[0], size[1]);
        Stage stage = new Stage(UiScale.newViewport());
        stage.getViewport().update(size[0], size[1], true);
        return stage;
    }

    private static Message drinkLetter(Club mine) {
        Player man = null;
        for (Player p : mine.getPlayers()) {
            if (p != null && p.getId() != null && p.getPerson() != null) {
                man = p;
                break;
            }
        }
        assertNotNull(man, "a man of the club");
        DisciplineCase c = new DisciplineCase();
        long max = 0;
        for (DisciplineCase o : game.getDisciplineCases()) {
            max = Math.max(max, o.getId() == null ? 0 : o.getId());
        }
        c.setId(max + 1);
        c.setClubId(mine.getId());
        c.setPlayerId(man.getId());
        c.setKind(DisciplineCases.DRINK);
        c.setRepeat(false);
        c.setFine(new BigDecimal("0.50"));
        c.setOffenceDate(game.getGameDate().minusDays(1));
        c.setReplyBy(game.getGameDate().plusDays(4));
        game.getDisciplineCases().add(c);
        Message letter = new Message();
        letter.setId(game.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.MATCH);
        letter.setMessageType(DisciplineCases.MSG_CASE);
        letter.setTitle("Drink");
        letter.setActionData(c.getId());
        letter.setMessageTime(game.getGameDate());
        ReplyMarks.mark(letter, c.getReplyBy().toLocalDate());
        c.setLetterId(letter.getId());
        game.getAllMessages().add(letter);
        return letter;
    }

    private static Message petitionLetter(Club mine) {
        SupportersMood s = Supporters.of(mine);
        s.setMood(25);
        s.setPetitionOn(game.getGameDate());
        s.setPetitionAnswer(null);
        s.setPetitionReplyBy(game.getGameDate().plusDays(7));
        Message letter = new Message();
        letter.setId(game.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.MATCH);
        letter.setMessageType(SupportersPetitions.MSG_PETITION);
        letter.setTitle("Petition");
        letter.setActionData(mine.getId());
        letter.setMessageTime(game.getGameDate());
        ReplyMarks.mark(letter, s.getPetitionReplyBy().toLocalDate());
        s.setPetitionLetter(letter.getId());
        game.getAllMessages().add(letter);
        return letter;
    }
}
