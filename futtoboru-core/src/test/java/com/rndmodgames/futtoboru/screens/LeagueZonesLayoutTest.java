package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.menu.GameScreenId;

/**
 * C2-17 (D46), headless at 1280x720 and 960x540: league tables whose zone marks come from the pyramid links, with no
 * stub. The Scottish League (an AI league, its own pyramid) marks its re-election places; the Football League with a
 * 1898-99 edition marks the automatic relegation places. Legend shown, fits, no error.
 */
@Tag("slow")
class LeagueZonesLayoutTest extends SaveScreenHarness {

    private static final int[][] ZONE_SIZES = { { 1280, 720 }, { 960, 540 } };

    private CompetitionEdition edition(String name, int year) {
        CompetitionEdition e = new CompetitionEdition();
        e.setId(game.getIdAllocator().nextId());
        e.setName(name);
        e.setStartDate(LocalDateTime.of(year, 9, 6, 0, 0));
        return e;
    }

    private League scottishLeague() {
        League scottish = new League();
        scottish.setId(game.getIdAllocator().nextId());
        scottish.setName("Scottish League");
        scottish.setDataId("scottish-league");
        scottish.setPyramidId(Leagues.pyramidOfDivision("scottish-league"));
        scottish.setLevel(1);
        scottish.setRules(CompetitionRules.createHistoricalRules());
        scottish.setLeagueClubs(new ArrayList<>());
        game.getMainAuthority().getLeagues().add(scottish);
        int n = 0;
        for (Club c : new ArrayList<>(game.getAllClubs())) {
            if (n == 8) {
                break;
            }
            if (c != null && Leagues.of(game, c) == null && c != game.getCurrentClub()) {
                Leagues.join(game, scottish, c);
                n++;
            }
        }
        assertEquals(8, n, "eight clubs outside the League in the save");
        scottish.getEditions().add(edition("Scottish League 1890-91", 1890));
        return scottish;
    }

    @Test
    void theScottishLeagueTableMarksItsReElectionPlacesFromItsLinks() {
        League scottish = scottishLeague();
        assertEquals("scotland-sl", Leagues.pyramidOf(game, scottish));
        for (int[] size : ZONE_SIZES) {
            openScreen(size[0], size[1]);
            screen.menuManager.setSelectedLeague(scottish);
            open(GameScreenId.LEAGUE_DETAIL);
            String page = text(stage().getRoot());
            assertTrue(page.contains("Marked places:"), page);
            assertTrue(page.contains("re-election places"), page);
            assertSound("League page, Scottish League with its re-election zone at " + size[0] + "x" + size[1]);
        }
    }

    @Test
    void theFootballLeagueTableMarksTheAutomaticRelegationPlaces() {
        League first = Leagues.topOf(game, Leagues.ENGLAND_FL);
        first.getEditions().add(edition("Football League 1898-99", 1898));
        for (int[] size : ZONE_SIZES) {
            openScreen(size[0], size[1]);
            screen.menuManager.setSelectedLeague(first);
            open(GameScreenId.LEAGUE_DETAIL);
            String page = text(stage().getRoot());
            assertTrue(page.contains("relegation places"), page);
            assertSound("League page, Football League 1898-99 with its relegation zone at " + size[0] + "x" + size[1]);
        }
    }
}
