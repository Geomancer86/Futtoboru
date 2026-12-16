package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.RoleCatalogue;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.ui.TacticBoardPanel;

/**
 * REV65-11: a disc dragged off its spot on the board moves within its place's bounds, the tactic keeps the offset, the
 * inspector says why in words, Shift+arrow and the reset button work, the keeper stays home; it fits 1280x720, 1920x1080 and
 * 2560x1440.
 */
@Tag("slow") // D111: 14 s, over the 2 s of a per-merge test
class TacticBoardOffsetTest extends ScreenHarness {

    private static final float[][] SIZES_2 = { { 1280, 720, 1 }, { 1920, 1080, 1 }, { 2560, 1440, 1 } };
    private static final int SLOT = 7; // inside right of the 2-3-5

    @Test
    void aDiscDraggedOffItsSpotMovesWithinItsBoundsAndSaysWhy() {
        for (float[] size : SIZES_2) {
            SaveGame game = NewGameFixture.newGame(application);
            Club club = game.getCurrentClub();
            game.setGameDate(LocalDate.of(1888, 9, 8).atTime(8, 0));
            TeamSheet sheet = TeamSheets.standing(club);
            Tactic t = new Tactic("t", null, sheet.getShape(), null);
            TacticBoardEdit edit = new TacticBoardEdit(club, () -> sheet, () -> t, game, true);
            RoleCatalogue bounds = RoleCatalogue.loadDefault();
            Stage stage = stage();
            try {
                TacticBoardPanel panel = new TacticBoardPanel(edit, null);
                VisTable screen = new VisTable();
                screen.top().left();
                screen.add(panel).left().top();
                place(stage, size, screen);
                String where = where("REV65-11 board", size);
                assertFits(stage, screen, where);
                float x0 = panel.board().disc(SLOT).getX();
                float y0 = panel.board().disc(SLOT).getY();

                // a forward on the front line cannot go further up (the match would not play it)
                assertTrue(edit.nudge(SLOT, 0.05, 0) != null, where);
                assertFalse(t.hasOffset(SLOT), where);
                // a short drag right and down the board: wider to the right (negative lateral) and deeper
                panel.nudgeBy(SLOT, 12f, -10f);
                settle(stage);
                assertTrue(panel.board().token(SLOT).getActions().size > 0, where + ": the token slides (TB-R2)");
                stage.act(1f); // TB-R2: a moved token slides over 0.15 s
                settle(stage);
                assertTrue(t.offsetLateral(SLOT) < 0, where + " lateral " + t.offsetLateral(SLOT));
                assertTrue(t.offsetDepth(SLOT) < 0, where + " depth " + t.offsetDepth(SLOT));
                assertTrue(panel.board().disc(SLOT).getX() > x0, where + ": the disc moved right");
                assertTrue(panel.board().disc(SLOT).getY() < y0, where + ": the disc moved down");
                assertTrue(edit.canUndo(), where);
                discsInside(stage, panel, where + " moved");
                assertFits(stage, screen, where + " moved");

                // a long drag stops at the place's bounds
                panel.nudgeBy(SLOT, 2000f, -2000f);
                settle(stage);
                assertEquals(-bounds.offsetLateralBound(), t.offsetLateral(SLOT), 1e-12, where);
                assertEquals(-bounds.offsetDepthBound(), t.offsetDepth(SLOT), 1e-12, where);
                String edge = panel.statusText();
                panel.nudgeBy(SLOT, 50f, 0f);
                assertFalse(panel.statusText().equals(edge), where + ": at the edge the line says so");

                // the inspector shows the why line and the reset button for the place
                panel.select(SLOT);
                settle(stage);
                Label line = panel.findActor(TacticBoardPanel.INSPECT_OFFSET);
                assertNotNull(line, where);
                assertTrue(line.getText().toString().startsWith("Pushed"), where + ": " + line.getText());
                assertTrue(line.getText().toString().contains("deeper"), where + ": " + line.getText());
                Actor reset = panel.findActor(TacticBoardPanel.OFFSET_RESET);
                assertNotNull(reset, where);
                discsInside(stage, panel, where + " inspector");
                assertFits(stage, screen, where + " inspector");

                panel.resetOffset(SLOT);
                settle(stage);
                assertFalse(t.hasOffset(SLOT), where + ": back on his spot");
                assertNull(panel.findActor(TacticBoardPanel.OFFSET_RESET), where);

                // Shift+Down on the place: one step down the board; undo puts it back
                panel.select(SLOT);
                panel.key(Input.Keys.DOWN, false, true);
                assertEquals(-TacticBoardPanel.NUDGE_STEP, t.offsetDepth(SLOT), 1e-12, where);
                assertEquals(SLOT, panel.board().cursorSlot(), where + ": Shift+arrow does not move the cursor");
                panel.undoLast();
                assertFalse(t.hasOffset(SLOT), where + ": undo");

                // the keeper keeps his goal
                panel.nudgeBy(0, 30f, 30f);
                assertFalse(t.hasOffset(0), where);
            } finally {
                stage.dispose();
            }
        }
    }

    /** the panel inside the window, and every disc (the moved one too) inside the board */
    private static void discsInside(Stage stage, TacticBoardPanel panel, String where) {
        float[] p = bounds(panel);
        assertTrue(p[0] >= -EPS && p[2] <= stage.getWidth() + EPS, where + ": the panel past the window");
        float[] b = bounds(panel.board());
        for (int i = 0; i < 11; i++) {
            float[] d = bounds(panel.board().disc(i));
            assertTrue(d[0] >= b[0] - EPS && d[2] <= b[2] + EPS, where + ": disc " + i + " past the board");
        }
    }

    @Test
    void onTheSheetScreensTheSheetCarriesTheOffsetAndTheLibraryFollows() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        game.setGameDate(LocalDate.of(1888, 9, 8).atTime(8, 0));
        TeamSheet sheet = TeamSheets.standing(club);
        TacticBoardEdit edit = new TacticBoardEdit(club, () -> sheet, sheet::getTactic, game, true);
        assertNull(edit.nudge(SLOT, -0.04, 0.06));
        assertTrue(sheet.hasTactic());
        assertEquals(-0.04, sheet.getTactic().offsetDepth(SLOT), 1e-12);
        Tactic inForce = com.rndmodgames.futtoboru.engine.tactics.TacticLibrary.active(club);
        if (inForce != null && inForce.getId().equals(sheet.getTactic().getId())) {
            assertEquals(0.06, inForce.offsetLateral(SLOT), 1e-12, "the tactic in force follows the sheet");
            com.rndmodgames.futtoboru.engine.tactics.TacticLibrary.followSheet(club, sheet, game.getGameDate());
            assertEquals(0.06, sheet.getTactic().offsetLateral(SLOT), 1e-12, "a sync keeps the disc");
        }
    }
}
