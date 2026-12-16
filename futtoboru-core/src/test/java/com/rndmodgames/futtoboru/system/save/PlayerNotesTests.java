package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/** QOL-12: a pencil note on a man is an optional save field; the v0.6.1 fixture (no notes) still loads. */
@Tag("slow") // D111: 11 s, over the 2 s of a per-merge test
class PlayerNotesTests {

    @BeforeAll
    static void preload() {
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(new Futtoboru(SeasonMemo.SEED), config);
        BaseTest.awaitHeadlessCreate();
    }

    private static SaveGame load(String text) {
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        return result.getGame();
    }

    private static SaveGame fixture() throws IOException {
        try (InputStream raw = PlayerNotesTests.class.getClassLoader().getResourceAsStream(SaveFixtureTests.V061)) {
            assertNotNull(raw);
            try (InputStream in = new GZIPInputStream(raw)) {
                return load(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
    }

    @Test
    void oldSaveHasNoNotesAndANoteSurvivesSaveAndLoad() throws IOException {
        SaveGame game = fixture();
        assertTrue(game.getPlayerNotes().isEmpty());
        game.setPlayerNote(377L, "  quick on the left  ");
        game.setPlayerNote(361L, "x".repeat(300));

        SaveGame again = load(SaveCodec.encode(game, "QOL-12", LocalDateTime.of(2026, 12, 1, 12, 0)));

        assertEquals("quick on the left", again.getPlayerNote(377L));
        assertEquals(SaveGame.NOTE_MAX, again.getPlayerNote(361L).length());
        assertEquals("", again.getPlayerNote(5L));
    }

    @Test
    void anEmptyNoteIsRemoved() {
        SaveGame game = new SaveGame();
        game.setPlayerNote(7L, "a note");
        assertEquals(1, game.getPlayerNotes().size());
        game.setPlayerNote(7L, "   ");
        assertTrue(game.getPlayerNotes().isEmpty());
        assertEquals("", game.getPlayerNote(7L));
    }
}
