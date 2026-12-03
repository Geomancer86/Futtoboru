package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SAVE-FIX-062: the load must be idempotent. A save from the current version whose {@code knowledgeCounted} is still
 * unset (a fresh career before any match) used to gain {@code "knowledgeCounted": true} on load because
 * {@link Perception#ensure} ran on every load, so its next save differed from itself. The backfill now runs only for
 * saves older than {@link SaveCodec#KNOWLEDGE_BACKFILL_BEFORE}.
 */
class KnowledgeBackfillSaveTests {

    private static final LocalDateTime AT = LocalDateTime.of(2000, 1, 1, 0, 0);

    @Test
    void aFreshSaveWithoutKnowledgeCountedIsTheSameTextOnItsSecondSave() {
        SaveGame g = new SaveGame();
        // a fresh career has not counted perception yet: knowledgeCounted is left unset
        String text = SaveCodec.encode(g, "SAVE-FIX-062", AT);
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame copy = loaded.getGame();
        assertEquals(text, SaveCodec.encode(copy, "SAVE-FIX-062", AT), "a second save is the same text");
    }

    @Test
    void aSaveThatHasCountedKnowledgeKeepsTheFlagAndRoundTrips() {
        SaveGame g = new SaveGame();
        g.setKnowledgeCounted(true);
        String text = SaveCodec.encode(g, "SAVE-FIX-062", AT);
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame copy = loaded.getGame();
        assertTrue(copy.isKnowledgeCounted(), "the flag survives the save");
        assertEquals(text, SaveCodec.encode(copy, "SAVE-FIX-062", AT), "a second save is the same text");
    }
}
