package com.rndmodgames.futtoboru.tables.inbox;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Message;

/** U-21: Previous / Next of the full-width letter walk the shown list and stop at its ends. */
class InboxReadingTest {

    @Test
    void neighboursStopAtTheEnds() {
        Message a = new Message();
        Message b = new Message();
        Message c = new Message();
        List<Message> shown = List.of(a, b, c);
        assertSame(a, InboxScreenTable.neighbour(shown, 1, -1));
        assertSame(c, InboxScreenTable.neighbour(shown, 1, 1));
        assertNull(InboxScreenTable.neighbour(shown, 0, -1));
        assertNull(InboxScreenTable.neighbour(shown, 2, 1));
        assertNull(InboxScreenTable.neighbour(shown, -1, 1)); // the letter is not in the shown tab
    }
}
