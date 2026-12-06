package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail.Place;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail.Source;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail.Value;

/**
 * FIX-LDSTART (D31): the league-detail resolver's start country is the country the career starts in, not the start
 * season's first country. The Scottish 1890-91 card (season.json {@code startCountries}: Scotland, countries England
 * and Ireland) resolves the Scottish League Full and playable and England by its preset row; English 1888 and
 * Argentine 1893 starts are unchanged.
 */
class LeagueDetailStartCountryTests {

    private static GameData data;
    private static DetailPresets presets;

    @BeforeAll
    static void load() {
        data = GameData.loadDefault();
        presets = DetailPresets.from(data);
    }

    @AfterEach
    void defaultSeason() {
        data.useStartSeason(null);
    }

    @Test
    void theScottishCardStartsInScotland() {
        data.useStartSeason("1890-91");
        assertEquals("1890-91", data.startSeason());
        assertEquals("scotland", LeagueDetail.startCountry(data), "the card's own start country, not England");
        Value scots = LeagueDetail.atBuild(data, "scottish-league", "scotland", 1);
        assertEquals(Detail.FULL, scots.detail());
        assertTrue(scots.playable(), "the player's league is playable");
        assertEquals(Source.START, scots.source());
        Value england = LeagueDetail.atBuild(data, "football-league", "england", 1);
        assertEquals(Detail.FULL, england.detail());
        assertEquals(Source.COUNTRY, england.source(), "England follows its preset row");
        assertEquals(presets.defaultPreset().country("england", 1).playable(), england.playable());
    }

    @Test
    void englishAndArgentineStartsAreUnchanged() {
        data.useStartSeason("1888-89");
        assertEquals("england", LeagueDetail.startCountry(data));
        assertEquals(Source.START, LeagueDetail.atBuild(data, "football-league", "england", 1).source());
        Value scots = LeagueDetail.atBuild(data, "scottish-league", "scotland", 1);
        assertFalse(scots.playable(), "Scotland stays AI only in an English career");
        assertFalse(LeagueDetail.atBuild(data, ForeignLeagues.ARGENTINA, "argentina", null).builds());

        data.useStartSeason("1893");
        assertEquals("argentina", LeagueDetail.startCountry(data));
        Value arg = LeagueDetail.atBuild(data, ForeignLeagues.ARGENTINA, "argentina", 1);
        assertTrue(arg.builds() && arg.playable(), "an Argentine career plays Argentina");
        assertEquals(Source.COUNTRY, LeagueDetail.atBuild(data, "football-league", "england", 1).source());
    }

    @Test
    void aKnownStartingCountryWinsAtTheBuild() {
        data.useStartSeason("1888-89");
        Value scots = LeagueDetail.atBuild(data, "scottish-league", "scotland", 1, "scotland");
        assertTrue(scots.playable());
        assertEquals(Source.START, scots.source());
    }

    @Test
    void aRunningCareerUsesItsOwnCountry() {
        assertNull(LeagueDetail.careerCountry(null));
        assertNull(LeagueDetail.careerCountry(new SaveGame()));
        Country scotland = country("scotland");
        SaveGame game = new SaveGame();
        Person owner = new Person();
        owner.setCurrentCountry(scotland);
        game.setOwner(owner);
        assertEquals("scotland", LeagueDetail.careerCountry(game));

        // an owner with no country yet: his club's country
        Club club = new Club();
        club.setId(7L);
        club.setCountry(scotland);
        List<Club> clubs = new ArrayList<>();
        clubs.add(club);
        game.setAllClubs(clubs);
        owner.setCurrentCountry(null);
        owner.setCurrentClubId(7L);
        assertEquals("scotland", LeagueDetail.careerCountry(game));

        Value v = LeagueDetail.resolve(presets, DetailPresets.TIERS, Map.of(), LeagueDetail.careerCountry(game),
                Map.of(), new Place("scottish-league", "scotland", 1),
                LeagueDetail.baseline("scottish-league", "scotland"));
        assertTrue(v.playable());
    }

    private static Country country(String id) {
        Country c = new Country();
        c.setDataId(id);
        return c;
    }
}
