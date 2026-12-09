package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.system.data.IdAllocator;

/**
 * POL-03: inbox letters draw their ids from their own counter, so writing a letter more or less never moves a match's
 * (or any other game object's) id, and a letter id never meets a game id.
 */
class LetterIdsTests {

    private static final LocalDateTime DAY = LocalDateTime.of(1888, 9, 8, 9, 0);

    private static Club club(SaveGame game) {
        Club c = new Club();
        c.setId(game.getIdAllocator().nextId());
        c.setName("Test Rovers");
        return c;
    }

    private static Message letter(SaveGame game, Club club) {
        return Signings.post(game, club, DAY, "POL03_TEST", "a title", "a body");
    }

    @Test
    void lettersAndGameObjectsNeverShareAnId() {
        SaveGame game = new SaveGame();
        Club club = club(game);
        Set<Long> gameIds = new HashSet<>();
        Set<Long> letterIds = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            gameIds.add(game.getIdAllocator().nextId()); // a match, a man, an edition...
            Message m = letter(game, club);
            assertTrue(m.getId() >= IdAllocator.LETTER_START, "letter id " + m.getId() + " in the letter band");
            assertTrue(letterIds.add(m.getId()), "letter ids are unique");
        }
        for (Long id : gameIds) {
            assertTrue(id >= IdAllocator.GAME_START && id < IdAllocator.LETTER_START, "game id " + id);
            assertTrue(!letterIds.contains(id));
        }
    }

    @Test
    void writingMoreLettersNoLongerMovesMatchIds() {
        SaveGame quiet = new SaveGame();
        SaveGame chatty = new SaveGame();
        Club a = club(quiet);
        Club b = club(chatty);
        letter(quiet, a);
        for (int i = 0; i < 7; i++) {
            letter(chatty, b); // seven letters where the other game wrote one
        }
        assertEquals(quiet.getIdAllocator().peek(), chatty.getIdAllocator().peek(),
                "the letters took no game id: the next match id is the same in both games");
        assertEquals(quiet.getIdAllocator().nextId(), chatty.getIdAllocator().nextId());
        assertNotEquals(quiet.getLetterIdAllocator().peek(), chatty.getLetterIdAllocator().peek());
    }

    @Test
    void reservingPutsTheCounterAboveEveryLetterAndIsIdempotent() {
        SaveGame game = new SaveGame();
        game.setLetterIdAllocator(null); // an older save: no letter counter
        Message old = new Message();
        old.setId(1_004_321L); // numbered by the game allocator before POL-03
        game.getAllMessages().add(old);
        Message scheduled = new Message();
        scheduled.setId(IdAllocator.LETTER_START + 40);
        game.getScheduledMessages().add(scheduled);

        game.reserveLetterIds();
        assertEquals(IdAllocator.LETTER_START + 41, game.getLetterIdAllocator().peek());
        game.reserveLetterIds();
        assertEquals(IdAllocator.LETTER_START + 41, game.getLetterIdAllocator().peek(), "idempotent");
        assertEquals(1_004_321L, old.getId(), "an old letter keeps its id");
        assertEquals(IdAllocator.LETTER_START + 41, game.nextLetterId());

        SaveGame low = new SaveGame();
        low.setLetterIdAllocator(new IdAllocator(5L)); // a damaged counter below the band
        low.reserveLetterIds();
        assertEquals(IdAllocator.LETTER_START, low.getLetterIdAllocator().peek(), "never below the letter band");
    }
}
