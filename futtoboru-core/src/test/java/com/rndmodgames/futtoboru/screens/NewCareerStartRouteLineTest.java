package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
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
 * ARG67-08b (D85), headless: the New career start step's summary names an interior club's road to the Nacional
 * ("Plays its regional league; the Nacional is reached by ..." at San Martin of Mendoza in 1967), inside the stage at
 * 1280x720 and 960x540.
 */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class NewCareerStartRouteLineTest extends BaseTest {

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
    void theStartStepNamesAnInteriorClubsRoad() {
        application.prepareNewGame();
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            screen.buildStepNow(NewCareerScreen.SEASON, false);
            screen.stage().getRoot().findActor("season:1967").fire(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent());
            screen.finishLoading(); // the rebuild runs behind an overlay
            assertEquals("argentina", screen.choices().startingCountry().getDataId(), "starts in Argentina");
            screen.choices().profession(DatabaseLoader.getInstance().getProfessionByDataId(Profession.MANAGER));
            screen.choices().club(DatabaseLoader.getInstance().getClubByDataId("club-atletico-san-martin-mendoza"));
            for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
                screen.buildStepNow(NewCareerScreen.START, false);
                layout(screen.stage(), size[0], size[1]);
                Label line = screen.stage().getRoot().findActor("start-route-line");
                assertNotNull(line, size[0] + ": the route line, club " + screen.choices().club());
                String text = line.getText().toString();
                assertTrue(text.startsWith("Plays its ") && text.contains("Nacional"), text);
                Vector2 low = line.localToStageCoordinates(new Vector2(0, 0));
                Vector2 high = line.localToStageCoordinates(new Vector2(line.getWidth(), line.getHeight()));
                assertTrue(low.x >= -EPS && high.x <= size[0] + EPS, size[0] + ": route line across " + low.x + ".."
                        + high.x);
                if (size[1] >= 720) { // a small window scrolls the whole page (UiScale overflow scroll)
                    assertTrue(low.y >= -EPS && high.y <= size[1] + EPS, size[0] + ": route line down " + low.y + ".."
                            + high.y);
                }
                assertTrue(line.getPrefHeight() <= line.getHeight() + EPS, size[0] + ": the line is not clipped");
            }
        } finally {
            screen.dispose();
        }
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
