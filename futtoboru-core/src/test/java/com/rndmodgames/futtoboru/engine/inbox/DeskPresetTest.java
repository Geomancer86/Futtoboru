package com.rndmodgames.futtoboru.engine.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * DESK-PRESET (D57 Q-G2): each New Career desk preset writes the DEL-01 standing policies it states, Secretary's desk is
 * the default, the result is the same every time, the player can take a desk back, a preset never takes an URGENT
 * letter, and a League week under Secretary's desk leaves fewer letters for the player than under "Every letter".
 */
@Tag("slow")
class DeskPresetTest extends BaseTest {

    private static SaveGame g;
    private static RandomSource root;
    private static Club mine;

    @BeforeAll
    static void game() {
        application.setSeed(1888L);
        g = NewGameFixture.newGame(application);
        root = application.random();
        mine = g.getCurrentClub();
        assertNotNull(mine);
        // the day step's staff pass gives the committee men their judgement (the first day of a real career)
        com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.ensure(g, g.getGameDate(), root);
    }

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @AfterEach
    void clean() {
        g.getDelegationPolicies().clear();
    }

    @Test
    void secretarysDeskIsTheDefault() {
        assertEquals(DeskPreset.SECRETARY, DeskPreset.DEFAULT);
        assertEquals(DeskPreset.SECRETARY, DeskPreset.parse(null));
        assertEquals(DeskPreset.SECRETARY, DeskPreset.parse("nonsense"));
        assertEquals(DeskPreset.FOOTBALL, DeskPreset.parse(" Football "));
        assertEquals(DeskPreset.SECRETARY,
                new com.rndmodgames.futtoboru.system.newgame.NewCareerChoices().deskPreset());
    }

    @Test
    void eachPresetMapsTheDesksAsStated() {
        assertEquals(Map.of(), DeskPreset.EVERY_LETTER.delegated());
        assertEquals(Map.of("recruitment", "committee", "friendly-invitation", "committee",
                "supporters-petition", "committee"), DeskPreset.SECRETARY.delegated());
        assertEquals(Map.of("recruitment", "trainer", "friendly-invitation", "committee",
                "supporters-petition", "committee", "discipline", "committee", "trainer-applicants", "committee",
                "tabled-motion", "committee", "press-reporter", "committee", "committee-question", "committee"),
                DeskPreset.FOOTBALL.delegated());
        // the player keeps his men's terms (unrest) under every preset; Every letter hands nothing on
        for (DeskPreset p : DeskPreset.values()) {
            assertNull(p.delegated().get("player-unrest"), p + " keeps the unrest letters with the player");
            g.getDelegationPolicies().clear();
            int handed = p.apply(g, mine, g.getGameDate());
            assertEquals(p.delegated().size(), handed, p + ": every stated desk exists, is delegable and open to its man");
            assertEquals(p.id(), g.getWorld().get(DeskPreset.WORLD_KEY));
            assertEquals(p, DeskPreset.of(g));
            Map<String, String> byKey = new LinkedHashMap<>();
            for (DelegationPolicy policy : g.getDelegationPolicies()) {
                assertEquals(mine.getId(), policy.getClubId());
                assertTrue(policy.isPreset(), "a preset policy is marked");
                assertTrue(policy.isEnabled());
                assertNull(policy.getPersonId(), "a preset names a role, not a man");
                byKey.put(policy.getKey(), policy.getRole());
            }
            Map<String, String> expected = new LinkedHashMap<>();
            for (Map.Entry<String, String> e : p.delegated().entrySet()) {
                expected.put(keyOf(e.getKey()), e.getValue());
            }
            assertEquals(expected, byKey, p + ": desk to role");
        }
    }

    @Test
    void applyingIsDeterministicAndReplacesWhatWasThere() {
        DeskPreset.FOOTBALL.apply(g, mine, g.getGameDate());
        List<String> first = describe();
        g.getDelegationPolicies().clear();
        DeskPreset.FOOTBALL.apply(g, mine, g.getGameDate());
        assertEquals(first, describe(), "the same policies in the same order every time");
        DeskPreset.FOOTBALL.apply(g, mine, g.getGameDate());
        assertEquals(first, describe(), "applying again does not double a desk");
        DeskPreset.SECRETARY.apply(g, mine, g.getGameDate());
        assertEquals("committee", InboxDelegate.policyFor(g, mine, DelegationPolicy.SCOPE_CATEGORY, "RECRUITMENT")
                .getRole(), "a later preset replaces the desk's man");
    }

