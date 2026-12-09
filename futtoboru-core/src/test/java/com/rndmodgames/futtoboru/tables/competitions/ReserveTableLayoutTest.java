package com.rndmodgames.futtoboru.tables.competitions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ReserveFixtureResult;
import com.rndmodgames.futtoboru.engine.team.ReserveCompetitions;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.squad.TeamSheetEditor;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * RES-03b, headless: the competitions screen shows the season's reserve editions as tables (the player's second eleven
 * on its own row) and the second-eleven panel names the competition and the place, inside a 1280x720 window.
 */
@Tag("slow") // a new game and two screens: over 2 s
class ReserveTableLayoutTest extends BaseTest {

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

    private static boolean inside(Actor a) {
        Actor at = a;
        float x = 0;
        while (at != null) {
            x += at.getX();
            at = at.getParent();
        }
        return x >= 0 && x + a.getWidth() <= 1280 + 0.5f;
    }

    private static boolean hasText(Actor a, String part) {
        if (a instanceof Label && ((Label) a).getText().toString().contains(part)) {
            return true;
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                if (hasText(c, part)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    void theCompetitionsScreenAndTheSecondElevenPanelShowTheReserveEdition() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        LocalDate day = LocalDate.of(1891, 10, 10);
        game.setGameDate(day.atTime(9, 0));
        Club preston = game.getCurrentClub();
        game.getReserveFixtures().add(new ReserveFixtureResult("lancashire-combination-1891-92", "1891-09-05",
                "preston-north-end:reserves", "hindley", 2, 0));
        NoGl.install();
        boolean loadedVisUi = false;
        Stage stage = stage();
        try {
            if (!VisUI.isLoaded()) {
                VisUI.load(Gdx.files.internal("skin/tixel.json"));
                loadedVisUi = true;
            }
            // the competitions screen's section
            VisTable section = ReserveTableCard.section(game, day);
            assertNotNull(section, "the 1891-92 editions with a club's second eleven");
            stage.addActor(section);
            validate(stage.getRoot());
            assertEquals("reserveCompetitions", section.getName());
            assertNotNull(section.findActor("reserveTable_lancashire-combination-1891-92"));
            assertNotNull(section.findActor("reserveTable_the-combination-1891-92"));
            assertTrue(hasText(section, "Preston North End Reserves"), "the player's second eleven is in the table");
            assertTrue(hasText(section, "Hindley"), "a local side is in the table");
            assertTrue(inside(section), "inside the window at 1280x720");
            // the second-eleven panel names the competition and the place
            TeamSheetEditor editor = new TeamSheetEditor();
            editor.setFillParent(true);
            stage.addActor(editor);
            editor.setLawsDate(day);
            editor.setGame(game);
            editor.show(preston, TeamSheets.standing(preston), true, null);
            validate(stage.getRoot());
            Actor line = stage.getRoot().findActor("secondElevenCompetition");
            assertNotNull(line, "the competition line under the Second XI");
            assertTrue(((Label) line).getText().toString().contains("Lancashire Combination: 1 of 9"),
                    ((Label) line).getText().toString());
            assertTrue(inside(line));
        } finally {
            stage.dispose();
            if (loadedVisUi) {
                VisUI.dispose(false);
            }
            NoGl.uninstall();
        }
    }
}
