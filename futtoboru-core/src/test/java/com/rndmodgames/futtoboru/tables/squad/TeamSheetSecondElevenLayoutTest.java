package com.rndmodgames.futtoboru.tables.squad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.Set;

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
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.SecondEleven;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * RES-01, headless: the player's team sheet shows the Second XI section at 1280x720 inside the window; "Pick it
 * myself" turns its places into pickers of men not in the first eleven, picking one puts him on the second sheet, and
 * "Leave it to the committee" gives it back. Another club's (read-only) sheet has no section.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class TeamSheetSecondElevenLayoutTest extends BaseTest {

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

    private static boolean inside(Stage stage, Actor a) {
        Actor at = a;
        float x = 0;
        while (at != null && at != stage.getRoot()) {
            x += at.getX();
            at = at.getParent();
        }
        return x >= 0 && x + a.getWidth() <= 1280 + 0.5f;
    }

    @Test
    void theSecondElevenSectionShowsAndThePlayerCanPickIt() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSheets.standing(club);
        Stage stage = stage();
        try {
            TeamSheetEditor editor = new TeamSheetEditor();
            editor.setFillParent(true);
            stage.addActor(editor);
            editor.setLawsDate(LocalDate.of(1888, 10, 10));
            editor.show(club, sheet, true, null);
            validate(stage.getRoot());
            Actor section = stage.getRoot().findActor("secondEleven");
            assertNotNull(section, "the Second XI section on the player's sheet");
            assertTrue(inside(stage, section), "inside the window at 1280x720");
            assertNull(stage.getRoot().findActor("secondEleven0"), "the committee picks: no pickers");

            VisTextButton toggle = stage.getRoot().findActor("secondElevenToggle");
            assertNotNull(toggle);
            toggle.toggle(); // fires the change: "Pick it myself"
            awaitHeadlessCreate();
            validate(stage.getRoot());
            assertNotNull(club.getSecondSheet(), "the player picks the second eleven now");
            VisSelectBox<?> box = stage.getRoot().findActor("secondEleven3");
            assertNotNull(box, "a picker per place");
            assertTrue(inside(stage, box), "the picker inside the window");
            Set<Long> first = Set.copyOf(TeamSheets.peek(club).selectedIds());
            Object pick = null;
            for (Object item : box.getItems()) {
                Long id = ((TeamSheetEditor.Choice) item).id;
                assertFalse(id != null && first.contains(id) && !club.getSecondSheet().isSelected(id),
                        "a first-eleven man is not offered");
                if (id != null && !club.getSecondSheet().isSelected(id)) {
                    pick = item;
                }
            }
            if (pick != null) {
                @SuppressWarnings("unchecked")
                VisSelectBox<Object> b = (VisSelectBox<Object>) box;
                b.setSelected(pick);
                awaitHeadlessCreate();
                assertTrue(club.getSecondSheet().isSelected(((TeamSheetEditor.Choice) pick).id));
            }
            for (Long id : club.getSecondSheet().selectedIds()) {
                assertFalse(TeamSheets.standing(club).isSelected(id), "never on both sheets");
            }

            toggle = stage.getRoot().findActor("secondElevenToggle");
            toggle.toggle(); // "Leave it to the committee"
            awaitHeadlessCreate();
            assertNull(club.getSecondSheet());
            assertTrue(SecondEleven.preview(club, LocalDate.of(1888, 10, 13)).selectedCount() > 0);

            // another club's sheet: no section
            editor.show(club, sheet, false, null);
            validate(stage.getRoot());
            assertNull(stage.getRoot().findActor("secondEleven"));
        } finally {
            stage.dispose();
        }
    }
}
