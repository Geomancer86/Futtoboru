package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.report.ShapeRecords;
import com.rndmodgames.futtoboru.engine.report.ShapeRecords.Record;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;

/** GP-05a: records per shape and book accumulate, "since you changed" resets, the AI's are kept; the panel fits. */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class ShapeRecordsTest extends BaseTest {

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
        clearLeftoverGl();
    }

    private static Match played(Club home, TeamShape hs, Club away, TeamShape as, int hg, int ag) {
        Match m = new Match();
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setHomeSheet(new TeamSheet(home.getId(), hs, null));
        m.setAwaySheet(new TeamSheet(away.getId(), as, null));
        m.setHomeGoals(hg);
        m.setAwayGoals(ag);
        m.setIsPlayed(true);
        return m;
    }

    @Test
    void recordsAccumulateResetOnChangeAndTheAiKeepsItsOwn() {
        SaveGame game = NewGameFixture.newGame(application);
        Club me = game.getCurrentClub();
        Club ai = null;
        for (Club c : game.getAllClubs()) {
            if (c != me && c.getId() != null) {
                ai = c;
                break;
            }
        }
        ShapeRecords.afterMatch(game, played(me, TeamShape.TWO_THREE_FIVE, ai, TeamShape.TWO_TWO_SIX, 2, 0));
        ShapeRecords.afterMatch(game, played(me, TeamShape.TWO_THREE_FIVE, ai, TeamShape.TWO_TWO_SIX, 1, 1));
        Record r = ShapeRecords.of(game, me);
        assertEquals("1-1-0", Record.wdl(r.shapes.get("2-3-5")));
        assertEquals("1-1-0", Record.wdl(r.sinceShape));
        assertEquals(3, r.shapes.get("2-3-5")[ShapeRecords.GF]);
        // the AI side is recorded too
        assertEquals("0-1-1", Record.wdl(ShapeRecords.of(game, ai).shapes.get("2-2-6")));

        // a change of shape: the "since" starts again, the per-shape total stays
        ShapeRecords.afterMatch(game, played(me, TeamShape.TWO_TWO_SIX, ai, TeamShape.TWO_THREE_FIVE, 0, 3));
        r = ShapeRecords.of(game, me);
        assertEquals("0-0-1", Record.wdl(r.sinceShape));
        assertEquals("1-1-0", Record.wdl(r.shapes.get("2-3-5")));
        assertEquals("0-0-1", Record.wdl(r.shapes.get("2-2-6")));
        // the book did not change (none throughout): its count runs on
        assertEquals("1-1-1", Record.wdl(r.sinceBook));

        // the AI drops a shape it has clearly lost with
        for (int i = 0; i < ShapeRecords.MIN_JUDGED; i++) {
            ShapeRecords.afterMatch(game, played(me, TeamShape.TWO_THREE_FIVE, ai, TeamShape.ONE_TWO_SEVEN, 3, 0));
        }
        assertTrue(ShapeRecords.losing(game, ai, TeamShape.ONE_TWO_SEVEN));
        assertFalse(ShapeRecords.losing(game, me, TeamShape.TWO_THREE_FIVE));
    }

    // ---------------------------------------------------------------------------------------------- layout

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

    private static void labels(Actor a, List<Label> out) {
        if (a instanceof Label l) {
            out.add(l);
        }
        if (a instanceof Group g) {
            for (Actor c : g.getChildren()) {
                labels(c, out);
            }
        }
    }

    @Test
    void thePanelFitsAt960x540And1280x720() {
        SaveGame game = NewGameFixture.newGame(application);
        Club me = game.getCurrentClub();
        Club ai = game.getAllClubs().stream().filter(c -> c != me && c.getId() != null).findFirst().orElseThrow();
        ShapeRecords.afterMatch(game, played(me, TeamShape.TWO_THREE_FIVE, ai, TeamShape.TWO_TWO_SIX, 2, 0));
        ShapeRecords.afterMatch(game, played(me, TeamShape.TWO_TWO_SIX, ai, TeamShape.TWO_THREE_FIVE, 0, 1));
        for (float[] size : new float[][] { { 960, 540 }, { 1280, 720 } }) {
            Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                    (proxy, method, args) -> dflt(method.getReturnType()));
            Stage stage = new Stage(new ScreenViewport(), batch);
            ((ScreenViewport) stage.getViewport()).update((int) size[0], (int) size[1], true);
            float available = stage.getWidth() - UiTheme.size("game.nav.w") - 3 * UiTheme.size("game.gap");
            ShapeRecordsPanel panel = new ShapeRecordsPanel(game, me, new TeamSheet(me.getId(),
                    TeamShape.TWO_TWO_SIX, null));
            Table frame = new Table();
            frame.setFillParent(true);
            frame.top().left();
            frame.add(panel).top().left().width(available).padLeft(UiTheme.size("game.nav.w"));
            stage.addActor(frame);
            validate(frame);
            validate(frame);
            assertTrue(panel.getMinWidth() <= available + 0.5f, size[0] + ": min " + panel.getMinWidth());
            float right = panel.localToStageCoordinates(new Vector2(available, 0)).x;
            List<Label> ls = new ArrayList<>();
            labels(panel, ls);
            assertTrue(ls.size() >= 5, "title, two since lines and the shape rows");
            for (Label l : ls) {
                assertTrue(l.localToStageCoordinates(new Vector2(l.getWidth(), 0)).x <= right + 1,
                        size[0] + ": past the edge: " + l.getText());
            }
        }
    }
}
