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
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.ui.TacticBoardPanel;

/** TB-02: the board is editable by drag and by keyboard; every move writes the team sheet; refusals say why; undo. */
@Tag("slow") // D111: 24 s, over the 2 s of a per-merge test
class TacticBoardEditTest extends ScreenHarness {

    private static final float[][] SIZES_3 = { { 1280, 720, 1 }, { 1920, 1080, 1.5f }, { 2560, 1440, 2 } };

    private SaveGame game;
    private Club club;
    private TeamSheet sheet;
    private TacticBoardEdit edit;

    private void setUp(LocalDate day) {
        game = NewGameFixture.newGame(application);
        club = game.getCurrentClub();
        game.setGameDate(day.atTime(8, 0));
        sheet = TeamSheets.standing(club);
        Tactic t = new Tactic("t", null, sheet.getShape(), null);
        edit = new TacticBoardEdit(club, () -> sheet, () -> t, game, true);
    }

    private Player reserve() {
        for (Player p : club.getPlayers()) {
            if (p.getId() != null && TeamSheets.isAvailable(p) && !sheet.isSelected(p.getId())) {
                return p;
            }
        }
        throw new AssertionError("no reserve");
    }

    private static void press(TacticBoardPanel panel, int... keys) {
        for (int k : keys) {
            panel.key(k, false);
        }
    }

    @Test
    void keyboardPicksAReserveDropsHimOnAPlaceAndUndoRestores() {
        setUp(LocalDate.of(1888, 9, 8));
        Player man = reserve();
        TacticBoardPanel panel = new TacticBoardPanel(edit, null);
        Long[] before = new Long[11];
        for (int i = 0; i < 11; i++) {
            before[i] = sheet.getPlayerId(i);
        }
        // Tab to the squad list, down to the reserve's row, Enter picks him
        int row = 0;
        for (TacticBoardPanel.Man m : edit.content().squad()) {
            if (m.id() == man.getId()) {
                break;
            }
            row++;
        }
        press(panel, Input.Keys.TAB);
        for (int i = 0; i < row; i++) {
            press(panel, Input.Keys.DOWN);
        }
        press(panel, Input.Keys.ENTER);
        assertTrue(panel.holding());
        // Tab to the pitch, up the field from the keeper, Enter drops him there
        press(panel, Input.Keys.TAB, Input.Keys.UP);
        int target = panel.board().cursorSlot();
        assertTrue(target > 0);
        Long displaced = sheet.getPlayerId(target);
        press(panel, Input.Keys.ENTER);
        assertFalse(panel.holding());
        assertEquals(man.getId(), sheet.getPlayerId(target), "the team sheet equals the board");
        assertFalse(sheet.isSelected(displaced), "the man he replaced is out");
        assertEquals(man.getId(), panel.board().model().slots().get(target).manId());
        // Ctrl+Z undoes
        panel.key(Input.Keys.Z, true);
        for (int i = 0; i < 11; i++) {
            assertEquals(before[i], sheet.getPlayerId(i), "place " + i + " after undo");
        }
        assertFalse(edit.canUndo());
    }

    @Test
    void escapeCancelsAPick() {
        setUp(LocalDate.of(1888, 9, 8));
        TacticBoardPanel panel = new TacticBoardPanel(edit, null);
        press(panel, Input.Keys.ENTER); // the keeper's disc
        assertTrue(panel.holding());
        press(panel, Input.Keys.ESCAPE);
        assertFalse(panel.holding());
    }

    @Test
    void dragMovesSwapAndRemoveWriteTheSheet() {
        setUp(LocalDate.of(1888, 9, 8));
        TacticBoardPanel panel = new TacticBoardPanel(edit, null);
        Long a = sheet.getPlayerId(3), b = sheet.getPlayerId(7);
        panel.drop(new TacticBoardPanel.Pick(a, 3), 7); // disc onto disc
        assertEquals(b, sheet.getPlayerId(3));
        assertEquals(a, sheet.getPlayerId(7));
        panel.drop(new TacticBoardPanel.Pick(a, 7), -1); // disc off the pitch
        assertNull(sheet.getPlayerId(7));
        Player man = reserve();
        panel.drop(new TacticBoardPanel.Pick(man.getId(), -1), 7); // squad man onto the empty place
        assertEquals(man.getId(), sheet.getPlayerId(7));
        panel.undoLast();
        assertNull(sheet.getPlayerId(7));
        panel.undoLast();
        panel.undoLast();
        assertEquals(a, sheet.getPlayerId(3));
        assertEquals(b, sheet.getPlayerId(7));
    }

    @Test
    void anInjuredManIsRefusedWithTheReason() {
        setUp(LocalDate.of(1888, 9, 8));
        Player hurt = reserve();
        hurt.setInjury(new PlayerInjury(InjuryKind.INFLUENZA, game.getGameDate(), 9, null));
        assertFalse(TeamSheets.isAvailable(hurt));
        TacticBoardPanel panel = new TacticBoardPanel(edit, null);
        Long was = sheet.getPlayerId(4);
        panel.drop(new TacticBoardPanel.Pick(hurt.getId(), -1), 4);
        assertEquals(was, sheet.getPlayerId(4), "refused: the sheet is as it was");
        assertFalse(sheet.isSelected(hurt.getId()));
        assertFalse(edit.canUndo(), "a refused drop is no change");
        assertTrue(panel.statusText().contains(TeamSheets.nameOf(hurt)), panel.statusText());
        assertTrue(panel.statusText().toLowerCase().contains("cannot play"), panel.statusText());
        assertNotNull(panel.board());
    }

    @Test
    void theCommitteeYearsBoardOnlyShows() {
        setUp(LocalDate.of(1888, 9, 8));
        TacticBoardEdit shown = new TacticBoardEdit(club, () -> sheet,
                () -> new Tactic("t", null, sheet.getShape(), null), game, false);
        TacticBoardPanel panel = new TacticBoardPanel(shown, null);
        Long was = sheet.getPlayerId(4);
        panel.drop(new TacticBoardPanel.Pick(reserve().getId(), -1), 4);
        assertEquals(was, sheet.getPlayerId(4));
        assertFalse(panel.statusText().isBlank());
    }

    @Test
    void layoutFitsEverySizeInTheTwoEras() {
        for (LocalDate day : new LocalDate[] { LocalDate.of(1888, 9, 8), LocalDate.of(1965, 9, 4) }) {
            setUp(day);
            for (float[] size : SIZES_3) {
                Stage stage = stage();
                try {
                    TacticBoardPanel panel = new TacticBoardPanel(edit, null);
                    VisTable screen = new VisTable();
                    screen.top().left();
                    screen.add(panel).left().top();
                    place(stage, size, screen);
                    String where = where(day.getYear() + " tactic board panel", size);
                    assertFits(stage, screen, where);
                    assertNotNull(panel.findActor(TacticBoardPanel.SQUAD_LIST), where);
                    assertNotNull(panel.findActor(TacticBoardPanel.INSPECTOR_AREA), where);
                    assertNotNull(panel.findActor(TacticBoardPanel.STRIP_AREA), where);
                    Actor squad = panel.squadPane();
                    Actor board = panel.board();
                    assertTrue(squad.getRight() <= board.getX() + EPS, where + ": the squad list is beside the board");
                } finally {
                    stage.dispose();
                }
            }
        }
    }
}
