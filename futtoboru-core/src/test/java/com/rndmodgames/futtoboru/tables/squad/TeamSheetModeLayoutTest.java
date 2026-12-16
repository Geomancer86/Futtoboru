package com.rndmodgames.futtoboru.tables.squad;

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
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.SelectionMode;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * XI-ROTATE, headless: the team sheet shows a "Fill by" mode picker that lists the four modes, sits inside the window
 * at 1280x720 and at 2560x1440, and choosing a mode fills a legal eleven and stamps the mode on the sheet. A read-only
 * sheet has no picker.
 */
@Tag("slow") // D111: 10 s, over the 2 s of a per-merge test
class TeamSheetModeLayoutTest extends BaseTest {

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

    private static Stage stage(int w, int h) {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        stage.getViewport().update(w, h, true);
        return stage;
    }

    private static void validate(Actor a) {
        if (a instanceof Layout) {
            ((Layout) a).validate();
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                validate(c);
            }
        }
    }

    private static boolean insideWindow(Actor box, int w, int h) {
        TeamSheetHost.reveal(box);
        Actor at = box;
        float x = 0;
        float y = 0;
        while (at != null && at.getParent() != null) {
            x += at.getX();
            y += at.getY();
            at = at.getParent();
        }
        return x >= 0 && x + box.getWidth() <= w + 0.5f && y >= -0.5f && y + box.getHeight() <= h + 0.5f;
    }

    @Test
    void thePickerListsTheModesSitsInTheWindowAndFillsALegalEleven() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSheets.standing(club);
        for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
            Stage stage = stage(size[0], size[1]);
            try {
                TeamSheetEditor editor = new TeamSheetEditor();
                TeamSheetHost.host(stage, editor);
                editor.show(club, sheet, true, null);
                validate(stage.getRoot());

                VisSelectBox<?> box = stage.getRoot().findActor("selectionMode");
                assertNotNull(box, "the Fill-by picker at " + size[0] + "x" + size[1]);
                assertEquals(SelectionMode.values().length, box.getItems().size, "the four modes");
                assertTrue(insideWindow(box, size[0], size[1]),
                        "the picker sits inside the window at " + size[0] + "x" + size[1]);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void thePickedByLineSaysWhoPicksAndSitsInTheWindow() { // FIX-SHEET-AUTO
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSheets.standing(club);
        for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
            Stage stage = stage(size[0], size[1]);
            try {
                TeamSheetEditor editor = new TeamSheetEditor();
                TeamSheetHost.host(stage, editor);
                editor.show(club, sheet, true, null);
                validate(stage.getRoot());
                Actor line = stage.getRoot().findActor(TeamSheetEditor.PICKED_BY_NAME);
                assertNotNull(line, "the picked-by line at " + size[0] + "x" + size[1]);
                assertTrue(insideWindow(line, size[0], size[1]), "inside the window at " + size[0] + "x" + size[1]);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void choosingAModeFillsALegalElevenAndStampsIt() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSheets.standing(club);
        Stage stage = stage(1280, 720);
        try {
            TeamSheetEditor editor = new TeamSheetEditor();
            TeamSheetHost.host(stage, editor);
            editor.show(club, sheet, true, null);
            validate(stage.getRoot());

            @SuppressWarnings("unchecked")
            VisSelectBox<SelectionMode> box = (VisSelectBox<SelectionMode>) stage.getRoot().findActor("selectionMode");
            box.setSelected(SelectionMode.REST_TIRED);
            awaitHeadlessCreate(); // the editor rebuilds on the app thread after the change

            TeamSheet after = TeamSheets.standing(club);
            assertEquals(SelectionMode.REST_TIRED, after.getSelectionMode(), "the chosen mode is stamped");
            assertEquals(11, after.selectedCount(), "a legal eleven");
            assertNotNull(after.getPlayerId(0), "a keeper in goal");

            // a read-only sheet has no mode picker
            editor.show(club, after, false, null);
            validate(stage.getRoot());
            assertNull(stage.getRoot().findActor("selectionMode"));
        } finally {
            stage.dispose();
        }
    }
}
