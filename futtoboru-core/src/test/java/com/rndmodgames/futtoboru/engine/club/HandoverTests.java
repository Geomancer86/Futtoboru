package com.rndmodgames.futtoboru.engine.club;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.inbox.InboxDelegate;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * MGR-07 (D73, MANAGER_CAREER §6.1-2): the handover letter on the day the player's club reaches a higher rung; accept
 * moves the title and the powers (and a manager's secretary takes the paperwork desks); refuse appoints a man over
 * him and moves the football desks to him; an unanswered letter is accepted; AI clubs step the same way; no letter in
 * 1888 where nothing changes.
 */
@Tag("slow")
class HandoverTests extends BaseTest {

    private SaveGame game;
    private Club mine;
    private LocalDateTime day;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        mine = game.getCurrentClub();
        day = game.getGameDate();
        StaffRoles.ensure(game, day, application.random());
    }

    private void nextDay() {
        day = day.plusDays(1);
        game.setGameDate(day);
        StaffRoles.ensure(game, day, application.random());
    }

    /** Sandbox: the player sets the club's rung (the club reaches it today). */
    private void reach(Club club, String rung) {
        game.getWorld().put(WorldOptions.WORLD_MODE, WorldMode.SANDBOX.id());
        game.getWorld().put(ClubRoles.SANDBOX_RUNG_KEY + club.getDataId(), rung);
    }

    private List<Message> letters(Club club) {
        List<Message> out = new ArrayList<>();
        for (Message m : game.getAllMessages()) {
            if (m != null && Handover.MSG_LETTER.equals(m.getMessageType()) && club.getId().equals(m.getActionData())) {
                out.add(m);
            }
        }
        return out;
    }

    private Message offered(String rung) {
        reach(mine, rung);
        nextDay();
        List<Message> letters = letters(mine);
        assertEquals(1, letters.size(), "one letter on the rung day");
        return letters.get(0);
    }

    @Test
    void noLetterIn1888WhereNothingChanges() {
        String title = game.getOwner().getContractTitle();
        for (int i = 0; i < 5; i++) {
            nextDay();
        }
        for (Club c : game.getAllClubs()) {
            if (c.getRung() != null && c.getId() != null) {
                assertNotNull(c.getHandover(), c.getName());
                assertEquals(Handover.NONE, c.getHandover().getAnswer(), c.getName());
            }
        }
        assertTrue(letters(mine).isEmpty());
        assertEquals(title, game.getOwner().getContractTitle(), "his title stays");
    }

    @Test
    void theLetterArrivesOnTheRungDayAndWaitsForAnAnswer() {
        Message letter = offered("secretary-manager");
        assertTrue(ReplyMarks.awaiting(game, letter, day.toLocalDate()));
        assertTrue(Handover.canAnswer(game, letter));
        assertTrue(letter.getTitle().contains(mine.getName()), letter.getTitle());
        assertFalse(letter.getPlainTextMessage().contains("handover_"), letter.getPlainTextMessage());
        assertFalse(letter.getPlainTextMessage().contains("{"), letter.getPlainTextMessage());
        nextDay();
        assertEquals(1, letters(mine).size(), "no second letter for the same rung");
    }

    @Test
    void acceptMovesTheTitleAndThePowers() {
        Message letter = offered("secretary-manager");
        assertTrue(Handover.answer(game, letter, true));
        assertEquals("secretary-manager", game.getOwner().getContractTitle());
        assertTrue(ClubPowers.topPostDecides(game, mine, "tactics"), "the secretary-manager holds tactics");
        assertFalse(ReplyMarks.awaiting(game, letter, day.toLocalDate()));
        assertEquals(Handover.ACCEPT, Handover.answerOf(game, letter));
        assertNull(Handover.appointedOf(game, mine), "no second man on the secretary-manager rung");
        assertFalse(Handover.answer(game, letter, false), "answered once");
    }

    @Test
    void acceptingTheManagersPostEngagesASecretaryForThePaperwork() {
        Message first = offered("secretary-manager");
        Handover.answer(game, first, true);
        reach(mine, "manager");
        nextDay();
        List<Message> letters = letters(mine);
        assertEquals(2, letters.size());
        Message second = letters.get(1);
        assertTrue(Handover.answer(game, second, true));
        assertEquals("manager", game.getOwner().getContractTitle());
        Person secretary = Handover.appointedOf(game, mine);
        assertNotNull(secretary);
        assertEquals(mine.getId(), secretary.getCurrentClubId());
        DelegationPolicy fixtures = InboxDelegate.policyFor(game, mine, DelegationPolicy.SCOPE_MESSAGE_TYPE,
                "FRIENDLY_INVITATION");
        assertNotNull(fixtures);
        assertEquals(secretary.getId(), fixtures.getPersonId(), "the friendly letters go to the secretary");
        assertNotNull(Handover.deskMan(game, mine));
    }

    @Test
    void refuseAppointsAManOverHimAndMovesTheDesks() {
        String title = game.getOwner().getContractTitle();
        Message letter = offered("secretary-manager");
        assertTrue(Handover.answer(game, letter, false));
        assertEquals(title, game.getOwner().getContractTitle(), "he keeps his post");
        Person over = Handover.appointedOf(game, mine);
        assertNotNull(over);
        assertNotEquals(game.getOwner(), over);
        assertEquals("secretary-manager", over.getContractTitle());
        assertEquals(mine.getId(), over.getCurrentClubId());
        for (String[] desk : new String[][] { { DelegationPolicy.SCOPE_CATEGORY, "RECRUITMENT" },
                { DelegationPolicy.SCOPE_MESSAGE_TYPE, "SIGNING_PROPOSAL" },
                { DelegationPolicy.SCOPE_MESSAGE_TYPE, "DISCIPLINE_CASE" } }) {
            DelegationPolicy p = InboxDelegate.policyFor(game, mine, desk[0], desk[1]);
            assertNotNull(p, desk[1]);
            assertEquals(over.getId(), p.getPersonId(), desk[1] + " moves to him");
        }
        assertEquals(Handover.REFUSE, Handover.answerOf(game, letter));
        // the next step is his: no letter to the player, the man over him takes the manager's title
        reach(mine, "manager");
        nextDay();
        assertEquals(1, letters(mine).size());
        assertEquals("manager", over.getContractTitle());
        assertEquals(title, game.getOwner().getContractTitle());
    }

    @Test
    void anUnansweredLetterIsTakenAsAccepted() {
        Message letter = offered("secretary-manager");
        for (int i = 0; i <= Handover.REPLY_DAYS; i++) {
            nextDay();
        }
        assertEquals(Handover.ACCEPT, Handover.answerOf(game, letter));
        assertEquals("secretary-manager", game.getOwner().getContractTitle());
    }

    @Test
    void aiClubsStepWithTheirOwnTopPost() {
        int accepted = 0;
        int refused = 0;
        for (Club c : game.getAllClubs()) {
            if (c == mine || c.getId() == null || c.getDataId() == null || StaffRoles.topPostOf(game, c) == null
                    || c.getHandover() == null) {
                continue;
            }
            reach(c, "manager");
        }
        List<Club> stepped = new ArrayList<>();
        java.util.Map<Club, Person> before = new java.util.HashMap<>();
        for (Club c : game.getAllClubs()) {
            if (game.getWorld().containsKey(ClubRoles.SANDBOX_RUNG_KEY + c.getDataId()) && c != mine) {
                stepped.add(c);
                before.put(c, StaffRoles.topPostOf(game, c));
            }
        }
        assertFalse(stepped.isEmpty());
        nextDay();
        for (Club c : stepped) {
            assertEquals("manager", c.getHandover().getRung(), c.getName());
            Person top = StaffRoles.topPostOf(game, c);
            assertEquals("manager", top.getContractTitle(), c.getName() + ": the top post holds the manager's title");
            assertNotNull(Handover.appointedOf(game, c), c.getName() + ": a second man beside the top post");
            if (Handover.ACCEPT.equals(c.getHandover().getAnswer())) {
                assertEquals(before.get(c), top);
                accepted++;
            } else {
                assertEquals(Handover.REFUSE, c.getHandover().getAnswer());
                assertNotEquals(before.get(c), top, "a new man in the post");
                assertEquals(before.get(c), Handover.appointedOf(game, c), "the old one stays beside him");
                refused++;
            }
        }
        assertTrue(accepted > 0, "most AI men accept");
        assertTrue(letters(mine).isEmpty(), "no letter to the player for AI clubs");
        assertTrue(accepted + refused == stepped.size());
    }
}
