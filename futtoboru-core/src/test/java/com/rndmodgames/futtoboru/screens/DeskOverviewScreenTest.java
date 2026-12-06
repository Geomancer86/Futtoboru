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
import org.junit.jupiter.api.AfterEach;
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
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.inbox.DelegateTrust;
import com.rndmodgames.futtoboru.engine.inbox.InboxDelegate;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.inbox.DeskOverview;
import com.rndmodgames.futtoboru.tables.inbox.InboxDelegationActions;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * DEL-01c (docs/design/INBOX_DELEGATION.md §7, §6.4): headless on the v0.6.1 autumn save, at 1280x720 and 2560x1440:
 * the secretary's-desk overview builds and fits, a "Hand to" button sets the standing order and "Answer them myself"
 * revokes it; on a letter the trainer answered, "Why he chose" opens the options he weighed, and "Answer it myself
 * instead" takes the answer back so the letter waits for the secretary's own buttons again. DEL-01d: the trust why line
 * under a delegate's stars and his eye in the letter's picker.
 */
@Tag("slow")
class DeskOverviewScreenTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    /** width, height */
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
        try (InputStream raw = DeskOverviewScreenTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
        StaffRoles.ensure(game, game.getGameDate(), root);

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

    @AfterEach
    void clearPolicies() {
        game.getDelegationPolicies().clear();
        game.getDelegateRecords().clear();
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
    void theDeskBuildsAndFitsAtBothSizes() {
        for (int[] size : SIZES) {
            Stage stage = stageOf(size);
            try {
                DeskOverview desk = new DeskOverview(game, root);
                desk.setWidth(stage.getWidth());
                stage.addActor(desk);
                stage.act(0f);
                desk.layout();
                assertNotNull(deepFind(desk, DeskOverview.ROW_NAME + "recruitment"), "a row for recruitment");
                assertNotNull(deepFind(desk, DeskOverview.ROW_NAME + "friendly-invitation"), "a row for friendlies");
                // QOL-DESK: the committee's motions, reporters' letters and League committee questions are desks too
                for (String rule : new String[] { "tabled-motion", "press-reporter", "committee-question" }) {
                    assertNotNull(deepFind(desk, DeskOverview.ROW_NAME + rule), "a row for " + rule);
                }
                assertTrue(desk.getMinWidth() <= stage.getWidth() + 1, size[0] + "x" + size[1]
                        + ": the desk fits the window (" + desk.getMinWidth() + ")");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void aHandToButtonSetsTheStandingOrderAndAnswerMyselfRevokesIt() {
        Club mine = game.getCurrentClub();
        Observer trainer = trainer(mine);
        Stage stage = stageOf(SIZES[0]);
        try {
            DeskOverview desk = new DeskOverview(game, root);
            stage.addActor(desk);
            stage.act(0f);
            Button myself = (Button) deepFind(desk, DeskOverview.MYSELF_NAME + "recruitment");
            assertNotNull(myself);
            assertTrue(myself.isDisabled(), "nothing to revoke while the secretary answers them");
            Button hand = (Button) deepFind(desk, DeskOverview.HAND_NAME + "recruitment-" + trainer.key());
            assertNotNull(hand, "the trainer can be handed recruitment from the desk");
            hand.fire(new ChangeEvent());
            DelegationPolicy p = InboxDelegate.policyFor(game, mine, DelegationPolicy.SCOPE_CATEGORY, "RECRUITMENT");
            assertNotNull(p, "the standing order is set");
            assertEquals(DelegationPolicy.ROLE_TRAINER, p.getRole());

            myself = (Button) deepFind(desk, DeskOverview.MYSELF_NAME + "recruitment"); // the page was rebuilt
            assertFalse(myself.isDisabled());
            myself.fire(new ChangeEvent());
            assertNull(InboxDelegate.policyFor(game, mine, DelegationPolicy.SCOPE_CATEGORY, "RECRUITMENT"),
                    "revoked: the letters wait on his desk again");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void whyHeChoseAndAnswerItMyselfWorkAtBothSizes() {
        Club mine = game.getCurrentClub();
        Observer trainer = trainer(mine);
        for (int[] size : SIZES) {
            Message letter = candidateLetter(mine, trainer);
            InboxDelegate.handleNow(game, mine, trainer, letter, root);
            Stage stage = stageOf(size);
            try {
                boolean[] refreshed = { false };
                VisTable answered = InboxDelegationActions.of(game, letter, root, () -> refreshed[0] = true);
                assertNotNull(answered);
                stage.addActor(answered);
                stage.act(0f);
                assertNotNull(deepFind(answered, InboxDelegationActions.STAMP_NAME), "the stamp line");

                // "Why he chose": closed, then the options he weighed
                assertNull(deepFind(answered, InboxDelegationActions.WEIGHED_ROW_NAME + "0"), "closed at first");
                Button toggle = (Button) deepFind(answered, InboxDelegationActions.WHY_TOGGLE_NAME);
                assertNotNull(toggle, "the expander's toggle");
                toggle.fire(new ChangeEvent());
                stage.act(0f);
                assertNotNull(deepFind(answered, InboxDelegationActions.WEIGHED_ROW_NAME + "0"), "his options open");
                assertTrue(answered.getPrefWidth() <= stage.getWidth() + 1, size[0] + "x" + size[1]
                        + ": the open thread fits the window");

                // "Answer it myself instead"
                Button undo = (Button) deepFind(answered, InboxDelegationActions.UNDO_NAME);
                assertNotNull(undo, "the same day, the man still to be had: the undo is offered");
                undo.fire(new ChangeEvent());
                assertTrue(refreshed[0], "the letter is shown again");
                assertFalse(letter.wasDelegated(), "the stamp is gone");
                assertTrue(ReplyMarks.awaiting(game, letter, game.getGameDate().toLocalDate()),
                        "the letter waits for the secretary's own buttons");
                VisTable again = InboxDelegationActions.of(game, letter, root, () -> {
                });
                assertNotNull(deepFind(again, InboxDelegationActions.TAKEN_BACK_NAME), "the taken-back note");
                assertNotNull(deepFind(again, InboxDelegationActions.HAND_TO_NAME), "and he may hand it again");

                // past the window: the reason instead of the button
                InboxDelegate.handleNow(game, mine, trainer, letter, root);
                letter.setHandledOn(game.getGameDate().minusDays(1));
                VisTable late = InboxDelegationActions.of(game, letter, root, () -> {
                });
                assertNull(deepFind(late, InboxDelegationActions.UNDO_NAME));
                assertNotNull(deepFind(late, InboxDelegationActions.CANNOT_UNDO_NAME), "why it cannot be undone");
            } finally {
                stage.dispose();
            }
        }
    }

    /** DEL-01d: the delegate's run of good picks shows as the one-line why under his stars, and fits */
    @Test
    void theTrustWhyLineShowsUnderHisStarsAtBothSizes() {
        Club mine = game.getCurrentClub();
        Observer trainer = trainer(mine);
        InboxDelegate.setPolicy(game, mine, DelegationPolicy.SCOPE_CATEGORY, "RECRUITMENT", trainer,
                game.getGameDate());
        for (int i = 0; i < 3; i++) {
            DelegateTrust.note(game, mine.getId(), DelegateTrust.keyOf(trainer), "recruitment", DelegateTrust.HELD);
        }
        for (int[] size : SIZES) {
            Stage stage = stageOf(size);
            try {
                DeskOverview desk = new DeskOverview(game, root);
                desk.setWidth(stage.getWidth());
                stage.addActor(desk);
                stage.act(0f);
                desk.layout();
                Label why = (Label) deepFind(desk, DeskOverview.TRUST_NAME + "recruitment");
                assertNotNull(why, "the why line on the recruitment row");
                assertEquals("His last three signings all held their places.", why.getText().toString());
                assertNull(deepFind(desk, DeskOverview.TRUST_NAME + "friendly-invitation"), "none where nobody answers");
                assertTrue(desk.getMinWidth() <= stage.getWidth() + 1, size[0] + "x" + size[1] + ": fits");
            } finally {
                stage.dispose();
            }
        }
        // the letter's picker shows the same eye for the kind
        Message letter = candidateLetter(mine, trainer);
        VisTable picker = InboxDelegationActions.of(game, letter, root, () -> {
        });
        assertNotNull(deepFind(picker, InboxDelegationActions.EYE_NAME + trainer.key()), "his eye in the picker");
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static Observer trainer(Club mine) {
        for (Observer o : Observers.of(game, mine, root)) {
            if (Observers.TRAINER.equals(o.role())) {
                return o;
            }
        }
        throw new AssertionError("the club has a trainer");
    }

    private static int next = 0;

    /** a letter offering the next candidate not of the club, waiting for an answer */
    private static Message candidateLetter(Club mine, Observer trainer) {
        Player man = null;
        int skip = next++;
        for (Candidate c : game.getCandidates()) {
            Player p = c.getPlayer();
            if (p != null && p.getId() != null && p.getPerson() != null && !Perception.isOwn(game, p)
                    && skip-- <= 0) {
                man = p;
                break;
            }
        }
        assertNotNull(man, "a candidate in the pools");
        Message letter = new Message();
        letter.setId(game.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.RECRUITMENT);
        letter.setMessageType("RECRUIT_LETTER");
        letter.setTitle("A man for trial");
        letter.setMessageTime(game.getGameDate());
        ShortlistEntry e = new ShortlistEntry(mine.getId(), man.getId(), ShortlistEntry.LETTER,
                ShortlistEntry.OFFERED, game.getGameDate());
        e.setLetter(letter.getId());
        game.getShortlist().add(e);
        game.getAllMessages().add(letter);
        ReplyMarks.mark(letter, game.getGameDate().toLocalDate().plusDays(14));
        return letter;
    }

    private static Actor deepFind(Group g, String name) {
        if (g == null) {
            return null;
        }
        for (Actor a : g.getChildren()) {
            if (name.equals(a.getName())) {
                return a;
            }
            if (a instanceof Group) {
                Actor found = deepFind((Group) a, name);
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
