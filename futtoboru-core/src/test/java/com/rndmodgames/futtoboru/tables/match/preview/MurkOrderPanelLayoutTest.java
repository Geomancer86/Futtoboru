package com.rndmodgames.futtoboru.tables.match.preview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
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
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.MurkOrder;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.MurkOrders;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ORD-FOG, headless (a no-op GL and batch): the orders card's murk order in the game's content panel at 1280x720 and
 * 2560x1440 (UI scale 1 and 2): the order's box, the forecast in a word and stars, the captain's answer (what the
 * choice costs); inside the panel; no raw key; a pick goes on the sheet.
 */
class MurkOrderPanelLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 2560, 1440, 2 }, { 2560, 1440, 1 } };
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
    void theMurkOrderShowsTheForecastAndTheCostAndFits() {
        GameOptions.reset();
        TeamSheet sheet = new TeamSheet(1L, TeamShape.TWO_THREE_FIVE, ClubStyle.DRIBBLING);
        for (float[] size : SIZES) {
            for (double murk : new double[] { 0, 0.6, 1 }) {
                Stage stage = stage(size);
                try {
                    String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x, murk " + murk;
                    int[] changed = { 0 };
                    VisTable card = new VisTable(true);
                    card.setBackground(com.rndmodgames.futtoboru.tables.competitions.CompetitionUi.card());
                    card.add(MurkOrderPanel.panel(sheet, murk, 1, () -> changed[0]++)).colspan(2).left().row();
                    Table panel = panel(stage);
                    panel.add(card).center().top();
                    settle(stage);
                    String all = text(card);
                    assertTrue(all.contains(LanguageModLoader.getValue("orders_murk")), where + ": " + all);
                    assertTrue(all.contains(LanguageModLoader.getValue("murk_forecast")), where);
                    assertTrue(all.contains(LanguageModLoader.getValue(MurkOrders.wordKey(murk))), where + ": " + all);
                    assertEquals(1, named(card, MurkOrderPanel.FORECAST_NAME).size(), where);
                    assertEquals(1, collect(named(card, MurkOrderPanel.FORECAST_NAME).get(0), StarRating.class).size(),
                            where + ": the forecast in stars");
                    Label cost = (Label) named(card, MurkOrderPanel.COST_NAME).get(0);
                    assertEquals(LanguageModLoader.getValue(MurkOrders.costKey(sheet.getMurkOrder(), 1, murk)),
                            cost.getText().toString(), where);
                    for (Label l : collect(card, Label.class)) {
                        assertFalse(RAW.matcher(l.getText().toString()).find(), where + ": raw key " + l.getText());
                    }
                    float[] p = bounds(panel);
                    for (Actor a : collect(card, Actor.class)) {
                        if (!a.isVisible() || a.getWidth() <= 0) {
                            continue;
                        }
                        float[] b = bounds(a);
                        assertTrue(b[0] >= p[0] - EPS && b[2] <= p[2] + EPS, where + ": " + a + " spans " + b[0]
                                + ".." + b[2] + " outside " + p[0] + ".." + p[2]);
                    }
                    assertTrue(((Layout) card).getPrefWidth() <= p[2] - p[0] + EPS, where + ": the card is too wide");
                    // the player's pick goes on the sheet
                    @SuppressWarnings("unchecked")
                    VisSelectBox<MurkOrder> box = (VisSelectBox<MurkOrder>) named(card, MurkOrderPanel.BOX_NAME).get(0);
                    assertEquals(sheet.getMurkOrder(), box.getSelected());
                    MurkOrder next = MurkOrder.values()[(box.getSelected().ordinal() + 1) % MurkOrder.values().length];
                    box.setSelected(next);
                    assertEquals(next, sheet.getMurkOrder(), where);
                    assertEquals(1, changed[0], where);
                } finally {
                    stage.dispose();
                }
            }
        }
        sheet.setMurkOrder(MurkOrder.CAPTAIN);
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

    /** the game's content panel: the stage less the navigation and the gaps */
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
