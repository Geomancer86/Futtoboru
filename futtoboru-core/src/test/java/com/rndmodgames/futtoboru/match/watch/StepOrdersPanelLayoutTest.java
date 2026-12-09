package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.I18NBundle;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticSteps;
import com.rndmodgames.futtoboru.match.ecs.ai.StepOrders;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC66-14, headless: the watch dock's team instructions on the modern book at 1280x720 and 2560x1440 (UI scale 1 and
 * 2), in each of the four bundles. Every row the engine offers is there and stays inside the dock's column, every pick
 * carries its why, the pick shows the sheet's step until an order, and refreshing gives no order; picking a step gives
 * its code. The 1888 match has no rows (the dock keeps the seven old orders).
 */
class StepOrdersPanelLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 2560, 1440, 2 } };
    private static final String[] BUNDLES = { "en_uk", "en_us", "sp_la", "sp_sp" };
    private static boolean loadedVisUi;
    private static I18NBundle previous;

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
        previous = LanguageModLoader.baseBundle;
    }

    @AfterAll
    static void dropGl() {
        LanguageModLoader.setBundle(previous);
        if (loadedVisUi) {
            VisUI.dispose(false);
        }
        Gdx.gl = null;
        Gdx.gl20 = null;
    }

    private static void load(String language) throws Exception {
        File dir = new File(StepOrdersPanelLayoutTest.class.getResource("/mods/language/BaseBundle_en_us.properties")
                .toURI()).getParentFile();
        LanguageModLoader.setBundle(I18NBundle.createBundle(new FileHandle(new File(dir, "BaseBundle")),
                new Locale(language)));
    }

    private static Tactic tactic() {
        Tactic t = Tactic.fromLegacy("x", TeamShape.FOUR_TWO_FOUR, null, null);
        t.setStep("backs", "stayHome");
        return t;
    }

    private static StepOrders table(Tactic t, int season) {
        TacticCatalogue cat = TacticCatalogue.loadDefault();
        return TacticSteps.orders(TacticCompiler.compile(t, TacticContext.neutral(season), cat), cat,
                TacticSteps.offered(cat, season, null, false));
    }

    @Test
    void theModernTeamInstructionsFitTheDockInEveryBundle() throws Exception {
        Tactic t = tactic();
        StepOrders table = table(t, 1965);
        int stayHome = TacticSteps.code("backs:stayHome");
        int playUp = TacticSteps.code("backs:playUp");
        for (String bundle : BUNDLES) {
            load(bundle);
            List<StepMenu.Row> rows = StepMenu.rows(1965, null, false, table);
            assertTrue(rows.size() >= 5, bundle + ": the era's settings " + rows.size());
            for (float[] size : SIZES) {
                Stage stage = stage(size);
                try {
                    List<Integer> given = new ArrayList<>();
                    StepOrdersPanel panel = new StepOrdersPanel(rows, "ticker.ink", "ticker.ink.soft", given::add);
                    VisTable column = new VisTable();
                    column.add(panel).width(UiTheme.size("ticker.w"));
                    stage.addActor(column);
                    panel.refresh(Map.of(), t, false);
                    settle(stage, column);
                    String where = (int) size[0] + "x" + (int) size[1] + " " + bundle;
                    float[] c = bounds(panel);
                    assertTrue(c[2] - c[0] <= UiTheme.size("ticker.w") + EPS, where + ": wider than the dock");
                    assertEquals(rows.size(), panel.picks().size());
                    int backs = -1;
                    for (int i = 0; i < panel.picks().size(); i++) {
                        VisSelectBox<String> pick = panel.picks().get(i);
                        float[] r = bounds(pick);
                        assertTrue(r[0] >= c[0] - EPS && r[2] <= c[2] + EPS, where + ": a pick past the dock");
                        assertTrue(hasTooltip(pick), where + ": " + rows.get(i).label() + " has no why");
                        assertFalse(panel.labels().get(i).getText().length() == 0, where + ": a row without words");
                        assertTrue(pick.getSelectedIndex() >= 0, where + ": a row with nothing in force");
                        if (rows.get(i).setting().equals("backs")) {
                            backs = i;
                        }
                    }
                    assertTrue(backs >= 0, "the line height is an order");
                    StepMenu.Row row = rows.get(backs);
                    assertEquals(stayHome, row.choices().get(panel.picks().get(backs).getSelectedIndex()).code(),
                            where + ": the sheet's step until an order");
                    assertTrue(given.isEmpty(), where + ": refreshing gives no order");
                    panel.refresh(Map.of("backs", playUp), t, false);
                    assertEquals(playUp, row.choices().get(panel.picks().get(backs).getSelectedIndex()).code(),
                            where + ": the step ordered shows at once");
                    assertTrue(given.isEmpty(), where + ": refreshing gives no order");
                    panel.picks().get(backs).setSelectedIndex(row.indexOf(stayHome));
                    assertEquals(List.of(stayHome), given, where + ": a pick orders its step");
                    panel.refresh(Map.of(), t, true);
                    assertTrue(panel.picks().get(backs).isDisabled(), "read only: no order");
                } finally {
                    stage.dispose();
                }
            }
        }
    }

    @Test
    void the1888MatchHasNoStepRowsAndKeepsTheOldOrders() {
        assertTrue(StepMenu.rows(1888, null, false, StepOrders.NONE).isEmpty());
        assertFalse(TacticSteps.modernOrders(1888, null), "1888 orders through the seven instructions");
        assertEquals(8, OrderMenu.open(false, false).stream()
                .filter(c -> c.kind() == com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand.Kind.INSTRUCTION)
                .count(), "the seven orders and none");
        assertTrue(StepMenu.orderLabel(TacticSteps.code("backs:playUp")).contains(":"), "the feed's words");
    }

    private static boolean hasTooltip(Actor a) {
        for (var l : a.getListeners()) {
            if (l.getClass().getName().contains("Tooltip")) {
                return true;
            }
        }
        return false;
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

    private static void settle(Stage stage, VisTable root) {
        for (int i = 0; i < 4; i++) {
            root.pack();
            validate(stage.getRoot());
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
