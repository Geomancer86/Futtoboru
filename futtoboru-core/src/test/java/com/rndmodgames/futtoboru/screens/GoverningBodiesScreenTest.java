package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.tables.authority.AuthoritiesScreenTable;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionsScreenTable;

/**
 * MC-05 (D58 rail 5), headless on the autumn save at 1280x720: the governing-bodies screen renders the real
 * authorities (IFAB over the national associations over the Football League) with their competitions, a body's own
 * page opens from its link, and a league of a second country makes the Competitions screen group by country and offer
 * a country filter.
 */
@Tag("slow")
class GoverningBodiesScreenTest extends SaveScreenHarness {

    private static Authority authority(String dataId) {
        Authority a = DatabaseLoader.getInstance().getAuthorityByDataId(dataId);
        assertNotNull(a, dataId);
        return a;
    }

    @Test
    void theTreeRendersTheRealAuthorities() {
        openScreen(1280, 720);
        open(GameScreenId.AUTHORITIES);
        String page = text(stage().getRoot());
        for (String id : List.of("ifab", "football-association", "football-league", "scottish-fa", "fa-wales")) {
            String name = authority(id).getName();
            assertTrue(page.contains(name), name + " in " + page);
        }
        assertTrue(page.contains("Football League"), "the competitions each body runs");
        assertTrue(page.contains("FA Cup"), "the competitions each body runs");
        // the hierarchy: the law-makers first, the League after its FA
        assertTrue(page.indexOf(authority("ifab").getName()) < page.indexOf(authority("football-association").getName()));
        assertTrue(page.indexOf(authority("football-association").getName()) < page.indexOf("The Football League"));
        assertNotNull(find(AuthoritiesScreenTable.ROW_NAME + 0));
        assertSound("Governing bodies, the tree");
    }

    @Test
    void aBodyHasItsOwnPageAndABackButton() {
        openScreen(1280, 720);
        open(GameScreenId.AUTHORITIES);
        com.rndmodgames.futtoboru.tables.widgets.EntityLink.openAuthority(
                screen.menuManager, authority("football-association"));
        frame();
        assertEquals(GameScreenId.AUTHORITIES, current());
        String page = text(stage().getRoot());
        assertTrue(page.contains("The Football Association") && page.contains("FA Cup"), page);
        assertTrue(page.contains("International Football Association Board"), "its parent: " + page);
        assertNotNull(find(AuthoritiesScreenTable.ALL_BUTTON));
        press(find(AuthoritiesScreenTable.ALL_BUTTON));
        frame();
        assertTrue(text(stage().getRoot()).contains("Scottish Football Association"));
        assertSound("Governing bodies, one body");
    }

    @Test
    void aSecondCountryGroupsTheCompetitionsAndOffersAFilter() {
        openScreen(1280, 720);
        open(GameScreenId.COMPETITIONS);
        assertNull(find(CompetitionsScreenTable.FILTER_ALL), "one country: no filter");
        assertFalse(text(stage().getRoot()).contains("Scottish Test League"));

        Country scotland = null;
        for (Country c : DatabaseLoader.getInstance().getCountries()) {
            if ("scotland".equals(c.getDataId())) {
                scotland = c;
            }
        }
        assertNotNull(scotland);
        League scottish = new League();
        scottish.setId(game.getIdAllocator().nextId());
        scottish.setName("Scottish Test League");
        scottish.setDataId("scottish-test-league");
        scottish.setCountry(scotland);
        scottish.setRules(CompetitionRules.createHistoricalRules());
        scottish.setLeagueClubs(new ArrayList<>());
        game.getMainAuthority().getLeagues().add(scottish);

        open(GameScreenId.HOME);
        open(GameScreenId.COMPETITIONS);
        assertNotNull(find(CompetitionsScreenTable.FILTER_ALL), "two countries: the filter");
        assertNotNull(find(CompetitionsScreenTable.GROUP_PREFIX + "scotland"), "a heading for Scotland");
        assertNotNull(find(CompetitionsScreenTable.GROUP_PREFIX + "england"), "a heading for England");
        String both = text(stage().getRoot());
        assertTrue(both.contains("Scottish Test League") && both.contains("Football League"), both);

        // narrow to Scotland: its league stays, England's goes
        press(find(CompetitionsScreenTable.FILTER_PREFIX + 1)); // England, Scotland by name
        frame();
        String scottishOnly = text(stage().getRoot());
        assertTrue(scottishOnly.contains("Scottish Test League"), scottishOnly);
        assertFalse(scottishOnly.contains("FA Cup"), scottishOnly);
        assertSound("Competitions, two countries");
    }
}
