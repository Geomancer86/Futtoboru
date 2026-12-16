package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * E06-FLIP (D53 C-6): an older career (no engine in its world, or the instant result of the old default) plays on the
 * ECS engine after a load, with one letter, once; a career whose engine the player picked keeps it, legacy included.
 */
@Tag("slow") // D111: 2.8 s, over the 2 s of a per-merge test
class EngineSwitchTests extends BaseTest {

    private static final LocalDateTime SAVED = LocalDateTime.of(2000, 1, 1, 0, 0);

    @AfterEach
    void back() {
        MatchEngines.reset();
    }

    private static SaveGame reload(SaveGame game) {
        return decode(SaveCodec.encode(game, "E06-FLIP", SAVED));
    }

    /** SAVE-RED: the game written as a save of before E06-FLIP (version 4), then loaded */
    private static SaveGame reloadOld(SaveGame game) {
        String text = SaveCodec.encode(game, "E06-FLIP", SAVED)
                .replaceFirst("\"saveVersion\"\\s*:\\s*" + SaveCodec.SAVE_VERSION, "\"saveVersion\": 4");
        assertTrue(text.contains("\"saveVersion\": 4"), "written as an older save");
        return decode(text);
    }

    private static SaveGame decode(String text) {
        LoadResult loaded = SaveCodec.decode(text);
        assertNotNull(loaded.getGame(), String.valueOf(loaded.getMessage()));
        return loaded.getGame();
    }

    private static long letters(SaveGame game) {
        return game.getAllMessages().stream().filter(m -> EngineSwitch.MESSAGE_TYPE.equals(m.getMessageType())).count();
    }

    @Test
    void aCareerWithNoEngineSwitchesToEcsWithOneLetterOnce() {
        MatchEngines.select(MatchEngine.INSTANT);
        SaveGame old = new SaveGame();
        old.setGameDate(LocalDateTime.of(1888, 10, 6, 0, 0));
        SaveGame game = reloadOld(old);
        assertEquals(MatchEngine.ECS, MatchEngines.idFor(game), "plays on ECS from its next match");
        assertEquals(WorldOptions.ENGINE_SWITCHED, game.getWorld().get(WorldOptions.MATCH_ENGINE_CHOICE));
        assertFalse(WorldOptions.enginePicked(game));
        assertEquals(1, letters(game));
        Message letter = game.getAllMessages().stream()
                .filter(m -> EngineSwitch.MESSAGE_TYPE.equals(m.getMessageType())).findFirst().orElseThrow();
        assertEquals(LanguageModLoader.getValue("engine_switch_title"), letter.getTitle());
        assertNotNull(letter.getId());
        assertEquals(old.getGameDate(), letter.getMessageTime());

        SaveGame again = reload(game);
        assertEquals(MatchEngine.ECS, MatchEngines.idFor(again));
        assertEquals(1, letters(again), "the letter comes once");
    }

    @Test
    void theOldInstantDefaultSwitchesToo() {
        MatchEngines.select(MatchEngine.INSTANT);
        SaveGame old = new SaveGame();
        old.getWorld().put(WorldOptions.MATCH_ENGINE, MatchEngine.INSTANT); // CRAM-WORLD, before E06-FLIP: no choice mark
        SaveGame game = reloadOld(old);
        assertEquals(MatchEngine.ECS, MatchEngines.idFor(game));
        assertEquals(1, letters(game));
    }

    @Test
    void anOldEcsWorldStaysWithNoLetter() {
        SaveGame old = new SaveGame();
        old.getWorld().put(WorldOptions.MATCH_ENGINE, MatchEngine.ECS);
        SaveGame game = reloadOld(old);
        assertEquals(MatchEngine.ECS, MatchEngines.idFor(game));
        assertTrue(WorldOptions.enginePicked(game), "it was the player's pick");
        assertEquals(0, letters(game));
    }

    @Test
    void aPickedLegacyModeIsKept() {
        MatchEngines.select(MatchEngine.INSTANT);
        SaveGame picked = new SaveGame();
        WorldOptions.record(picked, null, MatchEngine.INSTANT);
        SaveGame game = reloadOld(picked);
        assertEquals(MatchEngine.INSTANT, MatchEngines.idFor(game));
        assertEquals(0, letters(game));
        assertNull(EngineSwitch.onLoad(game), "nothing to switch");
    }

    @Test
    void aSaveWrittenAfterTheFlipLoadsAndSavesBackUnchanged() {
        MatchEngines.select(MatchEngine.INSTANT);
        SaveGame tool = new SaveGame(); // no engine in its world, written by this version (SAVE-RED)
        tool.setGameDate(LocalDateTime.of(1888, 10, 6, 0, 0));
        tool.setKnowledgeCounted(true); // R-04's own load step, not this test's
        String text = SaveCodec.encode(tool, "E06-FLIP", SAVED);
        SaveGame game = decode(text);
        assertEquals(0, letters(game), "no letter");
        assertNull(game.getWorld().get(WorldOptions.MATCH_ENGINE_CHOICE));
        assertEquals(MatchEngine.INSTANT, MatchEngines.idFor(game));
        assertEquals(text, SaveCodec.encode(game, "E06-FLIP", SAVED), "a second save is the same text");
    }

    @Test
    void theLetterIsInEveryBundle() {
        for (String key : new String[] { "engine_switch_title", "engine_switch_body", "newcareer_engine_why_ecs",
                "newcareer_engine_why_instant" }) {
            String text = LanguageModLoader.getValue(key);
            assertNotNull(text, key);
            assertFalse(text.isBlank() || text.equals(key), key);
        }
    }
}
