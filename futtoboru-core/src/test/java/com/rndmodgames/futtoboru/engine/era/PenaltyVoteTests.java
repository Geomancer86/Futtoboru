package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * VOTE-91: the spring 1891 penalty-kick letter reaches a 1890-91 career, the AI clubs take positions, the secretary's
 * choice records, and the June result applies: Historical as history, Living History passed early, passed or put off a
 * year, read back by {@link EraRules} (a failed vote keeps the kick out of 1891-92).
 */
class PenaltyVoteTests {

    private static final LivingHistoryData DATA = LivingHistoryData.loadDefault();
    private static final EraProfile ERA = EraProfile.loadDefault();
    private static final RandomSource ROOT = RandomSource.seeded(91);
    private static final LocalDate BOARD = LocalDate.of(1891, 6, 2);

    @AfterEach
    void reset() {
        EraRules.useGame(null);
    }

    private static Club club(long id) {
        Club c = new Club("Club " + id);
        c.setId(id);
        c.setClubBalance(BigDecimal.valueOf(100));
        Country england = new Country();
        england.setDataId("england");
        c.setCountry(england);
        return c;
    }

    private static SaveGame career(WorldMode mode) {
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1890, 8, 1, 9, 0));
        g.setGameDate(g.getGameStartDate());
        WorldOptions.recordWorldMode(g, mode);
        List<Club> clubs = new ArrayList<>();
        for (long i = 1; i <= 11; i++) {
            clubs.add(club(i));
        }
        g.setAllClubs(clubs);
        Person owner = new Person();
        owner.setCurrentClubId(1L);
        g.setOwner(owner);
        Meetings.ensureSeeded(g, ERA, DATA);
        return g;
    }

    private static final class Inbox extends MessageManager {
        final List<Message> got = new ArrayList<>();

        Inbox() {
            super(null);
        }

        @Override
        public void deliverMessage(Message message) {
            got.add(message);
        }
    }

    private static boolean day(SaveGame g, LocalDate d, Inbox inbox) {
        g.setGameDate(d.atTime(9, 0));
        return PenaltyVote.daily(g, d, ROOT, inbox, DATA, ERA);
    }

    /** Overrides the AI clubs' positions: {@code forIt} of the ten other clubs for the kick. */
    private static void clubs(SaveGame g, int forIt) {
        StringBuilder sb = new StringBuilder();
        for (int i = 2; i <= 11; i++) {
            sb.append(sb.length() == 0 ? "" : "|").append(i).append(':').append(i - 2 < forIt ? "for" : "against")
                    .append(":Club ").append(i).append(':');
        }
        g.getDelegateBook().put("penalty-vote clubs", sb.toString());
    }

    private static Inbox letterArrives(SaveGame g) {
        Inbox inbox = new Inbox();
        assertFalse(day(g, LocalDate.of(1891, 3, 1), inbox));
        assertTrue(inbox.got.isEmpty(), "no letter before spring");
        day(g, PenaltyVote.letter(), inbox);
        assertEquals(1, inbox.got.size(), "the spring letter");
        Message m = inbox.got.get(0);
        assertEquals(PenaltyVote.MSG_LETTER, m.getMessageType());
        assertTrue(m.getPlainTextMessage().contains("Why it matters"), m.getPlainTextMessage());
        assertEquals(10, PenaltyVote.positions(g).size(), "every other club takes a position (D31)");
        assertFalse(ReplyMarks.answered(g, m), "the letter waits for a position");
        day(g, PenaltyVote.letter().plusDays(1), inbox);
        assertEquals(1, inbox.got.size(), "sent once");
        return inbox;
    }

    @Test
    void historicalCareerVotesAsHistoryAndTheChoiceIsJudged() {
        SaveGame g = career(WorldMode.HISTORICAL);
        Inbox inbox = letterArrives(g);
        PenaltyVote.choose(g, Delegate.Choice.FOR);
        assertTrue(ReplyMarks.answered(g, inbox.got.get(0)));
        assertEquals(Delegate.Choice.FOR, PenaltyVote.choice(g));
        assertFalse(day(g, PenaltyVote.special(), inbox), "no special meeting in Historical");
        assertNull(PenaltyVote.outcome(g));
        day(g, BOARD, inbox);
        assertEquals(PenaltyVote.Outcome.HISTORY, PenaltyVote.outcome(g));
        assertTrue(g.getEraSchedule().isEmpty(), "Historical writes no schedule");
        assertEquals(Delegate.START + Delegate.WIN, Delegate.standing(g).points(), "voted with the winners");
        Message result = inbox.got.get(inbox.got.size() - 1);
        assertEquals(PenaltyVote.MSG_RESULT, result.getMessageType());
        assertTrue(result.getPlainTextMessage().contains("Why:"), result.getPlainTextMessage());
        EraRules.useGame(g);
        assertTrue(EraRules.at(LocalDate.of(1891, 10, 1)).getBoolean("rules.penaltyKick"), "1891-92 has the kick");
    }

    @Test
    void livingHistoryOverwhelmingLobbyPassesItEarly() {
        SaveGame g = career(WorldMode.LIVING_HISTORY);
        assertTrue(PenaltyVote.pending(g), "the kick waits for a vote in Living History");
        Inbox inbox = letterArrives(g);
        clubs(g, 10);
        PenaltyVote.choose(g, Delegate.Choice.FOR);
        assertTrue(day(g, PenaltyVote.special(), inbox), "the schedule changed");
        assertEquals(PenaltyVote.Outcome.PASSED_EARLY, PenaltyVote.outcome(g));
        assertEquals(LocalDate.of(1891, 4, 2), EraSchedule.dates(g).get(PenaltyVote.EVENT));
        EraRules.useGame(g);
        assertFalse(EraRules.at(LocalDate.of(1891, 3, 28)).getBoolean("rules.penaltyKick"));
        assertTrue(EraRules.at(LocalDate.of(1891, 4, 11)).getBoolean("rules.penaltyKick"), "in force at once");
        assertFalse(day(g, BOARD, inbox), "decided once");
    }

    @Test
    void livingHistoryCarriedVotePassesForNextSeason() {
        SaveGame g = career(WorldMode.LIVING_HISTORY);
        letterArrives(g);
        clubs(g, 7);
        Inbox inbox = new Inbox();
        assertFalse(day(g, PenaltyVote.special(), inbox), "not overwhelming: no special meeting");
        assertTrue(day(g, BOARD, inbox));
        assertEquals(PenaltyVote.Outcome.PASSED, PenaltyVote.outcome(g));
        assertEquals(LocalDate.of(1891, 9, 1), EraSchedule.dates(g).get(PenaltyVote.EVENT));
        assertEquals(EraSchedule.How.VOTE, EraSchedule.ledger(g).get(PenaltyVote.EVENT).how());
        assertEquals(Delegate.START, Delegate.standing(g).points(), "silence moves nothing");
    }

    @Test
    void livingHistoryFailedVoteKeepsPenaltiesOutOf1891_92() {
        SaveGame g = career(WorldMode.LIVING_HISTORY);
        letterArrives(g);
        clubs(g, 2);
        PenaltyVote.choose(g, Delegate.Choice.AGAINST);
        Inbox inbox = new Inbox();
        assertTrue(day(g, BOARD, inbox));
        assertEquals(PenaltyVote.Outcome.FAILED, PenaltyVote.outcome(g));
        assertEquals(LocalDate.of(1892, 9, 1), EraSchedule.dates(g).get(PenaltyVote.EVENT));
        assertEquals(Delegate.START + Delegate.WIN, Delegate.standing(g).points(), "against, with the winners");
        assertTrue(inbox.got.get(0).getTitle().contains("put off"), inbox.got.get(0).getTitle());
        EraRules.useGame(g);
        assertFalse(EraRules.at(LocalDate.of(1891, 10, 1)).getBoolean("rules.penaltyKick"), "no kick in 1891-92");
        assertTrue(EraRules.penaltyKickDebated(LocalDate.of(1891, 10, 1)), "the papers still cry for it");
        assertTrue(EraRules.at(LocalDate.of(1892, 10, 1)).getBoolean("rules.penaltyKick"), "in force a year later");
        PenaltyVote.choose(g, Delegate.Choice.FOR);
        assertEquals(Delegate.Choice.AGAINST, PenaltyVote.choice(g), "no change once decided");
    }

    @Test
    void theLobbyWeighsByStandingAndDecides() {
        SaveGame g = career(WorldMode.LIVING_HISTORY);
        clubs(g, 5);
        assertEquals(0.5, PenaltyVote.share(g), 1e-9, "silent: the clubs alone");
        PenaltyVote.choose(g, Delegate.Choice.FOR);
        assertEquals((5 + 4.0) / 14, PenaltyVote.share(g), 1e-9, "Standing 50 weighs four votes");
        g.setDelegateStanding(100);
        assertEquals(6.0, PenaltyVote.lobbyWeight(g), 1e-9);
        assertEquals(PenaltyVote.Outcome.PASSED_EARLY, PenaltyVote.decide(0.9));
        assertEquals(PenaltyVote.Outcome.PASSED, PenaltyVote.decide(0.6));
        assertEquals(PenaltyVote.Outcome.FAILED, PenaltyVote.decide(0.4));
    }

    @Test
    void theGeneralMeetingLeavesTheKickToTheScene() {
        SaveGame g = career(WorldMode.LIVING_HISTORY);
        letterArrives(g);
        assertTrue(PenaltyVote.owns(g, PenaltyVote.EVENT));
        g.getPressureLedger().put(PressureLedger.SCORING, "95,95,95,95,95,95,95,95,95,95,95,95");
        Meetings.Meeting m = Meetings.meet(g, DATA.body("ifab"), BOARD, ROOT, DATA.constants(), ERA, DATA);
        assertTrue(m.motions().stream().noneMatch(x -> x.eventId().equals(PenaltyVote.EVENT)), m.motions().toString());
        assertTrue(PenaltyVote.pending(g), "still for the scene to decide");
    }

    @Test
    void noLetterInSandboxOrAfterTheKickIsLaw() {
        SaveGame sandbox = career(WorldMode.SANDBOX);
        Inbox inbox = new Inbox();
        day(sandbox, PenaltyVote.letter(), inbox);
        assertTrue(inbox.got.isEmpty(), "Sandbox has no meetings");
        SaveGame early = career(WorldMode.LIVING_HISTORY);
        EraSchedule.schedule(early, PenaltyVote.EVENT, LocalDate.of(1890, 9, 1));
        day(early, PenaltyVote.letter(), inbox);
        assertTrue(inbox.got.isEmpty(), "already law in this world");
    }
}
