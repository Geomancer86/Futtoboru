package com.rndmodgames.futtoboru.screens;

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
 * MGR-10 (D73), headless: the New career start step's summary names the post the chosen club's rung gives on the start
 * day and its powers ("Secretary-manager: Decides: tactics, signings. ..." at Wolves in 1888), inside the stage at
 * 1280x720 and 960x540.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class NewCareerStartPostLineTest extends BaseTest {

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
    void theStartStepNamesThePostAndItsPowers() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            screen.choices().profession(DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY));
            screen.choices().club(DatabaseLoader.getInstance().getClubByDataId("wolverhampton-wanderers"));
            for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
                screen.buildStepNow(NewCareerScreen.START, false);
                layout(screen.stage(), size[0], size[1]);
                Label line = screen.stage().getRoot().findActor("start-post-line");
                assertNotNull(line, size[0] + ": the post line");
                String text = line.getText().toString();
                assertTrue(text.startsWith("Secretary-manager") && text.contains("Decides"), text);
                Vector2 low = line.localToStageCoordinates(new Vector2(0, 0));
                Vector2 high = line.localToStageCoordinates(new Vector2(line.getWidth(), line.getHeight()));
                assertTrue(low.x >= -EPS && high.x <= size[0] + EPS, size[0] + ": post line across " + low.x + ".."
                        + high.x);
                assertTrue(low.y >= -EPS && high.y <= size[1] + EPS, size[0] + ": post line down " + low.y + ".."
                        + high.y);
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
