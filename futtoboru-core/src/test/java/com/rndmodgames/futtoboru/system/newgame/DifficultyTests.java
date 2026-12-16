package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** DIFF-01 (D67): the difficulty setting exists, is saved, lowers only, and changes nothing else yet. */
@Tag("slow") // D111: 25 s, over the 2 s of a per-merge test
class DifficultyTests extends BaseTest {

    private SaveGame game;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
    }

    private static SaveGame roundTrip(SaveGame g) {
        LoadResult result = SaveCodec.decode(SaveCodec.encode(g, "diff", LocalDateTime.of(1888, 9, 1, 0, 0)));
        assertTrue(result.isLoaded(), result.toString());
        return result.getGame();
    }

    @Test
    void normalIsTheDefaultAndLeavesNoMark() {
        assertEquals(Difficulty.NORMAL, new NewCareerChoices().difficulty());
        assertEquals(Difficulty.NORMAL, DifficultyOptions.level(game));
        for (String key : new String[] { DifficultyOptions.DIFFICULTY, DifficultyOptions.MODS, DifficultyOptions.FLOOR,
                DifficultyOptions.RPG_PICKS }) {
            assertFalse(game.getWorld().containsKey(key), key);
        }
        DifficultyOptions.record(game, Difficulty.NORMAL, null);
        assertFalse(game.getWorld().containsKey(DifficultyOptions.DIFFICULTY));
        assertFalse(WorldOptions.nonDefault(game).containsKey(DifficultyOptions.DIFFICULTY));
        SaveGame loaded = roundTrip(game);
        assertEquals(Difficulty.NORMAL, DifficultyOptions.level(loaded));
        assertFalse(loaded.getWorld().containsKey(DifficultyOptions.DIFFICULTY));
    }

    @Test
    void aLevelSurvivesASaveRoundTrip() {
        DifficultyOptions.record(game, Difficulty.HARD, null);
        assertEquals("hard", game.getWorld().get(DifficultyOptions.DIFFICULTY));
        assertEquals("hard", WorldOptions.nonDefault(game).get(DifficultyOptions.DIFFICULTY));
        SaveGame loaded = roundTrip(game);
        assertEquals(Difficulty.HARD, DifficultyOptions.level(loaded));
        assertEquals(Difficulty.HARD, DifficultyOptions.floor(loaded), "no floor kept: the current level");

        DifficultyOptions.record(game, Difficulty.CUSTOM, Map.of("learn.rate", 1.25, "desk.slips", 0.5));
        DifficultyOptions.recordRpgPicks(game, List.of("quick-study", "thick-skin"));
        loaded = roundTrip(game);
        assertEquals(Difficulty.CUSTOM, DifficultyOptions.level(loaded));
        assertEquals(Map.of("learn.rate", 1.25, "desk.slips", 0.5), DifficultyOptions.customMods(loaded));
        assertEquals(List.of("quick-study", "thick-skin"), DifficultyOptions.rpgPicks(loaded));
        DifficultyOptions.recordRpgPicks(game, List.of());
        assertFalse(game.getWorld().containsKey(DifficultyOptions.RPG_PICKS));
    }

    @Test
    void loweringMidSaveSetsTheFloorAndRaisingIsRefused() {
        DifficultyOptions.record(game, Difficulty.HARD, null);
        assertFalse(DifficultyOptions.lowerTo(game, Difficulty.HARD), "the same level is no change");
        assertTrue(DifficultyOptions.lowerTo(game, Difficulty.NORMAL));
        assertEquals(Difficulty.NORMAL, DifficultyOptions.level(game));
        assertFalse(game.getWorld().containsKey(DifficultyOptions.DIFFICULTY), "Normal leaves no mark again");

        assertFalse(DifficultyOptions.lowerTo(game, Difficulty.HARD), "raising is refused");
        assertEquals(Difficulty.NORMAL, DifficultyOptions.level(game));

        assertTrue(DifficultyOptions.lowerTo(game, Difficulty.EASY));
        assertEquals(Difficulty.EASY, DifficultyOptions.level(game));
        assertEquals(Difficulty.EASY, DifficultyOptions.floor(game), "the easiest level ever played");
        assertFalse(DifficultyOptions.lowerTo(game, Difficulty.NORMAL), "back up is refused");
        assertFalse(DifficultyOptions.lowerTo(game, Difficulty.HARD));
        assertEquals(Difficulty.EASY, DifficultyOptions.level(game));
        assertNull(Difficulty.EASY.oneEasier(), "nothing under Easy");
        assertEquals(Difficulty.NORMAL, Difficulty.HARD.oneEasier());
        assertEquals(Difficulty.EASY, DifficultyOptions.level(roundTrip(game)));
    }

    @Test
    void theFloorKeepsTheEasiestLevelEverPlayed() {
        DifficultyOptions.record(game, Difficulty.CUSTOM, Map.of("learn.rate", 1.25));
        assertTrue(DifficultyOptions.lowerTo(game, Difficulty.EASY));
        assertTrue(DifficultyOptions.customMods(game).isEmpty(), "the hand-set rows go when Custom is left");
        // a floor kept by a save (an easier level than the current one) is honoured and never made harder
        game.getWorld().put(DifficultyOptions.DIFFICULTY, "hard");
        game.getWorld().put(DifficultyOptions.FLOOR, "easy");
        assertEquals(Difficulty.EASY, DifficultyOptions.floor(game));
        assertTrue(DifficultyOptions.lowerTo(game, Difficulty.NORMAL));
        assertEquals(Difficulty.EASY, DifficultyOptions.floor(game));
        assertEquals("easy", game.getWorld().get(DifficultyOptions.FLOOR));
    }

    @Test
    void theModifierRowsComeFromTheDataFileInWords() {
        List<DifficultyMods.Row> rows = DifficultyMods.rows();
        assertEquals(11, rows.size());
        DifficultyMods.Row patience = DifficultyMods.row("committee.patience");
        assertNotNull(patience);
        assertEquals(28, patience.value(Difficulty.EASY), 0);
        assertEquals(14, patience.value(Difficulty.NORMAL), 0);
        assertEquals(10, patience.value(Difficulty.HARD), 0);
        assertEquals("aid", patience.labelAt(Difficulty.EASY));
        assertEquals("burden", patience.labelAt(Difficulty.HARD));
        assertNull(patience.labelAt(Difficulty.NORMAL), "Normal carries no label");
        assertEquals("burden", DifficultyMods.row("save.single").label());
        for (DifficultyMods.Row row : rows) {
            assertFalse(row.description().isBlank(), row.id());
            for (Difficulty level : Difficulty.values()) {
                String words = DifficultyMods.words(row, level);
                assertFalse(words.isBlank(), row.id() + " " + level);
                assertFalse(words.matches("[a-z][a-z0-9]*(_[a-z0-9]+)+"), "raw key " + words);
            }
        }
        assertEquals("one band kinder", DifficultyMods.words(DifficultyMods.row("committee.target"), Difficulty.EASY));
    }
}
