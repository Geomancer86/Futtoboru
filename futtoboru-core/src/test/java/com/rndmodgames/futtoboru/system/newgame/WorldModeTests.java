package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** W-01 (D63): the world setting: Historical by default, kept by the save, presets set it, B greyed under Living History. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class WorldModeTests {

    @Test
    void historicalIsTheDefaultAndLeavesNoMark() {
        assertEquals(WorldMode.HISTORICAL, WorldMode.DEFAULT);
        assertEquals(WorldMode.HISTORICAL, new NewCareerChoices().worldMode());
        assertEquals(WorldMode.HISTORICAL, WorldMode.parse(null));
        assertEquals(WorldMode.HISTORICAL, WorldMode.parse("nonsense"));
        SaveGame game = new SaveGame();
        WorldOptions.recordWorldMode(game, WorldMode.HISTORICAL);
        assertNull(game.getWorld().get(WorldOptions.WORLD_MODE));
        assertEquals(WorldMode.HISTORICAL, WorldOptions.worldMode(game));
        assertTrue(WorldOptions.nonDefault(game).isEmpty());
        assertNull(WorldMode.HISTORICAL.subtitleKey());
    }

    @Test
    void livingAndSandboxAreBadgedAndSurviveTheSave() {
        for (WorldMode mode : new WorldMode[] { WorldMode.LIVING_HISTORY, WorldMode.SANDBOX }) {
            SaveGame game = new SaveGame();
            WorldOptions.recordWorldMode(game, mode);
            assertEquals(mode.id(), WorldOptions.nonDefault(game).get(WorldOptions.WORLD_MODE));
            String text = SaveCodec.encode(game, "World", LocalDateTime.of(2000, 1, 1, 0, 0));
            SaveGame back = SaveCodec.decode(text).getGame();
            assertEquals(mode, WorldOptions.worldMode(back));
        }
    }

    @Test
    void presetsSetTheWorldMode() {
        assertEquals(WorldMode.HISTORICAL, RealismPreset.HISTORICAL.worldMode());
        assertEquals(WorldMode.HISTORICAL, RealismPreset.BALANCED.worldMode());
        assertEquals(WorldMode.LIVING_HISTORY, RealismPreset.LIVING.worldMode());
        assertEquals(WorldMode.SANDBOX, RealismPreset.SANDBOX.worldMode());
        assertNull(RealismPreset.CUSTOM.worldMode());
        assertEquals(RealismPreset.LIVING, RealismPreset.parse("living"));
        assertEquals(RealismPreset.SANDBOX, RealismPreset.parse("sandbox"));
    }

    @Test
    void guidedDivergenceIsGreyedUnderLivingHistoryOnly() {
        assertTrue(WorldOptions.divergenceGuidedAllowed(WorldMode.HISTORICAL));
        assertFalse(WorldOptions.divergenceGuidedAllowed(WorldMode.LIVING_HISTORY));
        assertTrue(WorldOptions.divergenceGuidedAllowed(WorldMode.SANDBOX));
    }
}
