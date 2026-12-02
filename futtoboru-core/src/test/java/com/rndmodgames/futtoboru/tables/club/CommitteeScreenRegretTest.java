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
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RET-02g, headless (a no-op GL and batch): the Committee screen names a retained-list decision the committee disliked
 * (once, on its own line, in words), for about a year; without one it shows no such line.
 */
class CommitteeScreenRegretTest extends BaseTest {

    private static boolean loadedVisUi;

    private EngineTestWorld world;
    private Club mine;
    private ClubCommittee committee;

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
        committee = new ClubCommittee();
        committee.setConfidence(48);
        committee.setSeasonYear(1889);
        committee.setTargetPosition(6);
        mine.setCommittee(committee);
        world.game.setGameDate(LocalDateTime.of(1889, 9, 14, 12, 0));
    }

    private String screenText() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        try {
            CommitteeScreenTable screen = new CommitteeScreenTable(application);
            screen.setFillParent(true);
            screen.updateDynamicComponents();
            stage.addActor(screen);
            stage.getViewport().update(1280, 720, true);
            screen.validate();
            StringBuilder sb = new StringBuilder();
            collect(screen, sb);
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

    private static String prefix() {
        String v = LanguageModLoader.getValue("committee_why_retained");
        return v.substring(0, v.indexOf("{0}"));
    }

    @Test
    void theScreenNamesTheRetainedListDecisionItDisliked() {
        CommitteeMover regret = new CommitteeMover(LocalDateTime.of(1889, 5, 1, 0, 0),
                CommitteeMover.RETAINED_LET_GO_DID_WELL, 2, "John Holmes", "Bolton Wanderers");
        committee.addRetainedRegret(regret);
        committee.addMovers(java.util.List.of(regret));
        String text = screenText();
        assertTrue(text.contains(prefix()), text);
        assertTrue(text.contains("John Holmes") && text.contains("Bolton Wanderers"), text);
        assertEquals(1, text.split("John Holmes", -1).length - 1, "named once, on its own line: " + text);
        assertFalse(text.contains("{") || text.contains("committee_mover_"), "no raw key: " + text);
    }

    @Test
    void aYearOnItIsForgottenAndWithoutOneThereIsNoLine() {
        assertFalse(screenText().contains(prefix()), "no regret, no line");
        committee.addRetainedRegret(new CommitteeMover(LocalDateTime.of(1888, 5, 1, 0, 0),
                CommitteeMover.RETAINED_KEPT_DECLINED, 2, "John Ross", null));
        assertFalse(screenText().contains("John Ross"), "older than a year");
    }
}
