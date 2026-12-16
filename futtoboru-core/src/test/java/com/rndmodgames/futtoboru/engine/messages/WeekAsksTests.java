package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.era.Consequences;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.season.SplitYear;
import com.rndmodgames.localization.LanguageModLoader;

/** WK-02: at most six asks on the desk; the five newer kinds wait in Also this week unless they expire today. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class WeekAsksTests extends BaseTest {

    /** A Wednesday. */
    private static final LocalDate TODAY = LocalDate.of(1888, 10, 17);

    private EngineTestWorld world;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 2);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(world.club(0).getId());
        world.game.setOwner(owner);
        world.game.setGameDate(TODAY.atTime(12, 0));
    }

    private Message ask(String type, int replyInDays, int hour) {
        Message m = new Message();
        m.setId(world.game.getIdAllocator().nextId());
        m.setTitle(type + " " + replyInDays + " " + hour);
        m.setPlainTextMessage("Your answer, please.");
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setMessageTime(TODAY.atTime(hour, 0));
        ReplyMarks.mark(m, TODAY.plusDays(replyInDays));
        world.game.getAllMessages().add(m);
        return m;
    }

    private List<Message> asking() {
        List<Message> out = new ArrayList<>();
        for (Message m : world.game.getAllMessages()) {
            if (ReplyMarks.awaiting(world.game, m, TODAY)) {
                out.add(m);
            }
        }
        return out;
    }

    @Test
    void nineAsksShowSixAndHoldThreeWithTheWhy() {
        List<Message> nine = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            nine.add(ask("TEST_ASK", 3 + i, 8 + i)); // the later the deadline, the lower it ranks
        }
        WeekAsks.daily(world.game, TODAY);
        assertEquals(6, asking().size());
        for (int i = 0; i < 9; i++) {
            Message m = nine.get(i);
            assertEquals(i >= 6, WeekAsks.HELD_CAP.equals(m.getHeldBack()), "letter " + i);
            assertEquals(i >= 6, Boolean.TRUE.equals(m.getIsFiled()));
            assertFalse(Boolean.TRUE.equals(m.getIsRead()), "a held ask is never marked answered");
        }
        Message digest = world.game.getAllMessages().stream()
                .filter(m -> InboxBudget.MSG_DIGEST.equals(m.getMessageType())).findFirst().orElseThrow();
        assertEquals(3, InboxBudget.foldedInto(world.game, digest).size());
        assertTrue(digest.getPlainTextMessage().contains(LanguageModLoader.getValue("inbox_held_cap")));
        // a place frees: the highest held one asks again, off the digest
        nine.get(0).setIsRead(true);
        WeekAsks.daily(world.game, TODAY);
        assertEquals(6, asking().size());
        assertNull(nine.get(6).getHeldBack());
        assertFalse(Boolean.TRUE.equals(nine.get(6).getIsFiled()));
    }

    @Test
    void anItemExpiringTodayAlwaysAsks() {
        for (int i = 0; i < 8; i++) {
            ask("TEST_ASK", 2 + i, 8 + i);
        }
        Message today = ask("TEST_ASK", 0, 20);
        WeekAsks.daily(world.game, TODAY);
        assertTrue(asking().contains(today));
        assertEquals(6, asking().size());
        // and an also-kind that expires today asks too
        Message works = ask(Consequences.MSG_PRESS, 0, 21);
        WeekAsks.daily(world.game, TODAY);
        assertTrue(asking().contains(works));
        assertNull(works.getHeldBack());
    }

    @Test
    void theFiveKindsGoToAlsoThisWeekUntilTheyExpire() {
        Message works = ask(Consequences.MSG_PRESS, 5, 9);
        Message engaged = ask(TrainerHiring.MSG_ENGAGED, 5, 10);
        engaged.setNeedsReply(null);
        engaged.setReplyBy(null);
        Message stage = ask(SplitYear.MSG_SPLIT_STAGE, 5, 11);
        stage.setNeedsReply(null);
        stage.setReplyBy(null);
        WeekAsks.daily(world.game, TODAY);
        assertTrue(asking().isEmpty());
        for (Message m : List.of(works, engaged, stage)) {
            assertEquals(WeekAsks.HELD_KIND, m.getHeldBack());
            assertTrue(Boolean.TRUE.equals(m.getIsFiled()));
        }
        assertFalse(Boolean.TRUE.equals(works.getIsRead()), "the held socios letter is not auto-answered");
        // the day it expires it asks
        WeekAsks.daily(world.game, TODAY.plusDays(5));
        assertTrue(ReplyMarks.awaiting(world.game, works, TODAY.plusDays(5)));
        assertNull(works.getHeldBack());
    }
}
