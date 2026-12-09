package com.rndmodgames.futtoboru.tables.match.preview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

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
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.matchday.ScoutOrders;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-03a, headless (a no-op GL and batch): the preview's chief scout card in the game's content panel at 960x540 and
 * 1280x720: the order button first, then his dated report (shape, form, the men he fears in words and stars); the card
 * inside the panel, no raw key, nothing at all for a club without a chief scout.
 */
class ScoutCardLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final float[][] SIZES = { { 960, 540, 1 }, { 1280, 720, 1 } };
    private static final Pattern RAW = Pattern.compile("[a-z]+_[a-z_0-9]+|\\{\\d\\}");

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
    void theCardOffersTheOrderThenShowsTheReportAndFits() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Club away = world.club(1);
        home.setName("Preston North End Football and Athletic Club");
        away.setName("Everton");
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(home.getId());
        world.game.setOwner(owner);
        Match match = world.leagueMatch(home, away);
        LocalDateTime day = world.game.getGameDate().plusDays(10);
        match.setMatchDateTime(day);
        RandomSource root = application.random();
        assertNull(ScoutCard.card(world.game, match, root, null), "no chief scout, no card");

        Profession p = DatabaseLoader.getInstance().getProfessionByDataId(Profession.CHIEF_SCOUT);
        Person man = StaffRoles.generate(world.game, home, p, world.game.getGameDate(), root, "test:scout");
        man.setJudgement(new StaffJudgement(14, 14, 14, 14, null, Collections.emptyList()));
        man.setCurrentClubId(home.getId());
        home.setStaffId(p.getId(), man.getId());

        for (float[] size : SIZES) {
            String where = (int) size[0] + "x" + (int) size[1];
            world.game.getScoutOrders().clear();
            Stage stage = stage(size);
            try {
                VisTable card = ScoutCard.card(world.game, match, root, null);
                assertNotNull(card, where);
                Table panel = panel(stage);
                panel.add(card).center().top();
                settle(stage);
                assertTrue(text(card).contains(LanguageModLoader.getValue("scout_card_heading")), where);
                List<Actor> button = named(card, ScoutCard.ORDER_NAME);
                assertEquals(1, button.size(), where + ": the order button");
                ((VisTextButton) button.get(0)).toggle();
                assertTrue(ScoutOrders.openOrder(world.game, home.getId()) != null, where);
                check(card, panel, where + " (offer)");
            } finally {
                stage.dispose();
            }
            // after the report
            ScoutOrders.daily(world.game, world.game.getGameDate().plusDays(ScoutOrders.REPORT_DAYS), root);
            stage = stage(size);
            try {
                VisTable card = ScoutCard.card(world.game, match, root, null);
                Table panel = panel(stage);
                panel.add(card).center().top();
                settle(stage);
                assertTrue(named(card, ScoutCard.LINE_NAME).size() >= 3, where + ": report lines " + text(card) + world.game.getScoutOrders().size() + " " + (world.game.getScoutOrders().isEmpty() ? "" : world.game.getScoutOrders().get(0).getReports() + " " + world.game.getScoutOrders().get(0).isDone()));
                check(card, panel, where + " (report)");
            } finally {
                stage.dispose();
            }
        }
    }

    private static void check(VisTable card, Table panel, String where) {
        for (Label l : collect(card, Label.class)) {
            assertFalse(RAW.matcher(l.getText().toString()).find(), where + ": raw key " + l.getText());
        }
        float[] p = bounds(panel);
        for (Actor a : collect(card, Actor.class)) {
            if (!a.isVisible() || a.getWidth() <= 0) {
                continue;
            }
            float[] b = bounds(a);
            assertTrue(b[0] >= p[0] - EPS && b[2] <= p[2] + EPS,
                    where + ": " + a + " spans " + b[0] + ".." + b[2] + " outside " + p[0] + ".." + p[2]);
        }
        assertTrue(((Layout) card).getPrefWidth() <= p[2] - p[0] + EPS, where + ": the card is too wide");
    }

    private static Stage stage(float[] size) {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        ScreenViewport viewport = (ScreenViewport) stage.getViewport();
        viewport.setUnitsPerPixel(1f / size[2]);
        viewport.update((int) size[0], (int) size[1], true);
        return stage;
    }

    private static Table panel(Stage stage) {
        float gap = UiTheme.size("game.gap");
        Table root = new Table();
        root.setFillParent(true);
        Table panel = new Table();
        root.add(panel).grow().pad(gap).padLeft(UiTheme.size("game.nav.w") + 3 * gap);
        stage.addActor(root);
        return panel;
    }

    private static void settle(Stage stage) {
        for (int i = 0; i < 4; i++) {
            validate(stage.getRoot());
        }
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

    private static String text(Group root) {
        StringBuilder sb = new StringBuilder();
        for (Label l : collect(root, Label.class)) {
            sb.append(l.getText()).append(' ');
        }
        return sb.toString();
    }

    private static List<Actor> named(Group root, String name) {
        List<Actor> out = new ArrayList<>();
        for (Actor a : collect(root, Actor.class)) {
            if (name.equals(a.getName())) {
                out.add(a);
            }
        }
        return out;
    }

    private static <T> List<T> collect(Actor actor, Class<T> type) {
        List<T> out = new ArrayList<>();
        collect(actor, type, out);
        return out;
    }

    private static <T> void collect(Actor actor, Class<T> type, List<T> out) {
        if (type.isInstance(actor)) {
            out.add(type.cast(actor));
        }
        if (actor instanceof Group) {
            for (Actor c : ((Group) actor).getChildren()) {
                collect(c, type, out);
            }
        }
    }

    private static float[] bounds(Actor actor) {
        Vector2 lo = actor.localToStageCoordinates(new Vector2(0, 0));
        Vector2 hi = actor.localToStageCoordinates(new Vector2(actor.getWidth(), actor.getHeight()));
        return new float[] { lo.x, lo.y, hi.x, hi.y };
    }
}
