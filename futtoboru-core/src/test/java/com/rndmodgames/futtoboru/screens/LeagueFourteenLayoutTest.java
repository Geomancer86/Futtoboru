package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.menu.GameScreenId;

/**
 * LG-14 (D46): the League of fourteen on the screens that show it (the League table, the Authorities page and the
 * Registrations page) at 1280x720: every club listed, nothing past the window's edge, no error.
 */
@Tag("slow") // D111: 9 s, over the 2 s of a per-merge test
class LeagueFourteenLayoutTest extends SaveScreenHarness {

    @Test
    void theScreensShowFourteenClubsAndFit() {
        League league = game.getMainAuthority().getLeagues().get(0);
        List<Club> added = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            if (added.size() == 2) {
                break;
            }
            if (c != null && !league.getLeagueClubs().contains(c) && c.getPlayers() != null && c.getPlayers().size() >= 11
                    && c.getStadium() != null) {
                added.add(c);
            }
        }
        assertEquals(2, added.size(), "two clubs outside the League in the save");
        for (Club c : added) { // as the 1891 vote leaves them: members of the League
            league.getLeagueClubs().add(c);
            c.setCurrentLeague(league);
        }
        assertEquals(14, league.getLeagueClubs().size());

        openScreen(1280, 720);
        screen.menuManager.setSelectedLeague(league);
        open(GameScreenId.LEAGUE_DETAIL);
        String table = text(stage().getRoot());
        for (Club c : league.getLeagueClubs()) {
            assertTrue(table.contains(c.getName()), "the League table lists " + c.getName() + ":\n" + table);
        }
        assertSound("League table, 14 clubs");

        open(GameScreenId.AUTHORITY);
        assertSound("Authorities, 14 clubs");

        open(GameScreenId.REGISTRATIONS);
        assertSound("Registrations, 14 clubs");
    }
}
