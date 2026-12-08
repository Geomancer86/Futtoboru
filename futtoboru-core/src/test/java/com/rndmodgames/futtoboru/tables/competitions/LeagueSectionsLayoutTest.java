package com.rndmodgames.futtoboru.tables.competitions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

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
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.temporal.LeagueFixtureGenerator;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * RS-01, headless (a no-op GL and batch) at 1280x720 and 960x540: the League table screen of a division in two
 * sections shows each section's name over its own table (the existing standings widget), every label inside the stage.
 */
class LeagueSectionsLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final float[][] SIZES = { { 1280, 720 }, { 960, 540 } };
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

    @Test
    void theTablesScreenShowsBothSectionsByName() {
        EngineTestWorld w = com.rndmodgames.futtoboru.engine.season.LeagueSectionsTests.world();
        new LeagueFixtureGenerator(w.game).generateLeagueFixtures(w.league,
                com.rndmodgames.futtoboru.engine.season.LeagueSectionsTests.START,
                com.rndmodgames.futtoboru.engine.season.LeagueSectionsTests.START.plusMonths(8));
        w.game.setGameDate(com.rndmodgames.futtoboru.engine.season.LeagueSectionsTests.START.plusDays(1));
        for (float[] size : SIZES) {
            Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                    (proxy, method, args) -> defaultOf(method.getReturnType()));
            Stage stage = new Stage(new ScreenViewport(), batch);
            try {
                ((ScreenViewport) stage.getViewport()).update((int) size[0], (int) size[1], true);
                LeagueDetailScreenTable screen = new LeagueDetailScreenTable(application);
                screen.setSelectedLeague(w.league);
                float gap = UiTheme.size("game.gap");
                Table root = new Table();
                root.setFillParent(true);
                root.add(screen).grow().top().pad(gap).padLeft(UiTheme.size("game.nav.w") + 3 * gap);
                stage.addActor(root);
                for (int i = 0; i < 4; i++) {
                    validate(stage.getRoot());
                }
                String where = (int) size[0] + "x" + (int) size[1];
                List<Actor> names = named(screen, LeagueDetailScreenTable.SECTION_NAME);
                assertEquals(2, names.size(), where + ": a name line per section");
                assertEquals("North Section", ((Label) names.get(0)).getText().toString(), where);
                assertEquals("South Section", ((Label) names.get(1)).getText().toString(), where);
                List<Actor> tables = named(screen, LeagueDetailScreenTable.STANDINGS_NAME);
                assertEquals(2, tables.size(), where + ": two tables");
                // header + 4 rows, header + 3 rows
                assertEquals(5, ((Table) tables.get(0)).getChildren().size, where);
                assertEquals(4, ((Table) tables.get(1)).getChildren().size, where);
                assertTrue(names.get(0).localToStageCoordinates(new Vector2()).y
                        > names.get(1).localToStageCoordinates(new Vector2()).y, where + ": North above South");
                check(screen, stage.getViewport().getWorldWidth(), where);
            } finally {
                stage.dispose();
            }
        }
    }

    private static List<Actor> named(Actor root, String name) {
        List<Actor> out = new ArrayList<>();
        collect(root, name, out);
        return out;
    }

    private static void collect(Actor a, String name, List<Actor> out) {
        if (name.equals(a.getName())) {
            out.add(a);
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                collect(c, name, out);
            }
        }
    }

    private static void validate(Actor actor) {
        if (actor instanceof Layout) {
            ((Layout) actor).invalidate();
            ((Layout) actor).validate();
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                validate(child);
            }
        }
    }

    private static void check(Actor actor, float width, String where) {
        if (actor instanceof Label && actor.isVisible()) {
            float left = actor.localToStageCoordinates(new Vector2(0, 0)).x;
            assertTrue(left + actor.getWidth() <= width + EPS, where + ": " + ((Label) actor).getText()
                    + " runs past the side (" + (left + actor.getWidth()) + " > " + width + ")");
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                check(child, width, where);
            }
        }
    }
}
