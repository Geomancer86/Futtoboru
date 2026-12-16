package com.rndmodgames.futtoboru.tables.tactics;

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
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.tactics.MeasuredWhy;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticSheetView;

/**
 * TAC-WHY: every step says what was measured about it, with the verdict in words and stars, or that it was not yet
 * measured; the data names real steps; the modern panel shows the line and fits 960x540 and 1280x720.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class TacticWhyTest extends BaseTest {

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();
    private static final MeasuredWhy WHY = MeasuredWhy.loadDefault();
    private static boolean loadedVisUi;

    private static Object dflt(Class<?> type) {
        return type == boolean.class ? (Object) false : type == int.class ? (Object) 0
                : type == float.class ? (Object) 0f : type == long.class ? (Object) 0L : null;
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
        clearLeftoverGl();
    }

    @Test
    void aMeasuredStepShowsItsFiguresEngineAndStars() {
        String line = WHY.line("closing", "pressHigh");
        assertTrue(line.startsWith("Measured: Against waiting"), line);
        assertTrue(line.contains("+0.16") && line.contains("+0.08") && line.contains("ecs-0.83"), line);
        assertTrue(line.contains("level") && line.contains("3 stars"), line);
        assertTrue(WHY.line("cornerDefence", "zonal").contains("a little better"));
        assertTrue(WHY.line("cornerDefence", "zonal").contains("49 shots against 81"));
    }

    @Test
    void anUnmeasuredStepSaysSoWithNoNumber() {
        assertNull(WHY.of("passing", "dribbling"));
        assertEquals("Not yet measured.", WHY.line("passing", "dribbling"));
        assertEquals("Not yet measured.", WHY.line("toss", "windFirst"));
    }

    @Test
    void everyRowNamesARealStepAndTheCountsAdd() {
        int measured = 0;
        int steps = 0;
        for (TacticCatalogue.Setting s : CAT.settings()) {
            for (TacticCatalogue.Step st : s.steps()) {
                steps++;
                MeasuredWhy.Row r = WHY.of(s.id(), st.id());
                if (r != null) {
                    measured++;
                    assertTrue(r.dump().length() > 0 && r.engine().startsWith("ecs-") && !r.sourceRef().isEmpty(), r.id());
                    if (r.versus() != null) {
                        assertNotNull(s.step(r.versus()), r.id() + " versus");
                    }
                }
            }
        }
        assertEquals(WHY.size(), measured, "a row names a step that is not in options.json");
        assertTrue(measured >= 12 && measured < steps);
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

    @Test
    void thePanelShowsBeatenByAndTheMeasuredLineAndFitsBothSizes() {
        for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
            Tactic t = new Tactic("t", null, TeamShape.FOUR_FOUR_TWO, null);
            TacticSheetView.choose(t, CAT.step("closing", "pressHigh"), CAT);
            Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                    (proxy, method, args) -> dflt(method.getReturnType()));
            Stage stage = new Stage(new ScreenViewport(), batch);
            stage.getViewport().update(size[0], size[1], true);
            ModernInstructionsPanel panel = new ModernInstructionsPanel(CAT, t, null, 1966, null, s -> { }, r -> { });
            Table frame = new Table();
            frame.setFillParent(true);
            frame.top().left();
            frame.add(panel).top().left().maxWidth(size[0] * 0.5f);
            stage.addActor(frame);
            validate(frame);
            validate(frame);
            VisLabel pressing = panel.findActor(ModernInstructionsPanel.WHY + "closing");
            assertNotNull(pressing);
            String text = pressing.getText().toString();
            assertTrue(text.contains("Beaten by:") && text.contains("Measured:") && text.contains("3 stars"), text);
            VisLabel unmeasured = panel.findActor(ModernInstructionsPanel.WHY + "passing");
            if (unmeasured != null) {
                assertTrue(unmeasured.getText().toString().contains("Not yet measured."), unmeasured.getText().toString());
            }
            for (String id : new String[] { "closing", "tempo" }) {
                VisLabel l = panel.findActor(ModernInstructionsPanel.WHY + id);
                if (l != null) {
                    float right = l.localToStageCoordinates(new Vector2(l.getWidth(), 0)).x;
                    assertTrue(right <= size[0] + 0.5f, id + " fits " + size[0] + ": " + right);
                }
            }
        }
    }
}
