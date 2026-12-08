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
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * SCOT-PLAY-1, headless (no window, no GL), at 1280x720 and 2560x1440: the New career season step shows the 1890-91
 * Scottish card (its own description, no carry-on buttons); a click builds the 1890-91 world; the start step then
 * starts in Scotland only (a why line, no country bar) and offers the Scottish clubs (Dumbarton, Queen's Park).
 */
@Tag("slow")
class ScottishStartLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final int[][] SIZES = { { 1280, 720 }, { 2560, 1440 } };
    private static final String SEASON = "1890-91";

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
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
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
    void theScottishCardFitsAndStartsInScotland() {
        application.prepareNewGame();
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            for (int[] size : SIZES) {
                String where = size[0] + "x" + size[1];
                screen.buildStepNow(NewCareerScreen.SEASON, false);
                fits(screen.stage(), size, where);
                Group row = screen.stage().getRoot().findActor("season:" + SEASON);
                assertNotNull(row, where + ": the 1890-91 row");
                row.fire(new ChangeListener.ChangeEvent());
                screen.finishLoading(); // FIX-LOADING: the rebuild runs behind an overlay
                screen.buildStepNow(NewCareerScreen.SEASON, false);
                fits(screen.stage(), size, where);
                Group card = screen.stage().getRoot().findActor("season-details"); // FIX-SEASON-YEARS
                Label about = card.findActor("season-description");
                assertNotNull(about, where + ": its description");
                assertTrue(about.getText().toString().contains("Scot"), where + ": " + about.getText());
                assertNull(card.findActor("carry-on"), where + ": no carry-on from an English season");

                assertEquals(SEASON, screen.choices().season().getDataId(), where);
                assertEquals("scotland", screen.choices().startingCountry().getDataId(), where + ": starts in Scotland");

                screen.buildStepNow(NewCareerScreen.START, false);
                fits(screen.stage(), size, where + " start step");
                assertNotNull(screen.stage().getRoot().findActor("start-country-why"), where + ": the why line");
                assertNull(screen.stage().getRoot().findActor("starting-country-box"), where + ": no other country");
                assertNotNull(screen.stage().getRoot().findActor("club:dumbarton"), where + ": a League founder");
                assertNotNull(screen.stage().getRoot().findActor("club:queens-park"), where + ": a club outside it");
            }
        } finally {
            screen.dispose();
        }
    }

    /** lays the stage out at this size: nothing scrolls sideways and every card lies inside the step column */
    private static void fits(Stage stage, int[] size, String where) {
        stage.getViewport().update(size[0], size[1], true);
        for (int i = 0; i < 6; i++) {
            validate(stage.getRoot());
        }
        ScrollPane overflow = null;
        for (Actor child : stage.getRoot().getChildren()) {
            if (child instanceof ScrollPane) {
                overflow = (ScrollPane) child;
            }
        }
        assertNotNull(overflow, where);
        assertEquals(0f, overflow.getMaxX(), EPS, where + ": the screen scrolls sideways");
        Actor scroll = stage.getRoot().findActor("step-scroll");
        Group grid = stage.getRoot().findActor("card-grid");
        assertNotNull(scroll, where);
        assertNotNull(grid, where);
        float columnLeft = left(scroll);
        float columnRight = columnLeft + scroll.getWidth();
        for (Actor card : grid.getChildren()) {
            float cardLeft = left(card);
            assertTrue(card.getWidth() > 0f, where + ": card without width");
            assertTrue(cardLeft >= columnLeft - EPS && cardLeft + card.getWidth() <= columnRight + EPS,
                    where + ": card outside the step column");
        }
    }

    private static float left(Actor actor) {
        return actor.localToStageCoordinates(new Vector2(0, 0)).x;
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
