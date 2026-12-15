package com.rndmodgames.futtoboru.tables.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.system.SaveGame;

/** REV-READ: the letters page has at most twenty entries, covers every kind, and flags a raw key in red. */
class ReviewLettersTest {

    private static Message letter(String type, int day, String body) {
        Message m = new Message();
        m.setMessageType(type);
        m.setTitle("Title " + type + day);
        m.setPlainTextMessage(body);
        m.setSender("fa");
        m.setMessageTime(LocalDateTime.of(1965, 8, 1, 9, 0).plusDays(day));
        return m;
    }

    @Test
    void pageHoldsTwentyAtMostCoversKindsAndFlagsRawKeys(@TempDir Path dir) throws Exception {
        SaveGame game = new SaveGame();
        for (int i = 0; i < 40; i++) {
            game.getAllMessages().add(letter("KIND_A", i, "Dear sir, all is well."));
        }
        game.getAllMessages().add(letter("RARE_KIND", -5, "An old note."));
        game.getAllMessages().add(letter("BROKEN", 3, "Your man is {0} and letter_broken_body says null"));
        game.getAllMessages().add(letter("EMPTY", 2, ""));

        Path file = ReviewLetters.write(game, "eng65", dir);
        String html = Files.readString(file);
        assertEquals(ReviewLetters.MAX, html.split("<article>", -1).length - 1);
        assertTrue(html.contains("RARE_KIND"), "an old rare kind still shows");
        assertTrue(html.contains("BROKEN") && html.contains("EMPTY"));
        assertTrue(html.contains("raw key letter_broken_body"), html);
        assertTrue(html.contains("class=\"bad\""));
        assertTrue(html.contains("# ReviewLetters eng65 | engine"), "stamp line");
        assertTrue(html.indexOf("<article>") > 0 && html.contains("flagged"));
    }
}
