package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.inbox.InboxData;

/** QOL-14: the filed mark of a letter is an optional save field; the v0.6.1 fixture (none filed) still loads. */
@Tag("slow") // D111: 10 s, over the 2 s of a per-merge test
class FiledLettersSaveTests {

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
        try (InputStream raw = FiledLettersSaveTests.class.getClassLoader().getResourceAsStream(SaveFixtureTests.V061)) {
            assertNotNull(raw);
            try (InputStream in = new GZIPInputStream(raw)) {
                return load(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
    }

    private static Message byId(SaveGame game, Long id) {
        for (Message m : game.getAllMessages()) {
            if (m != null && id.equals(m.getId())) {
                return m;
            }
        }
        throw new AssertionError("no letter " + id);
    }

    @Test
    void oldSaveHasNothingFiledAndAFiledLetterSurvivesSaveAndLoad() throws IOException {
        SaveGame game = fixture();
        List<Message> letters = new ArrayList<>();
        for (Message m : game.getAllMessages()) {
            if (m != null && m.getId() != null && !Boolean.TRUE.equals(m.getIsDeleted())) {
                assertFalse(InboxData.isFiled(m), "an old save files nothing");
                letters.add(m);
            }
        }
        assertTrue(letters.size() >= 2, "the fixture has letters");
        Message filed = letters.get(0);
        Message kept = letters.get(1);
        filed.setIsFiled(true);
        int filedBefore = InboxData.filed(game.getAllMessages()).size();

        SaveGame again = load(SaveCodec.encode(game, "QOL-14", LocalDateTime.of(2026, 12, 2, 12, 0)));

        assertTrue(InboxData.isFiled(byId(again, filed.getId())), "the filed mark is saved");
        assertFalse(InboxData.isFiled(byId(again, kept.getId())), "a tray letter stays in the tray");
        assertEquals(filedBefore, InboxData.filed(again.getAllMessages()).size());
        assertEquals(1, filedBefore);
    }
}
