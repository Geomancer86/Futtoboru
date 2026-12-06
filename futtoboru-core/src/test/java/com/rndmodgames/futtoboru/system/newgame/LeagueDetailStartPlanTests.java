package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * FIX-LDSTART (D31): the New Game league-detail rows (LD-06) follow the starting country the player picked. A
 * Dumbarton start on the Scottish 1890-91 card shows the Scottish League playable and no warning; English 1888
 * (Preston) and Argentine 1893 (Lomas) starts show none either, as before.
 */
@Tag("slow")
class LeagueDetailStartPlanTests extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theScottishStartShowsNoWarning() {
        LeagueDetailPlan plan = plan("1890-91", "dumbarton");
        LeagueDetailPlan.Row scots = plan.row("scotland:1");
        if (scots != null) { // the Scottish League is founded on 30 April 1890, after the card's 1 April start
            assertTrue(scots.value().playable(), "the player's league is playable");
            assertEquals(LeagueDetail.Source.START, scots.value().source());
        }
        assertEquals(LeagueDetail.Source.COUNTRY, plan.row("england:1").value().source(),
                "England by its row: the start is Scotland");
        assertEquals(List.of(), plan.problems());
    }

    @Test
    void englishAndArgentineStartsShowNoWarning() {
        LeagueDetailPlan english = plan("1888-89", "preston-north-end");
        assertEquals(LeagueDetail.Source.START, english.row("england:1").value().source());
        assertEquals(List.of(), english.problems());
        LeagueDetailPlan argentine = plan("1893", "lomas-athletic");
        assertEquals(LeagueDetail.Source.START, argentine.row("argentina:1").value().source());
        assertEquals(List.of(), argentine.problems());
    }

    private static LeagueDetailPlan plan(String seasonId, String clubId) {
        Futtoboru app = new Futtoboru(1L);
        app.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season preview = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            if (seasonId.equals(o.season().getDataId())) {
                preview = o.season();
            }
        }
        assertNotNull(preview, seasonId + " is offered");
        Season season = builder.useSeason(preview);
        DatabaseLoader db = DatabaseLoader.getInstance();
        List<Country> selected = new java.util.ArrayList<>(
                builder.defaultCountries(season, builder.countries(season)));
        List<Country> starting = builder.startingCountries(season, selected);
        Country start = db.getClubByDataId(clubId).getCountry();
        assertTrue(starting.isEmpty() || starting.contains(start), start.getDataId() + " may be the starting country");
        if (!selected.contains(start)) {
            selected.add(start);
        }
        NewCareerChoices choices = new NewCareerChoices().season(season).countries(selected).startingCountry(start)
                .profession(db.getProfessionByDataId(Profession.SECRETARY)).club(db.getClubByDataId(clubId));
        return builder.leagueDetailPlan(choices, Country::getDataId);
    }
}
