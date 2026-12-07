package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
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
import com.badlogic.gdx.utils.JsonWriter;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.data.IdAllocator;

/**
 * POL-03: the letter counter is saved; a save written before it (letters numbered by the game allocator, no letter
 * counter) loads with every letter keeping its id and the counter above all of them, so the next letter is unique.
 */
@Tag("slow")
class LetterIdSaveTests {

    /** Written by v0.6.1, before POL-03: its letters carry game-band ids and it has no letter counter. */
    private static final String OLD = "saves/v0.6.1_1888-89_autumn.json.gz";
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
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void anOldSaveKeepsItsLetterIdsAndCountsAboveThem() throws IOException {
        String text = read(OLD);
        assertFalse(text.contains("\"letterIdAllocator\""), "written before POL-03");
        Set<Long> savedLetters = letterIds(new JsonReader().parse(text));
        assertFalse(savedLetters.isEmpty(), "the fixture holds letters");
        assertTrue(savedLetters.stream().allMatch(id -> id < IdAllocator.LETTER_START), "numbered by the game");

        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame game = loaded.getGame();
        Set<Long> nowLetters = ids(game);
        assertTrue(nowLetters.containsAll(savedLetters), "every saved letter keeps its id");
        assertNextLetterIsUnique(game);
    }

    @Test
    void anOldFormatSaveBuiltHereCountsAboveItsHighestLetter() throws IOException {
        SaveGame game = SaveCodec.decode(read(OLD)).getGame();
        Message lost = new Message();
        lost.setId(IdAllocator.LETTER_START + 1234); // a letter above where a fresh counter would start
        lost.setTitle("POL-03");
        lost.setMessageTime(game.getGameDate());
        game.getAllMessages().add(lost);
        JsonValue root = new JsonReader().parse(SaveCodec.encode(game, "POL-03", AT));
        JsonValue g = root.get("game");
        assertNotNull(g.get("letterIdAllocator"), "the counter is saved");
        g.remove("letterIdAllocator"); // as an older version wrote it
        String old = root.toJson(JsonWriter.OutputType.json);
        assertFalse(old.contains("\"letterIdAllocator\""));

        LoadResult loaded = SaveCodec.decode(old);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame back = loaded.getGame();
        assertTrue(ids(back).contains(IdAllocator.LETTER_START + 1234), "the letter keeps its id");
        assertTrue(back.getLetterIdAllocator().peek() > IdAllocator.LETTER_START + 1234);
        assertNextLetterIsUnique(back);
    }

    @Test
    void theLetterCounterSurvivesARoundTrip() throws IOException {
        SaveGame game = SaveCodec.decode(read(OLD)).getGame();
        long first = game.nextLetterId();
        game.nextLetterId();
        long next = game.getLetterIdAllocator().peek();
        long gameNext = game.getIdAllocator().peek();
        String once = SaveCodec.encode(game, "POL-03", AT);

        LoadResult loaded = SaveCodec.decode(once);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame back = loaded.getGame();
        assertTrue(first >= IdAllocator.LETTER_START);
        assertEquals(next, back.getLetterIdAllocator().peek(), "the letter counter is saved");
        assertEquals(gameNext, back.getIdAllocator().peek(), "the game counter is untouched by letters");
        assertEquals(once, SaveCodec.encode(back, "POL-03", AT), "byte for byte");
    }

    /** The next letter id meets no letter, no match and no id the game allocator has handed out. */
    private static void assertNextLetterIsUnique(SaveGame game) {
        long next = game.getLetterIdAllocator().peek();
        assertTrue(next >= IdAllocator.LETTER_START, "in the letter band");
        assertFalse(ids(game).contains(next), "no letter has the next letter id");
        assertTrue(ids(game).stream().allMatch(id -> id < next), "the counter is above every letter");
        assertTrue(next > game.getIdAllocator().peek(), "above every game id (matches, men, editions...)");
        long id = game.nextLetterId();
        assertEquals(next, id);
    }

    private static Set<Long> ids(SaveGame game) {
        Set<Long> out = new HashSet<>();
        for (Message m : game.getAllMessages()) {
            if (m.getId() != null) {
                out.add(m.getId());
            }
        }
        for (Message m : game.getScheduledMessages()) {
            if (m.getId() != null) {
                out.add(m.getId());
            }
        }
        return out;
    }

    private static Set<Long> letterIds(JsonValue root) {
        Set<Long> out = new HashSet<>();
        JsonValue g = root.get("game");
        for (String list : new String[] {"allMessages", "scheduledMessages"}) {
            JsonValue l = g.get(list);
            for (JsonValue e = l == null ? null : l.child; e != null; e = e.next) {
                if (e.has("id") && e.get("id").isLong()) {
                    out.add(e.getLong("id"));
                }
            }
        }
        return out;
    }

    private String read(String resource) throws IOException {
        try (InputStream in = new GZIPInputStream(getClass().getClassLoader().getResourceAsStream(resource))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
