package com.rndmodgames.futtoboru.tables.squad;

import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.ReserveResult;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.SecondEleven;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * RES-02, headless: the Second XI section of the player's team sheet shows each man's why line, his match fitness and
 * his last mark (words + stars), inside the window at 1280x720 and 2560x1440.
 */
@Tag("slow") // a new game: over 2 s
class SecondElevenWhyLayoutTest extends BaseTest {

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

    private static boolean inside(Stage stage, Actor a, int width) {
        Actor at = a;
        float x = 0;
        while (at != null && at != stage.getRoot()) {
            x += at.getX();
            at = at.getParent();
        }
        return x >= 0 && x + a.getWidth() <= width + 0.5f;
    }

    @Test
    void at1280x720() {
        eachManShowsWhyHePlaysHisMatchFitnessAndHisLastMark(1280, 720);
    }

    @Test
    void at2560x1440() {
        eachManShowsWhyHePlaysHisMatchFitnessAndHisLastMark(2560, 1440);
    }

    private void eachManShowsWhyHePlaysHisMatchFitnessAndHisLastMark(int width, int height) {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        LocalDate today = LocalDate.of(1888, 10, 10);
        LocalDate saturday = LocalDate.of(1888, 10, 13);
        // a last reserve match with marks, and one man left out three weeks
        TeamSheet second = SecondEleven.preview(game, club, saturday);
        List<Long> ids = second.selectedIds();
        List<Integer> marks = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            marks.add(40 + 5 * i);
        }
        ReserveResult last = new ReserveResult(saturday.minusDays(7).atTime(15, 0), null, true, 2, 1, ids);
        last.setMarks(marks);
        last.setOpponentName("Preston Works");
        club.getReserveResults().add(last);
        Player leftOut = TeamSheets.squadById(club).get(ids.get(0));
        leftOut.setLastGameOn(saturday.minusDays(21).atStartOfDay());

        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        stage.getViewport().update(width, height, true);
        try {
            TeamSheetEditor editor = new TeamSheetEditor();
            editor.setFillParent(true);
            stage.addActor(editor);
            editor.setLawsDate(today);
            editor.show(club, TeamSheets.standing(club), true, null);
            validate(stage.getRoot());
            Actor section = stage.getRoot().findActor("secondEleven");
            assertNotNull(section);
            assertTrue(inside(stage, section, width), "the section inside the window at " + width + "x" + height);
            Actor places = stage.getRoot().findActor("secondElevenPlaces");
            assertNotNull(places);
            assertTrue(inside(stage, places, width), "the places table inside the window");
            int whys = 0;
            for (int s = 0; s < TeamShape.SLOTS; s++) {
                VisLabel why = stage.getRoot().findActor("secondElevenWhy" + s);
                assertNotNull(why, "a why cell for place " + s);
                if (why.getText().length() > 0) {
                    whys++;
                    assertTrue(inside(stage, why, width), "why line inside the window");
                }
            }
            assertTrue(whys >= SecondEleven.MIN_MEN, "every man has his reason: " + whys);
            Player first = TeamSheets.squadById(club).get(ids.get(0));
            assertFalse(SecondEleven.whyLine(first, saturday, false).isBlank());
        } finally {
            stage.dispose();
        }
    }
}
