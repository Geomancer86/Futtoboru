package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.messages.InboxBudget;
import com.rndmodgames.futtoboru.system.SaveGame;

/** GP-10: the trainer names the men pushing for a place; AI committees prefer them a little. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class PushingForPlaceTests extends BaseTest {

    private static final LocalDate MONDAY = LocalDate.of(1888, 10, 15);

    @Test
    void theDigestNamesTheMenOffTheFirstElevenAndAiCommitteesPreferThem() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheet first = TeamSheets.peek(club);
        club.setTeamSheet(first);
        List<PushingForPlace.Push> men = PushingForPlace.of(club, MONDAY);
        assertFalse(men.isEmpty(), "somebody is pushing");
        assertTrue(men.size() <= PushingForPlace.MAX_MEN);
        for (PushingForPlace.Push p : men) {
            assertFalse(first.isSelected(p.player().getId()), "never a first-eleven man");
        }
        assertTrue(men.get(0).score() >= men.get(men.size() - 1).score(), "best first");

        Message digest = InboxBudget.reservesPushing(game, MONDAY);
        assertNotNull(digest);
        String body = digest.getPlainTextMessage();
        for (PushingForPlace.Push p : men) {
            assertTrue(body.contains(p.player().getPerson().getLastname()), body);
        }
        assertEquals(digest, InboxBudget.reservesPushing(game, MONDAY), "one digest a week");

        Map<Long, Double> form = new HashMap<>();
        for (Player p : club.getPlayers()) {
            form.put(p.getId(), 1.0);
        }
        PushingForPlace.prefer(club, form, MONDAY);
        Long id = men.get(0).player().getId();
        assertEquals(1 + PushingForPlace.PREFERENCE, form.get(id), 1e-9);
    }
}
