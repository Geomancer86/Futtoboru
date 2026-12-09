package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMotion;
import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.PressBook;
import com.rndmodgames.futtoboru.engine.committee.TabledMotions;
import com.rndmodgames.futtoboru.engine.era.Committee;
import com.rndmodgames.futtoboru.engine.holiday.CommitteeDesk;
import com.rndmodgames.futtoboru.engine.inbox.DeskPreset;
import com.rndmodgames.futtoboru.engine.inbox.DeskRows;
import com.rndmodgames.futtoboru.engine.inbox.InboxDelegate;
import com.rndmodgames.futtoboru.engine.messages.PressLetters;
import com.rndmodgames.futtoboru.engine.messages.PressRelations;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * QOL-DESK: the committee's tabled motion, the reporter's letter and the League committee's question go through the
 * delegation system like every other letter: the holiday desk answers each (the room's side, comment refused, the
 * middle answer), a standing desk policy (the Football preset) answers each with a stamp and the options weighed, the
 * desk overview lists the three kinds, and a delegated answer teaches the secretary 35% by hand, 20% by policy (D67).
 */
@Tag("slow")
class DeskLettersDelegationTests extends BaseTest {

    private SaveGame g;
    private Club mine;
    private RandomSource root;
    private LocalDateTime now;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        g = NewGameFixture.newGame(application);
        mine = g.getCurrentClub();
        root = application.random();
        StaffRoles.ensure(g, g.getGameDate(), root);
        mine.setClubBalance(new BigDecimal("5000"));
        mine.getCommittee().getMotions().clear();
        mine.getCommittee().setTabledOpen(null);
        now = g.getGameDate();
    }

    // ------------------------------------------------------------------------------------------------ letters

    private Message letter(String type, MessageCategory category, java.io.Serializable actionData, LocalDate replyBy) {
        Message m = new Message();
        m.setId(g.getIdAllocator().nextId());
        m.setMessageType(type);
        m.setCategory(category);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(type + " " + m.getId());
        m.setMessageTime(now);
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setActionData(actionData);
        ReplyMarks.mark(m, replyBy);
        g.getAllMessages().add(m);
        return m;
    }

    private Message motionLetter() {
        CommitteeMotion open = TabledMotions.table(g, mine, CommitteeMotion.BAN_DRINK, now, null);
        assertNotNull(open, "the committee tables its motion");
        Message m = letter(TabledMotions.MSG_TABLED, MessageCategory.MATCH, mine.getId(),
                open.getReplyBy().toLocalDate());
        open.setLetterId(m.getId());
        return m;
    }

    private Message reporterLetter() {
        Message m = letter(PressLetters.MSG_REPORTER, MessageCategory.MATCH, mine.getId(), now.toLocalDate().plusDays(3));
        PressBook book = mine.getCommittee().press();
        book.setReporterLetter(m.getId());
        book.setReporterPaperId("lancashire-post");
        book.setReporterReplyBy(now.plusDays(3));
        book.setReporterAnswer(null);
        return m;
    }

    private Message questionLetter() {
        int season = now.getMonthValue() >= 7 ? now.getYear() : now.getYear() - 1;
        g.getDelegateBook().put("office " + Committee.BODY + " " + Committee.OFFICE, String.valueOf(season));
        Club other = null;
        for (Club c : g.getAllClubs()) {
            if (c != null && c.getId() != null && !c.getId().equals(mine.getId())) {
                other = c;
                break;
            }
        }
        return letter(Committee.MSG_QUESTION, MessageCategory.AUTHORITY, "fixture|" + season + "|" + other.getId(),
                now.toLocalDate().plusDays(21));
    }

    private Observer committeeMan() {
        for (Observer o : Observers.of(g, mine, root)) {
            if (Observers.COMMITTEE.equals(o.role())) {
                return o;
            }
        }
        throw new AssertionError("the player's club has a committee man from day one");
    }

    // ------------------------------------------------------------------------------------------------ tests

    @Test
    void theHolidayDeskAnswersEachKind() {
        Message motion = motionLetter();
        TabledMotions.Stance room = TabledMotions.aiStance(mine, CommitteeMotion.BAN_DRINK);
        Message reporter = reporterLetter();
        Message question = questionLetter();

        new CommitteeDesk(application, root.fork("holiday")).answerLetters();

        LocalDate today = now.toLocalDate();
        CommitteeMotion minute = TabledMotions.minuteOf(g, motion);
        assertNotNull(minute, "the motion was voted");
        assertEquals(room.name(), minute.getStance(), "the committee sided with the room, not absent");
        assertFalse(ReplyMarks.awaiting(g, motion, today));

        assertEquals(PressRelations.NO_COMMENT, mine.getCommittee().getPress().getReporterAnswer(),
                "comment refused, not left to lapse");
        assertFalse(ReplyMarks.awaiting(g, reporter, today));

        Committee.Asked asked = Committee.ofLetter(g, question);
        assertEquals("rearrange", Committee.answer(g, asked.season(), "fixture"), "the middle answer");
        assertEquals(Committee.middle(asked.question()).id(), "rearrange");
        assertFalse(ReplyMarks.awaiting(g, question, today));
    }

    @Test
    void theFootballPresetHandsTheThreeKindsToTheCommitteeAndItsPolicyAnswersThem() {
        assertEquals(DelegationPolicy.ROLE_COMMITTEE, DeskPreset.FOOTBALL.delegated().get("tabled-motion"));
        assertEquals(DelegationPolicy.ROLE_COMMITTEE, DeskPreset.FOOTBALL.delegated().get("press-reporter"));
        assertEquals(DelegationPolicy.ROLE_COMMITTEE, DeskPreset.FOOTBALL.delegated().get("committee-question"));
        assertEquals(DeskPreset.FOOTBALL.delegated().size(), DeskPreset.FOOTBALL.apply(g, mine, now),
                "every stated desk exists and is open to the committee");
        for (String key : List.of(TabledMotions.MSG_TABLED, PressLetters.MSG_REPORTER, Committee.MSG_QUESTION)) {
            assertNotNull(InboxDelegate.policyFor(g, mine, DelegationPolicy.SCOPE_MESSAGE_TYPE, key), key);
        }
        // the desk overview lists the three kinds, named
        List<String> rows = DeskRows.of(g, mine, root).stream().map(DeskRows.Row::ruleId).toList();
        assertTrue(rows.containsAll(List.of("tabled-motion", "press-reporter", "committee-question")), rows.toString());
        assertEquals("inbox_deleg_category_reporter", DeskRows.categoryKey(PressLetters.MSG_REPORTER));

        Message motion = motionLetter();
        Message reporter = reporterLetter();
        Message question = questionLetter();
        for (Message m : List.of(motion, reporter, question)) {
            assertTrue(InboxDelegate.canDelegate(g, m), m.getMessageType() + " may be handed on");
            assertEquals(mine.getId(), InboxDelegate.ownerClubOf(g, m), "on the player's desk");
        }
        InboxDelegate.applyStandingPolicies(g, now.toLocalDate(), root, null);
        for (Message m : List.of(motion, reporter, question)) {
            assertTrue(m.wasDelegated(), m.getMessageType() + " answered by the policy");
            assertTrue(m.wasByPolicy());
            assertEquals(DelegationPolicy.ROLE_COMMITTEE, m.getHandledByRole());
            assertNotNull(m.getHandledWhy(), "his one-line reason");
            assertTrue(m.getHandledWeighed().size() >= 2, "every answer weighed, so it is a real choice");
            assertFalse(ReplyMarks.awaiting(g, m, now.toLocalDate()));
        }
        assertNotEquals(TabledMotions.Stance.ABSENT.name(), TabledMotions.minuteOf(g, motion).getStance());
        assertEquals(PressRelations.NO_COMMENT, mine.getCommittee().getPress().getReporterAnswer());
        assertEquals("rearrange", Committee.answer(g, Committee.ofLetter(g, question).season(), "fixture"));

        // taken back: the Every letter preset leaves them with the secretary
        g.getDelegationPolicies().clear();
        DeskPreset.EVERY_LETTER.apply(g, mine, now);
        assertEquals(null, InboxDelegate.policyFor(g, mine, DelegationPolicy.SCOPE_MESSAGE_TYPE,
                TabledMotions.MSG_TABLED));
    }

    @Test
    void aDelegatedAnswerTeachesTheSecretary35PercentByHandAnd20ByPolicy() {
        Observer man = committeeMan();
        LocalDate today = now.toLocalDate();
        CraftRates normal = CraftRates.normal();
        assertEquals(0.35, normal.handShare(), 1e-9);
        assertEquals(0.20, normal.policyShare(), 1e-9);

        Message motion = motionLetter();
        InboxDelegate.handleNow(g, mine, man, motion, root);
        Map<String, Double> before = Map.copyOf(g.getOwner().craft().getPractice());
        CraftLearning.answered(g, mine, motion, today, true);
        assertEquals(CraftLearning.W_LETTER * 0.35, gained(before, CraftLearning.ADMINISTRATION), 1e-9,
                "a motion he handed over by hand teaches him 35%");

        Message reporter = reporterLetter();
        InboxDelegate.handleNow(g, mine, man, reporter, root);
        reporter.setHandledByPolicy(Boolean.TRUE);
        before = Map.copyOf(g.getOwner().craft().getPractice());
        CraftLearning.answered(g, mine, reporter, today, true);
        assertEquals(CraftLearning.W_STATEMENT * 0.20, gained(before, CraftLearning.PRESS), 1e-9,
                "a reporter answered under his standing policy teaches him 20%");

        Message question = questionLetter();
        InboxDelegate.handleNow(g, mine, man, question, root);
        question.setHandledByPolicy(Boolean.TRUE);
        before = Map.copyOf(g.getOwner().craft().getPractice());
        CraftLearning.answered(g, mine, question, today, true);
        assertTrue(gained(before, CraftLearning.ADMINISTRATION) > 0, "the committee question teaches too");
        assertTrue(gained(before, CraftLearning.ADMINISTRATION) < CraftLearning.W_LETTER * 0.35,
                "less than by hand (20%, and the second council deed of the week)");
    }

    @Test
    void aLapsedMotionTeachesNothing() {
        Message motion = motionLetter();
        TabledMotions.resolve(g, mine, TabledMotions.Stance.ABSENT, now, null);
        assertTrue(ReplyMarks.answered(g, motion));
        assertEquals(null, CraftLearning.kindOf(g, motion), "voted without him: no deed");
    }

    private double gained(Map<String, Double> before, String skill) {
        return g.getOwner().craft().getPractice().getOrDefault(skill, 0.0) - before.getOrDefault(skill, 0.0);
    }
}
