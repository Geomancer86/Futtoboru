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
import com.rndmodgames.futtoboru.system.newgame.Difficulty;
import com.rndmodgames.futtoboru.system.newgame.DifficultyMods;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.ui.shell.ShellChoice;

/**
 * DIFF-03 (D46), headless: the Custom rows panel at New Career: every row with its name, description and a choice of
 * its Easy / Normal / Hard value, the summary line follows the picks, and it all fits at 1280x720 and 2560x1440.
 */
@Tag("slow")
class DifficultyCustomPanelTest extends BaseTest {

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
    void theCustomPanelListsEveryRowAndFitsBothSizes() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            screen.buildStepNow(NewCareerScreen.WORLD, false);
            screen.pickDifficulty(Difficulty.CUSTOM.ordinal());
            for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                layout(screen.stage(), size[0], size[1]);
                Group table = screen.stage().getRoot().findActor("difficulty-table");
                assertNotNull(table, "the rows panel");
                for (DifficultyMods.Row row : DifficultyMods.rows()) {
                    ShellChoice pick = screen.stage().getRoot().findActor("difficulty-row-" + row.id());
                    assertNotNull(pick, "a choice for " + row.id());
                    float right = pick.localToStageCoordinates(new Vector2(pick.getWidth(), 0)).x;
                    assertTrue(right <= size[0] + EPS, size[0] + ": " + row.id() + " choice ends at " + right);
                }
                // every label of the panel is a WrapLabel and stays inside the stage
                checkLabels(table, size[0]);
                Label sum = screen.stage().getRoot().findActor("difficulty-summary");
                assertNotNull(sum, "the summary line");
                assertEquals("Custom: the same as Normal.", sum.getText().toString());
            }

            // picking the Easy value of four rows says so in the summary and in the choices
            for (String id : new String[] { "learn.rate", "learn.delegated", "desk.slips", "committee.target" }) {
                screen.pickCustomRow(id, 0);
            }
            Label sum = screen.stage().getRoot().findActor("difficulty-summary");
            assertEquals("Custom: easier than Normal in 4 ways.", sum.getText().toString());
            assertEquals(1.5, screen.choices().customMods().get("learn.rate"));
            ShellChoice rate = screen.stage().getRoot().findActor("difficulty-row-learn.rate");
            assertEquals(0, rate.selected());
            layout(screen.stage(), 1280, 720);
            checkLabels((Group) screen.stage().getRoot().findActor("difficulty-table"), 1280);

            // leaving Custom shows the plain table again (name, value, label per row)
            screen.pickDifficulty(Difficulty.HARD.ordinal());
            Group table = screen.stage().getRoot().findActor("difficulty-table");
            assertEquals(DifficultyMods.rows().size() * 3, table.getChildren().size);
        } finally {
            screen.dispose();
        }
    }

    private static void checkLabels(Actor actor, int width) {
        if (actor instanceof Label label && actor.isVisible() && label.getText().length > 0
                && actor.getParent() != null) {
            assertTrue(label instanceof WrapLabel, "a WrapLabel: " + label.getText());
            float right = actor.localToStageCoordinates(new Vector2(actor.getWidth(), 0)).x;
            assertTrue(right <= width + EPS, width + ": " + label.getText() + " ends at " + right);
        }
        if (actor instanceof Group group && !(actor instanceof ShellChoice)) {
            for (Actor child : group.getChildren()) {
                checkLabels(child, width);
            }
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
