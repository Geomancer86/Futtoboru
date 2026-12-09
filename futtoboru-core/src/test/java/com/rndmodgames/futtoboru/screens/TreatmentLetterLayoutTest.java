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
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.data.Treatment;
import com.rndmodgames.futtoboru.engine.injuries.InjuryManager;
import com.rndmodgames.futtoboru.engine.injuries.Treatments;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.injuries.TreatmentLetterActions;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * MED-01 (D46 headless): the injury letter's treatments on the v0.6.1 autumn save build and fit at 1280x720 and
 * 2560x1440: three options per man, each with its fee, days, risk words and stars, a why line and the committee's
 * choice; choosing the bone-setter goes through the engine and the rebuilt letter shows what was done; another letter
 * gets nothing.
 */
@Tag("slow")
class TreatmentLetterLayoutTest {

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
        try (InputStream raw = TreatmentLetterLayoutTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
    void theLetterShowsThreeOptionsWithStarsAndTheBoneSetterIsRecorded() {
        int man = 0;
        for (int[] size : SIZES) {
            Club mine = game.getCurrentClub();
            Player p = mine.getPlayers().get(man++);
            Message letter = letterFor(mine, p);
            Treatment t = Treatments.ofLetter(game, letter).get(0);
            Stage stage = stageOf(size);
            try {
                VisTable actions = TreatmentLetterActions.of(game, letter, null, () -> {
                });
                assertNotNull(actions, "the treatments build");
                stage.addActor(actions);
                stage.act(0f);
                actions.validate();
                for (Treatments.Option o : java.util.List.of(Treatments.Option.REST, Treatments.Option.DOCTOR,
                        Treatments.Option.PLAY)) {
                    assertNotNull(actions.findActor(TreatmentLetterActions.BUTTON_NAME + t.getId() + ":" + o.name()),
                            o + " is offered");
                }
                assertEquals(3, count(actions, StarRating.class), "stars for each option's risk");
                // ROLL-FLOW: within the inbox's letter pane (right of the menu and the letter list: about 68% of the
                // window), not the whole window: the long lines wrap
                assertTrue(actions.getPrefWidth() <= stage.getWidth() * 0.68f,
                        "the options fit " + size[0] + ": " + actions.getPrefWidth() + " > " + stage.getWidth());
                assertNoRawKeys(actions);
                assertTrue(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()));

                Actor doctor = actions.findActor(TreatmentLetterActions.BUTTON_NAME + t.getId() + ":"
                        + Treatments.Option.DOCTOR.name());
                doctor.fire(new ChangeListener.ChangeEvent());
                assertEquals(Treatments.Option.DOCTOR.name(), t.getChoice());
                assertFalse(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()), "answered");
                VisTable done = TreatmentLetterActions.of(game, letter, null, () -> {
                });
                assertNotNull(done.findActor(TreatmentLetterActions.DONE_NAME + t.getId()), "the answer is shown");
                assertNull(done.findActor(TreatmentLetterActions.BUTTON_NAME + t.getId() + ":"
                        + Treatments.Option.REST.name()));
                assertNoRawKeys(done);
            } finally {
                stage.dispose();
            }
        }
        Message other = new Message();
        other.setMessageType("LEAGUE_COMPLETE");
        assertNull(TreatmentLetterActions.of(game, other, null, null));
    }

    /** FIX-TREAT65: on a 1965 day the letter offers the club doctor and cortisone, never the bone-setter. */
    @Test
    void a1965LetterOffersTheModernTreatmentsAtSmallSizes() {
        java.time.LocalDateTime before = game.getGameDate();
        game.setGameDate(java.time.LocalDateTime.of(1965, 10, 2, 15, 0));
        try {
            int man = 5;
            for (int[] size : new int[][] { { 960, 540 }, { 1280, 720 } }) {
                Club mine = game.getCurrentClub();
                Player p = mine.getPlayers().get(man++);
                Message letter = letterFor(mine, p);
                Treatment t = Treatments.ofLetter(game, letter).get(0);
                Stage stage = stageOf(size);
                try {
                    VisTable actions = TreatmentLetterActions.of(game, letter, null, () -> {
                    });
                    stage.addActor(actions);
                    stage.act(0f);
                    actions.validate();
                    java.util.List<Treatments.Option> offered = Treatments.options(t);
                    assertTrue(offered.contains(Treatments.Option.CORTISONE) && !offered.contains(Treatments.Option.PLAY));
                    for (Treatments.Option o : Treatments.Option.values()) {
                        Actor button = actions.findActor(TreatmentLetterActions.BUTTON_NAME + t.getId() + ":" + o.name());
                        assertEquals(offered.contains(o), button != null, o + " offered or not by the era");
                    }
                    assertEquals(offered.size(), count(actions, StarRating.class), "stars for each option's risk");
                    assertTrue(actions.getPrefWidth() <= stage.getWidth() * 0.68f,
                            "the options fit " + size[0] + ": " + actions.getPrefWidth() + " > " + stage.getWidth());
                    assertNoRawKeys(actions);
                    assertNoWord(actions, "bone-setter");
                    assertNoWord(actions, "sponge");
                } finally {
                    stage.dispose();
                }
            }
        } finally {
            game.setGameDate(before);
        }
    }

    private static void assertNoWord(Actor a, String word) {
        if (a instanceof Label l) {
            assertFalse(l.getText().toString().toLowerCase().contains(word), "1888 word in 1965: " + l.getText());
        }
        if (a instanceof com.badlogic.gdx.scenes.scene2d.ui.TextButton b) {
            assertFalse(b.getText().toString().toLowerCase().contains(word), "1888 word in 1965: " + b.getText());
        }
        if (a instanceof Group g) {
            for (Actor c : g.getChildren()) {
                assertNoWord(c, word);
            }
        }
    }

    /** A man hurt for three weeks, his open treatment and the injury letter that asks about it. */
    private static Message letterFor(Club mine, Player p) {
        p.setInjury(new PlayerInjury(InjuryKind.CARRIED_OFF, game.getGameDate().toLocalDate().atStartOfDay(), 21,
                null));
        Treatment t = Treatments.open(game, mine, p, InjuryKind.CARRIED_OFF, game.getGameDate(), 21, null, null, true,
                game.getGameDate(), null);
        Message letter = new Message();
        letter.setId(game.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.MATCH);
        letter.setMessageType(InjuryManager.MSG_INJURY);
        letter.setTitle("Injuries");
        letter.setMessageTime(game.getGameDate());
        ReplyMarks.mark(letter, t.getDecideBy().toLocalDate());
        t.setLetterId(letter.getId());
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
            assertFalse(l.getText().toString().contains("treat_"), "raw key: " + l.getText());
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
