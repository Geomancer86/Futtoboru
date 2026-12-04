package com.rndmodgames.futtoboru.tables.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.math.Vector2;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyMotive;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FRIENDLY-MOTIVE (D46), headless (a no-op GL and batch): the motive picker on the Schedule screen's arrange-friendly
 * panel. It lays out and fits the panel, reads back the club's stored aim, and a pick writes the motive on the club and
 * swaps the note. 1280x720 (UI scale 1) and 2560x1440 (UI scale 2).
 */
@Tag("slow")
class FriendlyMotiveScheduleTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 2560, 1440, 2 } };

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

    @Test
    void theMotivePickerSetsTheClubsAimAndFitsThePanel() {
        for (float[] size : SIZES) {
            application.setSeed(1888L);
            SaveGame game = NewGameFixture.newGame(application);
            Club mine = game.getCurrentClub();
            mine.setFriendlyMotive(null);
            Stage stage = stage();
            try {
                ScheduleScreenTable screen = new ScheduleScreenTable(application);
                screen.setCurrentClub(mine);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = (int) size[0] + "x" + (int) size[1];

                VisSelectBox<String> motive = screen.findActor("friendly-motive");
                assertNotNull(motive, where + ": the motive picker is on the arrange panel");
                assertEquals(0, motive.getSelectedIndex(), where + ": no preference to begin with");
                assertNull(FriendlyMotive.motiveOf(mine), where);
                assertEquals(LanguageModLoader.getValue("friendly_motive_note_none"),
                        labelText(screen, "friendly-motive-note"), where + ": the no-preference note");
                assertFits(stage, screen, where);

                motive.setSelectedIndex(1); // Earn money — fires the change, as the player's pick does
                settle(stage);
                assertEquals(FriendlyMotive.MOTIVE_MONEY, mine.getFriendlyMotive(), where + ": the money motive is set");
                assertEquals(LanguageModLoader.getValue("friendly_motive_note_money"),
                        labelText(screen, "friendly-motive-note"), where + ": the note swaps to money");

                motive.setSelectedIndex(2); // Match fitness
                settle(stage);
                assertEquals(FriendlyMotive.MOTIVE_FITNESS, mine.getFriendlyMotive(), where + ": the fitness motive");

                motive.setSelectedIndex(0); // No preference again
                settle(stage);
                assertNull(FriendlyMotive.motiveOf(mine), where + ": cleared");
                assertFits(stage, screen, where + " after picking");
            } finally {
                stage.dispose();
            }
        }
    }

    // --------------------------------------------------------------------------------------------- helpers

    private static void place(Stage stage, float[] size, Actor screen) {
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

    private static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        return new Stage(new ScreenViewport(), batch);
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

    private static void settle(Stage stage) {
        for (int i = 0; i < 4; i++) {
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

    private static String labelText(Group root, String name) {
        Actor a = root.findActor(name);
        assertNotNull(a, name);
        return ((Label) a).getText().toString();
    }

    private static void assertFits(Stage stage, Group screen, String where) {
        float[] panel = bounds(screen);
        assertTrue(panel[2] <= stage.getWidth() + EPS && panel[0] >= -EPS, where + ": the screen past the stage");
        for (Actor a : collect(screen, Actor.class)) {
            if (!a.isVisible() || a.getWidth() <= 0 || insideScroll(a, screen)) {
                continue;
            }
            float[] b = bounds(a);
            assertTrue(b[0] >= panel[0] - EPS && b[2] <= panel[2] + EPS,
                    where + ": an actor spans outside the panel");
        }
    }

    private static boolean insideScroll(Actor a, Group screen) {
        for (Group p = a.getParent(); p != null && p != screen; p = p.getParent()) {
            if (p instanceof com.badlogic.gdx.scenes.scene2d.ui.ScrollPane) {
                return true;
            }
        }
        return false;
    }

    private static <T> List<T> collect(Actor actor, Class<T> type) {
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

    private static float[] bounds(Actor actor) {
        Vector2 low = actor.localToStageCoordinates(new Vector2(0, 0));
        Vector2 high = actor.localToStageCoordinates(new Vector2(actor.getWidth(), actor.getHeight()));
        return new float[] { low.x, low.y, high.x, high.y };
    }
}
