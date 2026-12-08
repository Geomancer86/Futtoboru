package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDate;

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
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.newgame.StartSeasonFixture;

/**
 * START-1892, headless (no window, no GL): the New career season step with two start seasons (the shipped data plus
 * the test-only 1892-93 pack) at 1280x720 and 2560x1440. Both cards show with their League line, nothing scrolls
 * sideways, a click on 1892-93 builds its world (the club step then offers Small Heath) and a click on 1888-89 goes
 * back.
 */
@Tag("slow")
class StartSeasonPickerLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final int[][] SIZES = { { 960, 540 }, { 1280, 720 }, { 2560, 1440 } };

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
        DatabaseLoader.resetDatabaseLoaderInstance(); // the next class loads the shipped data again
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
    void bothStartSeasonsFitAndAPickBuildsItsWorld() {
        DatabaseLoader.load(StartSeasonFixture.data(), RandomSource.seeded(1888L));
        application.prepareNewGame();
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            assertEquals("1888-89", screen.choices().season().getDataId(), "1888-89 is picked first");
            for (int[] size : SIZES) {
                String where = size[0] + "x" + size[1];
                screen.buildStepNow(NewCareerScreen.SEASON, false);
                fits(screen.stage(), size, where);
                Group old = card(screen, "1888-89", where).getParent(); // FIX-SEASON-YEARS: the year card holds the row
                Group later = card(screen, StartSeasonFixture.SEASON, where).getParent();
                assertTrue(old.findActor("selected-mark").isVisible(), where);
                assertFalse(later.findActor("selected-mark").isVisible(), where);
                Label line = later.findActor("season-row-line");
                assertNotNull(line, where + ": the 1892-93 League line");
                assertTrue(line.getText().toString().contains("2"), where + ": " + line.getText());
                assertNotNull(old.findActor("season-row-line"), where + ": the 1888-89 League line");

                later.fire(new ChangeListener.ChangeEvent());
                screen.finishLoading(); // FIX-LOADING: the rebuild runs behind an overlay
                assertEquals(StartSeasonFixture.SEASON, screen.choices().season().getDataId(), where);
                assertEquals(LocalDate.of(1892, 4, 1), screen.choices().season().getStartDate().toLocalDate());
                screen.buildStepNow(NewCareerScreen.SEASON, false);
                fits(screen.stage(), size, where + " 1892-93 picked");
                assertTrue(card(screen, StartSeasonFixture.SEASON, where).getParent().findActor("selected-mark").isVisible());

                screen.buildStepNow(NewCareerScreen.START, false);
                fits(screen.stage(), size, where + " club step");
                assertNotNull(screen.stage().getRoot().findActor("club:small-heath"),
                        where + ": an 1892-93 Second Division club can be picked");

                screen.buildStepNow(NewCareerScreen.SEASON, false);
                card(screen, "1888-89", where).fire(new ChangeListener.ChangeEvent());
                screen.finishLoading(); // FIX-LOADING: the rebuild runs behind an overlay
                assertEquals("1888-89", screen.choices().season().getDataId(), where + ": back to 1888-89");
                assertEquals(LocalDate.of(1888, 4, 1), screen.choices().season().getStartDate().toLocalDate());
            }
        } finally {
            screen.dispose();
        }
    }

    private static Group card(NewCareerScreen screen, String seasonId, String where) {
        Group card = screen.stage().getRoot().findActor("season:" + seasonId);
        assertNotNull(card, where + ": the " + seasonId + " card");
        return card;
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
            insideCard(card, where);
            float cardLeft = left(card);
            assertTrue(card.getWidth() > 0f, where + ": card without width");
            assertTrue(cardLeft >= columnLeft - EPS && cardLeft + card.getWidth() <= columnRight + EPS,
                    where + ": card outside the step column");
        }
    }

    /** FIX-UI-OVERFLOW65: the season row lines (League, Starts) lie inside their card */
    private static void insideCard(Actor card, String where) {
        Actor line = card instanceof Group g ? g.findActor("season-row-line") : null;
        if (line != null) {
            float right = left(line) + line.getWidth();
            assertTrue(right <= left(card) + card.getWidth() + EPS, where + ": the League line overflows its card");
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
