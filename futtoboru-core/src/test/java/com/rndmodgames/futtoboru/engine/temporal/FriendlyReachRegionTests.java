package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.season.RegionalLeagues;
import com.rndmodgames.futtoboru.system.data.GameData;

/** FIX-ARGREV-09: a club's region is the regional body of its league, read from the data; a national league has none. */
@Tag("slow") // reads the shipped data, ~4 s
class FriendlyReachRegionTests {

    private static Club club(String competition) {
        Club c = new Club();
        League l = new League();
        l.setDataId(competition);
        c.setCurrentLeague(l);
        return c;
    }

    @Test
    void aClubsRegionIsTheBodyOfItsRegionalLeagueAndNationalLeaguesHaveNone() {
        GameData shipped = GameData.loadDefault();
        List<RegionalLeagues.Division> divisions = RegionalLeagues.divisions(shipped, 1965);
        RegionalLeagues.Division a = divisions.get(0);
        RegionalLeagues.Division b = divisions.stream().filter(d -> !d.body().equals(a.body())).findFirst()
                .orElseThrow();
        assertEquals(a.body(), FriendlyReach.regionOf(club(a.competition()), shipped));
        assertNotEquals(FriendlyReach.regionOf(club(a.competition()), shipped),
                FriendlyReach.regionOf(club(b.competition()), shipped));
        assertNull(FriendlyReach.regionOf(club("argentine-primera-division"), shipped));
        assertNull(FriendlyReach.regionOf(new Club(), shipped));
    }
}
