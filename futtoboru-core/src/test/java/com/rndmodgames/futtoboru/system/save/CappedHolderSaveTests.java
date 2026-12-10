package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.internationals.NationalCapped;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/**
 * NAT-ARG67 (save v19): a v18 save has no {@code cappedHolder} and loads as it was; the holding club of the sourced
 * capped men is made lazily the first day a side's pool needs it (never in an era with no sourced caps), and then
 * round-trips through the save.
 */
@Tag("slow")
class CappedHolderSaveTests {

    private static final String ARGENTINA = "saves/v0.6.2_1893_argentina_may.json.gz";
    private static final LocalDateTime AT = LocalDateTime.of(2000, 1, 1, 0, 0);

    @TempDir
    static Path folder;

    @BeforeAll
    static void preload() {
        SaveLoadSystem.setGameFolder(folder.toFile());
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(new Futtoboru(1888L), config);
        BaseTest.awaitHeadlessCreate();
    }

    @AfterAll
    static void restore() {
        SaveLoadSystem.setGameFolder(null);
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void aV18SaveLoadsWithNoHolderAndBuildsItLazily() throws IOException {
        SaveGame game = SaveCodec.decode(read()).getGame();
        JsonValue root = new JsonReader().parse(SaveCodec.encode(game, "NAT-ARG67", AT));
        assertEquals(SaveCodec.SAVE_VERSION, root.getInt("saveVersion"));
        assertFalse(root.get("game").has("cappedHolder"), "no sourced pool was asked for in 1893");
        root.get("saveVersion").set(18, null);
        LoadResult loaded = SaveCodec.decode(root.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json));
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame back = loaded.getGame();
        assertNull(back.getCappedHolder());

        // the 1890s have no sourced caps: asking makes no holder
        NationalCapped.uniqueClubs(back, LocalDate.of(1893, 6, 1));
        assertNull(back.getCappedHolder(), "an era with no sourced caps leaves the save as it was");

        // 1967: the holder is made on the day it is needed, and keeps through a save
        NationalCapped.uniqueClubs(back, LocalDate.of(1967, 6, 1));
        assertNotNull(back.getCappedHolder());
        int men = back.getCappedHolder().getPlayers().size();
        assertTrue(men > 0, "the sourced men of no club are in it");
        LoadResult again = SaveCodec.decode(SaveCodec.encode(back, "NAT-ARG67", AT));
        assertTrue(again.isLoaded(), again.toString());
        assertEquals(men, again.getGame().getCappedHolder().getPlayers().size());
        assertTrue(NationalCapped.isHolder(again.getGame().getCappedHolder()));
    }

    private static String read() throws IOException {
        try (InputStream in = new GZIPInputStream(CappedHolderSaveTests.class.getClassLoader().getResourceAsStream(ARGENTINA))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
