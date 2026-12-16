package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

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
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.team.Cohesion;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.TacticBoardPanel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TB-05: the board's gauges sit in one bar right above the pitch (one copy each: none left in the side column), and
 * the bar reads the sheet it is given, so after a board move it shows the new eleven's understanding.
 */
@Tag("slow") // D111: 11 s, over the 2 s of a per-merge test
class TacticResultsPanelTest extends BaseTest {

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

    private static int count(Group g, String name) {
        int n = name.equals(g.getName()) ? 1 : 0;
        for (Actor c : g.getChildren()) {
            if (c instanceof Group cg) {
                n += count(cg, name);
            } else if (name.equals(c.getName())) {
                n++;
            }
        }
        return n;
    }

    @Test
    void freshClubHasNoRecordYetAndSaysSo() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSheets.standing(club);
        Tactic t = new Tactic("t", null, sheet.getShape(), null);
        TacticResultsPanel p = new TacticResultsPanel(game, club, sheet, t, 1888);
        Label shape = p.findActor(TacticResultsPanel.SHAPE);
        assertNotNull(shape);
        assertTrue(shape.getText().toString().contains(LanguageModLoader.getValue("tacres_none_yet")));
    }

    @Test
    void aSetInstructionShowsItsOwnLine() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSheets.standing(club);
        Tactic t = new Tactic("t", null, sheet.getShape(), null);
        t.setStep("closing", "pressHigh");
        TacticResultsPanel p = new TacticResultsPanel(game, club, sheet, t, 1888);
        Label step = p.findActor(TacticResultsPanel.STEP_PREFIX + "closing");
        assertNotNull(step);
        assertTrue(step.getText().toString().contains(LanguageModLoader.getValue("tacres_none_yet")));
    }

    @Test
    void thePanelFitsBothWindows(@TempDir Path dir) {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheets.standing(club);
        for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
            Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                    (proxy, method, args) -> dflt(method.getReturnType()));
            Stage stage = new Stage(new ScreenViewport(), batch);
            stage.getViewport().update(size[0], size[1], true);
            TacticSheetScreenTable sheet = new TacticSheetScreenTable(null);
            sheet.setFilesDir(dir.toFile());
            sheet.show(game, club, null);
            Table frame = new Table();
            frame.setFillParent(true);
            frame.top().left();
            frame.add(sheet).top().left();
            stage.addActor(frame);
            validate(frame);
            validate(frame);
            Actor panel = sheet.findActor(TacticResultsPanel.NAME);
            assertNotNull(panel, "the results panel");
            assertEquals(1, count(sheet, TacticResultsPanel.NAME));
            float right = panel.localToStageCoordinates(new Vector2(panel.getWidth(), 0)).x;
            assertTrue(right <= size[0] + 0.5f, "inside the window " + size[0] + ": " + right);
        }
    }
}

