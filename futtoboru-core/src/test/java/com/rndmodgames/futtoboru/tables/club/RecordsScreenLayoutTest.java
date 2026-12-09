package com.rndmodgames.futtoboru.tables.club;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.records.Career;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;

/**
 * AN-02, headless (a no-op GL and batch): the record book card (Club Info and Club Detail) fills with real moments
 * after a few matches, and the Committee screen shows the secretary's career.
 */
class RecordsScreenLayoutTest extends BaseTest {

    private static boolean loadedVisUi;

    private EngineTestWorld world;
    private Club mine;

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

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 4);
        mine = world.club(0);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        ClubCommittee committee = new ClubCommittee();
        committee.setConfidence(48);
        committee.setSeasonYear(1888);
        committee.setTargetPosition(6);
        mine.setCommittee(committee);
    }

    private static String textOf(Actor root) {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        try {
            if (root instanceof com.badlogic.gdx.scenes.scene2d.ui.Table) {
                ((com.badlogic.gdx.scenes.scene2d.ui.Table) root).setFillParent(true);
            }
            stage.addActor(root);
            stage.getViewport().update(1280, 720, true);
            ((com.badlogic.gdx.scenes.scene2d.ui.Table) root).validate();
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

    @Test
    void theRecordCardFillsAfterAFewMatches() {
        assertTrue(textOf(ClubRecordsPanel.records(world.game, mine)).contains(
                com.rndmodgames.localization.LanguageModLoader.getValue("records_none")));

        MatchResultRecorder recorder = new MatchResultRecorder(application, world.engine.getMessageManager());
        Club other = world.club(1);
        for (int i = 0; i < 3; i++) {
            Match m = world.leagueMatch(mine, other);
            m.setMatchDateTime(LocalDateTime.of(1888, 9, 8, 15, 0).plusDays(7L * i));
            m.setAttendance(2000 + 500 * i);
            EngineTestWorld.score(m, i + 1, 0);
            recorder.record(m);
        }
        String text = textOf(ClubRecordsPanel.records(world.game, mine));
        assertTrue(text.contains("3-0 against " + other.getName()), text);
        assertTrue(text.contains("3,000") || text.contains("3.000") || text.contains("3000"), text);
        assertTrue(text.contains("3 matches, and still going"), text);
        assertFalse(text.contains("{") || text.contains("records_"), "no raw key or placeholder: " + text);
    }

    @Test
    void theCommitteeScreenShowsTheCareer() {
        Career.seasonServed(world.game, mine);
        Career.cupWon(world.game, mine);
        Career.manSigned(world.game, mine);
        Career.dismissed(world.game, world.club(0));
        CommitteeScreenTable screen = new CommitteeScreenTable(application);
        screen.updateDynamicComponents();
        String text = textOf(screen);
        assertTrue(text.contains(com.rndmodgames.localization.LanguageModLoader.getValue("career_heading")), text);
        assertTrue(text.contains(com.rndmodgames.localization.LanguageModLoader.getValue("career_dismissed")), text);
        assertEquals(1, text.split(mine.getName(), -1).length > 1 ? 1 : 0, "the club that dismissed him is named: " + text);
        assertFalse(text.contains("career_") || text.contains("{"), text);
    }

    /** ENGREV-14: no "Seasons served 0" line before a season is served; the line shows once one has been */
    @Test
    void seasonsServedLineHidesAtZero() {
        String label = com.rndmodgames.localization.LanguageModLoader.getValue("career_seasons");
        assertFalse(textOf(ClubRecordsPanel.career(world.game)).contains(label));
        Career.seasonServed(world.game, mine);
        assertTrue(textOf(ClubRecordsPanel.career(world.game)).contains(label));
    }
}
