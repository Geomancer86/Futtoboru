package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.system.save.SaveSummary;
import com.rndmodgames.futtoboru.tables.club.ClubRecordsPanel;
import com.rndmodgames.localization.LanguageModLoader;

/** DIFF-03 (D67): Custom rows, their bounds, easing a row, "made easier" and the tags a save and the record carry. */
@Tag("slow") // D111: 29 s, over the 2 s of a per-merge test
class DifficultyCustomTests extends BaseTest {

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
    void picksAreEasiestFirstAndBoundedByTheRow() {
        DifficultyMods.Row rate = DifficultyMods.row("learn.rate");
        assertEquals(3, rate.picks().length);
        assertEquals(0.8, rate.min(), 1e-9);
        assertEquals(1.5, rate.max(), 1e-9);
        assertTrue(rate.inBounds(1.25));
        assertFalse(rate.inBounds(2.0));
        assertFalse(rate.inBounds(Double.NaN));
        // learn.rate: Easy x1.5 is the lowest index (easiest), Hard x0.8 the last
        assertEquals(1.5, rate.picks()[0], 1e-9);
        assertEquals(1, rate.normalIndex());
        // a switch is off or on, on the burden
        assertEquals(2, DifficultyMods.row("save.single").picks().length);
        assertEquals(0, DifficultyMods.row("save.single").normalIndex());
    }

    @Test
    void customValuesSurviveASaveRoundTripAndOutOfBoundsAreRefused() {
        Map<String, Double> picks = new TreeMap<>();
        assertTrue(DifficultyOptions.pick(picks, "learn.rate", 0));
        assertTrue(DifficultyOptions.pick(picks, "committee.patience", 0));
        assertFalse(DifficultyOptions.pick(picks, "learn.rate", 7), "no such pick");
        assertFalse(DifficultyOptions.pick(picks, "no.such.row", 0));
        picks.put("desk.slips", 9.0); // outside [0.5, 1.5]
        picks.put("learn.season-cap", Double.NaN);
        picks.put("ghost.row", 1.0);
        DifficultyOptions.record(game, Difficulty.CUSTOM, picks);
        Map<String, Double> kept = DifficultyOptions.customMods(game);
        assertEquals(1.5, kept.get("learn.rate"));
        assertEquals(28.0, kept.get("committee.patience"));
        assertEquals(18.0, kept.get(DifficultyDial.BAR_KEY), "the patience bar travels with it");
        assertFalse(kept.containsKey("desk.slips"), "outside its bounds: refused");
        assertFalse(kept.containsKey("learn.season-cap"));
        assertFalse(kept.containsKey("ghost.row"));

        SaveGame loaded = roundTrip(game);
        assertEquals(Difficulty.CUSTOM, DifficultyOptions.level(loaded));
        assertEquals(kept, DifficultyOptions.customMods(loaded));
        assertEquals(1.5, DifficultyDial.value(loaded, "learn.rate", 1.0));
        assertEquals(18.0, DifficultyDial.policy(loaded, DifficultyDial.PATIENCE, 25.0));

        // a tampered save with a value outside the bounds is refused on reading
        loaded.getWorld().put(DifficultyOptions.MODS, "learn.rate=40;desk.slips=0.5");
        assertEquals(Map.of("desk.slips", 0.5), DifficultyOptions.customMods(loaded));
    }

    @Test
    void aPickOfNormalIsTheDefaultAndLeavesNoRow() {
        Map<String, Double> picks = new TreeMap<>();
        DifficultyOptions.pick(picks, "learn.rate", 0);
        DifficultyOptions.pick(picks, "learn.rate", 1);
        assertTrue(picks.isEmpty());
        DifficultyOptions.pick(picks, "committee.patience", 0);
        DifficultyOptions.pick(picks, "committee.patience", 1);
        assertTrue(picks.isEmpty(), "the bar goes with the row");
    }

    @Test
    void summaryCountsTheWaysInWords() {
        Map<String, Double> picks = new TreeMap<>();
        assertEquals("Custom: the same as Normal.", DifficultyMods.summary(picks));
        DifficultyOptions.pick(picks, "learn.rate", 0);
        DifficultyOptions.pick(picks, "learn.delegated", 0);
        DifficultyOptions.pick(picks, "desk.slips", 0);
        DifficultyOptions.pick(picks, "committee.target", 0);
        assertEquals("Custom: easier than Normal in 4 ways.", DifficultyMods.summary(picks));
        DifficultyOptions.pick(picks, "learn.school", 2);
        assertEquals("Custom: easier than Normal in 4 ways and harder in 1.", DifficultyMods.summary(picks));
        Map<String, Double> hard = new TreeMap<>();
        DifficultyOptions.pick(hard, "fame.threshold", 2);
        assertEquals("Custom: harder than Normal in 1 ways.", DifficultyMods.summary(hard));
    }

