package com.rndmodgames.futtoboru.tables;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * HL-B3a: the headless screen harness (a no-op GL and batch, the pattern of RetainedListScreenLayoutTest): a stage at a
 * window size, the screen placed in the game's content panel (the stage less the menu column and the gaps), laid out,
 * and the checks every screen test shares (nothing past an edge, every button listens, text read back).
 */
public abstract class ScreenHarness extends BaseTest {

    protected static final float EPS = 0.5f;
    /** width, height, UI scale */
    protected static final float[][] SIZES = { { 1280, 720, 1 }, { 2560, 1440, 2 }, { 2560, 1440, 1 } };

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

    protected static Object defaultOf(Class<?> type) {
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

    protected static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        return new Stage(new ScreenViewport(), batch);
    }

    protected static String where(String what, float[] size) {
        return what + " " + (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
    }

    /** Puts the screen in the game's content panel on a stage of the given size and lays it out. */
    protected static void place(Stage stage, float[] size, Actor screen) {
        ScreenViewport viewport = (ScreenViewport) stage.getViewport();
        viewport.setUnitsPerPixel(1f / size[2]);
        viewport.update((int) size[0], (int) size[1], true);
        float gap = UiTheme.size("game.gap");
        Table root = new Table();
        root.setFillParent(true);
        root.add(screen).grow().pad(gap).padLeft(UiTheme.size("game.nav.w") + 3 * gap);
        stage.addActor(root);
        settle(stage);
    }

    protected static void settle(Stage stage) {
        for (int i = 0; i < 4; i++) { // wrapped labels ask for their height once they know their width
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

    /** the screen and every visible actor outside a scroll pane lie inside the panel and the stage; panes never scroll sideways */
    protected static void assertFits(Stage stage, Group screen, String where) {
        float[] panel = bounds(screen);
        assertTrue(panel[2] <= stage.getWidth() + EPS && panel[0] >= -EPS, where + ": the screen past the stage");
        for (Actor a : collect(screen, Actor.class)) {
            if (!a.isVisible() || a.getWidth() <= 0 || insideScroll(a, screen)) {
                continue;
            }
            float[] b = bounds(a);
            assertTrue(b[0] >= panel[0] - EPS && b[2] <= panel[2] + EPS,
                    where + ": " + describe(a) + " spans " + b[0] + ".." + b[2] + " outside the panel " + panel[0]
                            + ".." + panel[2]);
        }
        for (ScrollPane pane : collect(screen, ScrollPane.class)) {
            Actor content = pane.getActor();
            if (content instanceof Layout) {
                // UXP-03: a pane that never scrolls sideways hands its content its own width, so what it must hold is the
                // content's narrowest (columns that stack, SideBySide, ask for the wider one's minimum); a pane that may
                // scroll sideways is held to what the content asks for
                float wants = pane.isScrollingDisabledX() ? ((Layout) content).getMinWidth()
                        : ((Layout) content).getPrefWidth();
                assertTrue(wants <= pane.getWidth() + EPS, where + ": the list wants " + wants + " of " + pane.getWidth());
            }
        }
    }

    private static boolean insideScroll(Actor a, Group screen) {
        for (Group p = a.getParent(); p != null && p != screen; p = p.getParent()) {
            if (p instanceof ScrollPane) {
                return true;
            }
        }
        return false;
    }

    protected static void assertEveryButtonListens(Group root, String where) {
        for (Button b : collect(root, Button.class)) {
            boolean listens = false;
            for (EventListener l : b.getListeners()) {
                listens |= l instanceof ChangeListener;
            }
            assertTrue(listens, where + ": a button with no listener: " + describe(b));
        }
    }

    protected static String describe(Actor a) {
        if (a instanceof TextButton) {
            return "button '" + ((TextButton) a).getText() + "'";
        }
        if (a instanceof Label) {
            return "label '" + ((Label) a).getText() + "'";
        }
        return a.getClass().getSimpleName() + (a.getName() != null ? " " + a.getName() : "");
    }

    protected static String text(Group root) {
        StringBuilder sb = new StringBuilder();
        for (Label l : collect(root, Label.class)) {
            sb.append(l.getText()).append('\n');
        }
        return sb.toString();
    }

    /** the first text button whose label is exactly {@code label}, or null */
    protected static TextButton buttonLabelled(Group root, String label) {
        for (TextButton b : collect(root, TextButton.class)) {
            if (label.contentEquals(b.getText())) {
                return b;
            }
        }
        return null;
    }

    /** a press: fires the change, as a click does */
    protected static void press(Button b) {
        assertNotNull(b);
        b.toggle();
    }

    protected static <T> List<T> collect(Actor actor, Class<T> type) {
        List<T> out = new ArrayList<>();
        collect(actor, type, out);
        return out;
    }

    private static <T> void collect(Actor actor, Class<T> type, List<T> out) {
        if (type.isInstance(actor)) {
            out.add(type.cast(actor));
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                collect(child, type, out);
            }
        }
    }

    /** left, bottom, right, top in stage coordinates */
    protected static float[] bounds(Actor actor) {
        Vector2 low = actor.localToStageCoordinates(new Vector2(0, 0));
        Vector2 high = actor.localToStageCoordinates(new Vector2(actor.getWidth(), actor.getHeight()));
        return new float[] { low.x, low.y, high.x, high.y };
    }
}
