package com.rndmodgames.futtoboru.tables.squad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.TeamSelector;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC65-04, headless: the Squad screen's team sheet with a 1965 shape (4-2-4, laws of 1965-66) at 1280x720 and
 * 960x540: the shape box offers and shows the 4-2-4, the places read in the 1965 words (a wing-half is "Midfield"), the
 * eleven men pickers (and the captain box) are filled and sit inside the window's width.
 */
@Tag("slow")
class TeamSheet1965LayoutTest extends BaseTest {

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

    private static void collect(Actor a, List<Actor> out) {
        out.add(a);
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                collect(c, out);
            }
        }
    }

    private static float stageX(Actor a) {
        float x = 0;
        for (Actor at = a; at != null && at.getParent() != null; at = at.getParent()) {
            x += at.getX();
        }
        return x;
    }

    @Test
    void aFourTwoFourSheetOf1965FitsAt1280x720And960x540() {
        application.setSeed(1965L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSelector.pick(club.getId(), TeamShape.FOUR_TWO_FOUR, ClubStyle.COMBINATION,
                TeamSheets.available(club), null);
        assertEquals(TeamShape.SLOTS, sheet.selectedCount(), "the 1888 squad fills the 4-2-4");
        // POS-c: the 4-2-4's slots read the modern places in 1965 (a holding and a central midfielder, two strikers)
        String midfield = LanguageModLoader.getValue("position_place_dm");
        String centre = LanguageModLoader.getValue("position_place_cm");
        String striker = LanguageModLoader.getValue("position_place_st");
        for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
            Stage stage = stage(size[0], size[1]);
            try {
                TeamSheetEditor editor = new TeamSheetEditor();
                editor.setFillParent(true);
                stage.addActor(editor);
                editor.setLawsDate(LocalDate.of(1965, 9, 4));
                editor.setGame(game);
                editor.show(club, sheet, true, null);
                validate(stage.getRoot());

                List<Actor> all = new ArrayList<>();
                collect(stage.getRoot(), all);
                VisSelectBox<?> shapeBox = null;
                int menBoxes = 0;
                int midfieldLabels = 0;
                int strikerLabels = 0;
                for (Actor a : all) {
                    if (a instanceof VisSelectBox<?> box && box.getSelected() instanceof TeamShape) {
                        shapeBox = box;
                    } else if (a instanceof VisSelectBox<?> box && box.getSelected() instanceof TeamSheetEditor.Choice c
                            && c.id != null && sheet.isSelected(c.id)) {
                        menBoxes++;
                        float x = stageX(a);
                        assertTrue(x >= -0.5f && x + a.getWidth() <= size[0] + 0.5f,
                                size[0] + "x" + size[1] + ": a man picker inside the width: " + x + "+" + a.getWidth());
                    } else if (a instanceof Label l) {
                        String text = l.getText().toString();
                        midfieldLabels += text.equals(midfield) || text.equals(centre) ? 1 : 0;
                        strikerLabels += text.equals(striker) ? 1 : 0;
                    }
                }
                assertNotNull(shapeBox, "the shape box");
                assertEquals(TeamShape.FOUR_TWO_FOUR, shapeBox.getSelected());
                assertTrue(java.util.Arrays.asList(shapeBox.getItems().toArray()).contains(TeamShape.FOUR_THREE_THREE), "1965 offers the 4-3-3");
                assertTrue(!java.util.Arrays.asList(shapeBox.getItems().toArray()).contains(TeamShape.FOUR_FOUR_TWO), "no 4-4-2 before 1966-67");
                float sx = stageX(shapeBox);
                assertTrue(sx >= -0.5f && sx + shapeBox.getWidth() <= size[0] + 0.5f, "the shape box inside the width");
                assertTrue(menBoxes >= TeamShape.SLOTS, "eleven men pickers (and the captain): " + menBoxes);
                assertTrue(midfieldLabels >= 2, "the two wing-halves read the modern midfield places in 1965: " + midfieldLabels);
                assertTrue(strikerLabels >= 2, "two strikers: " + strikerLabels);
            } finally {
                stage.dispose();
            }
        }
    }
}
