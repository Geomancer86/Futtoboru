package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.SaveGame;

/** FIX-L4-MISC (L4-07): a friendly never draws above the host's average League gate. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class FixL4MiscTests extends BaseTest {

    @Test
    void aFriendlyNeverDrawsAboveTheHostsLeagueAverage() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club home = game.getCurrentClub();
        Club away = ContractManager.uniqueClubs(game).stream().filter(c -> c != home).findFirst().orElseThrow();
        Match friendly = new Match();
        friendly.setMatchType(Match.FRIENDLY_MATCH);
        friendly.setHomeClubId(home.getId());
        friendly.setAwayClubId(away.getId());
        friendly.setMatchDateTime(LocalDateTime.of(1888, 10, 6, 15, 0));
        home.getPlayedMatches().clear();
        assertEquals(0, FriendlyDraw.cap(game, friendly), "no League gate on the books: no cap");
        assertEquals(24_729, FriendlyDraw.capped(game, friendly, 24_729));
        for (int gate : new int[] { 1000, 3000 }) {
            Match league = new Match();
            league.setMatchType(Match.LEAGUE_MATCH);
            league.setHomeClubId(home.getId());
            league.setAwayClubId(away.getId());
            league.setAttendance(gate);
            league.setMatchDateTime(LocalDateTime.of(1888, 9, 8 + gate / 1000, 15, 0));
            home.getPlayedMatches().add(league);
        }
        assertEquals(2000, FriendlyDraw.cap(game, friendly));
        assertEquals(2000, FriendlyDraw.capped(game, friendly, 24_729));
        assertEquals(1500, FriendlyDraw.capped(game, friendly, 1500));
        Match league = new Match();
        league.setMatchType(Match.LEAGUE_MATCH);
        league.setHomeClubId(home.getId());
        assertEquals(0, FriendlyDraw.cap(game, league), "a League match is not capped");
        home.getPlayedMatches().clear();
    }
}
