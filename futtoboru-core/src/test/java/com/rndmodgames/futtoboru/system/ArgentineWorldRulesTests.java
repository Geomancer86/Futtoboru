package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.AuthorityManager;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.tables.authority.AuthorityOverview;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionListing;

/**
 * FIX-ARG-WORLD, plain rules: a cup draw stops time only for a cup the player's club is in or his country plays; a cup
 * of an unselected country stays out of a new world; the Authority screen's bodies and offices follow the club's
 * country (England unchanged); the Competitions list puts the player's country first.
 */
class ArgentineWorldRulesTests {

    private static Country country(long id, String dataId, String name) {
        Country c = new Country();
        c.setId(id);
        c.setDataId(dataId);
        c.setCommonName(name);
        return c;
    }

    private static final Country ENGLAND = country(1L, "england", "England");
    private static final Country ARGENTINA = country(2L, "argentina", "Argentina");

    private static Competition cup(Country country) {
        Competition c = new Competition();
        c.setId(50L);
        c.setCompetitionType(Competition.COMPETITION_CUP);
        c.setCountryId(country == null ? null : country.getId());
        return c;
    }

    private static SaveGame gameAt(Club club) {
        SaveGame game = new SaveGame();
        Person owner = new Person();
        owner.setCurrentClubId(club.getId());
        game.setOwner(owner);
        List<Club> clubs = new ArrayList<>();
        clubs.add(club);
        game.setAllClubs(clubs);
        return game;
    }

    private static Club club(long id, Country country) {
        Club c = new Club("Club " + id);
        c.setId(id);
        c.setCountry(country);
        return c;
    }

    @Test
    void aCupDrawStopsTimeOnlyForTheClubsOwnCupOrCountry() {
        Club lomas = club(10L, ARGENTINA);
        SaveGame game = gameAt(lomas);
        CompetitionEdition faCup = new CompetitionEdition();
        faCup.setParticipantClubsIds(new ArrayList<>(List.of(20L, 21L)));
        assertFalse(AuthorityManager.drawConcernsPlayer(game, cup(ENGLAND), faCup), "the FA Cup is not Lomas's");
        faCup.getParticipantClubsIds().add(10L);
        assertTrue(AuthorityManager.drawConcernsPlayer(game, cup(ENGLAND), faCup), "a club in the draw sees it");

        Club villa = club(11L, ENGLAND);
        CompetitionEdition without = new CompetitionEdition();
        without.setParticipantClubsIds(new ArrayList<>(List.of(20L)));
        assertTrue(AuthorityManager.drawConcernsPlayer(gameAt(villa), cup(ENGLAND), without),
                "his country's cup, as before");
        assertTrue(AuthorityManager.drawConcernsPlayer(gameAt(villa), cup(null), without), "unknown country: as before");
    }

    @Test
    void aCupOfAnUnselectedCountryStaysOutOfTheWorld() {
        assertTrue(NewGameClubs.cupOfAnotherCountry(cup(ENGLAND), List.of(ARGENTINA)));
        assertFalse(NewGameClubs.cupOfAnotherCountry(cup(ENGLAND), List.of(ENGLAND, ARGENTINA)));
        assertFalse(NewGameClubs.cupOfAnotherCountry(cup(null), List.of(ARGENTINA)), "no country: stays");
        Competition league = cup(ENGLAND);
        league.setCompetitionType(Competition.COMPETITION_LEAGUE);
        assertFalse(NewGameClubs.cupOfAnotherCountry(league, List.of(ARGENTINA)), "leagues abroad stay as background");
    }

    @Test
    void theBodiesAndOfficesFollowTheClubsCountry() {
        LivingHistoryData data = LivingHistoryData.loadDefault();
        assertEquals(AuthorityOverview.bodies(), AuthorityOverview.bodiesFor(data, "england"), "England unchanged");
        assertEquals(AuthorityOverview.bodies(), AuthorityOverview.bodiesFor(data, null), "no club: unchanged");
        assertEquals(List.of("aafl"), AuthorityOverview.bodiesFor(data, "argentina"));
        assertEquals(List.of("sfa", "scottish-league"), AuthorityOverview.bodiesFor(data, "scotland"));
        assertEquals("england", AuthorityOverview.countryOf(data, data.body("football-league")), "under the FA");
        assertTrue(AuthorityOverview.officesInCountry(data, "england", "fa"));
        assertTrue(AuthorityOverview.officesInCountry(data, null, "fa"));
        assertFalse(AuthorityOverview.officesInCountry(data, "argentina", "fa"));
    }

    @Test
    void theCompetitionsListPutsThePlayersCountryFirst() {
        CompetitionListing.Row fl = new CompetitionListing.Row("Football League", 14, ENGLAND, null, () -> { });
        CompetitionListing.Row aafl = new CompetitionListing.Row("AAFL", 5, ARGENTINA, null, () -> { });
        assertEquals(List.of(aafl, fl), CompetitionListing.grouped(List.of(fl, aafl)), "by name without a home");
        assertEquals(List.of(fl, aafl), CompetitionListing.grouped(List.of(aafl, fl), ENGLAND));
        assertEquals(List.of(aafl, fl), CompetitionListing.grouped(List.of(fl, aafl), ARGENTINA));
    }
}
