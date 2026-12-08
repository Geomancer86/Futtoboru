package com.rndmodgames.futtoboru.tables.competitions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.ui.UiTheme;

/** GP-08a, headless at 1280x720 and 960x540: the Statistics view of a division shows its sections inside the stage. */
class LeagueStatsLayoutTest extends BaseTest {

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
    void theStatisticsViewShowsItsSectionsInsideTheStage() {
        EngineTestWorld w = new EngineTestWorld(application, 4);
        long pid = 5000;
        for (Club c : w.clubs) {
            c.getPlayers().get(0).setId(++pid);
            c.getPlayers().get(0).getPerson().setName("Player");
            c.getPlayers().get(0).getPerson().setLastname("Number" + pid);
        }
        for (int i = 0; i < 4; i++) {
            Club h = w.club(i);
            Club a = w.club((i + 1) % 4);
            Match m = w.leagueMatch(h, a);
            EngineTestWorld.score(m, 2, 1);
            m.setAttendance(3000 + 500 * i);
            m.setHomeScorerIds(new ArrayList<>(List.of(h.getPlayers().get(0).getId(), h.getPlayers().get(0).getId())));
            h.getPlayedMatches().add(m);
            a.getPlayedMatches().add(m);
        }
        for (float[] size : SIZES) {
            Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                    (proxy, method, args) -> defaultOf(method.getReturnType()));
            Stage stage = new Stage(new ScreenViewport(), batch);
            try {
                ((ScreenViewport) stage.getViewport()).update((int) size[0], (int) size[1], true);
                LeagueDetailScreenTable screen = new LeagueDetailScreenTable(application);
                screen.setSelectedLeague(w.league);
                screen.setStatsView(true);
                float gap = UiTheme.size("game.gap");
                Table root = new Table();
                root.setFillParent(true);
                root.add(screen).grow().top().pad(gap).padLeft(UiTheme.size("game.nav.w") + 3 * gap);
                stage.addActor(root);
                for (int i = 0; i < 4; i++) {
                    validate(stage.getRoot());
                }
                String where = (int) size[0] + "x" + (int) size[1];
                assertNotNull(find(screen, LeagueDetailScreenTable.VIEW_STATS_NAME), where);
                Table scorers = (Table) find(screen, LeagueStatsView.SCORERS_NAME);
                assertNotNull(scorers, where + ": scorers");
                assertEquals(4, scorers.getRows() - 1, where + ": four scorers under the header");
                assertEquals(4, ((Table) find(screen, LeagueStatsView.FORM_NAME)).getRows(), where + ": a line a club");
                Actor crowds = find(screen, LeagueStatsView.CROWDS_NAME);
                assertNotNull(crowds, where);
                assertNull(find(screen, LeagueStatsView.DISCIPLINE_NAME), where + ": no fouls stored, hidden");
                assertTrue(crowds.localToStageCoordinates(new Vector2()).y
                        < scorers.localToStageCoordinates(new Vector2()).y, where + ": crowds below scorers");
                check(screen, stage.getViewport().getWorldWidth(), where);
            } finally {
                stage.dispose();
            }
        }
    }

    /** GP-08b: the per-team table of a 22-club division fits 960x540, and a heading click sorts it */
    @Test
    void theTeamTableOfAFullDivisionFitsAndSorts() {
        EngineTestWorld w = new EngineTestWorld(application, 22);
        for (int i = 0; i < 22; i++) {
            Club h = w.club(i);
            Club a = w.club((i + 1) % 22);
            Match m = w.leagueMatch(h, a);
            EngineTestWorld.score(m, i % 4, 1);
            h.getPlayedMatches().add(m);
            a.getPlayedMatches().add(m);
        }
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        try {
            ((ScreenViewport) stage.getViewport()).update(960, 540, true);
            LeagueDetailScreenTable screen = new LeagueDetailScreenTable(application);
            screen.setSelectedLeague(w.league);
            screen.setStatsView(true);
            float gap = UiTheme.size("game.gap");
            Table root = new Table();
            root.setFillParent(true);
            root.add(screen).grow().top().pad(gap).padLeft(UiTheme.size("game.nav.w") + 3 * gap);
            stage.addActor(root);
            for (int i = 0; i < 4; i++) {
                validate(stage.getRoot());
            }
            Table teams = (Table) find(screen, LeagueStatsView.TEAMS_NAME);
            assertNotNull(teams);
            assertEquals(23, teams.getRows(), "a heading line and a line a club");
            assertNull(find(screen, LeagueStatsView.SORT_PREFIX + "CAUTIONS"), "no cautions before the era has cards");
            check(screen, stage.getViewport().getWorldWidth(), "960x540");
            LeagueStatsView view = (LeagueStatsView) find(screen, LeagueStatsView.NAME);
            view.sortBy(LeagueTeamStats.Col.GOALS_FOR);
            assertEquals(LeagueTeamStats.Col.GOALS_FOR, view.sortedBy());
            for (int i = 0; i < 4; i++) {
                validate(stage.getRoot());
            }
            assertEquals(23, ((Table) find(screen, LeagueStatsView.TEAMS_NAME)).getRows());
            check(screen, stage.getViewport().getWorldWidth(), "960x540 sorted");
        } finally {
            stage.dispose();
        }
    }

    private static Actor find(Actor root, String name) {
        if (name.equals(root.getName())) {
            return root;
        }
        if (root instanceof Group) {
            for (Actor c : ((Group) root).getChildren()) {
                Actor f = find(c, name);
                if (f != null) {
                    return f;
                }
            }
        }
        return null;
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
