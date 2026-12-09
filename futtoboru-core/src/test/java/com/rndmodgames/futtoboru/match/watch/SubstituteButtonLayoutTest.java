package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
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
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem;
import com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem.Refusal;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC65-09, headless: the watch screen's Substitute button in the dock column at 1280x720 and 960x540. 1888 (no bench)
 * shows nothing; 1965-66 England with every man fit shows it greyed with the referee's why; with a man carried off it is
 * open, its picker fits the column and the window, only the injured man can be chosen, and "Send on" hands the pair to
 * the screen (which sends {@code MatchCommand.substitute}).
 */
class SubstituteButtonLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final float[][] SIZES = { { 1280, 720 }, { 960, 540 } };
    private static final int HURT_SLOT = 4;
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

    private static RulesProfile rules1965() {
        LocalDate day = LocalDate.of(1965, 9, 4);
        return RulesProfile.fromEra(EraProfile.loadDefault().scoped(day, "england", "football-league", null), 1965);
    }

    /** The state as the screen reads it, with the engine's own check: {@code hurt} the slot carried off (-1 none). */
    private static SubstituteMenu.State state(RulesProfile rules, List<Integer> bench, int hurt) {
        List<Integer> field = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            field.add(i);
        }
        return SubstituteMenu.of(field, bench,
                (slot, place) -> SubstitutionSystem.check(rules, true, true, 0, slot == hurt, slot == 0),
                slot -> "Featherstonehaugh" + slot, place -> "Cholmondeley");
    }

    private record Sent(int slot, int place) {
    }

    @Test
    void aCompetitionWithoutSubstitutesGreysTheButtonWithItsWhy() {
        // CONT-12: a European tie of 1965-66 names no bench; the button shows greyed with the competition's why
        String line = com.rndmodgames.futtoboru.engine.era.CompetitionRules.substituteWhy("european-cup",
                LocalDate.of(1965, 10, 20));
        assertTrue(line != null && !line.contains("cont12_"), "the competition's why: " + line);
        SubstituteMenu.State st = SubstituteMenu.competition(SubstituteMenu.HIDDEN, line);
        assertTrue(st.shown());
        assertFalse(st.open());
        assertEquals(SubstituteMenu.HIDDEN, SubstituteMenu.competition(SubstituteMenu.HIDDEN, null),
                "a domestic match without a bench keeps no button");
        for (float[] size : SIZES) {
            String where = (int) size[0] + "x" + (int) size[1];
            Stage stage = stage(size);
            try {
                VisTable column = new VisTable();
                column.pad(UiTheme.space("sm"));
                SubstitutePanel panel = new SubstitutePanel("ticker.ink", "ticker.ink.soft", null);
                column.add(panel).growX().row();
                column.setSize(UiTheme.size("ticker.w"), stage.getHeight());
                stage.addActor(column);
                panel.refresh(st, null);
                settle(stage, column);
                assertTrue(panel.isVisible(), where);
                assertTrue(panel.button().isDisabled(), where + ": greyed");
                assertEquals(line, String.valueOf(panel.why().getText()), where + ": the competition's why");
                inside(column, panel.why(), where + " why");
                assertTrue(panel.why().getHeight() >= panel.why().getPrefHeight() - EPS, where + ": why wrapped");
                panel.setPicking(true);
                assertFalse(panel.picking(), where + ": opens nothing");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theButtonIsHiddenGreyedOrOpenAsTheLawsSay() {
        for (String key : new String[] { "watch_sub_button", "watch_sub_send", "watch_sub_why_not_injured",
                "watch_sub_waiting", "watch_sub_off", "watch_sub_on", "watch_sub_cancel" }) {
            assertNotEquals(key, LanguageModLoader.getValue(key), "in the bundle: " + key);
        }
        for (float[] size : SIZES) {
            String where = (int) size[0] + "x" + (int) size[1];
            Stage stage = stage(size);
            try {
                List<Sent> sent = new ArrayList<>();
                List<Boolean> picking = new ArrayList<>();
                VisTable column = new VisTable();
                column.pad(UiTheme.space("sm"));
                VisTable ordersStandIn = new VisTable();
                Cell<Actor> ordersCell = column.add((Actor) ordersStandIn).growX();
                ordersCell.row();
                SubstitutePanel panel = new SubstitutePanel("ticker.ink", "ticker.ink.soft",
                        new SubstitutePanel.Listener() {
                            @Override
                            public void picking(boolean open) {
                                picking.add(open);
                                ordersCell.setActor(open ? null : ordersStandIn);
                            }

                            @Override
                            public void send(int slot, int benchPlace) {
                                sent.add(new Sent(slot, benchPlace));
                            }
                        });
                column.add(panel).growX().row();
                column.setSize(UiTheme.size("ticker.w"), stage.getHeight());
                stage.addActor(column);

                // 1888: no bench, no button
                panel.refresh(state(RulesProfile.season1888(), List.of(), -1), null);
                settle(stage, column);
                assertFalse(panel.isVisible(), where + ": 1888 shows no button");
                assertEquals(0f, panel.getPrefHeight(), EPS, where + ": and takes no room");

                // 1965 every man fit: greyed, with the why
                panel.refresh(state(rules1965(), List.of(0), -1), null);
                settle(stage, column);
                assertTrue(panel.isVisible(), where);
                assertTrue(panel.button().isDisabled(), where + ": greyed for a fit side");
                assertEquals(LanguageModLoader.getValue(SubstituteMenu.whyKey(Refusal.NOT_INJURED)),
                        String.valueOf(panel.why().getText()), where + ": the referee's why");
                inside(column, panel.button(), where + " button");
                inside(column, panel.why(), where + " why");
                assertTrue(panel.why().getHeight() >= panel.why().getPrefHeight() - EPS, where + ": why wrapped, not cut");
                assertTrue(panel.button().getLabel().getPrefWidth() <= panel.button().getWidth() + EPS,
                        where + ": button words cut");
                panel.setPicking(true);
                assertFalse(panel.picking(), where + ": a greyed button opens nothing");

                // 1965 a man carried off: open
                panel.refresh(state(rules1965(), List.of(0), HURT_SLOT), null);
                settle(stage, column);
                assertFalse(panel.button().isDisabled(), where + ": open for the injured man");
                assertEquals("", String.valueOf(panel.why().getText()), where);
                panel.button().fire(new ChangeListener.ChangeEvent());
                assertTrue(panel.picking(), where + ": the picker opens");
                assertEquals(List.of(true), picking);
                ordersCell.setActor(panel.picker());
                settle(stage, column);
                assertEquals(11, panel.offButtons().size());
                for (int i = 0; i < panel.offButtons().size(); i++) {
                    assertEquals(i != HURT_SLOT, panel.offButtons().get(i).isDisabled(), where + " man " + i);
                    inside(column, panel.offButtons().get(i), where + " man " + i);
                }
                assertTrue(panel.benchButtons().get(0).isChecked(), where + ": the one bench man is chosen");
                assertTrue(panel.sendButton().isDisabled(), where + ": nobody chosen to come off yet");
                VisTextButton hurt = panel.offButtons().get(HURT_SLOT);
                hurt.setChecked(true);
                assertFalse(panel.sendButton().isDisabled(), where + ": a pair the referee allows");
                inside(column, panel.sendButton(), where + " send");
                assertTrue(column.getPrefHeight() <= stage.getHeight() + EPS,
                        where + ": picker and bar fit the window, " + column.getPrefHeight());
                assertTrue(sent.isEmpty(), where + ": nothing ordered before Send on");
                panel.sendButton().fire(new ChangeListener.ChangeEvent());
                assertEquals(List.of(new Sent(HURT_SLOT, 0)), sent, where + ": the pair handed to the screen");
                assertFalse(panel.picking(), where + ": the picker closes");

                // the order waits for the dead ball: greyed with the waiting line
                panel.refresh(state(rules1965(), List.of(0), HURT_SLOT), "watch_sub_waiting");
                assertTrue(panel.button().isDisabled(), where);
                assertEquals(LanguageModLoader.getValue("watch_sub_waiting"), String.valueOf(panel.why().getText()));
            } finally {
                stage.dispose();
            }
        }
    }

    private static void inside(VisTable column, Actor a, String what) {
        float[] c = bounds(column);
        float[] r = bounds(a);
        assertTrue(r[0] >= c[0] - EPS && r[2] <= c[2] + EPS, what + " past the column: " + r[0] + ".." + r[2]
                + " in " + c[0] + ".." + c[2]);
    }

    private static Stage stage(float[] size) {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        ((ScreenViewport) stage.getViewport()).update((int) size[0], (int) size[1], true);
        return stage;
    }

    private static void settle(Stage stage, VisTable root) {
        for (int i = 0; i < 4; i++) {
            root.setSize(UiTheme.size("ticker.w"), Math.max(root.getPrefHeight(), 1f));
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