    @Test
    void theSecretaryTakesADeskBackAndAHandRuleIsNotAPreset() {
        DeskPreset.SECRETARY.apply(g, mine, g.getGameDate());
        InboxDelegate.clearPolicy(g, mine, DelegationPolicy.SCOPE_CATEGORY, "RECRUITMENT");
        assertNull(InboxDelegate.policyFor(g, mine, DelegationPolicy.SCOPE_CATEGORY, "RECRUITMENT"),
                "DEL-01's take-back returns the desk to the player");
        Observer committee = committeeMan();
        InboxDelegate.setPolicy(g, mine, DelegationPolicy.SCOPE_CATEGORY, "RECRUITMENT", committee, g.getGameDate());
        assertTrue(!InboxDelegate.policyFor(g, mine, DelegationPolicy.SCOPE_CATEGORY, "RECRUITMENT").isPreset(),
                "a rule the player sets by hand is his own");
    }

    @Test
    void aPresetLeavesAnUrgentLetterOnTheSecretarysDesk() {
        DeskPreset.SECRETARY.apply(g, mine, g.getGameDate());
        LocalDate today = g.getGameDate().toLocalDate();
        Message urgent = candidateLetter(pick(0));
        urgent.setPriority(MessagePriority.URGENT);
        ReplyMarks.mark(urgent, today.plusDays(14));
        Message plain = candidateLetter(pick(1));
        ReplyMarks.mark(plain, today.plusDays(14));
        InboxDelegate.applyStandingPolicies(g, today, root);
        assertTrue(ReplyMarks.awaiting(g, urgent, today), "the urgent letter is the secretary's");
        assertTrue(plain.wasDelegated(), "the plain one went to the committee man");
        assertEquals(DelegationPolicy.ROLE_COMMITTEE, plain.getHandledByRole(), "stamped with his office");
        assertNotNull(plain.getHandledChoiceKey(), "the stamp names what he chose");
    }

    @Test
    void aSecretarysDeskWeekAsksFewerAnswersThanEveryLetter() {
        int every = promptsOfAWeek(DeskPreset.EVERY_LETTER, 10);
        int secretary = promptsOfAWeek(DeskPreset.SECRETARY, 20);
        int football = promptsOfAWeek(DeskPreset.FOOTBALL, 30);
        System.out.println("DESK-PRESET prompts in a sample League week: every letter " + every
                + ", secretary's desk " + secretary + ", football only " + football);
        assertTrue(secretary < every, "Secretary's desk: " + secretary + " vs every letter " + every);
        assertTrue(football <= secretary, "Football only hands on at least as much: " + football);
        assertTrue(secretary >= 3 && secretary <= 6, "VISION: 3-6 real decisions a week, got " + secretary);
    }

    // ------------------------------------------------------------------------------------------- helpers

