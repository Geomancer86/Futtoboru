package com.rndmodgames.futtoboru.tables.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager;
import com.rndmodgames.futtoboru.tables.inbox.ApplicationLetterActions;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * LG-1892b, headless (a no-op GL and batch) at 1280x720: "Apply to the League?" at a meeting that forms a Second
 * Division offers three answers (First, else Second / First only / Not this year) that fit the width, and First only
 * is recorded through the engine; the annual meeting screen prints the second ballot's line.
 */
class SecondDivisionLayoutTest extends BaseTest {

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

    private static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        stage.getViewport().update(1280, 720, true);
        return stage;
    }

    private static void collect(Actor actor, StringBuilder sb) {
        if (actor instanceof Label) {
            sb.append(((Label) actor).getText()).append('\n');
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                collect(child, sb);
            }
        }
    }

    private EngineTestWorld world(Club[] mine) {
        application.setSeed(1892L);
        EngineTestWorld world = new EngineTestWorld(application, 4);
        mine[0] = world.club(3);
        world.league.getLeagueClubs().remove(mine[0]);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine[0].getId());
        world.game.setOwner(owner);
        return world;
    }

    @Test
    void theThreeAnswersFitAt1280AndFirstOnlyIsRecorded() {
        Club[] mine = new Club[1];
        EngineTestWorld world = world(mine);
        CompetitionEdition edition = new CompetitionEdition();
        edition.setId(world.game.getIdAllocator().nextId());
        edition.setStartDate(LocalDateTime.of(1891, 9, 5, 0, 0));
        world.league.getEditions().add(edition);
        ReElection vote = new ReElection();
        vote.setPlaces(5);
        vote.setSecondPlaces(12);
        vote.setMeeting(world.game.getGameDate().plusDays(7));
        vote.setOwnClubId(mine[0].getId());
        vote.setOwnDefault(ReElection.APPLY);
        Message letter = new Message();
        letter.setId(world.game.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.AUTHORITY);
        letter.setMessageType(ReElectionManager.MSG_APPLY);
        letter.setTitle("Apply to the Football League? (1891-92)");
        letter.setMessageTime(world.game.getGameDate());
        vote.setOwnLetterId(letter.getId());
        edition.setReElection(vote);
        world.game.getAllMessages().add(letter);

        Stage stage = stage();
        try {
            VisTable actions = ApplicationLetterActions.of(world.game, letter, () -> {
            });
            assertNotNull(actions);
            stage.addActor(actions);
            actions.validate();
            Actor both = actions.findActor(ApplicationLetterActions.BUTTON_NAME + ReElection.APPLY);
            Actor firstOnly = actions.findActor(ApplicationLetterActions.BUTTON_NAME + ReElection.FIRST_ONLY);
            assertNotNull(both, "First, else Second");
            assertNotNull(firstOnly, "First only");
            assertNotNull(actions.findActor(ApplicationLetterActions.BUTTON_NAME + ReElection.DECLINE), "Not this year");
            assertTrue(actions.getPrefWidth() > 0 && actions.getPrefWidth() <= 1280, "fits 1280: " + actions.getPrefWidth());
            StringBuilder sb = new StringBuilder();
            collect(actions, sb);
            assertTrue(sb.toString().contains(LanguageModLoader.getValue("reelection_apply_first_else_second")), sb.toString());
            assertTrue(sb.toString().contains("(recommended)"), sb.toString());

            firstOnly.fire(new ChangeListener.ChangeEvent());
            assertEquals(ReElection.FIRST_ONLY, vote.getOwnAnswer());
            assertTrue(vote.getApplicantIds().contains(mine[0].getId()));
            assertTrue(vote.getFirstOnlyIds().contains(mine[0].getId()));
            VisTable done = ApplicationLetterActions.of(world.game, letter, null);
            Label said = done.findActor(ApplicationLetterActions.DONE_NAME);
            assertNotNull(said);
            assertEquals(LanguageModLoader.getValue("reelection_answer_first_only"), said.getText().toString());
            assertNull(done.findActor(ApplicationLetterActions.BUTTON_NAME + ReElection.FIRST_ONLY));
        } finally {
            stage.dispose();
        }
    }

    @Test
    void theMeetingScreenPrintsTheSecondBallot() {
        Club[] mine = new Club[1];
        EngineTestWorld world = world(mine);
        ClubCommittee committee = new ClubCommittee();
        committee.setConfidence(55);
        committee.setSeasonYear(1891);
        mine[0].setCommittee(committee);
        AnnualMeetingRecord r = new AnnualMeetingRecord();
        r.setClubId(mine[0].getId());
        r.setSeasonYear(1891);
        r.setVote(AnnualMeetingRecord.VOTE_OUT);
        r.setVotesFor(4);
        r.setLeagueName("Football League");
        r.setSecondDivisionClubs(12);
        r.setSecondBallot(AnnualMeetingRecord.VOTE_ELECTED);
        r.setSecondVotesFor(9);
        world.game.getAnnualMeetings().add(r);

        AnnualMeetingScreenTable screen = new AnnualMeetingScreenTable(application);
        screen.setCurrentClub(mine[0]);
        screen.updateDynamicComponents();
        Stage stage = stage();
        try {
            screen.setFillParent(true);
            stage.addActor(screen);
            ((Table) screen).validate();
            StringBuilder sb = new StringBuilder();
            collect(screen, sb);
            String text = sb.toString();
            assertTrue(text.contains(LanguageModLoader.format("agm_screen_second_elected", 9)), text);
            assertTrue(text.contains(LanguageModLoader.format("agm_screen_second_division", 12)), text);
            assertFalse(text.contains("{") || text.contains("agm_"), "no raw key or placeholder: " + text);
            Label line = screen.findActor(AnnualMeetingScreenTable.SECOND_BALLOT_NAME);
            assertNotNull(line, "the second ballot's line");
            assertTrue(line.getWidth() <= 1280, "fits 1280: " + line.getWidth());
        } finally {
            stage.dispose();
        }
    }
}
