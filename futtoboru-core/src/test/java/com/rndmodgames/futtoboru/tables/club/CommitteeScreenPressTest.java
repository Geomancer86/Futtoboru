package com.rndmodgames.futtoboru.tables.club;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMotion;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.messages.PressRelations;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * PRESS-01, headless (a no-op GL and batch): the Committee screen has a press card with the five statements, a statement
 * moves the paper's relation, and once a week is the limit; the three new motions are on the card of motions.
 */
class CommitteeScreenPressTest extends BaseTest {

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
        committee.setConfidence(60);
        committee.setSeasonYear(1889);
        committee.setTargetPosition(6);
        mine.setCommittee(committee);
        world.game.setGameDate(LocalDateTime.of(1889, 9, 14, 12, 0));
    }

    private CommitteeScreenTable screen(Stage stage) {
        CommitteeScreenTable screen = new CommitteeScreenTable(application);
        screen.setFillParent(true);
        screen.updateDynamicComponents();
        stage.addActor(screen);
        stage.getViewport().update(1280, 720, true);
        screen.validate();
        return screen;
    }

    private Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        return new Stage(new ScreenViewport(), batch);
    }

    private static void collect(Actor actor, StringBuilder sb, VisTextButton[] found, String label) {
        if (actor instanceof Label) {
            sb.append(((Label) actor).getText()).append('\n');
        }
        if (actor instanceof VisTextButton && label != null && label.equals(((VisTextButton) actor).getText().toString())) {
            found[0] = (VisTextButton) actor;
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                collect(child, sb, found, label);
            }
        }
    }

    private static String text(Actor root) {
        StringBuilder sb = new StringBuilder();
        collect(root, sb, new VisTextButton[1], null);
        return sb.toString();
    }

    private static VisTextButton button(Actor root, String label) {
        VisTextButton[] found = new VisTextButton[1];
        collect(root, new StringBuilder(), found, label);
        return found[0];
    }

    @Test
    void theScreenShowsThePressCardAndTheNewMotions() {
        Stage stage = stage();
        try {
            CommitteeScreenTable screen = screen(stage);
            String text = text(screen);
            assertTrue(text.contains(LanguageModLoader.getValue("press_heading")), text);
            assertTrue(text.contains(LanguageModLoader.getValue("press_relation_3")), "even-handed to begin with: " + text);
            assertTrue(text.contains(LanguageModLoader.getValue("press_stance_plain")), text);
            for (String s : PressRelations.STATEMENTS) {
                assertNotNull(button(screen, LanguageModLoader.getValue(PressRelations.statementKey(s))), s);
                assertTrue(text.contains(LanguageModLoader.getValue(PressRelations.statementWhyKey(s))), s);
            }
            for (String kind : new String[] { CommitteeMotion.ADMISSION, CommitteeMotion.TRAINER_WAGE,
                    CommitteeMotion.FAMOUS_FRIENDLY }) {
                assertTrue(text.contains(LanguageModLoader.getValue("motion_kind_" + kind)), kind + ": " + text);
            }
            assertFalse(text.contains("press_") || text.contains("motion_kind_") || text.contains("{"), "no raw key: " + text);
        } finally {
            stage.dispose();
        }
    }

    /** ARG-PLAY-5: a club in Buenos Aires picks among the papers dated to the career year, The Standard first.
     * The test career is 1889: The Standard (1861), La Prensa (1869), La Nacion (1870) and the Herald (1876) all
     * existed (ARGD-06 sourced records, from/until); Clarin, Cronica, La Razon, El Grafico (1905+) did not. */
    @Test
    void anArgentineClubsPressCardListsTheBuenosAiresPapers() {
        com.rndmodgames.futtoboru.data.Country argentina = new com.rndmodgames.futtoboru.data.Country();
        argentina.setDataId("argentina");
        argentina.setCommonName("Argentina");
        mine.setCountry(argentina);
        Stage stage = stage();
        try {
            CommitteeScreenTable screen = screen(stage);
            java.util.List<String> papers = new java.util.ArrayList<>();
            String[] selected = new String[1];
            boxes(screen, papers, selected);
            assertEquals(java.util.List.of("The Standard", "La Nación", "La Prensa", "The Buenos Aires Herald"), papers);
            assertEquals("The Standard", selected[0]);
        } finally {
            stage.dispose();
        }
    }

    private static void boxes(Actor actor, java.util.List<String> items, String[] selected) {
        if (actor instanceof com.kotcrab.vis.ui.widget.VisSelectBox<?> box) {
            java.util.List<String> names = new java.util.ArrayList<>();
            for (Object o : box.getItems()) {
                names.add(String.valueOf(o));
            }
            if (names.contains("The Standard")) {
                items.addAll(names);
                selected[0] = String.valueOf(box.getSelected());
            }
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                boxes(child, items, selected);
            }
        }
    }

    @Test
    void aStatementMovesThePaperAndThenTheWeekIsUsed() {
        Stage stage = stage();
        try {
            CommitteeScreenTable screen = screen(stage);
            VisTextButton blame = button(screen, LanguageModLoader.getValue(PressRelations.statementKey(
                    PressRelations.BLAME_REFEREE)));
            assertNotNull(blame);
            assertFalse(blame.isDisabled());
            blame.fire(new ChangeListener.ChangeEvent());
            screen.validate();

            String paper = com.rndmodgames.futtoboru.engine.messages.WeeklyPaper.paperOf(world.game,
                    com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getPress()).id();
            assertTrue(PressRelations.relation(mine, paper) < 0, "the paper is put out");
            assertEquals(PressRelations.BLAME_REFEREE, mine.getCommittee().getPress().getLastStatement());
            String text = text(screen);
            assertTrue(text.contains(LanguageModLoader.getValue("press_this_week")), text);
            assertTrue(button(screen, LanguageModLoader.getValue(PressRelations.statementKey(PressRelations.PRAISE_MEN)))
                    .isDisabled());
        } finally {
            stage.dispose();
        }
    }
}
