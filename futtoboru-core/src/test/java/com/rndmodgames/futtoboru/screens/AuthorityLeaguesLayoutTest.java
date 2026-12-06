package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.authority.AuthorityScreenTable;

/**
 * ALL-01a (D46): the Authorities page lists every league of the authority (it showed only the first), the Football
 * League first, at 1280x720: both names shown, nothing past the window's edge, no error.
 */
@Tag("slow")
class AuthorityLeaguesLayoutTest extends SaveScreenHarness {

    @Test
    void theAuthoritiesPageListsBothLeagues() {
        League fl = game.getMainAuthority().getLeagues().get(0);
        League alliance = new League();
        alliance.setId(game.getIdAllocator().nextId());
        alliance.setName("Football Alliance");
        alliance.setDataId("football-alliance");
        alliance.setRules(CompetitionRules.createHistoricalRules());
        alliance.setLeagueClubs(new ArrayList<>());
        game.getMainAuthority().getLeagues().add(0, alliance); // first in the list: the page still puts the League first
        List<Club> outside = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            if (outside.size() == 2) {
                break;
            }
            if (c != null && Leagues.of(game, c) == null) {
                outside.add(c);
            }
        }
        for (Club c : outside) {
            Leagues.join(game, alliance, c);
        }
        assertEquals(fl, Leagues.topOf(game, Leagues.ENGLAND_FL), "the old save's League is the Football League by name");

        openScreen(1280, 720);
        open(GameScreenId.AUTHORITY);
        VisLabel first = find(AuthorityScreenTable.LEAGUE_ROW_NAME + 0);
        VisLabel second = find(AuthorityScreenTable.LEAGUE_ROW_NAME + 1);
        assertNotNull(first, "a row per league");
        assertNotNull(second, "a row per league");
        assertEquals(fl.getName(), first.getText().toString(), "the Football League first");
        assertEquals("Football Alliance", second.getText().toString());
        String page = text(stage().getRoot());
        assertTrue(page.contains(fl.getName()) && page.contains("Football Alliance"), page);
        assertSound("Authorities, two leagues");
    }
}
