package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** CRAM-WORLD: the world options of a save (recorded, badged when non-default, kept by the save format). */
class WorldOptionsTests {

    private static Season season(int year) {
        Season season = new Season();
        season.setStartDate(LocalDateTime.of(year, 4, 1, 0, 0));
        return season;
    }

    @Test
    void defaultsAreNotBadgedAndOthersAre() {
        SaveGame game = new SaveGame();
        WorldOptions.record(game, season(1888), "ecs"); // E06-FLIP: the ECS engine is the default (D53)
        assertEquals("1888", game.getWorld().get(WorldOptions.START_SEASON));
        assertEquals("ecs", game.getWorld().get(WorldOptions.MATCH_ENGINE));
        assertTrue(WorldOptions.nonDefault(game).isEmpty());
        assertFalse(WorldOptions.nonDefaultSeason(season(1888)));

        SaveGame other = new SaveGame();
        WorldOptions.record(other, season(1890), "instant");
        assertEquals("1890", WorldOptions.nonDefault(other).get(WorldOptions.START_SEASON));
        assertEquals("instant", WorldOptions.nonDefault(other).get(WorldOptions.MATCH_ENGINE), "the legacy mode");
        assertTrue(WorldOptions.nonDefaultSeason(season(1890)));
    }

    @Test
    void anOlderSaveHasNoWorldOptionsAndNeverNull() {
        SaveGame game = new SaveGame();
        game.setWorld(null);
        assertNotNull(game.getWorld());
        assertTrue(game.getWorld().isEmpty());
    }

    @Test
    void theWorldOptionsSurviveTheSaveFormatWithoutBumpingTheVersion() {
        SaveGame game = new SaveGame();
        game.setSeed(42L);
        WorldOptions.record(game, season(1890), "ecs");
        String text = SaveCodec.encode(game, "World", LocalDateTime.of(2000, 1, 1, 0, 0));
        assertTrue(SaveCodec.SAVE_VERSION >= 14, "v14 or later (v15 NAT-08, v16 NAT-14a, v17 ASM-10)"); // v9 = ECO-05, v10 = ECO-11, v11 = MGR-03b (rung latch, title), v12 = RG-4 (regen pool), v13 = DC-02 (countries), v14 = SUCC-05 (family); not the world options
        LoadResult result = SaveCodec.decode(text);
        assertNotNull(result.getGame(), String.valueOf(result.getMessage()));
        assertEquals("1890", result.getGame().getWorld().get(WorldOptions.START_SEASON));
        assertEquals("ecs", result.getGame().getWorld().get(WorldOptions.MATCH_ENGINE));
        assertEquals(42L, result.getGame().getSeed());
    }
}
