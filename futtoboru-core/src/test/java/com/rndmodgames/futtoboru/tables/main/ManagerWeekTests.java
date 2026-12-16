package com.rndmodgames.futtoboru.tables.main;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.engine.matchday.ScoutOrders;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.recruitment.Poaching;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * GP-06: a fresh AI bid does not stop Continue until its last day; the manager's week card lists the bids (days
 * left), the chief scout's report and the next match; and it fits at 960x540 and 1280x720.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class ManagerWeekTests extends ScreenHarness {

    private static final LocalDateTime NOW = LocalDate.of(1965, 10, 4).atTime(10, 0);

    private final SaveGame game = new SaveGame();
    private Club mine;
    private Approach bid;

    private Club club(String name) {
        Club c = new Club();
        c.setId(game.getIdAllocator().nextId());
        c.setName(name);
        game.getAllClubs().add(c);
        return c;
    }

    private void world() {
        mine = club("Everton");
        Club leeds = club("Leeds United");
        bid = new Approach(leeds.getId(), mine.getId(), 99L, 1000, NOW, NOW.toLocalDate().plusDays(10).atStartOfDay());
        bid.setId(game.getIdAllocator().nextId());
        bid.setFeePence(30000);
        bid.setOffer(true);
        game.getApproaches().add(bid);
        Message letter = new Message();
        letter.setId(game.nextLetterId());
        letter.setMessageType(Poaching.MSG_APPROACH);
        letter.setTitle("Leeds United bid");
        letter.setMessageTime(NOW);
        letter.setIsRead(false);
        letter.setIsDeleted(false);
        game.getAllMessages().add(letter);
        bid.setLetter(letter.getId());
        Message report = new Message();
        report.setId(game.nextLetterId());
        report.setMessageType(ScoutOrders.MSG_REPORT);
        report.setTitle("Mr Hall reports on Arsenal (no. 1)");
        report.setMessageTime(NOW);
        report.setActionData(mine.getId());
        report.setIsDeleted(false);
        game.getAllMessages().add(report);
        ReplyMarks.markRecruitmentLetters(game);
    }

    @Test
    void aFreshBidDoesNotBlockContinueUntilItsLastDay() {
        world();
        Message letter = game.getAllMessages().get(0);
        LocalDate due = bid.getDue().toLocalDate();
        assertFalse(ReplyMarks.awaiting(game, letter, NOW.toLocalDate()), "a fresh bid waits quietly");
        assertFalse(ReplyMarks.awaiting(game, letter, due.minusDays(1)));
        assertTrue(ReplyMarks.awaiting(game, letter, due), "on its lapse day it needs an answer");
        assertFalse(ReplyMarks.awaiting(game, letter, due.plusDays(1)), "lapsed");
    }

    @Test
    void theCardListsBidsWithDaysLeftTheScoutReportAndTheMatch() {
        world();
        List<ManagerWeek.Line> lines = ManagerWeek.of(game, mine, NOW.toLocalDate(), "Arsenal", 3);
        assertEquals(List.of("offer", "match", "scout"), kinds(lines));
        assertTrue(lines.get(0).text().contains("10 days left"), lines.get(0).text());
        assertEquals(GameScreenId.SHORTLIST, lines.get(0).screen());
        assertTrue(lines.get(2).text().contains("Mr Hall"), lines.get(2).text());
        assertFalse(lines.get(0).text().contains("gp06_"));
        assertEquals("offer", ManagerWeek.of(game, mine, bid.getDue().toLocalDate(), null, 0).get(0).kind());
        assertTrue(ManagerWeek.of(game, mine, bid.getDue().toLocalDate(), null, 0).get(0).urgent());
    }

    @Test
    void theCardFitsAt960x540And1280x720() {
        world();
        List<ManagerWeek.Line> lines = new ArrayList<>(ManagerWeek.of(game, mine, NOW.toLocalDate(),
                "Wolverhampton Wanderers and Hornets", 3));
        // REV65-10: the new lines, long
        lines.add(new ManagerWeek.Line("engagements", "Engagements ending on 30 Apr 1966 (14): Smith, Jones, Brown, and 11 more",
                GameScreenId.RETAINED_LIST, false));
        lines.add(new ManagerWeek.Line("deadline", "Transfer deadline 17 Mar 1966: 7 days left.", GameScreenId.SHORTLIST,
                false));
        lines.add(new ManagerWeek.Line("table", "Place 12 of 22 in the Football League First Division. Last five: W D L L W",
                GameScreenId.LEAGUE_DETAIL, false));
        for (float[] size : new float[][] { { 960, 540, 1 }, { 1280, 720, 1 } }) {
            Stage stage = stage();
            try {
                ManagerWeekCard card = new ManagerWeekCard(lines, s -> {
                });
                place(stage, size, card);
                assertFits(stage, card, where("manager week card", size));
            } finally {
                stage.dispose();
            }
        }
    }

    private static List<String> kinds(List<ManagerWeek.Line> lines) {
        List<String> out = new ArrayList<>();
        lines.forEach(l -> out.add(l.kind()));
        return out;
    }
}
