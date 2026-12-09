package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.Availability;

/**
 * SHEET-01: "Best shape and style" is the AI committee's own pick and changes nothing until accepted; "Same eleven
 * as last match" repeats the last frozen sheet, leaving out (and naming) a man who cannot play now.
 */
class TeamSheetHelperTests {

    private static final LocalDateTime DAY = LocalDateTime.of(1888, 11, 3, 15, 0);

    @Test
    void theSuggestionIsTheAiPickForTheSameMen() {
        Club club = TeamSheetTests.squad(21);
        TeamSheet ai = TeamSelector.bestSheet(club.getId(), TeamSheets.available(club), null);
        TeamSheet suggestion = TeamSheets.bestSuggestion(club);
        assertEquals(ai.getShape(), suggestion.getShape());
        assertEquals(ai.getStyle(), suggestion.getStyle());
        assertEquals(ai.getPlayerIds(), suggestion.getPlayerIds());
        assertEquals(ai.getCaptainId(), suggestion.getCaptainId());
    }

    @Test
    void theSuggestionChangesNothingUntilAccepted() {
        Club club = TeamSheetTests.squad(22);
        TeamSheet standing = TeamSheets.standing(club);
        // the player's own choice: another shape and style, a reserve in for the centre-forward
        standing.reshape(TeamShape.values()[TeamShape.values().length - 1] == standing.getShape()
                ? TeamShape.values()[0] : TeamShape.values()[TeamShape.values().length - 1]);
        standing.setStyle(standing.getStyle() == ClubStyle.COMBINATION ? ClubStyle.values()[0] : ClubStyle.COMBINATION);
        Long reserve = club.getPlayers().get(15).getId();
        Long replaced = standing.getPlayerId(10);
        standing.setPlayerId(10, reserve);
        List<Long> before = new ArrayList<>(standing.getPlayerIds());
        TeamShape shapeBefore = standing.getShape();

        TeamSheet suggestion = TeamSheets.bestSuggestion(club);
        TeamSheets.Change change = TeamSheets.change(standing, suggestion, club);

        assertSame(standing, club.getTeamSheet(), "asking changes nothing");
        assertEquals(before, standing.getPlayerIds());
        assertEquals(shapeBefore, standing.getShape());
        assertFalse(change.none());
        assertTrue(change.out().stream().anyMatch(p -> p.getId().equals(reserve)), change.toString());
        assertTrue(change.in().stream().anyMatch(p -> p.getId().equals(replaced)), change.toString());

        TeamSheet accepted = TeamSheets.accept(club, suggestion);
        assertSame(accepted, club.getTeamSheet());
        assertEquals(suggestion.getPlayerIds(), accepted.getPlayerIds());
        assertTrue(TeamSheets.change(accepted, TeamSheets.bestSuggestion(club), club).none(),
                "accepted: the best sheet changes nothing more");
    }

    @Test
    void sameElevenSkipsAHurtManAndSaysSo() {
        Club club = TeamSheetTests.squad(23);
        TeamSheet played = TeamSheets.standing(club).copy();
        played.setStyle(ClubStyle.values()[0]);
        Match old = match(club, played, DAY.minusDays(14));
        TeamSheet last = played.copy();
        Long swapped = club.getPlayers().get(13).getId();
        last.setPlayerId(5, swapped);
        Match recent = match(club, last, DAY.minusDays(7));
        club.getPlayedMatches().add(recent);
        club.getPlayedMatches().add(old);

        Player hurt = TeamSheets.squadById(club).get(last.getPlayerId(8));
        hurt.setInjury(new PlayerInjury(InjuryKind.PASSENGER, DAY.minusDays(2), 10, null));
        // the player has since changed his sheet
        TeamSheets.standing(club).clearPlayers();

        TeamSheets.SameEleven same = TeamSheets.sameEleven(club);

        assertEquals(recent.getMatchDateTime(), same.matchDay(), "the latest match, whatever the list order");
        assertEquals(swapped, same.sheet().getPlayerId(5));
        assertNull(same.sheet().getPlayerId(8), "the hurt man's place is left empty");
        assertEquals(1, same.skipped().size());
        assertEquals(hurt, same.skipped().get(0).player());
        assertEquals(Availability.Reason.INJURED, same.skipped().get(0).reason());
        assertEquals(last.getShape(), same.sheet().getShape());
        assertEquals(last.getStyle(), same.sheet().getStyle());
        assertEquals(0, TeamSheets.standing(club).selectedCount(), "nothing changes until accepted");

        TeamSheets.accept(club, same.sheet());
        assertEquals(10, TeamSheets.standing(club).selectedCount());
    }

    @Test
    void sameElevenNamesMenWhoLeftAndIsEmptyBeforeAnyMatch() {
        Club club = TeamSheetTests.squad(24);
        assertNull(TeamSheets.sameEleven(club).sheet());

        TeamSheet played = TeamSheets.standing(club).copy();
        club.getPlayedMatches().add(match(club, played, DAY));
        Player gone = TeamSheets.squadById(club).get(played.getPlayerId(2));
        club.getPlayers().remove(gone);

        TeamSheets.SameEleven same = TeamSheets.sameEleven(club);
        assertEquals(1, same.skipped().size());
        assertNull(same.skipped().get(0).player(), "a man who left is counted, not named");
        assertNull(same.sheet().getPlayerId(2));
    }

    private static Match match(Club club, TeamSheet sheet, LocalDateTime when) {
        Match m = new Match();
        m.setId(when.toLocalDate().toEpochDay());
        m.setHomeClubId(club.getId());
        m.setAwayClubId(999L);
        m.setMatchDateTime(when);
        m.setIsPlayed(true);
        m.setHomeSheet(sheet.copy());
        return m;
    }
}
