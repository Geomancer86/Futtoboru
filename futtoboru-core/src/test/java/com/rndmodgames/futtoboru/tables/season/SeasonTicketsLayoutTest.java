package com.rndmodgames.futtoboru.tables.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.tables.finances.FinancesScreenTable;

/**
 * GATE-02, headless (a no-op GL and batch) at 1280x720 and 2560x1440: the annual meeting shows next season's season
 * tickets (price, why, how many would buy, the money) with a step down and up before the player answers, the line
 * redrawn in place; the Finances screen says how many holders pass the League gate free. Nothing runs off the side.
 */
class SeasonTicketsLayoutTest extends BaseTest {

    private static final float[][] SIZES = { { 1280, 720, 1 }, { 2560, 1440, 2 } };
    private static boolean loadedVisUi;

    @BeforeAll
    static void noOpGl() {
        GL20 gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void dropGl() {
        if (loadedVisUi) {
            VisUI.dispose(false);
        }
        Gdx.gl = null;
        Gdx.gl20 = null;
    }

    private static Object defaultOf(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == float.class) {
            return 0f;
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == double.class) {
            return 0d;
        }
        if (type == String.class) {
            return "";
        }
        return null;
    }

    private static Stage stage(float[] size) {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        ScreenViewport viewport = (ScreenViewport) stage.getViewport();
        viewport.setUnitsPerPixel(1f / size[2]);
        viewport.update((int) size[0], (int) size[1], true);
        return stage;
    }

    private static void settle(Actor actor) {
        for (int i = 0; i < 4; i++) {
            validate(actor);
        }
    }

