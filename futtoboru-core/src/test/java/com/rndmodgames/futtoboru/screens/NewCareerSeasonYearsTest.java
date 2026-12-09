package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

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
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;

/**
 * FIX-SEASON-YEARS, headless (no window, no GL): the season step lists one card per calendar year (earliest start
 * first, no year twice), the 1965 card holds two country rows (Argentina, then England/Scotland) that fit at 960x540
 * and 1280x720 with nothing clipped, and the Argentina row starts an Argentine career.
 */
@Tag("slow")
class NewCareerSeasonYearsTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final int[][] SIZES = { { 960, 540 }, { 1280, 720 } };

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
    void cardsRunInTimeOneYearEach() {
        application.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(application);
        List<NewCareerBuilder.SeasonOption> seasons = builder.seasons();
        for (int i = 1; i < seasons.size(); i++) {
            assertFalse(seasons.get(i).startDate().isBefore(seasons.get(i - 1).startDate()),
                    seasons.get(i).season().getDataId() + " does not start before "
                            + seasons.get(i - 1).season().getDataId());
        }
        List<Integer> years = new ArrayList<>();
        for (NewCareerBuilder.SeasonGroup group : builder.seasonGroups()) {
            assertFalse(years.contains(group.year()), "no two cards share " + group.year());
            years.add(group.year());
            for (NewCareerBuilder.SeasonOption o : group.options()) {
                assertEquals(group.year(), o.startDate().getYear());
            }
        }
        assertEquals(years.stream().sorted().toList(), years, "the cards run in time");
        assertEquals(2, builder.seasonGroups().stream().filter(g -> g.year() == 1965).findFirst().get().options().size(),
                "the 1965 card holds Argentina and England/Scotland");
    }

    @Test
    void theTwoRow1965CardFitsAndItsArgentinaRowStartsAnArgentineCareer() {
        application.prepareNewGame();
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            for (int[] size : SIZES) {
                String where = size[0] + "x" + size[1];
                screen.buildStepNow(NewCareerScreen.SEASON, false);
                fits(screen.stage(), size, where);
                Group card = screen.stage().getRoot().findActor("year:1965");
                assertNotNull(card, where + ": the 1965 card");
                Group ar = card.findActor("season:1965");
                Group en = card.findActor("season:1965-66");
                assertNotNull(ar, where + ": the Argentina row");
                assertNotNull(en, where + ": the England/Scotland row");
                assertTrue(ar.localToStageCoordinates(new Vector2(0, 0)).y > en.localToStageCoordinates(new Vector2(0, 0)).y,
                        where + ": the earlier start is the first row");
                assertInside(card, ar, where);
                assertInside(card, en, where);
                for (Group row : new Group[] { ar, en }) {
                    for (String name : new String[] { "season-country", "season-name", "season-row-line" }) {
                        Label label = row.findActor(name);
                        assertNotNull(label, where + ": " + name);
                        assertTrue(label.getPrefHeight() <= label.getHeight() + EPS, where + ": " + name + " clipped");
                        assertInside(row, label, where + ": " + name);
                    }
                }
            }
            Group row = screen.stage().getRoot().findActor("season:1965");
            row.fire(new ChangeListener.ChangeEvent());
            screen.finishLoading(); // FIX-LOADING: the rebuild runs behind an overlay
            assertEquals("1965", screen.choices().season().getDataId());
            assertEquals("argentina", screen.choices().startingCountry().getDataId(), "starts in Argentina");
            for (int[] size : SIZES) {
                String where = size[0] + "x" + size[1] + " picked";
                screen.buildStepNow(NewCareerScreen.SEASON, false);
                fits(screen.stage(), size, where);
                Group details = screen.stage().getRoot().findActor("season-details");
                assertNotNull(details.findActor("season-description"), where);
                assertNotNull(details.findActor("season-laws"), where);
            }
            screen.buildStepNow(NewCareerScreen.SEASON, false);
            Group england = screen.stage().getRoot().findActor("season:1965-66");
            england.fire(new ChangeListener.ChangeEvent());
            screen.finishLoading();
            assertEquals("1965-66", screen.choices().season().getDataId());
            screen.buildStepNow(NewCareerScreen.SEASON, false);
            Group card = screen.stage().getRoot().findActor("year:1965");
            card.fire(new ChangeListener.ChangeEvent()); // already this year's card: the pick stays
            assertEquals("1965-66", screen.choices().season().getDataId());
        } finally {
            screen.dispose();
        }
    }

    private static void assertInside(Group outer, Actor inner, String where) {
        Vector2 o = outer.localToStageCoordinates(new Vector2(0, 0));
        Vector2 i = inner.localToStageCoordinates(new Vector2(0, 0));
        assertTrue(i.x >= o.x - EPS && i.x + inner.getWidth() <= o.x + outer.getWidth() + EPS,
                where + ": sideways " + o.x + "+" + outer.getWidth() + " vs " + i.x + "+" + inner.getWidth());
        assertTrue(i.y >= o.y - EPS && i.y + inner.getHeight() <= o.y + outer.getHeight() + EPS, where + ": vertically");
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
