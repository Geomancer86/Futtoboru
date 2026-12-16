package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail.Place;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail.Source;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail.Value;

/** LD-03 (D73): the league-detail resolver: pack, preset tier and country rows, start country, override. */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class LeagueDetailTests {

    private static GameData data;
    private static DetailPresets presets;

    @BeforeAll
    static void load() {
        data = GameData.loadDefault();
        presets = DetailPresets.from(data);
    }

    private static Value historical(String start, String league, String country, int level) {
        return LeagueDetail.resolve(presets, DetailPresets.TIERS, Map.of(), start, Map.of(),
                new Place(league, country, level), LeagueDetail.baseline(league, country));
    }

    @Test
    void historicalWorldIsTodaysWorld() {
        Value england = historical("england", "football-league", "england", 1);
        assertEquals(Detail.FULL, england.detail());
        assertTrue(england.playable());
        Value scotland = historical("england", "scottish-league", "scotland", 1);
        assertEquals(Detail.FULL, scotland.detail());
        assertTrue(scotland.playable(), "Scotland is playable, as before LD-05 (FIX-LDSTART)");
        assertEquals(Source.COUNTRY, scotland.source());
        assertTrue(scotland.builds());
        Value argentina = historical("england", ForeignLeagues.ARGENTINA, "argentina", 1);
        assertEquals(Detail.SCORES, argentina.detail());
        assertFalse(argentina.builds());
        assertTrue(argentina.background());
        Value irish = historical("england", "irish-league", "ireland", 1);
        assertEquals(Detail.FULL, irish.detail(), "the Irish League builds as today");
        assertTrue(irish.playable(), "LD-05: Irish posts stay on the job board, as today");
        assertEquals(Source.COUNTRY, irish.source());
        Value nowhere = historical("england", null, "nowhere-land", 1);
        assertEquals(Detail.FULL, nowhere.detail(), "a country with no row and no manifest league builds");
        assertFalse(nowhere.playable());
        assertEquals(Source.PACK, nowhere.source());
        Value uruguay = historical("england", "uruguayan-primera-division", "uruguay", 1);
        assertEquals(Detail.SCORES, uruguay.detail(), "a manifest league is its manifest detail");
    }

    @Test
    void theStartCountryIsFullAndPlayable() {
        Value argentina = historical("argentina", ForeignLeagues.ARGENTINA, "argentina", 1);
        assertEquals(Detail.FULL, argentina.detail());
        assertTrue(argentina.playable());
        assertEquals(Source.START, argentina.source());
    }

    @Test
    void anOverrideWins() {
        Value byId = LeagueDetail.resolve(presets, DetailPresets.TIERS, Map.of("scottish-league", Detail.SQUADS),
                "england", Map.of(), new Place("scottish-league", "scotland", 1), Detail.FULL);
        assertEquals(Detail.SQUADS, byId.detail());
        assertEquals(Source.OVERRIDE, byId.source());
        Value byLevel = LeagueDetail.resolve(presets, DetailPresets.TIERS, Map.of("argentina:1", Detail.FULL), "england",
                Map.of(), new Place(ForeignLeagues.ARGENTINA, "argentina", 1), Detail.SCORES);
        assertEquals(Detail.FULL, byLevel.detail());
        assertFalse(byLevel.playable(), "an override sets detail; playable stays the preset's");
        Value down = LeagueDetail.resolve(presets, DetailPresets.TIERS, Map.of("england", Detail.NAMES), "england",
                Map.of(), new Place("football-league", "england", 1), Detail.FULL);
        assertEquals(Detail.NAMES, down.detail());
        assertFalse(down.playable(), "playable needs Quick or Full");
        assertFalse(down.background());
    }

    @Test
    void tierRulesAndOtherPresets() {
        Map<String, String> tiers = Map.of("italy", "T2");
        Value top = LeagueDetail.resolve(presets, DetailPresets.TIERS, Map.of(), "england", tiers,
                new Place("serie-a", "italy", 1), Detail.FULL);
        assertEquals(Detail.FULL, top.detail());
        assertTrue(top.playable());
        assertEquals(Source.TIER, top.source());
        Value second = LeagueDetail.resolve(presets, DetailPresets.TIERS, Map.of(), "england", tiers,
                new Place("serie-b", "italy", 2), Detail.FULL);
        assertEquals(Detail.SQUADS, second.detail());
        assertFalse(second.playable());
        Value deep = LeagueDetail.resolve(presets, "deep", Map.of(), "england", tiers, new Place("serie-b", "italy", 2),
                Detail.FULL);
        assertEquals(Detail.QUICK, deep.detail());
        assertTrue(deep.playable());
        Value unknown = LeagueDetail.resolve(presets, "nope", Map.of(), "england", tiers,
                new Place("serie-b", "italy", 2), Detail.FULL);
        assertEquals(Detail.SQUADS, unknown.detail(), "an unknown preset reads as the default");
    }

    @Test
    void anOldSaveIsTheHistoricalWorld() {
        SaveGame old = new SaveGame();
        old.setGameDate(LocalDateTime.of(1895, 6, 1, 0, 0));
        assertEquals(DetailPresets.TIERS, WorldOptions.leagueDetail(old));
        assertTrue(WorldOptions.leagueDetailOverrides(old).isEmpty());
        Value a = LeagueDetail.of(old, ForeignLeagues.ARGENTINA);
        assertEquals(Detail.SCORES, a.detail());
        assertTrue(ForeignLeagues.runs(old), "the digest still runs");
        WorldOptions.recordLeagueDetail(old, DetailPresets.TIERS, Map.of(ForeignLeagues.ARGENTINA, Detail.OFF));
        assertFalse(ForeignLeagues.runs(old), "a league turned off shows no digest");
    }

    @Test
    void theBuildFoundsWhatBuilds() {
        assertTrue(LeagueDetail.atBuild(data, "scottish-league", "scotland", 1).builds());
        assertTrue(LeagueDetail.atBuild(data, "irish-league", "ireland", 1).builds());
        assertTrue(LeagueDetail.atBuild(data, "football-league-third", "england", 3).builds());
        assertEquals("england", LeagueDetail.startCountry(data));
        assertFalse(LeagueDetail.atBuild(data, ForeignLeagues.ARGENTINA, "argentina", null).builds(),
                "an England career follows Argentina by its digest");
    }
}
