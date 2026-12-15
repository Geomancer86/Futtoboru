package com.rndmodgames.futtoboru.tables.competitions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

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
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * FIX-NAC67-G (NAC67-19/21), headless (a no-op GL and batch) at 1280x720 and 960x540: the page of a stage league with
 * no clubs of its own (the Reclasificatorio) counts and tables the clubs of its edition; once decided it says so above
 * its final table; every label inside the stage.
 */
class LeagueStageLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final float[][] SIZES = { { 1280, 720 }, { 960, 540 } };
    private static boolean loadedVisUi;

    @BeforeAll
    static void noOpGl() {
        GL20 gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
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

    private static Object defaultOf(Class<?> type) {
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
        if (type == double.class) {
            return 0d;
        }
        if (type == String.class) {
            return "";
        }
        return null;
    }

    @Test
    void aStageLeagueShowsItsEditionsClubsAndItsFinalTable() {
        EngineTestWorld w = new EngineTestWorld(application, 6);
        w.game.setGameDate(java.time.LocalDateTime.of(1967, 12, 20, 9, 0));
        com.rndmodgames.futtoboru.data.League stageLeague = new com.rndmodgames.futtoboru.data.League();
        stageLeague.setName("Test Stage");
        stageLeague.setDataId("test-stage-layout");
        stageLeague.setLeagueClubs(new ArrayList<>());
        com.rndmodgames.futtoboru.data.Competition record = new com.rndmodgames.futtoboru.data.Competition();
        record.setId(w.game.getIdAllocator().nextId());
        record.setName("Test Stage");
        record.setDataId("test-stage-layout");
        com.rndmodgames.futtoboru.data.CompetitionEdition ed = new com.rndmodgames.futtoboru.data.CompetitionEdition();
        ed.setName("Test Stage 1967");
        List<Long> ids = new ArrayList<>();
        List<com.rndmodgames.futtoboru.data.LeagueStandingRow> rows = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            ids.add(w.club(i).getId());
            rows.add(com.rndmodgames.futtoboru.data.LeagueStandingRow.of(i + 1, w.club(i).getId(), 10, 5, 0, 5, 12, 10,
                    20 - 2 * i));
        }
        ed.getParticipantClubsIds().addAll(ids);
        com.rndmodgames.futtoboru.data.CupSection table = new com.rndmodgames.futtoboru.data.CupSection(1, ids, 2, 3);
        table.setRows(rows);
        ed.setSections(new ArrayList<>(List.of(table)));
        ed.setFinalStandings(new ArrayList<>(rows));
        ed.setChampionsId(w.club(0).getId());
        record.setEditions(new ArrayList<>(List.of(ed)));
        w.game.getAllLeagues().add(record);
        for (float[] size : SIZES) {
            Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                    (proxy, method, args) -> defaultOf(method.getReturnType()));
            Stage stage = new Stage(new ScreenViewport(), batch);
            try {
                ((ScreenViewport) stage.getViewport()).update((int) size[0], (int) size[1], true);
                LeagueDetailScreenTable screen = new LeagueDetailScreenTable(application);
                screen.setSelectedLeague(stageLeague);
                float gap = UiTheme.size("game.gap");
                Table root = new Table();
                root.setFillParent(true);
                root.add(screen).grow().top().pad(gap).padLeft(UiTheme.size("game.nav.w") + 3 * gap);
                stage.addActor(root);
                for (int i = 0; i < 4; i++) {
                    validate(stage.getRoot());
                }
                String where = (int) size[0] + "x" + (int) size[1];
                List<Actor> tables = named(screen, LeagueDetailScreenTable.STANDINGS_NAME);
                assertEquals(1, tables.size(), where + ": one table");
                assertEquals(7, ((Table) tables.get(0)).getChildren().size, where + ": header + its 6 clubs");
                assertEquals(1, named(screen, LeagueDetailScreenTable.STAGE_FINAL_NAME).size(), where + ": decided");
                String count = com.rndmodgames.localization.LanguageModLoader.format("league_clubs", 6);
                assertTrue(texts(screen).stream().anyMatch(t -> t.contains(count)), where + ": its 6 clubs, not 0");
                check(screen, stage.getViewport().getWorldWidth(), where);
            } finally {
                stage.dispose();
            }
        }
    }

    private static List<String> texts(Actor a) {
        List<String> out = new ArrayList<>();
        if (a instanceof Label) {
            out.add(((Label) a).getText().toString());
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                out.addAll(texts(c));
            }
        }
        return out;
    }

    private static List<Actor> named(Actor root, String name) {
        List<Actor> out = new ArrayList<>();
        collect(root, name, out);
        return out;
    }

    private static void collect(Actor a, String name, List<Actor> out) {
        if (name.equals(a.getName())) {
            out.add(a);
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                collect(c, name, out);
            }
        }
    }

    private static void validate(Actor actor) {
        if (actor instanceof Layout) {
            ((Layout) actor).invalidate();
            ((Layout) actor).validate();
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                validate(child);
            }
        }
    }

    private static void check(Actor actor, float width, String where) {
        if (actor instanceof Label && actor.isVisible()) {
            float left = actor.localToStageCoordinates(new Vector2(0, 0)).x;
            assertTrue(left + actor.getWidth() <= width + EPS, where + ": " + ((Label) actor).getText()
                    + " runs past the side (" + (left + actor.getWidth()) + " > " + width + ")");
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                check(child, width, where);
            }
        }
    }
}