    /**
     * A sample League week on the player's desk: three trial letters, a friendly invitation, and the letters a preset
     * never touches (a contract proposal, the annual meeting's canvass), and the League committee's question (only the
     * Football preset hands it on, QOL-DESK). Returns how many still await the player after the day's standing policies ran.
     */
    private static int promptsOfAWeek(DeskPreset preset, int offset) {
        g.getDelegationPolicies().clear();
        preset.apply(g, mine, g.getGameDate());
        LocalDate today = g.getGameDate().toLocalDate();
        List<Message> week = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            week.add(candidateLetter(pick(offset + i)));
        }
        Message invite = friendlyInvitation(anAiClub(), g.getGameDate().plusDays(14 + offset));
        week.add(invite);
        week.add(keptLetter(MessageCategory.JOB, "CONTRACT_PROPOSAL", MessagePriority.NORMAL));
        week.add(committeeQuestion());
        week.add(keptLetter(MessageCategory.AUTHORITY, "AGM_CANVASS", MessagePriority.NORMAL));
        for (Message m : week) {
            ReplyMarks.mark(m, today.plusDays(7));
        }
        InboxDelegate.applyStandingPolicies(g, today, root);
        int left = 0;
        for (Message m : week) {
            if (ReplyMarks.awaiting(g, m, today)) {
                left++;
            }
            g.getAllMessages().remove(m); // the next preset sees a clean desk
        }
        return left;
    }

    /**
     * QOL-DESK: a real League committee question (the secretary seated, the question on the letter); a bare letter of
     * that type reads as answered (no question on it), so it never asked anything of the week.
     */
    private static Message committeeQuestion() {
        LocalDate d = g.getGameDate().toLocalDate();
        int season = d.getMonthValue() >= 7 ? d.getYear() : d.getYear() - 1;
        g.getDelegateBook().put("office " + com.rndmodgames.futtoboru.engine.era.Committee.BODY + " "
                + com.rndmodgames.futtoboru.engine.era.Committee.OFFICE, String.valueOf(season));
        g.getDelegateBook().remove("answer " + season + " fixture");
        Message m = keptLetter(MessageCategory.AUTHORITY, com.rndmodgames.futtoboru.engine.era.Committee.MSG_QUESTION,
                MessagePriority.NORMAL);
        m.setActionData("fixture|" + season + "|" + anAiClub().getId());
        return m;
    }

    private static Message keptLetter(MessageCategory category, String type, MessagePriority priority) {
        Message m = new Message();
        m.setId(g.getIdAllocator().nextId());
        m.setCategory(category);
        m.setMessageType(type);
        m.setPriority(priority);
        m.setMessageTime(g.getGameDate());
        g.getAllMessages().add(m);
        return m;
    }

    private static String keyOf(String ruleId) {
        for (com.rndmodgames.futtoboru.system.data.DataRecord r : DelegationCatalog.rules()) {
            if (ruleId.equals(DelegationCatalog.idOf(r))) {
                return r.str("key");
            }
        }
        throw new AssertionError("no delegation rule " + ruleId);
    }

    private static List<String> describe() {
        List<String> out = new ArrayList<>();
        for (DelegationPolicy p : g.getDelegationPolicies()) {
            out.add(p.toString());
        }
        return out;
    }

    private static Observer committeeMan() {
        for (Observer o : Observers.of(g, mine, root)) {
            if (Observers.COMMITTEE.equals(o.role())) {
                return o;
            }
        }
        throw new AssertionError("the player's club has a committee man from day one");
    }

    /** the n-th candidate of the pools (stable order), not one of the club's own men */
    private static Player pick(int n) {
        int seen = 0;
        for (Candidate c : g.getCandidates()) {
            Player p = c.getPlayer();
            if (p == null || p.getId() == null || p.getPerson() == null || Perception.isOwn(g, p)) {
                continue;
            }
            if (seen++ == n) {
                return p;
            }
        }
        throw new AssertionError("fewer than " + (n + 1) + " candidates in the pools");
    }

    private static Message candidateLetter(Player man) {
        Message letter = new Message();
        letter.setId(g.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.RECRUITMENT);
        letter.setMessageType("RECRUIT_LETTER");
        letter.setMessageTime(g.getGameDate());
        ShortlistEntry e = new ShortlistEntry(mine.getId(), man.getId(), ShortlistEntry.LETTER,
                ShortlistEntry.OFFERED, g.getGameDate());
        e.setLetter(letter.getId());
        g.getShortlist().add(e);
        g.getAllMessages().add(letter);
        return letter;
    }

    private static Message friendlyInvitation(Club opponent, LocalDateTime day) {
        Match match = new Match();
        match.setId(g.getIdAllocator().nextId());
        match.setMatchType(Match.FRIENDLY_MATCH);
        match.setHomeClubId(opponent.getId());
        match.setAwayClubId(mine.getId());
        match.setMatchDateTime(day);
        match.setIsProposed(true);
        opponent.getProposedMatches().add(match);
        Message letter = new Message();
        letter.setId(g.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.MATCH);
        letter.setMessageType(FriendlyArranger.MESSAGE_INVITATION);
        letter.setActionData(match.getId());
        letter.setMessageTime(g.getGameDate());
        g.getAllMessages().add(letter);
        return letter;
    }

    private static Club anAiClub() {
        for (Club c : ContractManager.uniqueClubs(g)) {
            if (c.getId() != null && !c.getId().equals(mine.getId()) && c.getPlayers() != null
                    && c.getPlayers().size() >= 11) {
                return c;
            }
        }
        throw new AssertionError("an AI club with an eleven");
    }
}
