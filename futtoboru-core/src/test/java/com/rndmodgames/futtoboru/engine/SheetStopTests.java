package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.GameOptions.StopRule;
import com.rndmodgames.futtoboru.system.SaveGame;

/** POL-26b: Continue stops the day before the player's match when his team sheet is neither picked nor confirmed. */
@Tag("slow") // D111: 26 s, over the 2 s of a per-merge test
class SheetStopTests extends BaseTest {

    private SaveGame game;
    private Match match;
    private Set<Object> baseline;

    @AfterEach
    void resetOptions() {
        GameOptions.reset();
    }

    /** The day before the manager's first match, nothing new in the inbox. */
    private void dayBefore() {
        game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        Club other = null;
        for (Club c : game.getAllClubs()) {
            if (!c.getId().equals(club.getId())) {
                other = c;
                break;
            }
        }
        match = new Match();
        match.setId(game.getIdAllocator().nextId());
        match.setHomeClubId(club.getId());
        match.setAwayClubId(other.getId());
        match.setMatchDateTime(game.getGameStartDate().plusDays(30).withHour(15));
        match.setMatchType(Match.LEAGUE_MATCH);
        match.setIsPlayed(false);
        club.getScheduledMatches().add(match);
        game.setGameDate(match.getMatchDateTime().toLocalDate().minusDays(1).atStartOfDay());
        baseline = application.getGameEngine().attentionSnapshot();
    }

    private AutoAdvanceStop stop() {
        return application.getGameEngine().autoAdvanceStopReason(baseline);
    }

    @Test
    void anUnpickedSheetStopsTheDayBeforeAndNamesTheWeekday() {
        dayBefore();
        AutoAdvanceStop stop = stop();
        assertNotNull(stop);
        assertEquals(AutoAdvanceStop.Kind.SHEET_UNPICKED, stop.kind());
        assertEquals(match.getMatchDateTime().toLocalDate(), stop.day());
        assertTrue(stop.opensSomething());
        String weekday = stop.day().getDayOfWeek().getDisplayName(java.time.format.TextStyle.FULL,
                com.rndmodgames.localization.GameFormat.locale());
        assertEquals("Stopped: " + weekday + "'s team sheet is not picked", stop.text());
        assertEquals("Stopped: the team sheet is not picked", AutoAdvanceStop.sheetUnpicked(null).text());
    }

    @Test
    void aConfirmedSheetRunsOn() {
        dayBefore();
        TeamSheets.standing(game.getCurrentClub()).recordOrders(match.getId());
        assertNull(stop());
    }

    @Test
    void ordersGivenForAnotherMatchDoNotCount() {
        dayBefore();
        TeamSheets.standing(game.getCurrentClub()).recordOrders(match.getId() + 1000L);
        assertEquals(AutoAdvanceStop.Kind.SHEET_UNPICKED, stop().kind());
    }

    @Test
    void aDelegatedSheetRunsOn() {
        dayBefore();
        GameOptions.setStop(StopRule.SHEET, false);
        assertNull(stop());
    }

    @Test
    void itStopsOncePerMatch() {
        dayBefore();
        assertEquals(AutoAdvanceStop.Kind.SHEET_UNPICKED, stop().kind());
        assertNull(stop(), "Continue again: the existing auto-pick plays as before");
    }

    @Test
    void twoDaysBeforeNothingStops() {
        dayBefore();
        game.setGameDate(game.getGameDate().minusDays(1));
        assertNull(stop());
    }

    /** QOL-B3a: the "already stopped for this match" memory is saved with the career, so a load does not stop twice. */
    @Test
    void theStopMemorySurvivesASaveAndLoad() {
        dayBefore();
        assertEquals(AutoAdvanceStop.Kind.SHEET_UNPICKED, stop().kind());
        assertNull(stop(), "once per match");
        assertTrue(game.getSheetStoppedMatches().contains(match.getId()));

        String text = com.rndmodgames.futtoboru.system.save.SaveCodec.encode(game, "Sheet stop",
                java.time.LocalDateTime.of(2026, 12, 9, 12, 0));
        com.rndmodgames.futtoboru.system.save.LoadResult back = com.rndmodgames.futtoboru.system.save.SaveCodec
                .decode(text);
        assertTrue(back.isLoaded(), back.toString());
        assertTrue(back.getGame().getSheetStoppedMatches().contains(match.getId()), "saved with the career");
        application.setCurrentGame(back.getGame());
        assertNull(stop(), "no second stop after the load");
    }

    @Test
    void anOldSaveWithoutTheFieldStartsEmpty() {
        assertTrue(new SaveGame().getSheetStoppedMatches().isEmpty());
    }
}
