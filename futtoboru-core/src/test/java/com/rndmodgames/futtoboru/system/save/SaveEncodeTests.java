package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonWriter.OutputType;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/**
 * SAVE-ENCODE: a save is written without parsing its text back: the file streams compact JSON straight into its
 * gzip, {@link SaveCodec#encode} pretty-prints as it streams and gives the very text the parsed tree printed before;
 * every older form (plain pretty JSON, gzipped pretty JSON) still loads.
 */
@Tag("slow") // D111: 11 s, over the 2 s of a per-merge test
class SaveEncodeTests {

    private static final LocalDateTime AT = LocalDateTime.of(2000, 1, 1, 0, 0);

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

    private static String fixtureText() throws IOException {
        try (InputStream in = SaveEncodeTests.class.getClassLoader().getResourceAsStream(SaveGameTests.FIXTURE)) {
            assertNotNull(in, SaveGameTests.FIXTURE);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** The text before SAVE-ENCODE: the compact JSON parsed into a tree and the tree printed. */
    private static String treePrinted(String compact) {
        return new JsonReader().parse(compact).prettyPrint(OutputType.json, 100);
    }

    private static String streamPrinted(String compact) throws IOException {
        StringWriter out = new StringWriter();
        try (PrettyJsonWriter w = new PrettyJsonWriter(out)) {
            w.write(compact);
        }
        return out.toString();
    }

    @Test
    void theStreamPrintsAsTheTreeDid() throws IOException {
        String longText = "\"" + "x".repeat(120) + "\"";
        List<String> samples = List.of("{}", "[]", "{\"a\":1}", "{\"a\":{},\"b\":[]}", "[1,2.5,3.0,-4,1e3,12345678901234]",
                "{\"a\":1.0,\"b\":0.1,\"c\":-0.0,\"d\":true,\"e\":null,\"f\":false}",
                "{\"s\":\"a, b: {c} [d] \\\"e\\\" \\\\ \\n £\",\"t\":\"\"}",
                "{\"n\":[" + "7,".repeat(60) + "7],\"m\":[" + "\"ab\",".repeat(40) + "\"ab\"]}",
                "{\"long\":" + longText + ",\"x\":1}", "[" + longText + "]",
                "{\"a\":[1,{\"b\":2}],\"c\":[[1,2],[3,4]],\"d\":{\"e\":{\"f\":{\"g\":\"h\"}}},\"i\":3}",
                "[{\"id\":1,\"v\":2},{\"id\":3,\"v\":4}]", "[0.3,0.30000001,1.4E-45,3.4028235E38,123456.79,-2.5E-5,7.0E-4,-0]", "[true,1]", "[null]",
                "{\"" + "k".repeat(45) + "\":\"" + "v".repeat(48) + "\"}", "{\"" + "k".repeat(45) + "\":\""
                        + "v".repeat(49) + "\"}");
        for (String s : samples) {
            assertEquals(treePrinted(s), streamPrinted(s), s);
        }
    }

    @Test
    void aWholeSaveReadsAsBefore() throws IOException {
        SaveGame game = SaveCodec.decode(fixtureText()).getGame();
        String compact = SaveCodec.encodeCompact(game, "Encode", AT);
        assertFalse(compact.contains("\n"), "compact: one line");
        assertEquals(treePrinted(compact), SaveCodec.encode(game, "Encode", AT), "the pretty text of before, unchanged");
    }

    @Test
    void theFileIsCompactGzipAndLoadsTheSameGame() throws IOException {
        SaveGame game = SaveCodec.decode(fixtureText()).getGame();
        File file = SaveLoadSystem.saveGame(game, "Stream");
        byte[] bytes = Files.readAllBytes(file.toPath());
        assertEquals(0x1f, bytes[0] & 0xff, "gzip magic");
        assertEquals(0x8b, bytes[1] & 0xff, "gzip magic");
        String text = SaveLoadSystem.readSaveText(file);
        assertFalse(text.contains("\n"), "compact JSON in the file");
        assertFalse(new File(file.getParentFile(), file.getName() + ".tmp").exists());

        LoadResult back = SaveLoadSystem.loadGame(file);
        assertTrue(back.isLoaded(), back.toString());
        assertEquals(SaveCodec.encode(game, "Stream", AT), SaveCodec.encode(back.getGame(), "Stream", AT), "an equal game");
        assertEquals("Stream", SaveLoadSystem.readSummary(file, text).getName());
    }

    @Test
    void everyOlderFormStillLoads() throws IOException {
        String plain = fixtureText(); // plain pretty JSON, as every save before SAVE-DIET
        SaveGame game = SaveCodec.decode(plain).getGame();
        String pretty = SaveCodec.encode(game, "Old", AT); // the pretty text SAVE-DIET gzipped
        String expected = SaveCodec.encode(SaveCodec.decode(pretty).getGame(), "Old", AT);

        File plainFile = SaveLoadSystem.saveFileFor("Plain");
        Files.createDirectories(plainFile.getParentFile().toPath());
        Files.write(plainFile.toPath(), plain.getBytes(StandardCharsets.UTF_8));
        File gzPretty = SaveLoadSystem.saveFileFor("Gzipped pretty");
        SaveLoadSystem.writeSaveFile(gzPretty, pretty);
        File compact = SaveLoadSystem.saveGame(game, "Compact");

        for (File f : List.of(plainFile, gzPretty, compact)) {
            LoadResult r = SaveLoadSystem.loadGame(f);
            assertTrue(r.isLoaded(), f + ": " + r);
            r.getGame().setIsSaved(false); // a load marks the game saved; the file never held it
            if (f != plainFile) {
                assertEquals(expected, SaveCodec.encode(r.getGame(), "Old", AT), f.getName());
            }
        }
        assertEquals(3, SaveLoadSystem.listSaves().size());
    }

    @Test
    void aFailedWriteKeepsTheSlotsSave() throws IOException {
        File file = SaveLoadSystem.saveFileFor("Kept");
        SaveLoadSystem.writeSaveFile(file, "{\"saveVersion\": 1}");
        byte[] before = Files.readAllBytes(file.toPath());
        assertThrows(IOException.class, () -> SaveLoadSystem.writeSaveFile(file, out -> {
            out.write("{\"half\":");
            throw new IOException("disk full");
        }));
        assertEquals(new String(before, StandardCharsets.ISO_8859_1),
                new String(Files.readAllBytes(file.toPath()), StandardCharsets.ISO_8859_1));
        assertFalse(new File(file.getParentFile(), file.getName() + ".tmp").exists());
    }
}
