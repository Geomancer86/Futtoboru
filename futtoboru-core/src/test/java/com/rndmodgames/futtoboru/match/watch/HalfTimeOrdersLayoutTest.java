package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.I18NBundle;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine.OrderState;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ECS-CMD, headless: the half-time panel with the orders for the second half at 1280x720 and 2560x1440 (UI scale 1 and
 * 2), in each of the four bundles. It stays inside the window over the pitch with the talk under it, no button's words
 * are cut, every order carries its why, and the shapes and instructions their stars and word (a style none). Building
 * and refreshing the panel gives no order.
 */
class HalfTimeOrdersLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 2560, 1440, 2 } };
    private static final String[] BUNDLES = { "en_uk", "en_us", "sp_la", "sp_sp" };
    private static boolean loadedVisUi;
    private static I18NBundle previous;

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
        previous = LanguageModLoader.baseBundle;
    }

    @AfterAll
    static void dropGl() {
        LanguageModLoader.setBundle(previous);
        if (loadedVisUi) {
            VisUI.dispose(false);
        }
        Gdx.gl = null;
        Gdx.gl20 = null;
    }

    private static void load(String language) throws Exception {
        File dir = new File(HalfTimeOrdersLayoutTest.class.getResource("/mods/language/BaseBundle_en_us.properties")
                .toURI()).getParentFile();
        LanguageModLoader.setBundle(I18NBundle.createBundle(new FileHandle(new File(dir, "BaseBundle")),
                new Locale(language)));
    }

    @Test
    void theHalfTimeOrdersFitOverThePitchInEveryBundle() throws Exception {
        for (String bundle : BUNDLES) {
            load(bundle);
            for (float[] size : SIZES) {
                Stage stage = stage(size);
                try {
                    List<OrderMenu.Choice> given = new ArrayList<>();
                    OrdersGrid grid = new OrdersGrid(-1, 45, true, true, "ticker.ink", "ticker.ink.soft", given::add);
                    grid.refresh(new OrderState(0, 0, TeamInstruction.NONE.ordinal(), -1, -1, -1));
                    VisTable panel = halfTimePanel(grid);
                    stage.addActor(panel);
                    settle(stage, panel);
                    float worldH = stage.getHeight();
                    panel.setPosition(MatchWatchView.scoreboardX(stage.getWidth(), panel.getWidth()),
                            worldH / 2f - panel.getHeight() / 2f);
                    String where = (int) size[0] + "x" + (int) size[1] + " " + bundle;
                    assertTrue(panel.getHeight() <= worldH + EPS, where + ": panel " + panel.getHeight() + " > "
                            + worldH);
                    assertTrue(panel.getWidth() <= MatchWatchView.pitchWidth(stage.getWidth()) + EPS,
                            where + ": panel " + panel.getWidth() + " wider than the pitch "
                                    + MatchWatchView.pitchWidth(stage.getWidth()));
                    assertEquals(OrderMenu.all().size(), grid.buttons().size(), where + ": every order at the break");
                    float[] g = bounds(grid);
                    for (int i = 0; i < grid.buttons().size(); i++) {
                        VisTextButton b = grid.buttons().get(i);
                        float text = b.getLabel().getPrefWidth();
                        assertTrue(text <= b.getWidth() + EPS, where + ": '" + b.getText() + "' cut, " + text + " > "
                                + b.getWidth());
                        float[] r = bounds(b);
                        assertTrue(r[0] >= g[0] - EPS && r[2] <= g[2] + EPS, where + ": button past the panel");
                        assertTrue(hasTooltip(b), where + ": '" + b.getText() + "' has no why");
                        OrderMenu.Choice c = grid.choices().get(i);
                        boolean judged = c.kind() != MatchCommand.Kind.STYLE;
                        assertEquals(judged, grid.stars().get(i).rating().seen(), where + " stars of " + c);
                        assertEquals(judged, grid.words().get(i).getText().length() > 0, where + " word of " + c);
                        if (judged) {
                            float[] w = bounds(grid.words().get(i));
                            assertTrue(w[2] <= g[2] + EPS, where + ": the word of " + c + " past the panel");
                        }
                    }
                    // found by its choice, not a fixed offset: TAC-03 added the 1-3-6 shape ahead of the instructions
                    assertTrue(grid.buttons().get(grid.choices().indexOf(new OrderMenu.Choice(MatchCommand.Kind.INSTRUCTION,
                            TeamInstruction.NONE.ordinal()))).isChecked(),
                            "the instruction in force reads as such");
                    assertFalse(grid.note().getText().length() == 0, where + ": the note");
                    assertTrue(given.isEmpty(), "opening the panel gives no order");
                } finally {
                    stage.dispose();
                }
            }
        }
    }

    @Test
    void inPlayThe1888BenchShowsOnlyTheInstructions() {
        OrdersGrid grid = new OrdersGrid(0, 30, true, false, "ticker.ink", "ticker.ink.soft", c -> { });
        assertEquals(TeamInstruction.values().length, grid.buttons().size());
        OrdersGrid later = new OrdersGrid(0, 30, false, false, "ticker.ink", "ticker.ink.soft", c -> { });
        assertEquals(OrderMenu.all().size(), later.buttons().size(), "a later bench orders all in play");
    }

    /** As MatchWatchView.showStats at the break with the orders swapped in: header, swaps, orders, talk, go. */
    private static VisTable halfTimePanel(OrdersGrid grid) {
        VisTable panel = new VisTable();
        panel.pad(UiTheme.space("md"));
        VisLabel title = new VisLabel(LanguageModLoader.getValue("watch_half_time"));
        title.setFontScale(UiTheme.fontScale("heading"));
        VisLabel score = new VisLabel("Preston North End 1 - 2 Wolverhampton Wanderers");
        score.setFontScale(UiTheme.fontScale("subheading"));
        panel.add(title).center().row();
        panel.add(score).center().row();
        VisTable body = new VisTable();
        body.add(grid);
        panel.add(body).row();
        VisTable swaps = new VisTable(true);
        swaps.add(new VisTextButton(LanguageModLoader.getValue("watch_men_each"))).growX().uniformX();
        swaps.add(new VisTextButton(LanguageModLoader.getValue(MatchWatchView.ordersButtonKey(true)))).growX()
                .uniformX();
        panel.add(swaps).growX().row();
        VisTable talk = new VisTable(true);
        talk.add(new VisLabel(LanguageModLoader.getValue("watch_talk"))).colspan(3).left().row();
        String[] talks = { "praise", "demand_more", "calm", "rouse", "none" };
        for (int i = 0; i < talks.length; i++) {
            talk.add(new VisTextButton(LanguageModLoader.getValue("watch_talk_" + talks[i]))).growX();
            if (i % 3 == 2) {
                talk.row();
            }
        }
        talk.row();
        VisLabel note = new VisLabel(LanguageModLoader.getValue("watch_talk_none_note"));
        note.setWrap(true);
        talk.add(note).colspan(3).growX().width(UiTheme.size("ticker.w"));
        panel.add(talk).growX().row();
        panel.add(new VisTextButton(LanguageModLoader.getValue("watch_second_half"))).growX();
        return panel;
    }

    private static boolean hasTooltip(Actor a) {
        for (var l : a.getListeners()) {
            if (l.getClass().getName().contains("Tooltip")) {
                return true;
            }
        }
        return false;
    }

    private static Stage stage(float[] size) {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        ScreenViewport vp = (ScreenViewport) stage.getViewport();
        vp.setUnitsPerPixel(1f / size[2]);
        vp.update((int) size[0], (int) size[1], true);
        return stage;
    }

    private static void settle(Stage stage, VisTable root) {
        for (int i = 0; i < 4; i++) {
            root.pack();
            validate(stage.getRoot());
        }
    }

    private static float[] bounds(Actor actor) {
        Vector2 low = actor.localToStageCoordinates(new Vector2(0, 0));
        Vector2 high = actor.localToStageCoordinates(new Vector2(actor.getWidth(), actor.getHeight()));
        return new float[] { low.x, low.y, high.x, high.y };
    }

    private static void validate(Actor actor) {
        if (actor instanceof Layout) {
            ((Layout) actor).validate();
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                validate(child);
            }
        }
    }
}
