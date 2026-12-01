package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/** F-22: the save header written next to the game, read back without loading it; slot order; old saves; delete. */
class SaveSlotsDataTests {

    @TempDir
    Path folder;

    @BeforeAll
    static void preload() {
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(new Futtoboru(SeasonMemo.SEED), config);
        BaseTest.awaitHeadlessCreate();
    }

    @BeforeEach
    void useTheTestFolder() {
        SaveLoadSystem.setGameFolder(folder.toFile());
    }

    @AfterEach
    void restore() {
        SaveLoadSystem.setGameFolder(null);
    }

    private static void put(String name, String text, long modified) throws Exception {
        File f = SaveLoadSystem.saveFileFor(name);
        SaveLoadSystem.writeSaveFile(f, text);
        assertTrue(f.setLastModified(modified));
    }

    @Test
    void theHeaderIsWrittenAndReadWithoutLoadingTheGame() throws Exception {
        SaveGame game;
        try (InputStream in = SaveSlotsDataTests.class.getClassLoader().getResourceAsStream(SaveGameTests.FIXTURE)) {
            assertNotNull(in, SaveGameTests.FIXTURE);
            LoadResult r = SaveCodec.decode(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            assertTrue(r.isLoaded());
            game = r.getGame();
        }
        File file = SaveLoadSystem.saveGame(game, "Slot A");
        SaveSummary s = SaveLoadSystem.readSummary(file, Files.readString(file.toPath()));
        assertTrue(s.isLoadable());
        assertEquals("Slot A", s.getName());
        assertEquals(game.getOwner().getId(), s.getManagerId());
        assertEquals(game.getCurrentClub().getDataId(), s.getClubDataId());
        assertNotNull(s.getSeason());
        assertTrue(s.getSeason().matches("\\d{4}-\\d{2}"), s.getSeason());
        assertFalse(SaveSlotsData.list().get(0).olderSave());
    }

    @Test
    void slotsAreNewestFirst() throws Exception {
        String v3 = "{\"saveVersion\":3,\"summary\":{\"name\":\"x\"}}";
        put("old", v3.replace("\"x\"", "\"old\""), 1_000_000_000_000L);
        put("new", v3.replace("\"x\"", "\"new\""), 1_700_000_000_000L);
        List<SaveSlotsData.Slot> slots = SaveSlotsData.list();
        assertEquals(2, slots.size());
        assertEquals("new", slots.get(0).summary().getName());
        assertEquals("old", slots.get(1).summary().getName());
    }

    @Test
    void aSaveWithoutTheHeaderFieldsIsAnOlderSaveAndStillListed() throws Exception {
        put("plain", "{\"saveVersion\":3,\"savedAt\":\"2026-01-02T03:04:05\","
                + "\"summary\":{\"name\":\"plain\",\"manager\":\"A B\",\"club\":\"C\",\"gameDate\":\"1888-09-08T00:00:00\"}}",
                System.currentTimeMillis());
        put("v04", "{\"game\":{}}", 1_000_000_000_000L);
        List<SaveSlotsData.Slot> slots = SaveSlotsData.list();
        assertEquals(2, slots.size());
        SaveSlotsData.Slot plain = slots.get(0);
        assertTrue(plain.olderSave());
        assertFalse(plain.unemployed());
        assertEquals("A B", plain.summary().getManager());
        assertEquals(null, plain.summary().getPosition());
        assertFalse(slots.get(1).summary().isLoadable());
        assertEquals(1, SaveSlotsData.overwritable().size());
    }

    @Test
    void oneSummaryReadCarriesTheHeaderAndTheGameVersion() throws Exception {
        put("both", "{\"saveVersion\":" + SaveCodec.SAVE_VERSION + ",\"gameVersion\":\"0.9.1\",\"summary\":{"
                + "\"name\":\"both\",\"manager\":\"A B\",\"managerId\":7,\"club\":\"C\",\"clubDataId\":\"c\","
                + "\"position\":3,\"leagueSize\":12,\"season\":\"1888-89\"}}", System.currentTimeMillis());
        SaveSummary s = SaveLoadSystem.listSaves().get(0);
        assertEquals("0.9.1", s.getGameVersion());
        assertEquals(3, s.getPosition());
        assertEquals(12, s.getLeagueSize());
        assertEquals("1888-89", s.getSeason());
        assertEquals("c", s.getClubDataId());
        SaveSlotsData.Slot slot = SaveSlotsData.of(s);
        assertFalse(slot.olderSave());
        assertFalse(slot.unemployed());
    }

    @Test
    void aManagerWithoutAClubIsUnemployedAndDeleteRemovesTheFile() throws Exception {
        put("idle", "{\"saveVersion\":3,\"summary\":{\"name\":\"idle\",\"manager\":\"A B\",\"managerId\":7,"
                + "\"season\":\"1889-90\"}}", System.currentTimeMillis());
        SaveSlotsData.Slot slot = SaveSlotsData.list().get(0);
        assertTrue(slot.unemployed());
        assertFalse(slot.olderSave());
        assertEquals(7L, slot.summary().getManagerId());
        assertTrue(SaveSlotsData.delete(slot));
        assertTrue(SaveSlotsData.list().isEmpty());
    }
}
