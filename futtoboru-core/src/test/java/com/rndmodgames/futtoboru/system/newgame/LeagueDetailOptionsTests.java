package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.localization.LanguageModLoader;

/** LD-02 (D73): the league-detail world option: recorded, badged when non-default, kept by the save, old saves default. */
class LeagueDetailOptionsTests {

    private static Map<String, Detail> overrides() {
        Map<String, Detail> out = new TreeMap<>();
        out.put("scotland:1", Detail.SQUADS);
        out.put("argentina-afa:2", Detail.QUICK);
        return out;
    }

    @Test
    void theDefaultWorldIsRecordedButNotBadged() {
        SaveGame game = new SaveGame();
        WorldOptions.recordLeagueDetail(game, null, null);
        assertEquals(DetailPresets.TIERS, game.getWorld().get(WorldOptions.LEAGUE_DETAIL));
        assertNull(game.getWorld().get(WorldOptions.LEAGUE_DETAIL_OVERRIDES), "no hand changes, no key");
        assertTrue(WorldOptions.nonDefault(game).isEmpty());
        assertFalse(new NewCareerChoices().leagueDetailNonDefault());
    }

    @Test
    void anotherPresetOrAHandChangeIsBadged() {
        SaveGame game = new SaveGame();
        WorldOptions.recordLeagueDetail(game, "deep", null);
        assertEquals("deep", WorldOptions.nonDefault(game).get(WorldOptions.LEAGUE_DETAIL));

        SaveGame changed = new SaveGame();
        WorldOptions.recordLeagueDetail(changed, DetailPresets.TIERS, overrides());
        Map<String, String> badges = WorldOptions.nonDefault(changed);
        assertNull(badges.get(WorldOptions.LEAGUE_DETAIL), "the preset is still the default");
        assertEquals("argentina-afa:2=quick,scotland:1=squads", badges.get(WorldOptions.LEAGUE_DETAIL_OVERRIDES));

        NewCareerChoices choices = new NewCareerChoices();
        choices.leagueDetailOverrides().put("scotland:1", Detail.NAMES);
        assertTrue(choices.leagueDetailNonDefault());
    }

    @Test
    void theLeagueDetailSurvivesTheSaveFormat() {
        SaveGame game = new SaveGame();
        game.setSeed(7L);
        WorldOptions.recordLeagueDetail(game, "home", overrides());
        String text = SaveCodec.encode(game, "Detail", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult result = SaveCodec.decode(text);
        assertNotNull(result.getGame(), String.valueOf(result.getMessage()));
        assertEquals("home", WorldOptions.leagueDetail(result.getGame()));
        assertEquals(overrides(), WorldOptions.leagueDetailOverrides(result.getGame()));
    }

    @Test
    void anOlderSaveReadsAsTheHistoricalWorld() {
        SaveGame old = new SaveGame();
        old.setSeed(7L);
        String text = SaveCodec.encode(old, "Old", LocalDateTime.of(2000, 1, 1, 0, 0));
        SaveGame loaded = SaveCodec.decode(text).getGame();
        assertNotNull(loaded);
        assertNull(loaded.getWorld().get(WorldOptions.LEAGUE_DETAIL), "nothing written for an older save");
        assertEquals(DetailPresets.TIERS, WorldOptions.leagueDetail(loaded));
        assertTrue(WorldOptions.leagueDetailOverrides(loaded).isEmpty());
        assertEquals(LanguageModLoader.getValue("league_detail_preset_tiers"),
                LeagueDetailWords.presetWord(WorldOptions.leagueDetail(loaded)));
        assertEquals("Historical world", LeagueDetailWords.presetWord(null));
        assertTrue(WorldOptions.nonDefault(loaded).isEmpty());
    }

    @Test
    void malformedOverridesAreSkippedAndOldNamesRead() {
        Map<String, Detail> read = WorldOptions.parseOverrides("scotland:1=L1,bad,=full,wales:1=nonsense, england:2 = quick");
        assertEquals(Map.of("scotland:1", Detail.SQUADS, "england:2", Detail.QUICK), read);
        assertTrue(WorldOptions.parseOverrides(null).isEmpty());
        assertEquals("", WorldOptions.encodeOverrides(Map.of("a,b", Detail.FULL)));
    }

    @Test
    void theOverrideLinesShowTheWordAndItsStars() {
        List<String> lines = LeagueDetailWords.overrideLines(overrides());
        assertEquals(2, lines.size());
        assertTrue(lines.get(1).startsWith("Scotland, level 1: Squads"), lines.get(1));
        assertTrue(lines.get(1).contains("3"), "three stars: " + lines.get(1));
        assertTrue(lines.get(0).startsWith("Argentina afa, level 2: Quick"), lines.get(0));
        assertEquals(LanguageModLoader.getValue("league_detail_no_overrides"), LeagueDetailWords.overridesText(Map.of()));
        assertEquals("Off", LeagueDetailWords.detailWithStars(Detail.OFF), "Off has no stars");
    }
}
