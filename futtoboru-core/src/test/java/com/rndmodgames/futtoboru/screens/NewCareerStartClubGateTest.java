package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import com.rndmodgames.futtoboru.system.newgame.Detail;

/**
 * LD-05 (D73), headless: the New career start step offers the Historical world's clubs with no why line; a level made
 * AI only by hand leaves its clubs out and says why ("Football League: AI only in this world"), inside the stage at
 * 1280x720 and 960x540.
 */
class NewCareerStartClubGateTest extends BaseTest {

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
    void anAiOnlyLevelLeavesItsClubsOutAndSaysWhy() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            screen.choices().profession(DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY));
            screen.buildStepNow(NewCareerScreen.START, false);
            layout(screen.stage(), 1280, 720);
            assertNotNull(screen.stage().getRoot().findActor("club:preston-north-end"), "the Historical world's list");
            assertNull(screen.stage().getRoot().findActor("start-club-ai-only-why"), "no why line by default");

            screen.choices().leagueDetailOverrides().put("football-league", Detail.SQUADS);
            for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
                screen.buildStepNow(NewCareerScreen.START, false);
                layout(screen.stage(), size[0], size[1]);
                assertNull(screen.stage().getRoot().findActor("club:preston-north-end"), "a League club left out");
                Label why = screen.stage().getRoot().findActor("start-club-ai-only-why");
                assertNotNull(why, size[0] + ": the why line");
                String text = why.getText().toString();
                assertTrue(text.contains("Football League") && text.contains("AI only"), text);
                float left = why.localToStageCoordinates(new Vector2(0, 0)).x;
                float right = why.localToStageCoordinates(new Vector2(why.getWidth(), 0)).x;
                assertTrue(left >= -EPS && right <= size[0] + EPS, size[0] + ": why line at " + left + ".." + right);
            }
        } finally {
            screen.choices().leagueDetailOverrides().clear();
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
