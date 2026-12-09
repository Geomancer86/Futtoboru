package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * PT-FIX-STATS, headless: the three columns of the stats block (home value, stat name, away value) at 1280x720 and
 * 2560x1440: a stat name never draws over the value columns beside it, and the block stays in the stage.
 */
class MatchStatsTableLayoutTest extends BaseTest {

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

    @Test
    void theStatNamesStayBetweenTheValueColumns() {
        MatchStats stats = MatchStats.instant(3, 1);
        for (float[] size : SIZES) {
            Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                    (proxy, method, args) -> dflt(method.getReturnType()));
            Stage stage = new Stage(new ScreenViewport(), batch);
            try {
                ScreenViewport vp = (ScreenViewport) stage.getViewport();
                vp.setUnitsPerPixel(1f / size[2]);
                vp.update((int) size[0], (int) size[1], true);
                MatchStatsTable table = new MatchStatsTable(stats, "Preston North End Football and Athletic Club",
                        "Wolverhampton Wanderers Football Club", 1888, "text.primary", "text.secondary");
                stage.addActor(table);
                for (int i = 0; i < 4; i++) {
                    table.pack();
                    validate(stage.getRoot());
                }
                String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                List<Label> labels = new ArrayList<>();
                collect(table, labels);
                assertTrue(labels.size() >= 6, where);
                float[] t = bounds(table);
                assertTrue(t[0] >= -EPS && t[2] <= stage.getWidth() + EPS, where + ": block past the stage");
                // rows of three: home value, name, away value (the header row is club, gap, club)
                int rows = 0;
                for (int i = 0; i + 2 < labels.size(); i++) {
                    float[] a = bounds(labels.get(i));
                    float[] b = bounds(labels.get(i + 1));
                    float[] c = bounds(labels.get(i + 2));
                    if (Math.abs(a[1] - b[1]) > EPS || Math.abs(b[1] - c[1]) > EPS) {
                        continue;
                    }
                    rows++;
                    assertTrue(a[2] <= b[0] + EPS, where + ": the name over the home value " + a[2] + " > " + b[0]);
                    assertTrue(b[2] <= c[0] + EPS, where + ": the name over the away value " + b[2] + " > " + c[0]);
                    float want = ((Layout) labels.get(i + 1)).getPrefWidth();
                    assertTrue(b[2] - b[0] + EPS >= Math.min(want, 250f), where + ": the name is cut short");
                }
                assertTrue(rows >= 1, where + ": rows found " + rows);
            } finally {
                stage.dispose();
            }
        }
    }

    /** PASS-WHY: an ECS match's stats (T3: passes along the ground, long balls apart). */
    static final String COUNTED = "T3:55,2,9,5,4,3,2,1,2,3,0,120,50,42,6,4,90,25,"
            + "45,1,6,3,2,2,3,2,1,3,1,100,40,40,5,3,80,20";

    /**
     * PASS-WHY, headless: with the passes counted, the why line sits under the stat rows, wraps inside the block and
     * stays in the stage at both sizes; the long-ball rows are drawn; an instant result has no why line.
     */
    @Test
    void thePassWhyLineSitsUnderTheRowsInsideTheBlock() {
        MatchStats stats = MatchStats.decode(COUNTED);
        for (float[] size : SIZES) {
            Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                    (proxy, method, args) -> dflt(method.getReturnType()));
            Stage stage = new Stage(new ScreenViewport(), batch);
            try {
                ScreenViewport vp = (ScreenViewport) stage.getViewport();
                vp.setUnitsPerPixel(1f / size[2]);
                vp.update((int) size[0], (int) size[1], true);
                MatchStatsTable table = new MatchStatsTable(stats, "Preston North End", "Wolverhampton Wanderers",
                        1888, "text.primary", "text.secondary");
                stage.addActor(table);
                for (int i = 0; i < 4; i++) {
                    table.pack();
                    validate(stage.getRoot());
                }
                String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
                Label why = table.findActor(MatchStatsTable.PASS_WHY);
                assertNotNull(why, where + ": no why line");
                assertEquals(LanguageModLoader.getValue("stats_pass_why_dribbling"), why.getText().toString());
                assertNull(table.findActor(MatchStatsTable.NO_COUNT), where + ": every row is counted");
                float[] t = bounds(table);
                float[] w = bounds(why);
                assertTrue(t[0] >= -EPS && t[2] <= stage.getWidth() + EPS, where + ": block past the stage");
                assertTrue(w[0] >= t[0] - EPS && w[2] <= t[2] + EPS, where + ": the why line past the block");
                assertTrue(why.getHeight() > why.getStyle().font.getLineHeight() * why.getFontScaleY() * 1.5f,
                        where + ": the why line wraps");
                List<Label> labels = new ArrayList<>();
                collect(table, labels);
                boolean longRow = false;
                for (Label l : labels) {
                    if (l != why) {
                        assertTrue(bounds(l)[1] >= w[3] - EPS, where + ": a row under the why line: " + l.getText());
                    }
                    longRow |= l.getText().toString().equals(LanguageModLoader.getValue("stats_long_balls"));
                }
                assertTrue(longRow, where + ": the long balls row");

                MatchStatsTable instant = new MatchStatsTable(MatchStats.instant(3, 1), "Preston North End",
                        "Wolverhampton Wanderers", 1888, "text.primary", "text.secondary");
                assertNull(instant.findActor(MatchStatsTable.PASS_WHY), where + ": an instant result counts no pass");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theWhyLineFollowsTheEra() {
        MatchStats stats = MatchStats.decode(COUNTED);
        assertEquals(LanguageModLoader.getValue("stats_pass_why_dribbling"), MatchStatsTable.passWhyLine(stats, 1889));
        assertEquals(LanguageModLoader.getValue("stats_pass_why"), MatchStatsTable.passWhyLine(stats, 1905));
        assertEquals(LanguageModLoader.getValue("stats_pass_why"), MatchStatsTable.passWhyLine(stats, 0));
        assertNull(MatchStatsTable.passWhyLine(MatchStats.instant(1, 0), 1888));
    }

    private static void collect(Actor a, List<Label> out) {
        if (a instanceof Label) {
            out.add((Label) a);
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                collect(c, out);
            }
        }
    }

    private static float[] bounds(Actor actor) {
        Vector2 low = actor.localToStageCoordinates(new Vector2(0, 0));
        Vector2 high = actor.localToStageCoordinates(new Vector2(actor.getWidth(), actor.getHeight()));
        return new float[] { low.x, low.y, high.x, high.y };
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
