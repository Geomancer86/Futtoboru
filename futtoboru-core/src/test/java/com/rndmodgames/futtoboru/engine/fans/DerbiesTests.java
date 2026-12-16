package com.rndmodgames.futtoboru.engine.fans;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.finances.ClubEconomies;
import com.rndmodgames.futtoboru.engine.finances.GatePrice;
import com.rndmodgames.futtoboru.system.SaveGame;

/** RIV-01: a derby is a fixture of two listed rivals; its gate sells more, the same for any club. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class DerbiesTests extends BaseTest {

    private static Club club(SaveGame game, String dataId) {
        for (Club c : game.getAllClubs()) {
            if (c != null && dataId.equals(c.getDataId())) {
                return c;
            }
        }
        throw new AssertionError("no club " + dataId);
    }

    private static Match match(Club home, Club away) {
        Match m = new Match();
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(LocalDateTime.of(1888, 10, 6, 15, 0));
        return m;
    }

    @Test
    void rivalsMakeADerbyAndTheGateSellsMore() {
        SaveGame game = NewGameFixture.newGame(application);
        Club burnley = club(game, "burnley");
        Club blackburn = club(game, "blackburn-rovers");
        Club stoke = club(game, "stoke");
        burnley.setStature(null); // STATURE: neutral gate factor, so only the derby pull is measured
        Match derby = match(burnley, blackburn);
        Match plain = match(burnley, stoke);
        assertTrue(Derbies.isDerby(game, derby));
        assertTrue(Derbies.isDerby(game, match(blackburn, burnley)));
        assertFalse(Derbies.isDerby(game, plain));
        ClubEconomy economy = ClubEconomies.of(game, burnley, derby.getMatchDateTime().toLocalDate());
        assertEquals(GatePrice.DERBY_CROWD, GatePrice.crowd(game, burnley, derby, economy), 1e-9);
        assertEquals(1.0, GatePrice.crowd(game, burnley, plain, economy), 1e-9);
    }
}
