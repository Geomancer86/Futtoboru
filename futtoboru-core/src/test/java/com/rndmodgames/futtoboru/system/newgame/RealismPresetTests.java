package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** SET-PRESET: the Realism preset sets the rows it governs, a hand change is Custom, the save keeps it. */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class RealismPresetTests {

    @AfterEach
    void reset() {
        Inflation.select(Inflation.DEFAULT);
    }

    @Test
    void historicalIsTheDefaultAndEachPresetSetsInflation() {
        assertEquals(RealismPreset.HISTORICAL, RealismPreset.DEFAULT);
        assertEquals(RealismPreset.HISTORICAL, new NewCareerChoices().preset());
        assertFalse(RealismPreset.HISTORICAL.nonDefault());

        RealismPreset.BALANCED.apply();
        assertEquals(Inflation.REDUCED, Inflation.selectedId());
        RealismPreset.HISTORICAL.apply();
        assertEquals(Inflation.HISTORICAL, Inflation.selectedId());

        Inflation.select(Inflation.OFF);
        RealismPreset.CUSTOM.apply();
        assertEquals(Inflation.OFF, Inflation.selectedId(), "Custom keeps the rows as they are");
    }

    @Test
    void aHandChangeTurnsTheDialToCustom() {
        assertEquals(RealismPreset.CUSTOM, RealismPreset.afterHandChange());
        NewCareerChoices choices = new NewCareerChoices().preset(RealismPreset.BALANCED);
        choices.preset(RealismPreset.afterHandChange());
        assertEquals(RealismPreset.CUSTOM, choices.preset());
    }

    @Test
    void everyPresetHasALabelAndAWhyLine() {
        for (RealismPreset preset : RealismPreset.values()) {
            assertEquals("newgame_preset_" + preset.id(), preset.labelKey());
            assertEquals("newgame_preset_" + preset.id() + "_why", preset.whyKey());
            assertEquals(preset, RealismPreset.parse(preset.id()));
        }
        assertEquals(RealismPreset.DEFAULT, RealismPreset.parse("nonsense"));
        assertEquals(RealismPreset.DEFAULT, RealismPreset.parse(null));
    }

    @Test
    void thePresetIsSavedWithTheWorldAndBadgedWhenNotHistorical() {
        SaveGame older = new SaveGame();
        assertNull(WorldOptions.preset(older), "an older save has no preset");

        SaveGame historical = new SaveGame();
        WorldOptions.recordPreset(historical, RealismPreset.HISTORICAL);
        assertEquals(RealismPreset.HISTORICAL, WorldOptions.preset(historical));
        assertTrue(WorldOptions.nonDefault(historical).isEmpty());

        SaveGame balanced = new SaveGame();
        balanced.setSeed(7L);
        WorldOptions.recordPreset(balanced, RealismPreset.BALANCED);
        assertEquals("balanced", WorldOptions.nonDefault(balanced).get(WorldOptions.PRESET));
        String text = SaveCodec.encode(balanced, "World", LocalDateTime.of(2000, 1, 1, 0, 0));
        assertTrue(SaveCodec.SAVE_VERSION >= 14, "v14 or later (v15 NAT-08, v16 NAT-14a, v17 ASM-10)"); // v9 = ECO-05, v10 = ECO-11, v11 = MGR-03b (rung latch, title), v12 = RG-4 (regen pool), v13 = DC-02 (countries), v14 = SUCC-05 (family); not the world options
        LoadResult result = SaveCodec.decode(text);
        assertNotNull(result.getGame(), String.valueOf(result.getMessage()));
        assertEquals(RealismPreset.BALANCED, WorldOptions.preset(result.getGame()));
    }
}
