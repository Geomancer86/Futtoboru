package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem.Refusal;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.TacticBoardPanel;

/** TB-10b: the board of the substitution pop-out has one move, the dialog's own, checked by the referee's rule. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class SubstituteBoardTest extends BaseTest {

    private record Sent(int slot, int place) {
    }

    @Test
    void onlyABenchManForAPlaceTheRefereeAllowsIsAnOrder() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSheets.standing(club);
        List<Long> out = new ArrayList<>();
        for (var p : TeamSheets.squadById(club).values()) {
            if (!sheet.isSelected(p.getId())) {
                out.add(p.getId());
            }
        }
        assertFalse(out.isEmpty());
        sheet.setBench(new ArrayList<>(List.of(out.get(0))));
        long benchMan = out.get(0);
        List<Sent> sent = new ArrayList<>();
        SubstituteMenu.State open = SubstituteMenu.of(List.of(0, 1, 2), List.of(0),
                (slot, place) -> slot == 2 ? null : Refusal.NOT_INJURED, s -> "a", p -> "b");
        SubstituteBoard board = new SubstituteBoard(club, sheet, null, () -> open, (s, p) -> sent.add(new Sent(s, p)));
        TacticBoardPanel.Content c = board.content();
        assertTrue(c.editable());
        assertNotNull(c.model());
        assertNotNull(board.place(out.size() > 1 ? out.get(1) : -5L, 2), "a man off the bench is refused");
        assertNotNull(board.place(benchMan, 1), "the referee refuses a fit man");
        assertNull(board.place(benchMan, 2));
        assertEquals(List.of(new Sent(2, 0)), sent);
        assertNotNull(board.swap(0, 1));
        assertNotNull(board.remove(0));
        assertFalse(board.canUndo());
        SubstituteBoard shut = new SubstituteBoard(club, sheet, null, () -> SubstituteMenu.HIDDEN, (s, p) -> {
        });
        assertFalse(shut.content().editable());
        assertNotNull(shut.place(benchMan, 2));
    }
}
