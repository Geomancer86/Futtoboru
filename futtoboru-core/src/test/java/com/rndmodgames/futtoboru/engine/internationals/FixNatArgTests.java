package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.localization.LanguageModLoader;

/** FIX-NATARG: NATARG-13..18 (one test per card; NATARG-20 is in the finances package). */
class FixNatArgTests extends BaseTest {

    private static final LocalDate JUN3 = LocalDate.of(1966, 6, 3);
    private static final LocalDate JUN9 = LocalDate.of(1966, 6, 9);
    private static final CallUps.Fixture F1 = new CallUps.Fixture("f-jun3", JUN3, "argentina", "france", "Ground", "friendly");
    private static final CallUps.Fixture F2 = new CallUps.Fixture("f-jun9", JUN9, "argentina", "sweden", "Ground", "friendly");

    private static final class Letters extends MessageManager {
        final List<Message> got = new ArrayList<>();

        Letters() {
            super(null);
        }

        @Override
        public void deliverMessage(Message message) {
            got.add(message);
        }
    }

    private static AwayWindows.Span span(CallUps.Fixture f) {
        return new AwayWindows.Span(f.date().minusDays(2), f.date().plusDays(1));
    }

    @Test
    void natarg13AManCalledForTwoMatchesKeepsBothAndTheNextTakesOver() {
        Player p = new Player();
        p.setId(1L);
        CallUps.callUp(p, F1, span(F1));
        CallUps.callUp(p, F2, span(F2));
        assertTrue(p.isCalledFor(F1.id()), "the first match is not overwritten");
        assertTrue(p.isCalledFor(F2.id()));
        assertEquals(F1.id(), p.getCallUpMatch());
        assertEquals(JUN3.minusDays(2), p.callUpAwayFrom());
        assertEquals(JUN9.plusDays(1), p.callUpAwayUntil(), "the window covers both");
        assertTrue(p.dropCallUp(F1.id()), "he is still called for the later one");
        assertEquals(F2.id(), p.getCallUpMatch());
        assertEquals(JUN9.atStartOfDay(), p.getCallUpDate());
        assertFalse(p.isCalledFor(F1.id()));
        assertFalse(p.dropCallUp(F2.id()));
        assertNull(p.getCallUpMatch());
        assertTrue(p.callUpMatches().isEmpty());
    }

    @Test
    void natarg14TheAiWindowsOfThePlayersSideBecomeAnOfferNotACalendarEntry() {
        SaveGame game = new SaveGame();
        game.setNationalPost(new NationalPost("argentina", JUN3.minusYears(1)));
        CallUps.Fixture ai = new CallUps.Fixture("ai-1966-05-08-argentina-v-sweden", LocalDate.of(1966, 5, 8), "argentina",
                "sweden", "Ground", "friendly");
        CallUps.Fixture other = new CallUps.Fixture("ai-1966-05-08-peru-v-chile", LocalDate.of(1966, 5, 8), "peru", "chile",
                "Ground", "friendly");
        assertEquals(List.of(other), NationalInvites.withoutMine(game, List.of(ai, other)));
        Letters letters = new Letters();
        LocalDate today = LocalDate.of(1966, 5, 1);
        NationalInvites.daily(game, today, letters, List.of(ai, other));
        NationalInvites.daily(game, today.plusDays(1), letters, List.of(ai, other));
        assertEquals(1, letters.got.size(), "one letter, once");
        assertEquals(NationalInvites.MSG_INVITE, letters.got.get(0).getMessageType());
        assertEquals(NationalInvites.ACTION_PREFIX + ai.id(), letters.got.get(0).getActionData());
        assertTrue(game.getArrangedFriendlies().isEmpty(), "not in the calendar until he accepts");
        assertTrue(NationalInvites.accept(game, ai.id(), today));
        assertEquals(List.of(ai), game.getArrangedFriendlies());
        assertEquals(NationalInvites.ACCEPTED, NationalInvites.find(game, ai.id()).state());

        CallUps.Fixture ai2 = new CallUps.Fixture("ai-1966-05-20-sweden-v-argentina", LocalDate.of(1966, 5, 20), "sweden",
                "argentina", "Ground", "friendly");
        NationalInvites.daily(game, today, letters, List.of(ai2));
        assertTrue(NationalInvites.decline(game, ai2.id()));
        assertEquals(1, game.getArrangedFriendlies().size(), "a declined match is never played");
        assertFalse(NationalInvites.accept(game, ai2.id(), today), "an answered offer stays answered");
    }

    @Test
    void natarg15TheDeskCallsTheWindowOpenOnlyWhenTheNoticeAllowsAnOffer() {
        LocalDate day = LocalDate.of(1966, 7, 31);
        assertTrue(NationalDesk.windowLine(day.plusDays(CallUps.NOTICE_DAYS), day).startsWith("A window is open now"));
        assertFalse(NationalDesk.windowLine(day.plusDays(CallUps.NOTICE_DAYS + 1), day).startsWith("A window is open now"));
        assertFalse(NationalDesk.windowLine(day, day).isEmpty());
    }

    @Test
    void natarg16ARuleCanReplayAnyLevelKnockoutTieAndTheReportNamesTheNextRound() {
        NationalData.Rules lots = NationalData.Rules.DEFAULT;
        assertFalse(lots.replays("semi-final"), "no data: lots stay (placeholder)");
        NationalData.Rules replay = new NationalData.Rules(7, 22, 11, lots.quota(), lots.gain(), false, true);
        assertTrue(replay.replays("semi-final"));
        NationalData.Rules fin = new NationalData.Rules(7, 22, 11, lots.quota(), lots.gain(), true);
        assertTrue(fin.replays("final"));
        assertFalse(fin.replays("semi-final"));
        assertEquals("The side go through to the final.", LanguageModLoader.format("nat16_ko_through_to", "final"));
    }

    @Test
    void natarg17ATripAndACampScaleWithTheParty() {
        NationalData.Posts row = new NationalData.Posts("p", "b", LocalDate.of(1966, 1, 1), null, List.of(), "ars", 9_270_000,
                List.of(), null, null, 15_000, 60_000);
        CallUps.Fixture f = new CallUps.Fixture("x", JUN3, "argentina", "france", "", "friendly");
        double trip = NationalBudget.tripCost(row, "argentina", "france", f);
        assertTrue(trip >= 15_000 * 3, "a party of squad and officials, not a flat 15,000: " + trip);
        assertTrue(NationalBudget.campCost(row, "argentina", f, InternationalPlay.CAMP_SHARE) > 15_000 * InternationalPlay.CAMP_SHARE * 3);
        assertEquals(0, NationalBudget.tripCost(null, "argentina", "france", f));
    }

    @Test
    void natarg18TheSquadLetterReadsHomeVAwayWhicheverSideThePlayerManages() {
        CallUps.Fixture f = new CallUps.Fixture("x", JUN3, "argentina", "france", "", "friendly");
        Message m = CallUps.squadLetter(f, "france", List.of(), CallUps::countryName);
        assertTrue(m.getTitle().contains("Argentina v France"), m.getTitle());
    }
}
