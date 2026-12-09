package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.era.Delegate;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * ELECT-92: the 1892 expansion campaign's letters (canvass for a club outside the League, ballot for a member), the
 * acts and their costs, the AI clubs' canvass (D31, seeded), the bonus each campaign carries to the meeting, the
 * likely-votes outlook, and the judgement after the meeting. Plain saves; the field is stubbed.
 */
class ExpansionCampaignTests {

    private static final LocalDate RESOLUTION = LocalDate.of(1892, 3, 23);
    private static final RandomSource ROOT = RandomSource.seeded(92);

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

    private SaveGame game;
    private List<Club> members;
    private List<Club> outsiders;

    private static Club club(long id, String balance) {
        Club c = new Club("Club " + id);
        c.setId(id);
        c.setClubBalance(new BigDecimal(balance));
        return c;
    }

    /** 14 members (ids 1-14), 12 outsiders (ids 21-32, case falling with the id); the player at {@code ownId}. */
    private void career(long ownId, WorldMode mode) {
        game = new SaveGame();
        game.setGameStartDate(LocalDateTime.of(1891, 8, 1, 9, 0));
        game.setGameDate(RESOLUTION.atTime(9, 0));
        WorldOptions.recordWorldMode(game, mode);
        members = new ArrayList<>();
        outsiders = new ArrayList<>();
        for (long i = 1; i <= 14; i++) {
            members.add(club(i, "500"));
        }
        for (long i = 21; i <= 32; i++) {
            outsiders.add(club(i, "300"));
        }
        List<Club> all = new ArrayList<>(members);
        all.addAll(outsiders);
        game.setAllClubs(all);
        Person owner = new Person();
        owner.setCurrentClubId(ownId);
        game.setOwner(owner);
    }

    private ExpansionCampaign.Field field() {
        return new ExpansionCampaign.Field(10, 6, 12, outsiders, members, members.subList(10, 14),
                c -> c.getId() <= 14 ? 0.5 : 0.9 - 0.05 * (c.getId() - 21));
    }

    private Inbox open(LocalDate day) {
        Inbox inbox = new Inbox();
        game.setGameDate(day.atTime(9, 0));
        ExpansionCampaign.daily(game, day, ROOT, inbox, this::field);
        return inbox;
    }

    @Test
    void canvassLetterReachesTheClubOutsideOnceAndTheAiClubsCanvass() {
        career(25, WorldMode.LIVING_HISTORY);
        assertTrue(open(RESOLUTION.minusDays(1)).got.isEmpty(), "nothing before the resolution");
        Inbox inbox = open(RESOLUTION);
        assertEquals(1, inbox.got.size(), "the canvass letter");
        Message m = inbox.got.get(0);
        assertEquals(ExpansionCampaign.MSG_CANVASS, m.getMessageType());
        assertEquals(ExpansionCampaign.ROLE_CANDIDATE, ExpansionCampaign.role(game));
        assertTrue(m.getPlainTextMessage().contains("votes in the first ballot"), m.getPlainTextMessage());
        assertTrue(m.getPlainTextMessage().contains("Why:"), "each act has its why line");
        assertFalse(ReplyMarks.answered(game, m), "the letter waits for a canvass");
        int canvassing = 0;
        for (Club c : outsiders) {
            if (!ExpansionCampaign.actsOf(game, c.getId()).isEmpty()) {
                canvassing++;
                assertTrue(c.getClubBalance().compareTo(new BigDecimal("300")) <= 0, "an AI club pays its canvass");
            }
        }
        assertTrue(canvassing > 0, "AI clubs canvass (D31)");
        assertTrue(ExpansionCampaign.actsOf(game, 25L).isEmpty(), "nobody canvasses for the player");
        assertTrue(open(RESOLUTION.plusDays(1)).got.isEmpty(), "sent once");
    }

    @Test
    void theAiCanvassIsSeeded() {
        career(1, WorldMode.LIVING_HISTORY);
        open(RESOLUTION);
        String first = game.getDelegateBook().get("elect-92 ai");
        career(1, WorldMode.LIVING_HISTORY);
        open(RESOLUTION);
        assertEquals(first, game.getDelegateBook().get("elect-92 ai"));
    }

    @Test
    void sandboxAndAYearWithoutASplitHaveNoCampaign() {
        career(25, WorldMode.SANDBOX);
        assertTrue(open(RESOLUTION).got.isEmpty());
        career(25, WorldMode.LIVING_HISTORY);
        Inbox inbox = new Inbox();
        ExpansionCampaign.daily(game, RESOLUTION, ROOT, inbox, () -> null);
        assertTrue(inbox.got.isEmpty());
        assertEquals(0, ExpansionCampaign.year(game));
    }

