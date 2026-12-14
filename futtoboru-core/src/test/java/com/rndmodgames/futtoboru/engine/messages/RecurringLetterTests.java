package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;

/** FIX-JUJ-C: a recurring letter with a fixed title arrives every time; only a true duplicate is dropped. */
class RecurringLetterTests extends BaseTest {

    private static Message letter(String body, java.time.LocalDateTime when) {
        Message m = new Message();
        m.setMessageType("RECURRING_TEST");
        m.setTitle("Fixed title");
        m.setPlainTextMessage(body);
        m.setMessageTime(when);
        return m;
    }

    @Test
    void recurringLettersOnDifferentDaysBothArrive() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        MessageManager messages = world.engine.getMessageManager();
        java.time.LocalDateTime d = world.game.getGameDate();
        int before = world.game.getAllMessages().size();
        messages.deliverMessage(letter("first", d));
        messages.deliverMessage(letter("second", d.plusDays(7)));
        assertEquals(before + 2, world.game.getAllMessages().size());
    }

    @Test
    void sameDayOrSameBodyIsADuplicate() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        MessageManager messages = world.engine.getMessageManager();
        java.time.LocalDateTime d = world.game.getGameDate();
        int before = world.game.getAllMessages().size();
        messages.deliverMessage(letter("a", d));
        messages.deliverMessage(letter("b", d));
        messages.deliverMessage(letter("a", d.plusDays(3)));
        assertEquals(before + 1, world.game.getAllMessages().size());
    }
}
