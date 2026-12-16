package com.rndmodgames.futtoboru.tables.squad;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.Cohesion;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC-07, headless: the player's team sheet shows the Understanding section at 1280x720 inside the window: the side
 * and each line in words, the pairs new to each other named at the start of a career; after a run of matches with
 * the same eleven the side's word rises and no pair is new.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class UnderstandingCardLayoutTest extends BaseTest {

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
    void theUnderstandingSectionShowsTheLinesAndTheNewPairs() {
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
            Actor section = stage.getRoot().findActor("understanding");
            assertNotNull(section, "the Understanding section on the player's sheet");
            assertTrue(inside(stage, section), "inside the window at 1280x720");
            VisLabel side = stage.getRoot().findActor("cohesionSide");
            assertNotNull(side, "the side's word");
            assertEquals(LanguageModLoader.getValue(Cohesion.Word.NEW.key()), side.getText().toString(),
                    "a new career: the men are new to one another");
            for (Cohesion.Line l : Cohesion.Line.values()) {
                assertNotNull(stage.getRoot().findActor("cohesion" + l.name()), "a row per line: " + l);
            }
            VisLabel pair = stage.getRoot().findActor("cohesionPair0");
            assertNotNull(pair, "a pair new to each other is named");
            assertTrue(inside(stage, pair), "the pair line inside the window");

            // fifteen matches with this eleven
            for (int n = 0; n < 15; n++) {
                Match m = new Match();
                m.setId(970_000L + n);
                m.setMatchType(Match.FRIENDLY_MATCH);
                m.setHomeClubId(club.getId());
                m.setAwayClubId(club.getId().equals(game.getAllClubs().get(0).getId())
                        ? game.getAllClubs().get(1).getId() : game.getAllClubs().get(0).getId());
                m.setIsPlayed(true);
                m.setHomeGoals(2);
                m.setAwayGoals(0);
                m.setHomeSheet(sheet.copy());
                Cohesion.afterMatch(game, m);
            }
            editor.show(club, sheet, true, null);
            validate(stage.getRoot());
            side = stage.getRoot().findActor("cohesionSide");
            assertNotNull(side);
            assertTrue(Cohesion.word(Cohesion.reading(game, club, sheet).side()).ordinal()
                    >= Cohesion.Word.KNOW.ordinal(), "the settled eleven knows each other");
            assertEquals(LanguageModLoader.getValue(Cohesion.word(Cohesion.reading(game, club, sheet).side()).key()),
                    side.getText().toString());
            assertNull(stage.getRoot().findActor("cohesionPair0"), "nobody new to anybody now");
            assertTrue(inside(stage, stage.getRoot().findActor("understanding")), "still inside the window");
        } finally {
            stage.dispose();
        }
    }
}