    @Test
    void actsCostOnceAndRaiseTheCaseAndTheOutlook() {
        career(30, WorldMode.LIVING_HISTORY);
        open(RESOLUTION);
        Club own = game.getCurrentClub();
        ExpansionCampaign.Outlook before = ExpansionCampaign.outlook(game, field(), own);
        assertEquals(0.0, ExpansionCampaign.bonus(game, own.getId(), 1892));
        LocalDateTime now = RESOLUTION.atTime(10, 0);
        assertTrue(ExpansionCampaign.take(game, ExpansionCampaign.VISITS, now));
        assertFalse(ExpansionCampaign.take(game, ExpansionCampaign.VISITS, now), "each act once");
        assertEquals(0, new BigDecimal("294").compareTo(own.getClubBalance()), "£6 for the visits");
        int standing = Delegate.standing(game).points();
        assertTrue(ExpansionCampaign.take(game, ExpansionCampaign.PROMISE, now));
        assertEquals(standing - ExpansionCampaign.PROMISE_STANDING, Delegate.standing(game).points(),
                "a promise costs Standing");
        assertTrue(ExpansionCampaign.take(game, ExpansionCampaign.DINNER, now));
        assertTrue(ExpansionCampaign.take(game, ExpansionCampaign.LETTERS, now));
        assertEquals(ExpansionCampaign.MAX_BONUS, ExpansionCampaign.bonus(game, own.getId(), 1892), 1e-9, "capped");
        assertEquals(0.0, ExpansionCampaign.bonus(game, own.getId(), 1893), "only at that year's meeting");
        ExpansionCampaign.Outlook after = ExpansionCampaign.outlook(game, field(), own);
        assertTrue(after.votes() > before.votes(), before + " -> " + after);
        assertTrue(ReplyMarks.answered(game, new Message() {
            {
                setMessageType(ExpansionCampaign.MSG_CANVASS);
            }
        }));
    }

    @Test
    void aClubThatCannotPayCannotDine() {
        career(30, WorldMode.LIVING_HISTORY);
        open(RESOLUTION);
        game.getCurrentClub().setClubBalance(BigDecimal.ZERO);
        assertFalse(ExpansionCampaign.canTake(game, ExpansionCampaign.DINNER));
        assertTrue(ExpansionCampaign.canTake(game, ExpansionCampaign.PROMISE), "a promise costs no money");
    }

    @Test
    void memberGetsTheBallotBacksUpToThreeAndIsJudged() {
        career(3, WorldMode.LIVING_HISTORY);
        Inbox inbox = open(RESOLUTION);
        assertEquals(1, inbox.got.size());
        Message m = inbox.got.get(0);
        assertEquals(ExpansionCampaign.MSG_BALLOT, m.getMessageType());
        List<ExpansionCampaign.Candidate> list = ExpansionCampaign.candidatesOf(game, m);
        assertEquals(8, list.size(), "the best eight cases");
        assertEquals(21L, list.get(0).clubId(), "best case first");
        assertFalse(ExpansionCampaign.take(game, ExpansionCampaign.LETTERS, RESOLUTION.atStartOfDay()),
                "a member does not canvass");
        for (int i = 0; i < 3; i++) {
            assertTrue(ExpansionCampaign.back(game, list.get(i).clubId()));
        }
        assertFalse(ExpansionCampaign.back(game, list.get(3).clubId()), "three at most");
        assertTrue(ExpansionCampaign.back(game, list.get(2).clubId()), "withdraw");
        assertTrue(ExpansionCampaign.back(game, list.get(3).clubId()));
        assertTrue(ExpansionCampaign.bonus(game, list.get(0).clubId(), 1892) >= ExpansionCampaign.B_BACKED);
        int before = Delegate.standing(game).points();
        String line = ExpansionCampaign.judge(game, 1892, List.of(list.get(0).clubId()), List.of(list.get(1).clubId()));
        assertEquals(before + 2 * ExpansionCampaign.BACKED_WIN + ExpansionCampaign.BACKED_LOSS,
                Delegate.standing(game).points());
        assertTrue(line.contains("2 were elected") && line.contains("1 were turned down"), line);
        assertTrue(ExpansionCampaign.closed(game));
        assertFalse(ExpansionCampaign.back(game, list.get(4).clubId()), "closed after the meeting");
        assertEquals("", ExpansionCampaign.judge(game, 1892, List.of(), List.of()), "judged once");
    }

    @Test
    void historicalCareerCampaignsTooAndTheVoteDecides() {
        career(25, WorldMode.HISTORICAL);
        Message m = open(RESOLUTION).got.get(0);
        assertEquals(ExpansionCampaign.MSG_CANVASS, m.getMessageType(), "D17: the campaign runs in Historical too");
        assertFalse(m.getPlainTextMessage().contains("history"), m.getPlainTextMessage());
        assertTrue(ExpansionCampaign.take(game, ExpansionCampaign.LETTERS, RESOLUTION.atStartOfDay()));
        assertTrue(ExpansionCampaign.bonus(game, 25L, 1892) > 0, "the canvass counts in Historical");
        String line = ExpansionCampaign.judge(game, 1892, List.of(), List.of(25L));
        assertTrue(line.contains("letters"), line);
    }
}
