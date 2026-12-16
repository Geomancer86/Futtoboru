package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/** FIX-PRESEASON-BAND (D31): before the new season's League is drawn up, a League club keeps the League band. */
@Tag("slow") // D111: 8 s, over the 2 s of a per-merge test
class PreSeasonBandTests extends BaseTest {

    private SaveGame game;
    private int season;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        season = ContractCalendar.seasonOf(game.getCurrentClub(), game.getGameDate().toLocalDate());
        // the League is not drawn up yet: no league lists a club, no club has a current league
        for (League l : com.rndmodgames.futtoboru.engine.season.Leagues.all(game)) {
            if (l.getLeagueClubs() != null) {
                l.getLeagueClubs().clear();
            }
        }
        for (Club c : ContractManager.uniqueClubs(game)) {
            c.setCurrentLeague(null);
        }
    }

    private Club clubWhere(boolean inData, boolean mine) {
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c.getDataId() != null && (c == game.getCurrentClub()) == mine
                    && DatabaseLoader.getInstance().getSeasonLeagueClubs(season).contains(c.getDataId()) == inData) {
                return c;
            }
        }
        return null;
    }

    @Test
    void aLeagueClubKeepsTheLeagueBandBeforeTheSeasonIsDrawn() {
        Club ai = clubWhere(true, false);
        assertNotNull(ai);
        assertEquals(ContractBand.LEAGUE, ContractManager.bandOf(game, ai, season + 1).getStanding(), "AI club");
        Club mine = game.getCurrentClub();
        if (DatabaseLoader.getInstance().getSeasonLeagueClubs(season).contains(mine.getDataId())) {
            assertEquals(ContractBand.LEAGUE, ContractManager.bandOf(game, mine, season + 1).getStanding(), "mine");
        }
    }

    @Test
    void aNonLeagueClubStaysOther() {
        Club other = clubWhere(false, false);
        if (other != null) {
            assertNotEquals(ContractBand.LEAGUE, ContractManager.bandOf(game, other, season + 1).getStanding());
        }
    }
}
