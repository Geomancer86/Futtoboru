package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NG-WORLD (DIV-02, DIV-03), headless: the World step of New Career shows the world seed (the drawn one), a typed
 * seed is badged in the summary and a roll clears the badge; the season step shows the research depth word and its
 * "why" line; the seed row stays inside the stage at 1280x720 and 960x540.
 */
@Tag("slow")
class NewCareerWorldStepTest extends BaseTest {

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
    void theWorldStepOffersTheSeedAndTheSeasonItsResearchDepth() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            long drawn = application.getSeed();
            assertEquals(Long.toString(drawn), screen.seedField().getText(), "the seed the session drew");
            assertEquals(Long.valueOf(drawn), screen.choices().seed());
            assertFalse(screen.choices().seedTyped());

            // the season step: "Well researched" with its why line
            screen.buildStepNow(NewCareerScreen.SEASON, false);
            layout(screen.stage(), 1280, 720);
            Label word = screen.stage().getRoot().findActor("research-word");
            assertNotNull(word, "the research depth word");
            assertEquals(LanguageModLoader.getValue("research_depth_4"), word.getText().toString());
            Label why = screen.stage().getRoot().findActor("research-why");
            assertNotNull(why, "the why line");
            assertTrue(why.getText().toString().contains("35"), why.getText().toString());

            for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
                screen.buildStepNow(NewCareerScreen.WORLD, false);
                layout(screen.stage(), size[0], size[1]);
                Actor row = screen.stage().getRoot().findActor("seed-row");
                assertNotNull(row, "the seed row");
                assertNotNull(screen.stage().getRoot().findActor("seed-roll"), "the dice");
                float right = row.localToStageCoordinates(new Vector2(row.getWidth(), 0)).x;
                assertTrue(right <= size[0] + EPS, size[0] + ": the seed row ends at " + right);
                assertNull(screen.stage().getRoot().findActor("seed-badge"), "no badge for the drawn seed");
            }

            // typing a seed: chosen, badged
            screen.seedField().setText("424242");
            screen.seedField().fire(new ChangeEvent());
            assertEquals(Long.valueOf(424242L), screen.choices().seed());
            assertTrue(screen.choices().seedTyped());
            assertNotNull(screen.stage().getRoot().findActor("seed-badge"), "a typed seed is badged");

            // the dice: a fresh seed, not a typed one
            Actor roll = screen.stage().getRoot().findActor("seed-roll");
            roll.fire(new ChangeEvent());
            assertNotEquals(Long.valueOf(424242L), screen.choices().seed());
            assertEquals(screen.seedField().getText(), Long.toString(screen.choices().seed()));
            assertFalse(screen.choices().seedTyped());
            assertNull(screen.stage().getRoot().findActor("seed-badge"));

            // clearing the field keeps the rolled seed, untyped
            Long rolled = screen.choices().seed();
            screen.seedField().setText("");
            screen.seedField().fire(new ChangeEvent());
            assertEquals(rolled, screen.choices().seed());
            assertFalse(screen.choices().seedTyped());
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