    private static void validate(Actor actor) {
        if (actor instanceof Layout) {
            ((Layout) actor).validate();
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                validate(child);
            }
        }
    }

    private static void assertInside(Stage stage, Actor actor, String where) {
        Vector2 right = actor.localToStageCoordinates(new Vector2(actor.getWidth(), 0));
        assertTrue(right.x <= stage.getWidth() + 0.5f, where + ": " + right.x + " > " + stage.getWidth());
    }

    private static Table hold(Stage stage, Table screen) {
        Table root = new Table();
        root.setFillParent(true);
        root.add(screen).grow().top();
        stage.addActor(root);
        settle(stage.getRoot());
        return screen;
    }

    private EngineTestWorld world() {
        application.setSeed(1889L);
        EngineTestWorld world = new EngineTestWorld(application, 4);
        Club mine = world.club(0);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        world.game.setGameDate(LocalDateTime.of(1889, 4, 27, 12, 0));
        ClubCommittee committee = new ClubCommittee();
        committee.setConfidence(55);
        committee.setSeasonYear(1888);
        mine.setCommittee(committee);
        mine.setClubBalance(new BigDecimal("40"));
        return world;
    }

    @Test
    void theMeetingShowsSeasonTicketsAndThePlayerStepsThePriceAtTwoSizes() {
        for (float[] size : SIZES) {
            String where = (int) size[0] + "x" + (int) size[1];
            EngineTestWorld world = world();
            Club mine = world.club(0);
            AnnualMeetingRecord r = new AnnualMeetingRecord();
            r.setClubId(mine.getId());
            r.setSeasonYear(1888);
            r.setPlace(6);
            r.setLeagueSize(12);
            r.setVote(AnnualMeetingRecord.VOTE_NONE);
            com.rndmodgames.futtoboru.engine.finances.SeasonTickets.propose(world.game, mine, r,
                    world.game.getGameDate().toLocalDate());
            world.game.getAnnualMeetings().add(r);
            Stage stage = stage(size);
            try {
                AnnualMeetingScreenTable screen = new AnnualMeetingScreenTable(application);
                screen.setCurrentClub(mine);
                screen.updateDynamicComponents();
                hold(stage, screen);
                Label line = screen.findActor(AnnualMeetingScreenTable.TICKETS_NAME);
                assertNotNull(line, where);
                String before = line.getText().toString();
                assertTrue(before.contains("1889-90") || before.contains("1889"), where + ": " + before);
                assertFalse(before.contains("{") || before.contains("ticket_why") || before.contains("agm_"),
                        where + ": " + before);
                assertInside(stage, line, where);
                // DEPTH-TICKETS: the committee's view, the three bands and the two perks
                Label view = screen.findActor(AnnualMeetingScreenTable.TICKETS_COMMITTEE_NAME);
                assertNotNull(view, where + ": the committee's view");
                assertFalse(view.getText().toString().contains("{"), where);
                assertInside(stage, view, where);
                TextButton dear = screen.findActor(AnnualMeetingScreenTable.BAND_NAME + "dear");
                assertNotNull(dear, where + ": the dear band");
                assertInside(stage, dear, where);
                int fair = r.getSeasonTicketPence();
                dear.setChecked(true);
                assertNotEquals(before, line.getText().toString(), where + ": redrawn in place");
                assertTrue(r.getSeasonTicketPence() > fair, where);
                assertEquals(com.rndmodgames.futtoboru.engine.finances.SeasonTickets.BAND_DEAR, r.getSeasonTicketBand());
                TextButton stand = screen.findActor(AnnualMeetingScreenTable.PERK_STAND_NAME);
                TextButton charity = screen.findActor(AnnualMeetingScreenTable.PERK_CHARITY_NAME);
                assertNotNull(stand, where);
                assertNotNull(charity, where);
                assertInside(stage, charity, where);
                String beforePerk = line.getText().toString();
                stand.setChecked(!stand.isChecked());
                assertEquals(stand.isChecked(), r.isSeasonTicketStand(), where);
                assertNotEquals(beforePerk, line.getText().toString(), where + ": the perk redraws the line");
                charity.setChecked(true);
                assertTrue(r.isSeasonTicketCharity(), where);
                settle(stage.getRoot());
                assertInside(stage, line, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theFinancesScreenSaysHowManyHoldersPassTheGateFreeAtTwoSizes() {
        for (float[] size : SIZES) {
            String where = (int) size[0] + "x" + (int) size[1];
            EngineTestWorld world = world();
            Club mine = world.club(0);
            world.game.setGameDate(LocalDateTime.of(1889, 10, 5, 12, 0));
            mine.setAdmissionChoice(new com.rndmodgames.futtoboru.data.AdmissionChoice());
            mine.getAdmissionChoice().setTickets(1889, 150, 60);
            Stage stage = stage(size);
            try {
                FinancesScreenTable screen = new FinancesScreenTable(application);
                screen.updateDynamicComponents();
                hold(stage, screen);
                Label line = screen.findActor("finance-tickets");
                assertNotNull(line, where);
                String text = line.getText().toString();
                assertTrue(text.contains("150") && !text.contains("{"), where + ": " + text);
                assertInside(stage, line, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void anAcceptedCharityInvitationShowsTheExpectedGateAndTheCharitysShareAtTwoSizes() {
        for (float[] size : SIZES) {
            String where = (int) size[0] + "x" + (int) size[1];
            EngineTestWorld world = world();
            Club mine = world.club(0);
            com.rndmodgames.futtoboru.data.CharityRecord rec = new com.rndmodgames.futtoboru.data.CharityRecord();
            rec.setId(world.game.getIdAllocator().nextId());
            rec.setSeason(1889);
            rec.setCharity("the Royal Infirmary");
            rec.setFirstRound(java.time.LocalDate.of(1889, 9, 21));
            rec.getInvited().add(mine.getId());
            world.game.getCharityRecords().add(rec);
            com.rndmodgames.futtoboru.data.Message letter = new com.rndmodgames.futtoboru.data.Message();
            letter.setMessageType(com.rndmodgames.futtoboru.engine.cup.CharityCups.MSG_INVITATION);
            letter.setActionData(rec.getId());
            Stage stage = stage(size);
            try {
                Table actions = com.rndmodgames.futtoboru.tables.inbox.CharityLetterActions.of(world.game, letter, null);
                assertNotNull(actions, where);
                Table holder = new Table();
                holder.add(actions).width(size[0] / size[2] * 0.6f);
                hold(stage, holder);
                Label expected = actions.findActor(com.rndmodgames.futtoboru.tables.inbox.CharityLetterActions.EXPECTED_NAME);
                assertNotNull(expected, where + ": the expected gate before answering");
                String text = expected.getText().toString();
                assertTrue(text.contains("Royal Infirmary") && !text.contains("{"), where + ": " + text);
                assertInside(stage, expected, where);
                rec.getAccepted().add(mine.getId());
                Table after = com.rndmodgames.futtoboru.tables.inbox.CharityLetterActions.of(world.game, letter, null);
                assertNotNull(after.findActor(com.rndmodgames.futtoboru.tables.inbox.CharityLetterActions.EXPECTED_NAME),
                        where + ": and after accepting");
            } finally {
                stage.dispose();
            }
        }
    }

    private static TextButton findButton(Actor actor, String text) {
        if (actor instanceof TextButton && text.equals(((TextButton) actor).getText().toString())) {
            return (TextButton) actor;
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                TextButton b = findButton(child, text);
                if (b != null) {
                    return b;
                }
            }
        }
        return null;
    }
}
