package com.rndmodgames.futtoboru.tables.season;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.season.AnnualMeeting;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-1890 (UXP-28's motion card): the 1888-89 annual meeting (one division, the bottom four retire and seek
 * re-election, no second ballot) never names a Second Division, which the League formed only in 1892; the motion reads
 * in the era's words: a retiring member's re-election, an applicant's election.
 */
class AnnualMeeting1888MotionTest extends BaseTest {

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
            stage.getViewport().update(1920, 1080, true);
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

    /** The meeting of May 1889 as the engine holds it: the four retiring members and one applicant, one ballot. */
    private String meeting(int seat) {
        application.setSeed(1889L);
        EngineTestWorld world = new EngineTestWorld(application, 6);
        Club mine = world.club(seat);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        ClubCommittee committee = new ClubCommittee();
        committee.setConfidence(55);
        committee.setSeasonYear(1888);
        committee.setTargetPosition(6);
        mine.setCommittee(committee);

        ReElection vote = new ReElection();
        List<Long> retiring = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            retiring.add(world.club(i).getId());
        }
        vote.setRetiringIds(retiring);
        vote.setApplicantIds(new ArrayList<>(List.of(world.club(4).getId())));
        vote.setVotes(new ArrayList<>(List.of(10, 9, 8, 2, 7)));
        // clubs 0..2 re-elected, club 3 out, the applicant (club 4) elected
        vote.setElectedIds(new ArrayList<>(List.of(world.club(0).getId(), world.club(1).getId(),
                world.club(2).getId(), world.club(4).getId())));
        vote.setHeld(true);
        assertFalse(vote.hasSecondBallot(), "1888-89: one division, one ballot");

        LocalDateTime held = LocalDateTime.of(1889, 5, 6, 12, 0);
        AnnualMeetingRecord r = AnnualMeeting.build(mine, committee, vote, 10, 12, 1888,
                LocalDateTime.of(1888, 5, 1, 0, 0), held);
        assertNull(r.getSecondBallot(), "no second ballot in 1888-89");
        r.setLeagueName("Football League");
        world.game.getAnnualMeetings().add(r);

        AnnualMeetingScreenTable screen = new AnnualMeetingScreenTable(application);
        screen.setCurrentClub(mine);
        screen.updateDynamicComponents();
        return textOf(screen);
    }

    private static void noSecondDivision(String text, String where) {
        assertFalse(text.contains("Second Division"), where + ": names a Second Division before 1892:\n" + text);
        assertFalse(text.contains("fix1890_") || text.contains("uxp28_"), where + ": a raw key:\n" + text);
    }

    @Test
    void aReElectedMemberReadsReElectionAndNoSecondDivision() {
        String text = meeting(0);
        noSecondDivision(text, "re-elected");
        assertTrue(text.contains(LanguageModLoader.getValue("fix1890_agm_motion_reelection")), text);
    }

    @Test
    void aClubVotedOutSeesNoSecondDivision() {
        noSecondDivision(meeting(3), "voted out");
    }

    @Test
    void anElectedApplicantReadsElectionAndNoSecondDivision() {
        String text = meeting(4);
        noSecondDivision(text, "elected");
        assertTrue(text.contains(LanguageModLoader.getValue("fix1890_agm_motion_election")), text);
    }

    @Test
    void aClubThatDidNotStandSeesNoSecondDivision() {
        noSecondDivision(meeting(5), "not a candidate");
    }
}
