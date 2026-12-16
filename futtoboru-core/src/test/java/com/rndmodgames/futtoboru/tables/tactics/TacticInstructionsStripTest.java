package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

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
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.TacticBoardPanel;

/**
 * TB-06: the instructions strip sits under the pitch, a click on a chip changes the working copy through the settings
 * column's path (dirty), greyed steps say why, and it fits 1280x720 and 960x540.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class TacticInstructionsStripTest extends BaseTest {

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

    private static TacticSheetScreenTable shown(SaveGame game, Club club, Path dir, int w, int h) {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        stage.getViewport().update(w, h, true);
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
        return sheet;
    }

    private static void collect(Group g, String prefix, List<Actor> out) {
        for (Actor c : g.getChildren()) {
            if (c.getName() != null && c.getName().startsWith(prefix)) {
                out.add(c);
            }
            if (c instanceof Group cg) {
                collect(cg, prefix, out);
            }
        }
    }

    @Test
    void theStripSitsInTheBoardAndFitsTheWindow(@TempDir Path dir) {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheets.standing(club);
        for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
            TacticSheetScreenTable sheet = shown(game, club, dir, size[0], size[1]);
            TacticInstructionsStrip strip = sheet.findActor(TacticInstructionsStrip.NAME);
            TacticBoardPanel panel = sheet.findActor(TacticBoardPanel.NAME);
            assertNotNull(strip, "the strip");
            assertNotNull(panel);
            float top = strip.localToStageCoordinates(new Vector2(0, strip.getHeight())).y;
            float panelTop = panel.localToStageCoordinates(new Vector2(0, panel.getHeight())).y;
            assertTrue(top <= panelTop + 0.5f, "the strip is inside the board panel");
            float right = strip.localToStageCoordinates(new Vector2(strip.getWidth(), 0)).x;
            assertTrue(right <= size[0] + 0.5f, "fits " + size[0] + ": " + right);
        }
    }

    @Test
    void clickingAChipGoesThroughChooseAndGreyedOnesSayWhy(@TempDir Path dir) {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheets.standing(club);
        TacticSheetScreenTable sheet = shown(game, club, dir, 1280, 720);
        List<Actor> chips = new ArrayList<>();
        collect(sheet, TacticInstructionsStrip.CHIP, chips);
        assertFalse(chips.isEmpty());
        assertFalse(sheet.dirty());
        VisTextButton pick = null;
        for (Actor a : chips) {
            if (a instanceof VisTextButton b && !b.isDisabled() && !b.isChecked()
                    && !a.getName().startsWith(TacticInstructionsStrip.WHY)) {
                pick = b;
                break;
            }
        }
        assertNotNull(pick, "a chip to change");
        String name = pick.getName();
        pick.fire(new ChangeListener.ChangeEvent());
        assertTrue(sheet.dirty(), "the change is dirty like the settings column's");
        VisTextButton again = sheet.findActor(name);
        assertNotNull(again, "the chip is still there after the rebuild");
        assertTrue(again.isChecked());

        List<Actor> now = new ArrayList<>();
        collect(sheet, TacticInstructionsStrip.CHIP, now);
        for (Actor a : now) {
            if (a instanceof VisTextButton b && b.isDisabled()) {
                String setting = a.getName().substring(TacticInstructionsStrip.CHIP.length());
                setting = setting.substring(0, setting.indexOf('-'));
                Label why = sheet.findActor(TacticInstructionsStrip.WHY + setting);
                assertNotNull(why, "a greyed step says why: " + a.getName());
                assertFalse(why.getText().toString().isBlank());
            }
        }
    }
}
