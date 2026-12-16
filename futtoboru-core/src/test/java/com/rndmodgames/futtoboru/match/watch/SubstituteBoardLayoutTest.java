package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem.Refusal;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.TacticBoardPanel;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * TB-10b, headless: the Board pop-out of the substitute picker at 1280x720 and 960x540. The panel lies inside the
 * window, the scroll pane and the Close button do not overlap, and a bench man dropped on a place is an order only
 * when the referee's check ({@code State.check}) allows the pair.
 */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class SubstituteBoardLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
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

    private static Rectangle box(Actor a) {
        Vector2 at = a.localToStageCoordinates(new Vector2(0, 0));
        return new Rectangle(at.x, at.y, a.getWidth(), a.getHeight());
    }

    @Test
    void theBoardPopOutFitsAndTheDropGoesThroughTheRefereesCheck() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSheets.standing(club);
        long benchMan = -1;
        for (var p : TeamSheets.squadById(club).values()) {
            if (!sheet.isSelected(p.getId())) {
                benchMan = p.getId();
                break;
            }
        }
        assertTrue(benchMan >= 0);
        sheet.setBench(new ArrayList<>(List.of(benchMan)));
        SubstituteMenu.State state = SubstituteMenu.of(List.of(0, 1, 2), List.of(0),
                (slot, place) -> slot == 2 ? null : Refusal.NOT_INJURED, s -> "a", p -> "b");
        for (float[] size : new float[][] { { 1280, 720 }, { 960, 540 } }) {
            String where = (int) size[0] + "x" + (int) size[1];
            Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                    (proxy, method, args) -> dflt(method.getReturnType()));
            Stage stage = new Stage(new ScreenViewport(), batch);
            stage.getViewport().update((int) size[0], (int) size[1], true);
            try {
                List<int[]> sent = new ArrayList<>();
                VisTable pop = new VisTable();
                TacticBoardPanel panel = new TacticBoardPanel(
                        new SubstituteBoard(club, sheet, null, () -> state, (s, p) -> sent.add(new int[] { s, p })),
                        null);
                // the picker's Board button opens the pop-out
                SubstitutePanel picker = new SubstitutePanel("ticker.ink", "ticker.ink.soft",
                        new SubstitutePanel.Listener() {
                            @Override
                            public void picking(boolean open) {
                            }

                            @Override
                            public void send(int slot, int benchPlace) {
                            }

                            @Override
                            public void board() {
                                SubstituteBoard.pop(pop, panel, () -> pop.setVisible(false));
                                stage.addActor(pop);
                                SubstituteBoard.layout(pop, stage.getWidth(), stage.getHeight());
                            }
                        });
                picker.refresh(state, null);
                stage.addActor(picker);
                picker.setPicking(true);
                VisTextButton board = (VisTextButton) picker.picker().findActor(SubstitutePanel.BOARD_BUTTON_NAME);
                assertNotNull(board, where + ": the Board button on the picker");
                board.toggle();
                board.fire(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent());
                validate(stage.getRoot());
                validate(stage.getRoot());
                assertTrue(pop.isVisible() && pop.getStage() != null, where + ": the pop-out is open");

                Rectangle win = new Rectangle(0, 0, stage.getWidth(), stage.getHeight());
                Rectangle p = box(panel);
                // the panel scrolls inside its pane; its pane and the window are what must hold
                VisScrollPane pane = null;
                VisTextButton close = null;
                for (Actor c : pop.getChildren()) {
                    if (c instanceof VisScrollPane sp) {
                        pane = sp;
                    } else if (c instanceof VisTextButton b) {
                        close = b;
                    }
                }
                assertNotNull(pane, where + ": the scroll pane");
                assertNotNull(close, where + ": the Close button");
                Rectangle paneBox = box(pane);
                Rectangle closeBox = box(close);
                assertTrue(win.contains(box(pop)), where + ": the pop-out inside the window " + box(pop));
                assertTrue(win.contains(paneBox), where + ": the pane inside the window");
                assertTrue(win.contains(closeBox), where + ": Close inside the window");
                assertTrue(!paneBox.overlaps(closeBox), where + ": the board does not overlap Close");
                assertTrue(p.width > 0 && p.height > 0, where + ": the panel is laid out");
                assertTrue(pane.getWidth() >= UiTheme.size("tactics.squad.min.w") - EPS || pane.isScrollX(),
                        where + ": too narrow to use, or it scrolls");

                // the drop: a man off the bench is refused; the referee refuses a fit man; the allowed pair is sent
                panel.drop(new TacticBoardPanel.Pick(-5L, -1), 2);
                panel.drop(new TacticBoardPanel.Pick(benchMan, -1), 1);
                assertTrue(sent.isEmpty(), where + ": nothing sent past the referee");
                panel.drop(new TacticBoardPanel.Pick(benchMan, -1), 2);
                assertEquals(1, sent.size(), where + ": the allowed pair is the order");
                assertEquals(2, sent.get(0)[0]);
                assertEquals(0, sent.get(0)[1]);
            } finally {
                stage.dispose();
            }
        }
    }
}
