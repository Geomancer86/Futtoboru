package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.menu.GameScreenId;

/**
 * C2-05b (D73): the screens that moved from the Football League helpers to the pyramid calls (Authorities, the league
 * page with its zones, the job board's division sort) with a Second Division that stores no level, at 1280x720 and
 * 960x540: the page opens, names both divisions, nothing past the window's edge, no error.
 */
@Tag("slow")
class PyramidScreensLayoutTest extends SaveScreenHarness {

    private League second() {
        League second = new League();
        second.setId(game.getIdAllocator().nextId());
        second.setName("Football League Second Division");
        second.setDataId("football-league-second"); // no stored level: the pyramid says 2
        second.setRules(CompetitionRules.createHistoricalRules());
        second.setLeagueClubs(new ArrayList<>());
        game.getMainAuthority().getLeagues().add(second);
        List<Club> outside = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            if (outside.size() == 4) {
                break;
            }
            if (c != null && Leagues.of(game, c) == null && c != game.getCurrentClub()) {
                outside.add(c);
            }
        }
        for (Club c : outside) {
            Leagues.join(game, second, c);
        }
        return second;
    }

    @Test
    void theMovedScreensOpenAndFitAtBothSizes() {
        League first = Leagues.topOf(game, Leagues.ENGLAND_FL);
        League second = second();
        assertNull(second.getLevel());
        assertEquals(2, Leagues.levelOf(game, second));
        for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
            String at = " at " + size[0] + "x" + size[1];
            openScreen(size[0], size[1]);
            open(GameScreenId.AUTHORITY);
            String page = text(stage().getRoot());
            assertTrue(page.contains(first.getName()) && page.contains(second.getName()), page);
            assertSound("Authorities, both divisions" + at);

            screen.menuManager.setSelectedLeague(first);
            open(GameScreenId.LEAGUE_DETAIL);
            assertTrue(text(stage().getRoot()).contains(first.getName()), "the First's page" + at);
            assertSound("League page, First Division" + at);

            screen.menuManager.setSelectedLeague(second);
            open(GameScreenId.LEAGUE_DETAIL);
            assertTrue(text(stage().getRoot()).contains(second.getName()), "the Second's page" + at);
            assertSound("League page, Second Division" + at);

            open(GameScreenId.JOB_BOARD);
            assertSound("Job board" + at);
        }
    }
}
