package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.SaveDefaults;

/** PT-B01: a draw message read in the inbox stayed mandatory; the top bar kept INBOX -> DRAW with nothing to open. */
class StaleDrawButtonTests extends BaseTest {

    private static Message draw(boolean read) {
        Message m = new Message();
        m.setMessageType("CUP_DRAW");
        m.setIsMandatory(true);
        m.setIsRead(read);
        m.setIsDeleted(false);
        m.setTitle("1888-89 FA Cup Draw - Semi-Final");
        return m;
    }

    @Test
    void aReadDrawIsNoLongerMandatoryOnLoad() {
        Message read = draw(true);
        Message unread = draw(false);
        assertEquals(1, SaveDefaults.clearReadMandatoryDraws(Arrays.asList(read, unread)));
        assertFalse(read.getIsMandatory());
        assertTrue(unread.getIsMandatory());
    }

    @Test
    void theSafetyNetClearsAStaleDrawAndAnUnreadOneStaysPending() {
        SaveGame game = new SaveGame();
        game.setAllMessages(new ArrayList<>());
        game.setScheduledMessages(new ArrayList<>());
        Message m = draw(true);
        game.getAllMessages().add(m);
        application.setCurrentGame(game);

        assertFalse(gameEngine.drawStillPending(), "read: nothing to draw");
        assertFalse(m.getIsMandatory());
        assertFalse(gameEngine.getNextGameAction() == FuttoboruGameEngine.DRAW_ACTION);

        m.setIsRead(false);
        m.setIsMandatory(true);
        assertTrue(gameEngine.drawStillPending(), "unread mandatory draw stays pending");
        assertEquals(FuttoboruGameEngine.DRAW_ACTION, gameEngine.getNextGameAction());
    }
}
