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
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class TacticGaugesBarTest extends BaseTest {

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
    void theGaugesSitAboveThePitchOnceEach(@TempDir Path dir) {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheets.standing(club);
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        stage.getViewport().update(1280, 720, true);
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

        TacticGaugesBar bar = sheet.findActor(TacticGaugesBar.NAME);
        TacticBoardPanel panel = sheet.findActor(TacticBoardPanel.NAME);
        assertNotNull(bar, "the gauges bar");
        assertNotNull(panel, "the board");
        float barBottom = bar.localToStageCoordinates(new Vector2(0, 0)).y;
        float panelTop = panel.localToStageCoordinates(new Vector2(0, panel.getHeight())).y;
        assertTrue(barBottom >= panelTop - 0.5f, "the bar is right above the pitch: " + barBottom + " v " + panelTop);
        for (String n : new String[] { TacticSheetScreenTable.FIT, TacticSheetScreenTable.COMPLEXITY,
                TacticSheetScreenTable.CAPTAIN, TacticSheetScreenTable.FAMILIARITY, TacticGaugesBar.UNDERSTANDING }) {
            assertEquals(1, count(sheet, n), n + " is shown once");
            assertNotNull(bar.findActor(n), n + " is in the bar");
        }
        assertFalse(((Label) bar.findActor(TacticSheetScreenTable.FIT)).getText().toString().isBlank());
    }

    @Test
    void theBarReadsTheEleven() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSheets.standing(club);
        Tactic t = new Tactic("t", null, sheet.getShape(), null);
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        sheet.setPlayerId(5, null); // a board move took a man off the pitch
        TacticGaugesBar bar = new TacticGaugesBar(game, club, sheet, t, catalogue);
        String expected = LanguageModLoader.getValue(Cohesion.word(Cohesion.reading(game, club, sheet).side()).key());
        assertEquals(expected, ((Label) bar.findActor(TacticGaugesBar.UNDERSTANDING)).getText().toString());
    }
}
