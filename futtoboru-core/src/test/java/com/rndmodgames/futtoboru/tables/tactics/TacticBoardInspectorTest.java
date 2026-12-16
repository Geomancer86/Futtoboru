package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.positions.PlacesFit;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.ui.TacticBoardPanel;

/** TB-04: the board's inspector: role, duties, orders, the best three men by the shared fit, the committee's pick. */
@Tag("slow") // D111: 28 s, over the 2 s of a per-merge test
class TacticBoardInspectorTest extends ScreenHarness {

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

    @Test
    void bestThreeRankByTheSharedFit() {
        setUp(LocalDate.of(1965, 9, 4));
        Position place = sheet.getShape().slot(1);
        List<Player> men = new ArrayList<>(TeamSheets.squadById(club).values());
        List<TacticBoardInspector.Fit> best = TacticBoardInspector.best(men, place, TeamSheets::isAvailable);
        assertEquals(3, best.size());
        List<Player> expected = new ArrayList<>(men);
        expected.removeIf(p -> !TeamSheets.isAvailable(p));
        expected.sort(Comparator.comparingDouble((Player p) -> -PlacesFit.INSTANCE.fit(p, place))
                .thenComparing(Player::getId));
        for (int i = 0; i < 3; i++) {
            assertEquals(expected.get(i).getId(), best.get(i).man().getId(), "rank " + i);
        }
        assertTrue(best.get(0).value() >= best.get(1).value() && best.get(1).value() >= best.get(2).value());
    }

    @Test
    void inspectorTellsRoleDutiesWordsAndStars() {
        setUp(LocalDate.of(1965, 9, 4));
        for (int slot = 0; slot < 11; slot++) {
            TacticBoardPanel.Inspect in = edit.inspect(slot);
            assertNotNull(in.place());
            assertFalse(in.duties().isBlank(), "duties in words, slot " + slot);
            assertEquals(3, in.best().size(), "three men, slot " + slot);
            for (TacticBoardPanel.Candidate c : in.best()) {
                assertFalse(c.word().isBlank());
                assertTrue(c.stars().seen() && c.stars().exact());
            }
            assertEquals(4, in.orders().size());
            assertNull(in.orders().get(0).greyedWhy(), "orders are open in 1965");
        }
    }

    @Test
    void ordersToggleOnTheSheetIn1965AndAreGreyedWithTheDateIn1888() {
        setUp(LocalDate.of(1965, 9, 4));
        Long man = sheet.getPlayerId(2);
        assertNull(edit.toggleOrder(2, "corner"));
        assertEquals(man, sheet.getSetPieceTakers().getCornerTakerId());
        assertTrue(edit.inspect(2).orders().get(0).on());
        assertNull(edit.toggleOrder(2, "corner"));
        assertTrue(sheet.getSetPieceTakers() == null || sheet.getSetPieceTakers().getCornerTakerId() == null);
        setUp(LocalDate.of(1888, 9, 8));
        TacticBoardPanel.Inspect old = edit.inspect(2);
        assertNotNull(old.orders().get(0).greyedWhy());
        assertTrue(old.ordersNote().matches(".*\\d{4}.*"), old.ordersNote());
    }

    @Test
    void inTheCommitteeYearsTheCommitteesPickShowsBesideHis() {
        setUp(LocalDate.of(1888, 9, 8));
        TacticBoardPanel.Inspect in = edit.inspect(3);
        assertNotNull(in.committee());
        assertTrue(in.committee().startsWith("The committee picked:"), in.committee());
    }

    @Test
    void keyboardFlowFocusSlotThenEnterOnABestManChangesTheSheet() {
        setUp(LocalDate.of(1965, 9, 4));
        TacticBoardPanel panel = new TacticBoardPanel(edit, null);
        panel.key(Input.Keys.UP, false); // focus a place up the pitch
        int slot = panel.board().cursorSlot();
        assertTrue(slot > 0);
        TacticBoardPanel.Inspect in = edit.inspect(slot);
        Long before = sheet.getPlayerId(slot);
        panel.key(Input.Keys.I, false);
        panel.key(Input.Keys.DOWN, false); // the second of the best three
        TacticBoardPanel.Candidate second = in.best().get(1);
        panel.key(Input.Keys.ENTER, false);
        assertEquals(second.man(), sheet.getPlayerId(slot).longValue(), "the sheet has the man he picked");
        assertTrue(edit.canUndo(), "undo applies");
        panel.undoLast();
        assertEquals(before, sheet.getPlayerId(slot));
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
                    String where = where(day.getYear() + " inspector", size);
                    assertFits(stage, screen, where);
                    assertNotNull(panel.findActor(TacticBoardPanel.BEST + "0"), where);
                    assertNotNull(panel.findActor(TacticBoardPanel.INSPECT_DUTIES), where);
                    assertEquals(day.getYear() == 1888, panel.findActor(TacticBoardPanel.INSPECT_COMMITTEE) != null,
                            where);
                } finally {
                    stage.dispose();
                }
            }
        }
    }
}
