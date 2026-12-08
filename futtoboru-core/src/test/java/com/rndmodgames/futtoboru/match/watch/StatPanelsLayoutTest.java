package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.match.watch.StatPanelLayout.Panel;

/**
 * STAT-WIDGETS, headless: the stat panels over the watch screen's pitch at 1280x720 and 2560x1440: they stay inside
 * the window left of the ticker column, drag, hide, reset and survive a save and load of the layout.
 */
class StatPanelsLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    /** width, height, UI scale */
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 2560, 1440, 2 } };
    private static boolean loadedVisUi;

    private static Object dflt(Class<?> type) {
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
        return null;
    }

    @BeforeAll
    static void noOpGl() {
        GL20 gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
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

    private static Stage stage(float[] size) {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        ScreenViewport vp = (ScreenViewport) stage.getViewport();
        vp.setUnitsPerPixel(1f / size[2]);
        vp.update((int) size[0], (int) size[1], true);
        return stage;
    }

    private static List<MatchMarks.Mark> men() {
        return List.of(new MatchMarks.Mark(9, 17.0, 4, com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.exact(17f)),
                new MatchMarks.Mark(4, 11.5, 3, com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.exact(11.5f)));
    }

    private static StatPanels build(Stage stage, StatPanelLayout layout, AtomicInteger saves, float[] size) {
        StatPanels panels = new StatPanels(stage.getRoot(), layout, saves::incrementAndGet,
                "Preston North End Football and Athletic Club", "Wolverhampton Wanderers", ref -> "Ross");
        float area = Math.max(0f, stage.getWidth() - 320f);
        panels.update(MatchStats.instant(2, 1), 1888, men());
        panels.layout(area, stage.getHeight());
        validate(stage.getRoot());
        return panels;
    }

    private static void assertInside(StatPanels panels, Panel p, float areaW, float areaH, String where) {
        Actor box = panels.box(p);
        assertTrue(box.getX() >= -EPS && box.getY() >= -EPS, where + ": " + p + " off the low-left edge");
        assertTrue(box.getX() + box.getWidth() <= areaW + EPS, where + ": " + p + " past the pitch area");
        assertTrue(box.getY() + box.getHeight() <= areaH + EPS, where + ": " + p + " above the window");
    }

    @Test
    void panelsStayInsideThePitchAreaAndAwayFromTheMiddle() {
        for (float[] size : SIZES) {
            Stage stage = stage(size);
            try {
                String where = (int) size[0] + "x" + (int) size[1];
                StatPanelLayout layout = new StatPanelLayout();
                for (Panel p : Panel.values()) {
                    layout.setShown(p, true);
                }
                StatPanels panels = build(stage, layout, new AtomicInteger(), size);
                float areaW = stage.getWidth() - 320f;
                for (Panel p : Panel.values()) {
                    assertInside(panels, p, areaW, stage.getHeight(), where);
                    assertTrue(panels.box(p).isVisible(), where + ": " + p);
                }
                // the default two (possession left, shots right) leave the middle third of the pitch clear
                StatPanelLayout defaults = new StatPanelLayout();
                Stage s2 = stage(size);
                try {
                    StatPanels d = build(s2, defaults, new AtomicInteger(), size);
                    Actor poss = d.box(Panel.POSSESSION);
                    Actor shots = d.box(Panel.SHOTS);
                    assertTrue(poss.getX() + poss.getWidth() < areaW / 2f, where + ": possession reaches the middle");
                    assertTrue(shots.getX() > areaW / 2f, where + ": shots reach the middle");
                    assertFalse(d.box(Panel.MEN).isVisible());
                } finally {
                    s2.dispose();
                }
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void dragMovesAndClampsAndSavesAtTheEnd() {
        for (float[] size : SIZES) {
            Stage stage = stage(size);
            try {
                String where = (int) size[0] + "x" + (int) size[1];
                AtomicInteger saves = new AtomicInteger();
                StatPanelLayout layout = new StatPanelLayout();
                StatPanels panels = build(stage, layout, saves, size);
                float areaW = stage.getWidth() - 320f;
                Actor box = panels.box(Panel.POSSESSION);
                float x0 = box.getX();
                panels.dragBy(Panel.POSSESSION, 120f, -80f);
                assertEquals(x0 + 120f, box.getX(), 1.5f, where + ": moved right");
                // a drag far past every edge stays inside
                panels.dragBy(Panel.POSSESSION, 99999f, 99999f);
                assertInside(panels, Panel.POSSESSION, areaW, stage.getHeight(), where);
                panels.dragBy(Panel.POSSESSION, -99999f, -99999f);
                assertInside(panels, Panel.POSSESSION, areaW, stage.getHeight(), where);
                assertEquals(0f, box.getX(), EPS);
                assertEquals(0f, box.getY(), EPS);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void hideShowResetAndRoundTrip() {
        Stage stage = stage(SIZES[0]);
        try {
            AtomicInteger saves = new AtomicInteger();
            StatPanelLayout layout = new StatPanelLayout();
            StatPanels panels = build(stage, layout, saves, SIZES[0]);
            panels.setShown(Panel.MEN, true);
            assertTrue(panels.box(Panel.MEN).isVisible());
            assertEquals(1, saves.get());
            panels.setShown(Panel.SHOTS, false);
            assertFalse(panels.box(Panel.SHOTS).isVisible());
            panels.dragBy(Panel.POSSESSION, 200f, -150f);
            // the saved text rebuilds the same layout on a new screen (the next match, the next session)
            StatPanelLayout next = StatPanelLayout.decode(layout.encode());
            Stage again = stage(SIZES[1]);
            try {
                StatPanels reopened = build(again, next, new AtomicInteger(), SIZES[1]);
                assertTrue(reopened.box(Panel.MEN).isVisible());
                assertFalse(reopened.box(Panel.SHOTS).isVisible());
                assertEquals(layout.fractionX(Panel.POSSESSION), next.fractionX(Panel.POSSESSION), 1e-3f);
                assertTrue(next.fractionX(Panel.POSSESSION) > 0f);
            } finally {
                again.dispose();
            }
            panels.resetLayout();
            assertEquals(new StatPanelLayout().encode(), layout.encode());
            assertFalse(panels.box(Panel.MEN).isVisible());
            assertFalse(panels.box(Panel.SHOTS).isVisible()); // MATCH-UX-6: panels start hidden (the strip shows the numbers)
            assertTrue(saves.get() >= 3);
            // the menu opens and closes
            assertFalse(panels.menuOpen());
            panels.toggleMenu();
            assertTrue(panels.menuOpen());
            assertTrue(panels.menuTable().getWidth() > 0);
            // over the pre-match scene or the stats sheet they stay down
            panels.setAllowed(false);
            assertFalse(panels.box(Panel.POSSESSION).isVisible());
        } finally {
            stage.dispose();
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
