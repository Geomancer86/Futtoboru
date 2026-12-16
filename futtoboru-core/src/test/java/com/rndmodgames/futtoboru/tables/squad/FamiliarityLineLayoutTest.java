package com.rndmodgames.futtoboru.tables.squad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.Familiarity;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC-06, headless: the player's team sheet shows the Familiarity line on the tactics card at 1280x720 inside the
 * window, "new to it" at the start of a career, its word rising after matches at the plan; the hover names every layer.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class FamiliarityLineLayoutTest extends BaseTest {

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
    void theTacticsCardShowsHowWellTheClubKnowsItsPlan() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSheets.standing(club);
        Stage stage = stage();
        try {
            TeamSheetEditor editor = new TeamSheetEditor();
            editor.setFillParent(true);
            stage.addActor(editor);
            editor.setGame(game);
            editor.setLawsDate(LocalDate.of(1888, 10, 10));
            editor.show(club, sheet, true, null);
            validate(stage.getRoot());
            Actor line = stage.getRoot().findActor(FamiliarityLine.NAME);
            assertNotNull(line, "the Familiarity line on the player's sheet");
            assertTrue(inside(stage, line), "inside the window at 1280x720");
            VisLabel word = stage.getRoot().findActor(FamiliarityLine.WORD_NAME);
            assertEquals(LanguageModLoader.getValue(Familiarity.Word.NEW.key()), word.getText().toString(),
                    "a new career: the plan is new to them");
            String hover = FamiliarityLine.layersText(Familiarity.reading(game, club, sheet.getTactic()));
            for (Familiarity.Layer l : Familiarity.Layer.values()) {
                assertTrue(hover.contains(LanguageModLoader.getValue(l.key())), "the hover names " + l);
            }

            for (int n = 0; n < 6; n++) {
                Familiarity.practise(game, club, 1.0); // six matches' worth at the plan in force
            }
            editor.show(club, sheet, true, null);
            validate(stage.getRoot());
            word = stage.getRoot().findActor(FamiliarityLine.WORD_NAME);
            assertEquals(LanguageModLoader.getValue(Familiarity.Word.KNOWS.key()), word.getText().toString(),
                    "six matches' worth: knows it well");
            assertTrue(inside(stage, stage.getRoot().findActor(FamiliarityLine.NAME)), "still inside the window");        } finally {
            stage.dispose();
        }
    }
}
