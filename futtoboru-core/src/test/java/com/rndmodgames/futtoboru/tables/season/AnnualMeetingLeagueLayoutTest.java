package com.rndmodgames.futtoboru.tables.season;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;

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
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.season.AnnualMeeting;
import com.rndmodgames.futtoboru.engine.season.AnnualMeetingPage;
import java.util.List;

/**
 * ALL-01c, headless (a no-op GL and batch) at 1280x720: the annual meeting screen names the league whose meeting it was
 * (the Alliance's), its vote line names that league, and a record from an older save (no league) still reads as before.
 */
class AnnualMeetingLeagueLayoutTest extends BaseTest {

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

    private static String textOf(Table root) {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        try {
            root.setFillParent(true);
            stage.addActor(root);
            stage.getViewport().update(1280, 720, true);
            root.validate();
            StringBuilder sb = new StringBuilder();
            collect(root, sb);
            return sb.toString();
        } finally {
            stage.dispose();
        }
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

    private String screenText(String leagueName) {
        return screenText(leagueName, null);
    }

    private String screenText(String leagueName, String motion) {
        application.setSeed(1889L);
        EngineTestWorld world = new EngineTestWorld(application, 4);
        Club mine = world.club(0);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        ClubCommittee committee = new ClubCommittee();
        committee.setConfidence(55);
        committee.setSeasonYear(1889);
        committee.setTargetPosition(6);
        mine.setCommittee(committee);
        AnnualMeetingRecord r = new AnnualMeetingRecord();
        r.setClubId(mine.getId());
        r.setSeasonYear(1889);
        r.setPlace(11);
        r.setLeagueSize(12);
        r.setVote(AnnualMeetingRecord.VOTE_REELECTED);
        r.setVotesFor(6);
        r.setLeagueName(leagueName);
        if (motion != null) {
            r.setCompanyMotion(motion, 56);
        }
        world.game.getAnnualMeetings().add(r);

        AnnualMeetingScreenTable screen = new AnnualMeetingScreenTable(application);
        screen.setCurrentClub(mine);
        screen.updateDynamicComponents();
        return textOf(screen);
    }

    /** ROLL-FLOW: a settled meeting's answers are greyed and each says why on hover (PT1-10: no silent grey button) */
    @Test
    void aSettledMeetingsAnswersSayWhyTheyAreGrey() {
        application.setSeed(1889L);
        EngineTestWorld world = new EngineTestWorld(application, 4);
        Club mine = world.club(0);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        AnnualMeetingRecord r = new AnnualMeetingRecord();
        r.setClubId(mine.getId());
        r.setSeasonYear(1888);
        r.setPlace(10);
        r.setLeagueSize(12);
        r.setVote(AnnualMeetingRecord.VOTE_REELECTED);
        r.getQuestions().add(new AnnualMeetingRecord.Question(AnnualMeeting.GATES, "Mr Smith", "member",
                new java.math.BigDecimal("1000")));
        r.getAnswers().add(1);
        r.setDecided(true);
        world.game.getAnnualMeetings().add(r);
        AnnualMeetingScreenTable screen = new AnnualMeetingScreenTable(application);
        screen.setCurrentClub(mine);
        screen.updateDynamicComponents();
        textOf(screen); // laid out on a stage
        List<com.kotcrab.vis.ui.widget.VisTextButton> answers = new java.util.ArrayList<>();
        buttons(screen, answers);
        answers.removeIf(b -> !b.getText().toString().equals(
                com.rndmodgames.localization.LanguageModLoader.getValue(AnnualMeetingPage.answerKey(0))));
        assertFalse(answers.isEmpty(), "the settled answers are shown");
        for (com.kotcrab.vis.ui.widget.VisTextButton b : answers) {
            assertTrue(b.isDisabled(), "a settled answer no longer presses");
            boolean tip = false;
            for (com.badlogic.gdx.scenes.scene2d.EventListener l : b.getListeners()) {
                tip |= l.getClass().getName().contains("Tooltip");
            }
            assertTrue(tip, "a settled answer says why it is grey");
        }
    }

    private static void buttons(Actor actor, List<com.kotcrab.vis.ui.widget.VisTextButton> out) {
        if (actor instanceof com.kotcrab.vis.ui.widget.VisTextButton) {
            out.add((com.kotcrab.vis.ui.widget.VisTextButton) actor);
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                buttons(child, out);
            }
        }
    }

    @Test
    void theAlliancesMeetingNamesTheAlliance() {
        String text = screenText("Football Alliance");
        assertTrue(text.contains("The Football Alliance"), text);
        assertTrue(text.contains("re-elected to the Football Alliance"), text);
        assertFalse(text.contains("{") || text.contains("agm_"), "no raw key or placeholder: " + text);
    }

    @Test
    void anOlderRecordReadsAsBefore() {
        String text = screenText(null);
        assertTrue(text.contains("re-elected to the League"), text);
        assertFalse(text.contains("{") || text.contains("agm_"), text);
    }

    @Test
    void theMinutesCarryTheLimitedCompanyMotionWithItsSupport() { // GRD-03c
        String carried = screenText(null, AnnualMeetingRecord.MOTION_CARRIED);
        assertTrue(carried.contains("limited company was carried (56 in 100 for)"), carried);
        String lost = screenText(null, AnnualMeetingRecord.MOTION_LOST);
        assertTrue(lost.contains("limited company was lost (56 in 100 for)"), lost);
        assertFalse(lost.contains("{") || lost.contains("agm_"), lost);
        assertFalse(screenText(null).contains("limited company"), "no motion, no line");
    }
}
