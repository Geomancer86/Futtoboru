package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.rndmodgames.futtoboru.engine.tactics.OffsideTrapNote;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;

/**
 * TACUI-TRAP: the offside trap is named where the backs' step is chosen: label and why for a flat back four, the reason
 * for another shape, nothing before the step is open; the strip and the modern panel show it at 960x540 and 1280x720.
 */
class OffsideTrapNoteTest extends BaseTest {

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();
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

    private static OffsideTrapNote.Note note(TeamShape shape, int season) {
        return OffsideTrapNote.of(CAT.setting("backs"), shape, season, null, false);
    }

    @Test
    void fourBacksGetTheLabelAndTheWhy() {
        OffsideTrapNote.Note n = note(TeamShape.FOUR_FOUR_TWO, 1966);
        assertNotNull(n);
        assertTrue(n.offered());
        assertEquals("Offside trap: the back four step up together", n.label());
        assertTrue(n.text().contains("Wins:") && n.text().contains("Risks:") && n.text().contains("1925"), n.text());
        assertTrue(OffsideTrapNote.line(n).startsWith(n.label()));
    }

    @Test
    void fewerBacksSayWhyNotOffered() {
        OffsideTrapNote.Note three = note(TeamShape.CATENACCIO, 1966);
        assertNotNull(three);
        assertFalse(three.offered());
        assertTrue(three.text().contains("not offered") && three.text().contains("sweeper"), three.text());
        OffsideTrapNote.Note two = note(TeamShape.TWO_THREE_FIVE, 1966);
        assertNotNull(two);
        assertFalse(two.offered());
        assertTrue(two.text().contains("2 backs"), two.text());
    }

    @Test
    void nothingBeforeTheStepIsOpenOrOnOtherSettings() {
        assertNull(note(TeamShape.FOUR_FOUR_TWO, 1900), "the step's own era line says why");
        assertNull(OffsideTrapNote.of(CAT.setting("tempo"), TeamShape.FOUR_FOUR_TWO, 1966, null, false));
    }

    @Test
    void aiClubsCanReachTheTrapThroughTheirLeaning() {
        var lean = com.rndmodgames.futtoboru.engine.tactics.AiLeanings.loadDefault().trait("cautious");
        assertTrue(lean.settings().stream().anyMatch(l -> l.setting().equals("backs") && l.step().equals("offsideTrap")));
        assertTrue(CAT.setting("backs").step("offsideTrap").allowedIn(1966, null));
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
    void thePanelsShowItAndFitBothSizes() {
        for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
            for (TeamShape shape : new TeamShape[] { TeamShape.FOUR_FOUR_TWO, TeamShape.CATENACCIO }) {
                Tactic t = new Tactic("t", null, shape, null);
                Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                        (proxy, method, args) -> dflt(method.getReturnType()));
                Stage stage = new Stage(new ScreenViewport(), batch);
                stage.getViewport().update(size[0], size[1], true);
                TacticInstructionsStrip strip = new TacticInstructionsStrip(CAT, t, null, 1966, null, true,
                        size[0] * 0.45f, s -> { });
                ModernInstructionsPanel panel = new ModernInstructionsPanel(CAT, t, null, 1966, null, s -> { },
                        r -> { });
                for (Table table : new Table[] { strip, panel }) {
                    Table frame = new Table();
                    frame.setFillParent(true);
                    frame.top().left();
                    frame.add(table).top().left().maxWidth(size[0] * 0.5f);
                    stage.addActor(frame);
                    validate(frame);
                    validate(frame);
                    VisLabel line = table.findActor(table == strip ? TacticInstructionsStrip.TRAP
                            : ModernInstructionsPanel.TRAP);
                    assertNotNull(line, table.getClass().getSimpleName() + " " + shape + " " + size[0]);
                    assertEquals(OffsideTrapNote.line(note(shape, 1966)), line.getText().toString());
                    float right = line.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(line.getWidth(), 0)).x;
                    assertTrue(right <= size[0] + 0.5f, "fits " + size[0] + ": " + right);
                }
            }
        }
    }
}
