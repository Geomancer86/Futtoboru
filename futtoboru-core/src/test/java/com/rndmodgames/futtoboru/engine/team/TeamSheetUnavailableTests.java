package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewData;

/**
 * BUG-02: a man in the player's eleven who cannot play is flagged by the check (and the preview's lines) with why,
 * and when the committee replaces him at kick-off the letter names both men.
 */
class TeamSheetUnavailableTests {

    private static final LocalDateTime DAY = LocalDateTime.of(1888, 10, 20, 15, 0);

    private static SaveGame game(Club mine, Club other) {
        SaveGame game = new SaveGame();
        Person owner = new Person();
        owner.setId(1L);
        owner.setCurrentClubId(mine.getId());
        game.setOwner(owner);
        List<Club> clubs = new ArrayList<>();
        clubs.add(mine);
        clubs.add(other);
        game.setAllClubs(clubs);
        game.setGameDate(DAY);
        return game;
    }

    private static Player hurt(Club club, TeamSheet sheet, int slot) {
        Player p = TeamSheets.squadById(club).get(sheet.getPlayerId(slot));
        p.setInjury(new PlayerInjury(InjuryKind.PASSENGER, DAY.minusDays(2), 10, null));
        return p;
    }

    @Test
    void checkFlagsAHurtManWithWhy() {
        Club club = TeamSheetTests.squad(7);
        TeamSheet sheet = TeamSheets.standing(club);
        Player hurt = hurt(club, sheet, 8);
        Player waiting = TeamSheets.squadById(club).get(sheet.getPlayerId(3));
        waiting.setRegistrationDue(DAY.plusDays(3));

        TeamSheets.Check check = TeamSheets.check(sheet, club);

        assertEquals(2, check.unavailable().size(), check.unavailable().toString());
        assertEquals(3, check.unavailable().get(0).slot());
        assertEquals(Availability.Reason.UNREGISTERED, check.unavailable().get(0).reason());
        assertEquals(8, check.unavailable().get(1).slot());
        assertEquals(hurt, check.unavailable().get(1).player());
        assertEquals(Availability.Reason.INJURED, check.unavailable().get(1).reason());

        // the preview marks the same men
        List<MatchPreviewData.Line> lines = MatchPreviewData.eleven(sheet, club);
        assertTrue(lines.get(8).unavailable());
        assertEquals(Availability.Reason.INJURED, lines.get(8).out());
        assertTrue(lines.get(3).unavailable());
        assertTrue(!lines.get(0).unavailable());
    }

    @Test
    void theSwapLetterNamesBothMen() {
        Club mine = TeamSheetTests.squad(8);
        Club other = TeamSheetTests.squad(9);
        other.setName("Accrington");
        SaveGame game = game(mine, other);
        TeamSheet standing = TeamSheets.standing(mine);
        standing.markPickedByHand(); // FIX-SHEET-AUTO: his own sheet (an untouched one is picked again per match)
        Player hurt = hurt(mine, standing, 8);

        Match match = new Match();
        match.setId(500L);
        match.setHomeClubId(mine.getId());
        match.setAwayClubId(other.getId());
        match.setMatchDateTime(DAY);
        TeamSheet frozen = TeamSheets.kickOff(match, mine, true, game, null);

        Long inId = frozen.getPlayerId(8);
        assertNotNull(inId, "the committee filled the place");
        assertNotEquals(hurt.getId(), inId);
        assertEquals(hurt.getId(), standing.getPlayerId(8), "the standing sheet is not changed");
        Map<Long, Player> squad = TeamSheets.squadById(mine);

        List<TeamSheets.Swap> swaps = TeamSheets.swaps(match, mine);
        assertEquals(1, swaps.size());
        assertEquals(hurt, swaps.get(0).out());
        assertEquals(squad.get(inId), swaps.get(0).in());

        Message letter = TeamSheets.swapLetter(game, match, mine);
        assertNotNull(letter);
        assertEquals(TeamSheets.MSG_SWAP, letter.getMessageType());
        assertTrue(letter.getTitle().contains("Accrington"), letter.getTitle());
        String text = letter.getPlainTextMessage();
        assertTrue(text.contains(TeamSheets.nameOf(hurt)), text);
        assertTrue(text.contains(TeamSheets.nameOf(squad.get(inId))), text);

        // nothing for the AI side, nothing when nobody was swapped
        assertNull(TeamSheets.swapLetter(game, match, other));
        hurt.setInjury(null);
        assertNull(TeamSheets.swapLetter(game, match, mine));
    }
}
