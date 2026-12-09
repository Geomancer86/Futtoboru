package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;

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
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * ARG67-09 (D85), headless: the New career start step's summary names an interior club's road to the Nacional
 * ("Plays its regional league; the Nacional is reached by ..." at San Martin of Mendoza in 1967), inside the stage at
 * 1280x720 and 960x540.
 */
class NewCareerStartGroupsTest extends BaseTest {

    private static final float EPS = 0.5f;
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
        return new Stage(new ScreenViewport(), batch);
    }

    @Test
    void theStartStepGroupsClubsByLeagueAndTheDetailRowNamesTheRoad() {
        application.prepareNewGame();
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            screen.buildStepNow(NewCareerScreen.SEASON, false);
            screen.stage().getRoot().findActor("season:1967").fire(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent());
            screen.finishLoading();
            screen.choices().profession(DatabaseLoader.getInstance().getProfessionByDataId(Profession.MANAGER));
            screen.choices().club(DatabaseLoader.getInstance().getClubByDataId("club-atletico-san-martin-mendoza"));
            for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                screen.buildStepNow(NewCareerScreen.START, false);
                layout(screen.stage(), size[0], size[1]);
                for (String league : new String[] { "argentine-primera-division", "argentine-primera-b",
                        "argentine-primera-c", "argentine-primera-d", "liga-cordobesa-primera", "other" }) {
                    Label head = screen.stage().getRoot().findActor("start-group:" + league);
                    assertNotNull(head, size[0] + ": group " + league);
                    inside(head, size[0], size[1]);
                    assertTrue(head.getPrefHeight() <= head.getHeight() + EPS, league + " header clipped");
                }
                Label route = screen.stage().getRoot().findActor("start-group-route:liga-cordobesa-primera");
                assertNotNull(route, size[0] + ": the Cordoba route line");
                assertTrue(route.getText().toString().startsWith("Plays its Liga Cordobesa") && route.getText().toString().contains("Nacional"),
                        route.getText().toString());
                inside(route, size[0], size[1]);
                Label why = screen.stage().getRoot().findActor("start-group-route:other");
                assertNotNull(why, "the why line of the other interior clubs");
                inside(why, size[0], size[1]);
                assertNotNull(screen.stage().getRoot().findActor("club:club-atletico-san-martin-mendoza"), "a card is kept");
            }
            // the league detail row of the regional level names the road
            screen.buildStepNow(NewCareerScreen.WORLD, false);
            layout(screen.stage(), 1280, 720);
            Label road = screen.stage().getRoot().findActor("detail-road-0");
            assertNotNull(road, "a road line under the league detail rows");
            assertTrue(road.getText().toString().contains("Nacional"), road.getText().toString());
            inside(road, 1280, 720);
            layout(screen.stage(), 2560, 1440);
            inside(screen.stage().getRoot().findActor("detail-road-0"), 2560, 1440);
        } finally {
            screen.dispose();
        }
    }

    private static void inside(Actor a, int w, int h) {
        Vector2 low = a.localToStageCoordinates(new Vector2(0, 0));
        Vector2 high = a.localToStageCoordinates(new Vector2(a.getWidth(), a.getHeight()));
        assertTrue(low.x >= -EPS && high.x <= w + EPS, a.getName() + " across " + low.x + ".." + high.x);
    }

    private static void layout(Stage stage, int w, int h) {
        stage.getViewport().update(w, h, true);
        for (int i = 0; i < 6; i++) {
            validate(stage.getRoot());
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
}
