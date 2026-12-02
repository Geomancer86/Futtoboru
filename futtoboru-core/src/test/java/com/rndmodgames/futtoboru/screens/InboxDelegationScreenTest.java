package com.rndmodgames.futtoboru.screens;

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
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.inbox.InboxDelegationActions;
import com.rndmodgames.futtoboru.tables.person.ResponsibilitiesCard;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * DELEG-01 (docs/design/INBOX_DELEGATION.md §6.4): headless on the v0.6.1 autumn save, at 1280x720 and 2560x1440, the
 * two new UI surfaces build without error and fit the window: the letter "Hand to…" picker (a delegate button, the
 * "handle all" check) and the person Responsibilities card (the title and an assign/revoke control).
 */
@Tag("slow")
class InboxDelegationScreenTest {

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
        try (InputStream raw = InboxDelegationScreenTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
    void theHandToPickerBuildsAtBothSizes() {
        Club mine = game.getCurrentClub();
        Message invite = friendlyInvitation(mine, game.getGameDate().plusDays(14));
        ReplyMarks.mark(invite, game.getGameDate().toLocalDate().plusDays(10));
        for (int[] size : SIZES) {
            Stage stage = stageOf(size);
            try {
                VisTable picker = InboxDelegationActions.of(game, invite, root, () -> {
                });
                assertNotNull(picker, size[0] + "x" + size[1] + ": the picker builds");
                stage.addActor(picker);
                stage.act(0f);
                assertNotNull(picker.findActor(InboxDelegationActions.HAND_TO_NAME), "the Hand to… header");
                assertNotNull(picker.findActor(InboxDelegationActions.HANDLE_ALL_NAME), "the handle-all check");
                assertTrue(hasDelegateButton(picker), "at least one delegate to hand it to");
                assertTrue(picker.getPrefWidth() <= stage.getWidth() + 1, "the picker fits the window");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theResponsibilitiesCardBuildsAtBothSizes() {
        Club mine = game.getCurrentClub();
        Person trainer = StaffRoles.trainerOf(game, mine);
        assertNotNull(trainer, "the club has a trainer to show responsibilities for");
        for (int[] size : SIZES) {
            Stage stage = stageOf(size);
            try {
                VisTable card = ResponsibilitiesCard.of(game, trainer, root, () -> {
                });
                assertNotNull(card, size[0] + "x" + size[1] + ": the card builds");
                stage.addActor(card);
                stage.act(0f);
                // a delegable category offers assign or revoke
                assertTrue(card.findActor(ResponsibilitiesCard.ASSIGN_NAME + "RECRUITMENT") != null
                        || card.findActor(ResponsibilitiesCard.REVOKE_NAME + "RECRUITMENT") != null,
                        "the recruitment responsibility can be assigned or revoked");
                assertTrue(card.getPrefWidth() <= stage.getWidth() + 1, "the card fits the window");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theResponsibilitiesCardLetsTheCommitteeBeChosen() {
        // DELEG-02: committee men are not persons, but a category may still be handed to the committee as a role
        Club mine = game.getCurrentClub();
        Person trainer = StaffRoles.trainerOf(game, mine);
        assertNotNull(trainer, "the club has a trainer page to manage responsibilities on");
        Stage stage = stageOf(SIZES[0]);
        try {
            VisTable card = ResponsibilitiesCard.of(game, trainer, root, () -> {
            });
            assertNotNull(card, "the card builds");
            stage.addActor(card);
            stage.act(0f);
            // friendly invitations may only go to the committee: the committee control is offered on the card
            assertNotNull(deepFind(card, ResponsibilitiesCard.ASSIGN_COMMITTEE_NAME + "FRIENDLY_INVITATION"),
                    "the committee can be handed the friendly invitations");
            assertTrue(card.getPrefWidth() <= stage.getWidth() + 1, "the card fits the window");
        } finally {
            stage.dispose();
        }
    }

    private static com.badlogic.gdx.scenes.scene2d.Actor deepFind(com.badlogic.gdx.scenes.scene2d.Group g,
            String name) {
        for (com.badlogic.gdx.scenes.scene2d.Actor a : g.getChildren()) {
            if (name.equals(a.getName())) {
                return a;
            }
            if (a instanceof com.badlogic.gdx.scenes.scene2d.Group) {
                com.badlogic.gdx.scenes.scene2d.Actor found = deepFind((com.badlogic.gdx.scenes.scene2d.Group) a, name);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static boolean hasDelegateButton(VisTable picker) {
        return deepFindPrefix(picker, InboxDelegationActions.DELEGATE_NAME);
    }

    private static boolean deepFindPrefix(com.badlogic.gdx.scenes.scene2d.Group g, String prefix) {
        for (com.badlogic.gdx.scenes.scene2d.Actor a : g.getChildren()) {
            if (a.getName() != null && a.getName().startsWith(prefix)) {
                return true;
            }
            if (a instanceof com.badlogic.gdx.scenes.scene2d.Group && deepFindPrefix(
                    (com.badlogic.gdx.scenes.scene2d.Group) a, prefix)) {
                return true;
            }
        }
        return false;
    }

    private static Stage stageOf(int[] size) {
        UiScale.setSetting(size[0] <= 1280 ? UiScale.AUTO : 1f);
        UiScale.setSystemScale(1f);
        graphics.set(size[0], size[1]);
        Stage stage = new Stage(UiScale.newViewport());
        stage.getViewport().update(size[0], size[1], true);
        return stage;
    }

    private static Message friendlyInvitation(Club mine, LocalDateTime day) {
        Club opponent = null;
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getId() != null && !c.getId().equals(mine.getId()) && c.getPlayers() != null
                    && c.getPlayers().size() >= 11) {
                opponent = c;
                break;
            }
        }
        assertNotNull(opponent, "an opponent club");
        Match match = new Match();
        match.setId(game.getIdAllocator().nextId());
        match.setMatchType(Match.FRIENDLY_MATCH);
        match.setHomeClubId(opponent.getId());
        match.setAwayClubId(mine.getId());
        match.setMatchDateTime(day);
        match.setIsProposed(true);
        opponent.getProposedMatches().add(match);
        Message letter = new Message();
        letter.setId(game.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.MATCH);
        letter.setMessageType(FriendlyArranger.MESSAGE_INVITATION);
        letter.setActionData(match.getId());
        letter.setMessageTime(game.getGameDate());
        game.getAllMessages().add(letter);
        return letter;
    }
}
