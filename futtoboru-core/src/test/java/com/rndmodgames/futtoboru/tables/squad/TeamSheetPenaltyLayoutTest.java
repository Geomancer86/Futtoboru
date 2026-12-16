package com.rndmodgames.futtoboru.tables.squad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDate;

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
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * MATCH-05, headless: the team sheet shows a "Penalty kicks" picker only under the 1891 laws; it lists the eleven,
 * sits inside the window at 1280x720, and choosing a man names him on the sheet.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class TeamSheetPenaltyLayoutTest extends BaseTest {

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

    private static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        stage.getViewport().update(1280, 720, true);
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

    @Test
    void thePickerShowsOnlyUnderThe1891LawsAndNamesTheMan() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSheets.standing(club);
        Stage stage = stage();
        try {
            TeamSheetEditor editor = new TeamSheetEditor();
            TeamSheetHost.host(stage, editor);

            editor.setLawsDate(LocalDate.of(1888, 12, 8));
            editor.show(club, sheet, true, null);
            validate(stage.getRoot());
            assertFalse(editor.showsPenaltyTaker());
            assertNull(stage.getRoot().findActor("penaltyTaker"), "no picker before the laws have the kick");

            editor.setLawsDate(LocalDate.of(1891, 12, 5));
            editor.show(club, sheet, true, null);
            validate(stage.getRoot());
            assertTrue(editor.showsPenaltyTaker());
            VisSelectBox<?> box = stage.getRoot().findActor("penaltyTaker");
            assertNotNull(box, "the picker under the 1891 laws");
            assertEquals(sheet.selectedCount() + 1, box.getItems().size, "the eleven and the best on the day");
            TeamSheetHost.reveal(box);
            Actor at = box;
            float x = 0;
            float y = 0;
            while (at != null && at != stage.getRoot()) {
                x += at.getX();
                y += at.getY();
                at = at.getParent();
            }
            assertTrue(x >= 0 && x + box.getWidth() <= 1280 + 0.5f && y >= -0.5f && y + box.getHeight() <= 720.5f,
                    "inside the window: " + x + "," + y);

            // choosing a man names him on the sheet
            Long man = sheet.selectedIds().get(2);
            @SuppressWarnings("unchecked")
            VisSelectBox<Object> b = (VisSelectBox<Object>) box;
            for (Object item : b.getItems()) {
                if (man.equals(((TeamSheetEditor.Choice) item).id)) {
                    b.setSelected(item);
                }
            }
            assertEquals(man, sheet.getPenaltyTakerId());
            awaitHeadlessCreate(); // the editor's rebuild after the change runs on the app thread first

            // a read-only sheet names the man in a label, no picker
            editor.show(club, sheet, false, null);
            validate(stage.getRoot());
            assertNull(stage.getRoot().findActor("penaltyTaker"));
        } finally {
            stage.dispose();
        }
    }
}
