package com.rndmodgames.futtoboru.tables.squad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.PickNext;
import com.rndmodgames.futtoboru.engine.team.TeamRatings;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * Playtest bug 7: "Pick him next match" for a man who wants minutes, and the team sheet's place pickers listing the
 * best man for the place first, each with his word (and stars) for it.
 */
@Tag("slow") // a new game
class PickNextTest extends BaseTest {

    @Test
    void aManOutsideTheElevenTakesTheWeakestPlaceAtHisPositionAndLeavesTheSecondEleven() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSheets.standing(club);
        Map<Long, Player> squad = TeamSheets.squadById(club);
        Player outsider = null;
        for (Player p : TeamSheets.available(club)) {
            if (!sheet.isSelected(p.getId())) {
                outsider = p;
                break;
            }
        }
        assertTrue(outsider != null, "a man outside the eleven");
        int slot = PickNext.slotFor(sheet, outsider, squad);
        assertTrue(slot >= 0, "he can be picked");
        // no other place of his own position holds a weaker man than the one he takes
        if (sheet.position(slot) == outsider.getPosition()) {
            Player in = squad.get(sheet.getPlayerId(slot));
            for (int s = 0; s < TeamShape.SLOTS; s++) {
                if (sheet.position(s) == outsider.getPosition() && sheet.getPlayerId(s) != null) {
                    assertTrue(TeamRatings.inSlot(squad.get(sheet.getPlayerId(s)), sheet.position(s)) >= TeamRatings
                            .inSlot(in, sheet.position(slot)));
                }
            }
        }
        Long replaced = sheet.getPlayerId(slot);
        assertEquals(slot, PickNext.pick(club, outsider));
        TeamSheet after = TeamSheets.standing(club);
        assertEquals(outsider.getId(), after.getPlayerId(slot));
        assertFalse(replaced != null && after.isSelected(replaced), "the man he replaces is in the reserves");
        assertEquals(-1, PickNext.pick(club, outsider), "already in: nothing changes");
    }

    @Test
    void aPlacePickerLabelNamesTheManHisPositionAndHowWellHeSuitsThePlace() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSheets.standing(club);
        Player p = TeamSheets.available(club).get(0);
        String label = TeamSheetEditor.slotChoiceLabel(p, sheet.position(0));
        assertTrue(label.startsWith(TeamSheets.nameOf(p)), label);
        assertTrue(label.contains(" - "), label);
        assertTrue(label.contains("stars") || label.contains("star"), "stars in words: " + label);
    }
}
