package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * LD-05 (D73): the New career start list reads the league-detail resolver: the Historical world offers today's list
 * (the starting country plays Full and playable, Scotland too when the career starts there); a level made AI only by
 * hand offers no club and says why.
 */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class PlayableGateStartListTests extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static NewCareerBuilder builder() {
        Futtoboru app = new Futtoboru(1888L);
        app.prepareNewGame();
        return new NewCareerBuilder(app);
    }

    private static Country country(String id) {
        return DatabaseLoader.getInstance().getCountryByDataId(id);
    }

    private static NewCareerChoices choices(String start) {
        return new NewCareerChoices().season(DatabaseLoader.getInstance().getSeasonByDataId("1888-89"))
                .countries(List.of(country("england"), country("scotland"))).startingCountry(country(start))
                .profession(DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY));
    }

    @Test
    void theHistoricalWorldKeepsTodaysList() {
        NewCareerBuilder builder = builder();
        for (String start : List.of("england", "scotland")) {
            NewCareerChoices c = choices(start);
            List<Club> today = builder.clubsFor(c.profession(), c.startingCountry());
            assertFalse(today.isEmpty(), start);
            assertEquals(today, builder.clubsFor(c), start + ": the same clubs as before LD-05");
            assertTrue(builder.hiddenWhy(c).isEmpty(), start);
        }
    }

    @Test
    void anOverrideMakingALevelAiOnlyHidesItsClubsWithAWhyLine() {
        NewCareerBuilder builder = builder();
        NewCareerChoices c = choices("england");
        c.leagueDetailOverrides().put("football-league", Detail.SQUADS);
        List<Club> all = builder.clubsFor(c.profession(), c.startingCountry());
        List<Club> offered = builder.clubsFor(c);
        assertTrue(offered.size() < all.size(), "the Football League's clubs are left out");
        assertFalse(offered.contains(DatabaseLoader.getInstance().getClubByDataId("preston-north-end")));
        assertFalse(offered.isEmpty(), "clubs outside the League are still offered");
        List<String> why = builder.hiddenWhy(c);
        assertEquals(1, why.size(), why.toString());
        assertTrue(why.get(0).contains("Football League") && why.get(0).contains("AI only"), why.get(0));

        c.leagueDetailOverrides().clear();
        c.leagueDetailOverrides().put("england", Detail.SCORES);
        assertTrue(builder.clubsFor(c).isEmpty(), "the whole country AI only: no start club");
        assertFalse(builder.hiddenWhy(c).isEmpty());
    }
}
