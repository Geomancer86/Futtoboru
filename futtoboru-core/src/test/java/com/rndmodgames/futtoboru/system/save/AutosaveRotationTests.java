package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.GameOptions.AutosaveMode;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/**
 * SET-QOL: the autosave schedule (Off / Monthly / Weekly, a rollover either way) and the rotation that keeps the last
 * two autosaves without touching the player's named saves. Pure: no game, files in a temporary folder.
 */
class AutosaveRotationTests {

    @TempDir
    Path folder;

    @BeforeEach
    void toTheTestFolder() {
        SaveLoadSystem.setGameFolder(folder.toFile());
    }

    @AfterEach
    void restore() {
        SaveLoadSystem.setGameFolder(null);
        GameOptions.setAutosaveMode(GameOptions.DEFAULT_AUTOSAVE_MODE);
    }

    @Test
    void monthlyIsTheDefaultAndSavesOnTheFirst() {
        assertEquals(AutosaveMode.MONTHLY, GameOptions.DEFAULT_AUTOSAVE_MODE);
        assertEquals(AutosaveMode.MONTHLY, AutosaveMode.parse(null));
        assertEquals(AutosaveMode.MONTHLY, AutosaveMode.parse("nonsense"));
        assertEquals(AutosaveMode.WEEKLY, AutosaveMode.parse(" weekly "));
        assertTrue(Autosave.isDue(LocalDate.of(1888, 9, 1), false, AutosaveMode.MONTHLY));
        assertFalse(Autosave.isDue(LocalDate.of(1888, 9, 3), false, AutosaveMode.MONTHLY)); // a Monday
        assertTrue(Autosave.isDue(LocalDate.of(1889, 4, 21), true, AutosaveMode.MONTHLY));
    }

    @Test
    void weeklySavesOnMondaysAndOnARollover() {
        // 3 Sep 1888 was a Monday; 1 Sep a Saturday
        assertTrue(Autosave.isDue(LocalDate.of(1888, 9, 3), false, AutosaveMode.WEEKLY));
        assertTrue(Autosave.isDue(LocalDate.of(1888, 9, 10), false, AutosaveMode.WEEKLY));
        assertFalse(Autosave.isDue(LocalDate.of(1888, 9, 1), false, AutosaveMode.WEEKLY));
        assertFalse(Autosave.isDue(LocalDate.of(1888, 9, 8), false, AutosaveMode.WEEKLY));
        assertTrue(Autosave.isDue(LocalDate.of(1888, 9, 8), true, AutosaveMode.WEEKLY));
        int due = 0;
        for (LocalDate d = LocalDate.of(1888, 9, 1); d.isBefore(LocalDate.of(1888, 10, 1)); d = d.plusDays(1)) {
            due += Autosave.isDue(d, false, AutosaveMode.WEEKLY) ? 1 : 0;
        }
        assertEquals(4, due, "four Mondays in September 1888");
    }

    @Test
    void offNeverSaves() {
        assertFalse(Autosave.isDue(LocalDate.of(1888, 9, 1), false, AutosaveMode.OFF));
        assertFalse(Autosave.isDue(LocalDate.of(1888, 9, 3), true, AutosaveMode.OFF));
        assertFalse(Autosave.isDue(null, true, AutosaveMode.WEEKLY));
    }

    @Test
    void theAutosaveWithNoGameIsNotStartedWhenOff() {
        GameOptions.setAutosaveMode(AutosaveMode.OFF);
        Autosave autosave = new Autosave();
        autosave.setEnabled(true);
        assertFalse(autosave.afterDay(null, 1));
        assertEquals(0, autosave.getWrites());
    }

    @Test
    void keepsTheLastTwoAndNeverTouchesANamedSave() throws IOException {
        File named = SaveLoadSystem.saveFileFor("My season");
        Files.createDirectories(named.getParentFile().toPath());
        Files.write(named.toPath(), "named".getBytes(StandardCharsets.UTF_8));

        SaveLoadSystem.writeRotatingAutosave("one");
        assertEquals("one", read(SaveLoadSystem.autosaveFile()));
        assertFalse(SaveLoadSystem.previousAutosaveFile().exists());

        SaveLoadSystem.writeRotatingAutosave("two");
        SaveLoadSystem.writeRotatingAutosave("three");
        assertEquals("three", read(SaveLoadSystem.autosaveFile()));
        assertEquals("two", read(SaveLoadSystem.previousAutosaveFile()));

        assertEquals("named", read(named), "the player's save is untouched");
        Set<String> files = new TreeSet<>(Arrays.asList(SaveLoadSystem.getSavesFolder().list()));
        assertEquals(Set.of(named.getName(), SaveLoadSystem.AUTOSAVE_FILE_NAME,
                SaveLoadSystem.PREVIOUS_AUTOSAVE_FILE_NAME), files, "two autosaves, no stray files");
    }

    @Test
    void aPlayerNameNeverMapsToAnAutosaveSlot() {
        assertNotEquals(SaveLoadSystem.AUTOSAVE_FILE_NAME, SaveLoadSystem.fileNameFor("autosave"));
        assertNotEquals(SaveLoadSystem.PREVIOUS_AUTOSAVE_FILE_NAME, SaveLoadSystem.fileNameFor("autosave_2"));
        assertNotEquals(SaveLoadSystem.PREVIOUS_AUTOSAVE_FILE_NAME, SaveLoadSystem.fileNameFor("AUTOSAVE 2"));
        assertTrue(SaveLoadSystem.isAutosave(SaveLoadSystem.autosaveFile()));
        assertTrue(SaveLoadSystem.isAutosave(SaveLoadSystem.previousAutosaveFile()));
        assertFalse(SaveLoadSystem.isAutosave(SaveLoadSystem.saveFileFor("autosave_2")));
    }

    private static String read(File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }
}
