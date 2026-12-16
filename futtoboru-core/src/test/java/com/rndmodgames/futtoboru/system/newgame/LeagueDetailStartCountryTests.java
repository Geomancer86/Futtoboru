package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail.Source;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail.Value;

/**
 * FIX-LDSTART (D31): the league-detail resolver's start country is the country the career starts in, not the start
 * season's first country. The Scottish 1890-91 card (season.json {@code startCountries}: Scotland, countries England
 * and Ireland) resolves the Scottish League Full and playable as the start and England by its preset row; English
 * 1888 and Argentine 1893 starts are unchanged.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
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
        assertEquals(Source.COUNTRY, scots.source(), "Scotland by its row in an English career");
        assertTrue(scots.builds());
        assertFalse(LeagueDetail.atBuild(data, ForeignLeagues.ARGENTINA, "argentina", null).builds());

        data.useStartSeason("1893");
        assertEquals("argentina", LeagueDetail.startCountry(data));
        Value arg = LeagueDetail.atBuild(data, ForeignLeagues.ARGENTINA, "argentina", 1);
        assertTrue(arg.builds() && arg.playable(), "an Argentine career plays Argentina");
        assertEquals(Source.COUNTRY, LeagueDetail.atBuild(data, "football-league", "england", 1).source());
    }
}
