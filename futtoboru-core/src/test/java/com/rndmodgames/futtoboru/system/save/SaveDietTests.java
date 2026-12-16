package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/**
 * SAVE-DIET: a save file is its JSON text gzipped, a fraction of the text's size; a save written before (plain JSON
 * text) still lists and loads. The multi-season budget is {@link SaveSizeProbeTests} (slow tier).
 */
@Tag("slow") // D111: 8 s, over the 2 s of a per-merge test
class SaveDietTests {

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

    private static String fixtureText() throws Exception {
        try (InputStream in = SaveDietTests.class.getClassLoader().getResourceAsStream(SaveGameTests.FIXTURE)) {
            assertNotNull(in, SaveGameTests.FIXTURE);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void theTextGoesThroughTheFileBytesUnchanged() throws Exception {
        String text = "{\"saveVersion\": 7, \"name\": \"Preston North End £ 1888\"}";
        byte[] bytes = SaveLoadSystem.saveBytes(text);
        assertEquals(0x1f, bytes[0] & 0xff, "gzip magic");
        assertEquals(0x8b, bytes[1] & 0xff, "gzip magic");
        assertEquals(text, SaveLoadSystem.saveText(bytes));
        assertEquals(text, SaveLoadSystem.saveText(text.getBytes(StandardCharsets.UTF_8)), "plain text read as is");
        assertEquals("", SaveLoadSystem.saveText(new byte[0]));
    }

    @Test
    void aSavedGameIsAFractionOfItsTextAndLoadsBack() throws Exception {
        LoadResult r = SaveCodec.decode(fixtureText());
        assertTrue(r.isLoaded(), r.toString());
        SaveGame game = r.getGame();
        File file = SaveLoadSystem.saveGame(game, "Diet");
        String text = SaveLoadSystem.readSaveText(file);
        long textBytes = text.getBytes(StandardCharsets.UTF_8).length;
        assertTrue(file.length() * 5 < textBytes, "the file " + file.length() + " bytes against its text " + textBytes);

        SaveSummary row = SaveLoadSystem.readSummary(file, text);
        assertTrue(row.isLoadable());
        assertEquals("Diet", row.getName());
        LoadResult back = SaveLoadSystem.loadGame(file);
        assertTrue(back.isLoaded(), back.toString());
        assertEquals(game.getGameDate(), back.getGame().getGameDate());
        assertEquals(game.getCurrentClub().getDataId(), back.getGame().getCurrentClub().getDataId());
    }

    /**
     * FIX-SAVESIZE: a save written before the bound, holding a man's history past the engine's year and the history
     * of a man who left the world, loads with both trimmed; the squad man's year stays.
     */
    @Test
    void anOversizedAttributeHistoryIsTrimmedOnLoad() throws Exception {
        SaveGame game = SaveCodec.decode(fixtureText()).getGame();
        Long squadMan = game.getCurrentClub().getPlayers().get(0).getPerson().getId();
        java.time.LocalDateTime today = game.getGameDate();
        game.getPlayerAttributeSnapshots().clear();
        for (int week = 0; week < 3 * 52; week++) { // three years of weekly snapshots, as no save keeps
            game.getPlayerAttributeSnapshots().add(snapshot(squadMan, today.minusDays(week * 7L)));
            game.getPlayerAttributeSnapshots().add(snapshot(-77L, today.minusDays(week * 7L))); // gone from the world
        }
        String oversized = SavePruning.withoutPruning(() -> SaveCodec.encode(game, "Oversized",
                java.time.LocalDateTime.of(2000, 1, 1, 0, 0)));

        LoadResult r = SaveCodec.decode(oversized);

        assertTrue(r.isLoaded(), r.toString());
        List<com.rndmodgames.futtoboru.data.PlayerAttributeSnapshot> left = r.getGame().getPlayerAttributeSnapshots();
        assertTrue(left.stream().noneMatch(s -> s.getPlayerId() == -77L), "the gone man's history");
        assertTrue(left.stream().allMatch(s -> !s.getSnapshotDate().isBefore(today.minusDays(
                com.rndmodgames.futtoboru.data.AttributeTrackingConstants.MAX_SNAPSHOT_AGE_DAYS))), "past the year");
        assertTrue(left.size() >= 15 && left.size() <= 20, "the squad man's year, thinned: " + left.size());
    }

    private static com.rndmodgames.futtoboru.data.PlayerAttributeSnapshot snapshot(Long man, java.time.LocalDateTime when) {
        com.rndmodgames.futtoboru.data.PlayerAttributeSnapshot s = new com.rndmodgames.futtoboru.data.PlayerAttributeSnapshot();
        s.setPlayerId(man);
        s.setSnapshotDate(when);
        s.setSnapshotType("WEEKLY");
        s.setSpeed(10f);
        return s;
    }

    @Test
    void anOldPlainJsonSaveStillListsAndLoads() throws Exception {
        String text = fixtureText(); // a v1 save as every version before SAVE-DIET wrote it: plain JSON text
        File old = SaveLoadSystem.saveFileFor("Old plain save");
        Files.createDirectories(old.getParentFile().toPath());
        Files.write(old.toPath(), text.getBytes(StandardCharsets.UTF_8));

        List<SaveSummary> rows = SaveLoadSystem.listSaves();
        assertEquals(1, rows.size());
        assertTrue(rows.get(0).isLoadable(), rows.get(0).toString());
        LoadResult r = SaveLoadSystem.loadGame(old);
        assertTrue(r.isLoaded(), r.toString());
        assertNotNull(r.getGame().getCurrentClub());

        // saved again, it is written in the new form and reads the same
        File again = SaveLoadSystem.saveGame(r.getGame(), "Old plain save");
        assertEquals(old.getCanonicalPath(), again.getCanonicalPath());
        byte[] head = Files.readAllBytes(again.toPath());
        assertEquals(0x1f, head[0] & 0xff, "re-saved gzipped");
        assertTrue(SaveLoadSystem.loadGame(again).isLoaded());
    }
}
