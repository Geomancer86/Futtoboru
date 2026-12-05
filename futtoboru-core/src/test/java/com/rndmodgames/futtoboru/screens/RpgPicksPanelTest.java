package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.newgame.Difficulty;
import com.rndmodgames.futtoboru.system.newgame.RpgPicks;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.ui.shell.ShellChoice;

/**
 * DIFF-04 (D46), headless: the game-aid picks panel at New Career: Custom only, benefit and cost in words, fits at
 * 1280x720 and 2560x1440 with WrapLabels.
 */
@Tag("slow")
class RpgPicksPanelTest extends BaseTest {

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
    void thePicksPanelIsCustomOnlyShowsBenefitAndCostAndFitsBothSizes() {
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            screen.buildStepNow(NewCareerScreen.WORLD, false);
            for (Difficulty level : new Difficulty[] { Difficulty.NORMAL, Difficulty.EASY, Difficulty.HARD }) {
                screen.pickDifficulty(level.ordinal());
                assertNull(screen.stage().getRoot().findActor("rpg-heading"), level + " offers no picks");
            }
            screen.pickDifficulty(Difficulty.CUSTOM.ordinal());
            for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                layout(screen.stage(), size[0], size[1]);
                assertNotNull(screen.stage().getRoot().findActor("rpg-heading"));
                for (String id : RpgPicks.ALL) {
                    assertNotNull(screen.stage().getRoot().findActor("rpg-pick-" + id), id);
                }
                assertNotNull(screen.stage().getRoot().findActor("rpg-unavailable-poor-hand"), "poor hand is unavailable");
                checkLabels(screen.stage().getRoot().findActor("difficulty-table"), size[0]);
            }
            // one pick; a second is refused until a flaw is taken
            screen.pickRpg(RpgPicks.BORN_LINGUIST, true);
            screen.pickRpg(RpgPicks.THICK_SKIN, true);
            assertEquals(java.util.List.of(RpgPicks.BORN_LINGUIST), screen.choices().rpgPicks());
            screen.pickRpg(RpgPicks.SHORT_TEMPER, true);
            screen.pickRpg(RpgPicks.THICK_SKIN, true);
            assertEquals(3, screen.choices().rpgPicks().size());
            screen.pickRpg(RpgPicks.QUICK_STUDY, true); // a third plain pick: refused
            assertEquals(3, screen.choices().rpgPicks().size());
            layout(screen.stage(), 1280, 720);
            checkLabels(screen.stage().getRoot().findActor("difficulty-table"), 1280);
            // leaving Custom drops the picks
            screen.pickDifficulty(Difficulty.NORMAL.ordinal());
            assertTrue(screen.choices().rpgPicks().isEmpty());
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
