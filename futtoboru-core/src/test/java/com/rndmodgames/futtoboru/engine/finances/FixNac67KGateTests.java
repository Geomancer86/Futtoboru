package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.system.SaveGame;

/** NAC67-31: a national stage draws above a club's own Regional crowd; a national-league club keeps its own. */
class FixNac67KGateTests {

    @Test
    void anInteriorClubOutsideAnyLeagueDrawsTheNationalLiftInAnotherCompetition() {
        SaveGame game = new SaveGame();
        Club home = new Club("Interior");
        home.setId(1L);
        game.addClub(home);
        Match m = new Match();
        m.setHomeClubId(1L);
        m.setCompetitionId(77L);
        assertEquals(LeagueGate.NATIONAL_STAGE_LIFT, LeagueGate.nationalStageLift(game, m), 1e-9);
    }

    @Test
    void aClubOfANationalLeagueKeepsItsOwnCrowd() {
        SaveGame game = new SaveGame();
        Club home = new Club("Metro");
        home.setId(2L);
        home.setCurrentLeague(new League());
        game.addClub(home);
        Match m = new Match();
        m.setHomeClubId(2L);
        m.setCompetitionId(77L);
        assertEquals(1.0, LeagueGate.nationalStageLift(game, m), 1e-9);
    }
}
