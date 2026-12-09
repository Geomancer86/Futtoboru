package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;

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
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * VIEW-ENGRAVE, headless: the engraving card beside the numbers of the watch screen's stats panel (S, half time, full
 * time) and under the Match Result screen's match statistics, at 1280x720 and 2560x1440: it fits the window, its
 * map, bar and tallies stack without overlapping, the pictures sit on whole design pixels at a whole multiple of their
 * art, and an instant match (its goals alone) gets no card.
 */
class StatEngravingsLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    /** width, height, UI scale */
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 2560, 1440, 2 } };
    private static final String HOME = "Preston North End Football and Athletic Club";
    private static final String AWAY = "Wolverhampton Wanderers";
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

    private static void validate(Actor a) {
        if (a instanceof Layout l) {
            l.validate();
        }
        if (a instanceof Group g) {
            for (Actor c : g.getChildren()) {
                validate(c);
            }
        }
    }

    private static Actor find(Group root, String name) {
        Actor a = root.findActor(name);
        assertNotNull(a, name);
        return a;
    }

    private static Vector2 low(Actor a) {
        return a.localToStageCoordinates(new Vector2(0, 0));
    }

    /** the watch screen's panel body: the numbers, then the card beside them, as {@code fillStatsBody} lays them */
    private static VisTable watchBody(MatchEventLog log, MatchStats stats) {
        VisTable body = new VisTable();
        body.add(new MatchStatsTable(stats, HOME, AWAY, 1888, "ticker.ink", "ticker.ink.soft")).top();
        StatEngravings card = StatEngravings.of(log, stats, HOME, AWAY);
        assertNotNull(card);
        body.add(card).top().padLeft(UiTheme.space("sm"));
        VisTable panel = new VisTable();
        panel.pad(UiTheme.space("md"));
        panel.add(body);
        return panel;
    }

    private static void assertCard(Stage stage, String where) {
        Group root = stage.getRoot();
        Actor card = find(root, StatEngravings.NAME);
        Actor map = find(root, StatEngravings.SHOT_MAP);
        Actor bar = find(root, StatEngravings.POSSESSION);
        Actor figures = find(root, StatEngravings.FIGURES);
        Vector2 c = low(card);
        assertTrue(c.x >= -EPS && c.y >= -EPS, where + ": card off the low-left edge");
        assertTrue(c.x + card.getWidth() <= stage.getWidth() + EPS, where + ": card past the right edge");
        assertTrue(c.y + card.getHeight() <= stage.getHeight() + EPS, where + ": card above the window");
        Vector2 m = low(map);
        Vector2 b = low(bar);
        Vector2 f = low(figures);
        assertTrue(m.y >= b.y + bar.getHeight() - EPS, where + ": the map overlaps the bar");
        assertTrue(b.y >= f.y + figures.getHeight() - EPS, where + ": the bar overlaps the tallies");
        for (Actor a : new Actor[] { map, bar, figures }) {
            Vector2 p = low(a);
            assertTrue(p.x >= c.x - EPS && p.x + a.getWidth() <= c.x + card.getWidth() + EPS, where + ": " + a.getName()
                    + " outside the card");
        }
        // whole multiples of the art, on whole design pixels
        EngravingImage img = (EngravingImage) map;
        assertEquals(StatEngraving.MAP_W * EngravingImage.SCALE, img.getWidth(), EPS, where);
        assertEquals(StatEngraving.MAP_H * EngravingImage.SCALE, img.getHeight(), EPS, where);
        assertEquals(Math.round(m.x), m.x, 1e-3f, where + ": map on a whole pixel");
    }

    @Test
    void watchPanelFitsWithTheCardBesideTheNumbers() {
        MatchEventLog log = StatEngravingTest.log();
        MatchStats stats = MatchStats.fromEvents(log, null);
        for (float[] size : SIZES) {
            Stage stage = stage(size);
            try {
                String where = "watch " + (int) size[0] + "x" + (int) size[1];
                VisTable panel = watchBody(log, stats);
                stage.addActor(panel);
                panel.pack();
                panel.setPosition(Math.round((stage.getWidth() - panel.getWidth()) / 2f),
                        Math.round((stage.getHeight() - panel.getHeight()) / 2f));
                validate(stage.getRoot());
                assertTrue(panel.getWidth() <= stage.getWidth() - 320f + EPS,
                        where + ": the panel is " + panel.getWidth() + " wide, leaving no room for the ticker");
                assertTrue(panel.getHeight() <= stage.getHeight() * 0.6f,
                        where + ": the body leaves no room for the title, talks and buttons: " + panel.getHeight());
                assertCard(stage, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void resultScreenCardSitsUnderTheStatsInItsColumn() {
        MatchEventLog log = StatEngravingTest.log();
        MatchStats stats = MatchStats.fromEvents(log, null);
        for (float[] size : SIZES) {
            Stage stage = stage(size);
            try {
                String where = "result " + (int) size[0] + "x" + (int) size[1];
                VisTable column = new VisTable();
                column.add(new MatchStatsTable(stats, HOME, AWAY, 1888, "text.primary", "text.secondary")).row();
                column.add(StatEngravings.of(log, stats, HOME, AWAY)).padTop(UiTheme.space("sm")).row();
                stage.addActor(column);
                column.pack();
                column.setPosition(Math.round((stage.getWidth() - column.getWidth()) / 2f), 0);
                validate(stage.getRoot());
                assertTrue(column.getWidth() <= stage.getWidth(), where + ": column " + column.getWidth());
                assertCard(stage, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void anInstantMatchHasNoCardAndALiveOneBeforeAShotSaysSo() {
        assertNull(StatEngravings.of(null, MatchStats.instant(2, 1), HOME, AWAY));
        MatchEventLog early = new MatchEventLog(10, 45, -1, 0);
        StatEngravings card = StatEngravings.of(early, MatchStats.fromEvents(early, null), HOME, AWAY);
        assertNotNull(card);
        assertNotNull(card.findActor(StatEngravings.SHOT_MAP), "an empty pitch before the first shot");
    }
}
