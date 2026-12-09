package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionsScreenTable;
import com.rndmodgames.futtoboru.tables.competitions.ConfederationGroups;

/**
 * W65-14 (D46), headless at 1280x720 and 960x540: in a 1965 world (the autumn save moved to August 1965 with leagues of
 * Scotland, Italy, Argentina and Mexico) the Competitions screen groups the countries under UEFA, CONMEBOL and CONCACAF
 * headings with each country's tier badge; in the 1888 world it shows as before, with no confederation heading.
 * Fits, no error.
 */
@Tag("slow")
class CompetitionsConfederationLayoutTest extends SaveScreenHarness {

    private static final int[][] GROUP_SIZES = { { 1280, 720 }, { 960, 540 } };

    @AfterEach
    void packTiers() {
        ConfederationGroups.useTiers(null);
    }

    private void league(String name, String country) {
        League l = new League();
        l.setId(game.getIdAllocator().nextId());
        l.setName(name);
        l.setCountry(DatabaseLoader.getInstance().getCountryByDataId(country));
        assertNotNull(l.getCountry(), country);
        l.setLeagueClubs(new ArrayList<>());
        game.getMainAuthority().getLeagues().add(l);
    }

    private float y(Actor a) {
        return a.localToStageCoordinates(new Vector2(0, 0)).y;
    }

    @Test
    void aNineteenSixtyFiveWorldIsGroupedByConfederationWithTiers() {
        game.setGameDate(LocalDateTime.of(1965, 8, 21, 9, 0));
        league("Scottish League", "scotland");
        league("Serie A", "italy");
        league("Primera Division", "argentina");
        league("Liga Mayor", "mexico");
        ConfederationGroups.useTiers(Map.of("england", "T1", "scotland", "T1", "argentina", "T1", "italy", "T2",
                "mexico", "T3"));
        for (int[] size : GROUP_SIZES) {
            String at = " at " + size[0] + "x" + size[1];
            openScreen(size[0], size[1]);
            open(GameScreenId.COMPETITIONS);
            Actor uefa = find(CompetitionsScreenTable.CONFEDERATION_PREFIX + "uefa");
            Actor conmebol = find(CompetitionsScreenTable.CONFEDERATION_PREFIX + "conmebol");
            Actor concacaf = find(CompetitionsScreenTable.CONFEDERATION_PREFIX + "concacaf");
            assertNotNull(uefa, "the UEFA heading" + at);
            assertNotNull(conmebol, "the CONMEBOL heading" + at);
            assertNotNull(concacaf, "the CONCACAF heading" + at);
            assertTrue(y(uefa) > y(conmebol) && y(conmebol) > y(concacaf),
                    "the home confederation (UEFA) first, then CONMEBOL, then CONCACAF" + at);
            Actor italy = find(CompetitionsScreenTable.GROUP_PREFIX + "italy");
            assertNotNull(italy, "Italy's heading");
            assertTrue(y(uefa) > y(italy) && y(italy) > y(conmebol), "Italy under UEFA" + at);
            Label t2 = find(CompetitionsScreenTable.TIER_PREFIX + "italy");
            assertNotNull(t2, "Italy's tier badge" + at);
            assertEquals("Tier 2", t2.getText().toString());
            assertEquals("Tier 1", ((Label) find(CompetitionsScreenTable.TIER_PREFIX + "argentina")).getText().toString());
            assertEquals("Tier 3", ((Label) find(CompetitionsScreenTable.TIER_PREFIX + "mexico")).getText().toString());
            assertNotNull(find(CompetitionsScreenTable.FILTER_ALL), "the country filter is still there");
            assertSound("Competitions, a 1965 world by confederation" + at);
        }
    }

    @Test
    void theEighteenEightyEightWorldShowsAsBefore() {
        league("Scottish League", "scotland");
        ConfederationGroups.useTiers(Map.of("england", "T1", "scotland", "T1"));
        for (int[] size : GROUP_SIZES) {
            String at = " at " + size[0] + "x" + size[1];
            openScreen(size[0], size[1]);
            open(GameScreenId.COMPETITIONS);
            assertNotNull(find(CompetitionsScreenTable.GROUP_PREFIX + "scotland"), "the country headings as before" + at);
            assertNull(find(CompetitionsScreenTable.CONFEDERATION_PREFIX + "uefa"), "no UEFA in 1888" + at);
            assertNull(find(CompetitionsScreenTable.CONFEDERATION_PREFIX + CompetitionsScreenTable.NO_CONFEDERATION),
                    "no confederation heading at all" + at);
            assertNull(find(CompetitionsScreenTable.TIER_PREFIX + "scotland"), "no tier badge without confederations" + at);
            assertSound("Competitions, the 1888 world" + at);
        }
    }
}
