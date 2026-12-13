package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.tables.inbox.InboxData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NP-03: the weekly cap folds the informational letters past {@link InboxBudget#WEEKLY_CAP} into one digest (filed, not
 * dropped); letters that want an answer or a decision are never capped; a week with nothing brings one quiet line.
 */
class InboxBudgetTests extends BaseTest {

    /** A Monday. */
    private static final LocalDate MONDAY = LocalDate.of(1888, 10, 15);

    private EngineTestWorld world;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 2);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(world.club(0).getId());
        world.game.setOwner(owner);
        world.game.setGameDate(MONDAY.atTime(12, 0));
    }

    private Message notice(String title, LocalDate day, int hour) {
        Message m = new Message();
        m.setId(world.game.getIdAllocator().nextId());
        m.setTitle(title);
        m.setPlainTextMessage("Of passing interest.");
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType("AUTHORITY_ANNOUNCEMENT");
        m.setPriority(MessagePriority.NORMAL);
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setMessageTime(day.atTime(hour, 0));
        world.game.getAllMessages().add(m);
        return m;
    }

    private List<Message> ofType(String type) {
        List<Message> out = new ArrayList<>();
        for (Message m : world.game.getAllMessages()) {
            if (type.equals(m.getMessageType())) {
                out.add(m);
            }
        }
        return out;
    }

    /** REV88-12: the digest is dated at its last item, never before the days it lists. */
    @Test
    void theDigestIsDatedAtItsLastItem() {
        for (int i = 0; i < 9; i++) {
            notice("Notice " + i, MONDAY.plusDays(i % 3), 8 + i);
        }
        InboxBudget.applyCap(world.game, MONDAY.plusDays(2));
        Message digest = ofType(InboxBudget.MSG_DIGEST).get(0);
        LocalDateTime last = null;
        for (Message m : InboxBudget.foldedInto(world.game, digest)) {
            if (last == null || m.getMessageTime().isAfter(last)) {
                last = m.getMessageTime();
            }
        }
        assertNotNull(last);
        assertFalse(digest.getMessageTime().isBefore(last), "dated " + digest.getMessageTime() + ", last item " + last);
        Message late = notice("Late notice", MONDAY.plusDays(3), 9);
        InboxBudget.applyCap(world.game, MONDAY.plusDays(3));
        assertEquals(late.getMessageTime(), digest.getMessageTime());
    }

    @Test
    void theLettersPastTheCapFoldIntoOneDigest() {
        List<Message> week = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            week.add(notice("Notice " + i, MONDAY.plusDays(i % 3), 8 + i));
        }
        int folded = InboxBudget.applyCap(world.game, MONDAY.plusDays(2));

        assertEquals(9 - InboxBudget.WEEKLY_CAP, folded);
        List<Message> digests = ofType(InboxBudget.MSG_DIGEST);
        assertEquals(1, digests.size(), "one digest for the week");
        Message digest = digests.get(0);
        assertEquals(LanguageModLoader.getValue("inbox_digest_title"), digest.getTitle());
        assertFalse(digest.getIsRead());

        List<Message> foldedLetters = InboxBudget.foldedInto(world.game, digest);
        assertEquals(folded, foldedLetters.size());
        for (Message m : foldedLetters) {
            assertTrue(InboxData.isFiled(m), "folded, not dropped: in the Filed view");
            assertTrue(world.game.getAllMessages().contains(m));
            assertTrue(digest.getPlainTextMessage().contains(m.getTitle()), "the digest names " + m.getTitle());
        }
        // the first to arrive keep their place in the tray
        List<Message> tray = InboxData.filter(world.game.getAllMessages(), InboxData.Tab.ALL);
        assertEquals(InboxBudget.WEEKLY_CAP + 1, tray.size(), "the cap plus the digest");
        assertTrue(tray.contains(digest));

        // the next day adds to the same digest, and it comes back unread
        digest.setIsRead(true);
        Message late = notice("Late notice", MONDAY.plusDays(3), 9);
        assertEquals(1, InboxBudget.applyCap(world.game, MONDAY.plusDays(3)));
        assertEquals(1, ofType(InboxBudget.MSG_DIGEST).size());
        assertEquals(digest.getId(), late.getFoldedInto());
        assertTrue(digest.getPlainTextMessage().contains("Late notice"));
        assertFalse(digest.getIsRead());

        // running the day again changes nothing
        assertEquals(0, InboxBudget.applyCap(world.game, MONDAY.plusDays(3)));

        // a new week starts with a fresh budget
        Message nextWeek = notice("Next week", MONDAY.plusDays(7), 9);
        assertEquals(0, InboxBudget.applyCap(world.game, MONDAY.plusDays(7)));
        assertNull(nextWeek.getFoldedInto());
    }

    @Test
    void lettersThatWantAnAnswerOrADecisionAreNeverCapped() {
        for (int i = 0; i < 8; i++) {
            notice("Notice " + i, MONDAY, 8);
        }
        Message reply = ReplyMarks.mark(notice("Will you play us?", MONDAY, 10), MONDAY.plusDays(5));
        Message mandatory = notice("The draw", MONDAY, 10);
        mandatory.setIsMandatory(true);
        Message urgent = notice("Telegram", MONDAY, 10);
        urgent.setPriority(MessagePriority.URGENT);
        Message job = notice("A post offered", MONDAY, 10);
        job.setCategory(MessageCategory.JOB);
        job.setMessageType("JOB_OFFER");
        Message result = notice("Result", MONDAY, 10);
        result.setMessageType("MATCH_RESULT");
        Message warning = notice("The committee warns you", MONDAY, 10);
        warning.setMessageType("COMMITTEE_WARNING");
        Message candidate = notice("A man writes", MONDAY, 10);
        candidate.setMessageType("RECRUIT_LETTER"); // not marked yet: marked later the same day
        Message delegated = notice("Answered by the trainer", MONDAY, 10);
        delegated.setHandledByRole("trainer");

        InboxBudget.applyCap(world.game, MONDAY);

        for (Message m : List.of(reply, mandatory, urgent, job, result, warning, candidate, delegated)) {
            assertNull(m.getFoldedInto(), m.getTitle() + " is never folded");
            assertFalse(InboxData.isFiled(m), m.getTitle());
            assertTrue(InboxBudget.isProtected(m), m.getTitle());
        }
        assertEquals(8 - InboxBudget.WEEKLY_CAP,
                InboxBudget.foldedInto(world.game, ofType(InboxBudget.MSG_DIGEST).get(0)).size(),
                "only the notices fold; the protected letters do not count against the cap");
    }

    @Test
    void aReadLetterAndThePaperAreLeftAlone() {
        for (int i = 0; i < InboxBudget.WEEKLY_CAP; i++) {
            notice("Notice " + i, MONDAY, 8);
        }
        Message read = notice("Already read", MONDAY, 9);
        read.setIsRead(true);
        Message paper = notice("The paper", MONDAY, 9);
        paper.setMessageType(WeeklyPaper.MSG_TYPE);

        assertEquals(0, InboxBudget.applyCap(world.game, MONDAY));
        assertNull(read.getFoldedInto(), "the player has it in hand");
        assertNull(paper.getFoldedInto(), "the paper is its own digest");
        assertTrue(ofType(InboxBudget.MSG_DIGEST).isEmpty());
    }

    @Test
    void aWeekWithNothingBringsOneQuietLine() {
        world.game.setGameStartDate(MONDAY.minusDays(14).atTime(12, 0));
        Message paper = notice("The paper", MONDAY.minusDays(7), 9);
        paper.setMessageType(WeeklyPaper.MSG_TYPE);

        assertNull(InboxBudget.quietWeek(world.game, MONDAY.plusDays(1)), "only on a Monday");
        Message quiet = InboxBudget.quietWeek(world.game, MONDAY);
        assertNotNull(quiet, "the paper alone is a quiet week");
        assertEquals(InboxBudget.MSG_QUIET, quiet.getMessageType());
        assertEquals(LanguageModLoader.getValue("inbox_quiet_title"), quiet.getTitle());
        assertTrue(quiet.getPlainTextMessage().contains(world.club(0).getName()), quiet.getPlainTextMessage());
        assertEquals(MessagePriority.LOW, quiet.getPriority());
        assertNull(InboxBudget.quietWeek(world.game, MONDAY), "one line a week");
        assertTrue(InboxData.filter(world.game.getAllMessages(), InboxData.Tab.ALL).contains(quiet));

        // a week with a letter is not quiet
        notice("Subscriptions received", MONDAY.plusDays(3), 9);
        assertNull(InboxBudget.quietWeek(world.game, MONDAY.plusDays(7)));
        // and the quiet line itself does not make the next week busy
        world.game.getAllMessages().removeIf(m -> "Subscriptions received".equals(m.getTitle()));
        assertNotNull(InboxBudget.quietWeek(world.game, MONDAY.plusDays(7)));
    }

    @Test
    void noQuietLineForTheFirstWeekOrWithoutAClub() {
        world.game.setGameStartDate(MONDAY.minusDays(3).atTime(12, 0));
        assertNull(InboxBudget.quietWeek(world.game, MONDAY), "the first, partial week");
        world.game.setGameStartDate(MONDAY.minusDays(30).atTime(12, 0));
        world.game.getOwner().setCurrentClubId(null);
        assertNull(InboxBudget.quietWeek(world.game, MONDAY), "an unemployed secretary has no committee");
    }

    @Test
    void theDayRunsQuietLineThenCap() {
        world.game.setGameStartDate(MONDAY.minusDays(30).atTime(12, 0));
        for (int i = 0; i < 7; i++) {
            notice("Notice " + i, MONDAY, 8);
        }
        InboxBudget.daily(world.game, MONDAY);
        assertEquals(1, ofType(InboxBudget.MSG_QUIET).size(), "the week gone was quiet");
        assertEquals(1, ofType(InboxBudget.MSG_DIGEST).size(), "this week is busy");
        LocalDateTime t = ofType(InboxBudget.MSG_DIGEST).get(0).getMessageTime();
        assertEquals(MONDAY, t.toLocalDate());
    }

    /** POL-18: a rival's trainer change (a JOB letter) folds into the digest as one line. */
    @Test
    void rivalTrainerNewsFoldIntoOneLine() {
        for (int i = 0; i < 12; i++) {
            Message m = notice("Rival " + i, MONDAY, 8);
            m.setCategory(MessageCategory.JOB);
            m.setMessageType(com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.MSG_RIVAL);
            m.setPriority(MessagePriority.LOW);
        }
        assertEquals(12 - InboxBudget.WEEKLY_CAP, InboxBudget.applyCap(world.game, MONDAY.plusDays(1)));
        String body = ofType(InboxBudget.MSG_DIGEST).get(0).getPlainTextMessage();
        assertFalse(body.contains("Rival"), body);
        assertTrue(body.contains(LanguageModLoader.format("inbox_digest_rivals", 8)), body);
    }

    /** POL-18: the desk preset follows the club's rung: manager rung, the manager's desk; else the secretary's. */
    @Test
    void theDeskPresetFollowsTheRung() {
        assertEquals(com.rndmodgames.futtoboru.engine.inbox.DeskPreset.MANAGER,
                com.rndmodgames.futtoboru.engine.inbox.DeskPreset.forRung(com.rndmodgames.futtoboru.engine.club.ClubRoles.MANAGER));
        assertEquals(com.rndmodgames.futtoboru.engine.inbox.DeskPreset.SECRETARY,
                com.rndmodgames.futtoboru.engine.inbox.DeskPreset.forRung("secretary"));
        assertEquals(com.rndmodgames.futtoboru.engine.inbox.DeskPreset.SECRETARY,
                com.rndmodgames.futtoboru.engine.inbox.DeskPreset.forRung(null));
    }

    @Test
    void digestFooterIsSingularForOneLetter() {
        assertTrue(InboxBudget.footer(1).startsWith("1 notice in all"), InboxBudget.footer(1));
        assertTrue(InboxBudget.footer(3).startsWith("3 notices in all"), InboxBudget.footer(3));
    }
}
