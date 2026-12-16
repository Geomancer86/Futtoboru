package com.rndmodgames.futtoboru.engine.country;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionKind;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * DC-02 (D80): one resolver for the country of a club, league, competition, edition and game; England resolves from
 * its explicit data like Scotland and Argentina, and every league of a new game carries its country.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class CountryContextTests extends BaseTest {

    private static DatabaseLoader db() {
        return DatabaseLoader.getInstance();
    }

    @Test
    void clubsResolveTheirDataCountryEnglandLikeAnyOther() {
        assertEquals("england", CountryContext.of(db().getClubByDataId("preston-north-end")));
        assertEquals("scotland", CountryContext.of(db().getClubByDataId("abercorn")));

        Club argentine = new Club();
        argentine.setCountry(db().getCountryByDataId("argentina"));
        assertEquals("argentina", CountryContext.of(argentine));

        Club noCountry = new Club();
        noCountry.setDataId("abercorn");
        assertEquals("scotland", CountryContext.of(noCountry), "no country on the object: its data record's");
        assertNull(CountryContext.of(new Club()), "a club of no country and no record has none (no England default)");
        assertNull(CountryContext.of((Club) null));
    }

    @Test
    void competitionsResolveTheirOwnCountryOrTheirRecordsAndContinentalHaveNone() {
        assertEquals("england", CountryContext.of(db().getCompetitionByDataId("fa-cup")));
        assertEquals("england", CountryContext.of(db().getCompetitionByDataId("football-league")));
        assertEquals("scotland", CountryContext.of(db().getCompetitionByDataId("scottish-cup")));

        Competition argentine = new Competition();
        argentine.setCountryId(db().getCountryByDataId("argentina").getId());
        assertEquals("argentina", CountryContext.of(argentine));

        Competition recordOnly = new Competition();
        recordOnly.setDataId("scottish-league");
        assertEquals("scotland", CountryContext.of(recordOnly), "no country id: the data record's country");

        Competition continental = new Competition();
        continental.setKind(CompetitionKind.CONTINENTAL);
        continental.setDataId("scottish-league");
        assertNull(CountryContext.of(continental), "a continental cup belongs to no one country");
        assertNull(CountryContext.of(new Competition()));
    }

    @Test
    void leaguesResolveTheirCountryNeverNull() {
        League scottish = new League();
        scottish.setCountry(db().getCountryByDataId("scotland"));
        assertEquals("scotland", CountryContext.of(scottish));

        League argentine = new League();
        argentine.setCountryDataId("argentina");
        assertEquals("argentina", CountryContext.of(argentine), "the calendar country when no country is set");

        League byRecord = new League();
        byRecord.setDataId("scottish-league");
        assertEquals("scotland", CountryContext.of(byRecord), "the competition record's country");

        assertEquals(CountryContext.LEGACY_COUNTRY, CountryContext.of(new League()), "a bare league: the legacy one");
        assertEquals("england", CountryContext.LEGACY_COUNTRY);
    }

    @Test
    void aNewGamesClubsEditionsAndHomeResolve() {
        SaveGame game = NewGameFixture.newGame(application);
        for (Club c : game.getAllClubs()) {
            assertNotNull(CountryContext.of(c), c.getName() + " carries its country from the data");
        }
        // a league formed in play (the new game starts before the League's founding day), with one edition
        League fl = new League();
        fl.setId(game.getIdAllocator().nextId());
        fl.setDataId("football-league");
        fl.setCountry(db().getCountryByDataId("england"));
        CompetitionEdition edition = new CompetitionEdition();
        edition.setId(game.getIdAllocator().nextId());
        fl.getEditions().add(edition);
        game.getMainAuthority().getLeagues().add(fl);
        assertEquals("england", CountryContext.of(game, edition), "an edition: its league's country");
        assertNull(CountryContext.of(game, new CompetitionEdition()), "an edition no league holds");
        assertEquals("england", CountryContext.home(game), "an 1888-89 career is at home in England");
        assertEquals(CountryContext.LEGACY_COUNTRY, CountryContext.home(null));
    }
}
