package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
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
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.inbox.InboxDelegationActions;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * DEL-01b (docs/design/INBOX_DELEGATION.md §6.4): headless on the v0.6.1 autumn save, the flow of a delegated trainer
 * applicants' letter made by the real TRN-01 path (notice, advert, applicants): the "Hand to…" picker builds and fits at
 * 1280x720 and 2560x1440, a click on a committee man answers it (engages through TrainerHiring.engage, or declines),
 * and the rebuilt letter shows the stamp and his one-line reason.
 */
@Tag("slow")
class InboxDelegationTrainerFlowTest {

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
        try (InputStream raw = InboxDelegationTrainerFlowTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
    void aTrainerApplicantsLetterIsHandedToACommitteeManAndShowsWhatHeDidAndWhy() {
        Club mine = game.getCurrentClub();
        Message letter = applicantsLetter(mine);
        LocalDateTime today = game.getGameDate();
        assertTrue(ReplyMarks.awaiting(game, letter, today.toLocalDate()), "the applicants' letter awaits an answer");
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

        Stage stage = stageOf(SIZES[0]);
        try {
            VisTable picker = InboxDelegationActions.of(game, letter, root, null, () -> {
            });
            stage.addActor(picker);
            Actor button = findPrefix(picker, InboxDelegationActions.DELEGATE_NAME);
            assertNotNull(button, "a committee man to hand the applicants to");
            button.fire(new ChangeListener.ChangeEvent());
            assertFalse(ReplyMarks.awaiting(game, letter, today.toLocalDate()),
                    "engaged or declined: nothing left to answer");
            assertTrue(letter.wasDelegated(), "the letter is stamped");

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
            assertTrue(answered.getPrefWidth() <= stage.getWidth() + 1, "the stamp fits the window");
            assertTrue(findPrefix(answered, InboxDelegationActions.DELEGATE_NAME) == null,
                    "no picker once it is answered");
        } finally {
            stage.dispose();
        }
    }

    // ------------------------------------------------------------------------------------------- helpers

    /** the real TRN-01 path: notice (or an empty post), the advert, the applicants' letter three days on */
    private static Message applicantsLetter(Club mine) {
        LocalDateTime today = game.getGameDate();
        if (TrainerHiring.searchOf(game, mine) == null) {
            TrainerHiring.dismiss(game, mine, today);
        }
        TrainerHiring.advertise(game, mine, today);
        TrainerSearch s = TrainerHiring.searchOf(game, mine);
        assertNotNull(s, "the club's search is open");
        assertNotNull(s.getApplicantsDue(), "the post is advertised");
        TrainerHiring.daily(game, s.getApplicantsDue(), root);
        assertNotNull(s.getLetter(), "the applicants wrote");
        for (Message m : game.getAllMessages()) {
            if (s.getLetter().equals(m.getId())) {
                return m;
            }
        }
        throw new AssertionError("the applicants' letter is in the inbox");
    }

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
}
