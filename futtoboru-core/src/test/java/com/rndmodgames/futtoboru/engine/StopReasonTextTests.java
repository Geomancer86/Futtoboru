package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.AutoAdvanceStop.Kind;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.localization.GameFormat;

/** POL-26: every reason Continue stops names what stopped it, in period words, and says whether it opens an item. */
class StopReasonTextTests extends BaseTest {

    private static Message letter(String from, String type) {
        Message m = new Message();
        m.setTitle("A friendly");
        m.setMessageType(type);
        if (from != null) {
            Person p = new Person();
            p.setName(from);
            m.setRemitent(p);
        }
        return m;
    }

    @Test
    void aLetterToAnswerNamesWhoWroteAndByWhen() {
        Message m = ReplyMarks.mark(letter("Derby County", "FRIENDLY_INVITATION"), LocalDate.of(1888, 10, 20));
        AutoAdvanceStop stop = new AutoAdvanceStop(Kind.REPLY_NEEDED, m);
        assertEquals("Stopped: a letter from Derby County needs your answer by "
                + GameFormat.mediumDate(LocalDate.of(1888, 10, 20)), stop.text());
        assertTrue(stop.opensSomething());
    }

    @Test
    void aLetterWithNoDateOrNoSenderKeepsTheShortWords() {
        Message undated = ReplyMarks.mark(letter("Derby County", "X"), null);
        assertEquals("Stopped: a letter from Derby County needs your answer",
                new AutoAdvanceStop(Kind.REPLY_NEEDED, undated).text());
        Message anonymous = ReplyMarks.mark(letter(null, "X"), null);
        assertEquals("Stopped: a letter needs your answer", new AutoAdvanceStop(Kind.REPLY_NEEDED, anonymous).text());
    }

    @Test
    void matchDayNamesTheDay() {
        AutoAdvanceStop stop = AutoAdvanceStop.matchDay(LocalDate.of(1888, 10, 20)); // a Saturday
        assertEquals("Stopped: Saturday's match, your side plays today", stop.text());
        assertTrue(stop.opensSomething());
        assertEquals("Stopped: your side plays today", AutoAdvanceStop.of(Kind.MATCH_DAY).text());
    }

    @Test
    void importantLettersAndJobOffersAreNamed() {
        assertEquals("Stopped: an offer of a post has come",
                new AutoAdvanceStop(Kind.IMPORTANT, letter("The Board", "JOB_OFFER")).text());
        assertEquals("Stopped: an important letter has come from The Board",
                new AutoAdvanceStop(Kind.IMPORTANT, letter("The Board", "X")).text());
        assertEquals("Stopped: an important letter has arrived",
                new AutoAdvanceStop(Kind.IMPORTANT, letter(null, "X")).text());
    }

    @Test
    void theOtherReasonsKeepTheirWords() {
        assertEquals("Stopped: a draw is waiting for you", AutoAdvanceStop.of(Kind.DRAW).text());
        assertTrue(AutoAdvanceStop.of(Kind.DRAW).opensSomething());
        assertEquals("Stopped at your word", AutoAdvanceStop.of(Kind.PLAYER).text());
        assertEquals("Stopped: a long run, look at the inbox", AutoAdvanceStop.of(Kind.DAY_CAP).text());
        assertFalse(AutoAdvanceStop.of(Kind.PLAYER).opensSomething());
        assertFalse(AutoAdvanceStop.of(Kind.DAY_CAP).opensSomething());
        assertEquals(LocalDateTime.of(1888, 10, 20, 23, 59, 59),
                ReplyMarks.mark(letter(null, "X"), LocalDate.of(1888, 10, 20)).getReplyBy());
    }
}