    @Test
    void aCustomRowIsOnlyEverEasedNeverBelowItsEasiestValue() {
        Map<String, Double> picks = new TreeMap<>();
        DifficultyOptions.pick(picks, "learn.rate", 2); // x0.8, the hard pick
        DifficultyOptions.record(game, Difficulty.CUSTOM, picks);
        assertFalse(DifficultyOptions.madeEasier(game));
        assertTrue(DifficultyOptions.canEaseRow(game, "learn.rate"));
        assertTrue(DifficultyOptions.easeRow(game, "learn.rate"));
        assertTrue(DifficultyOptions.customMods(game).isEmpty(), "x0.8 eased once is Normal's x1");
        assertTrue(DifficultyOptions.madeEasier(game), "an easing is a lowering");
        assertEquals(Difficulty.CUSTOM, DifficultyOptions.startLevel(game));
        assertTrue(DifficultyOptions.easeRow(game, "learn.rate"));
        assertEquals(1.5, DifficultyOptions.customMods(game).get("learn.rate"));
        assertFalse(DifficultyOptions.canEaseRow(game, "learn.rate"), "at its Easy value: the floor of the row");
        assertFalse(DifficultyOptions.easeRow(game, "learn.rate"));
        assertEquals(1.5, DifficultyOptions.customMods(game).get("learn.rate"));
        // only a Custom career has rows to ease
        SaveGame normal = NewGameFixture.newGame(application);
        assertFalse(DifficultyOptions.easeRow(normal, "learn.rate"));
    }

    @Test
    void aSaveMadeOnNormalAndLoweredIsTaggedMadeEasier() {
        assertFalse(DifficultyOptions.madeEasier(game), "a fresh Normal career leaves no mark");
        assertEquals("Normal", ClubRecordsPanel.difficultyTag(game), "Normal shows as plain Normal");
        assertTrue(DifficultyOptions.lowerTo(game, Difficulty.EASY));
        assertEquals(Difficulty.NORMAL, DifficultyOptions.startLevel(game));
        assertTrue(DifficultyOptions.madeEasier(game));
        assertEquals("Easy, made easier", ClubRecordsPanel.difficultyTag(game));
        SaveGame loaded = roundTrip(game);
        assertTrue(DifficultyOptions.madeEasier(loaded), "kept through a save");
        assertEquals(Difficulty.NORMAL, DifficultyOptions.startLevel(loaded));
        assertFalse(DifficultyOptions.lowerTo(loaded, Difficulty.NORMAL), "never raised");
        assertEquals("Easy, made easier", ClubRecordsPanel.difficultyTag(loaded));

        // a career begun on Easy was never lowered: not "made easier"
        DifficultyOptions.record(game, Difficulty.EASY, null);
        assertFalse(DifficultyOptions.madeEasier(game));
        assertEquals("Easy", ClubRecordsPanel.difficultyTag(game));
        // Hard lowered to Normal: the level is Normal, still "made easier"
        DifficultyOptions.record(game, Difficulty.HARD, null);
        assertTrue(DifficultyOptions.lowerTo(game, Difficulty.NORMAL));
        assertNull(game.getWorld().get(DifficultyOptions.DIFFICULTY));
        assertEquals("Normal, made easier", ClubRecordsPanel.difficultyTag(game));
    }

    @Test
    void theLoadListReadsTheTagFromTheSave() {
        String key = "difficulty_made_easier";
        assertEquals("made easier", LanguageModLoader.getValue(key));
        LocalDateTime at = LocalDateTime.of(1888, 9, 1, 0, 0);
        SaveSummary plain = SaveLoadSystem.readSummary(new File("a.json"), SaveCodec.encode(game, "a", at));
        assertNull(plain.getDifficulty());
        assertFalse(plain.isMadeEasier());
        DifficultyOptions.lowerTo(game, Difficulty.EASY);
        SaveSummary lowered = SaveLoadSystem.readSummary(new File("b.json"), SaveCodec.encode(game, "b", at));
        assertEquals("easy", lowered.getDifficulty());
        assertTrue(lowered.isMadeEasier());
        DifficultyOptions.record(game, Difficulty.HARD, null);
        SaveSummary hard = SaveLoadSystem.readSummary(new File("c.json"), SaveCodec.encode(game, "c", at));
        assertEquals("hard", hard.getDifficulty());
        assertFalse(hard.isMadeEasier());
    }
}
