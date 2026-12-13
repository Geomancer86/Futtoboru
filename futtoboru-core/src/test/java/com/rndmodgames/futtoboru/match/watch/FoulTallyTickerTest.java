package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * FIX-FOULS65 (MATCHREV-02): below the full feed a side's routine fouls fold into "Fouls are piling up: 6 for United"
 * every {@link MatchTickerText#FOUL_TALLY_EVERY}; a foul that sends a man off or gives a free kick in range of goal
 * keeps its own line; the full feed lists every foul.
 */
class FoulTallyTickerTest {

    private static final int GIVEN = MatchEvent.appeal(1, 1, false, -1, true, 6);

    private static MatchEvent foul(int minute, Team side, int actor, double x) {
        return new MatchEvent(minute * 1800L, minute, MatchEventType.FOUL, side, actor, 20, x, 0, GIVEN);
    }

    /** Seven routine fouls by United (away) and one in range of goal, then one that sends a man off. */
    private static Deque<MatchWatchView.Printed> match() {
        Deque<MatchWatchView.Printed> printed = new ArrayDeque<>();
        for (int m = 1; m <= 7; m++) {
            printed.addFirst(new MatchWatchView.Printed(foul(m * 3, Team.AWAY, 2, 5.0), null));
        }
        printed.addFirst(new MatchWatchView.Printed(foul(30, Team.AWAY, 3, -40.0), null)); // near goal: its own line
        MatchEvent violent = foul(35, Team.AWAY, 4, 0.0);
        printed.addFirst(new MatchWatchView.Printed(violent, null));
        printed.addFirst(new MatchWatchView.Printed(new MatchEvent(violent.tick(), 35, MatchEventType.SENDING_OFF,
                Team.AWAY, 4, -1, 0, 0, 0), null));
        return printed;
    }

    private static long count(List<MatchWatchView.TickerRow> rows, String part) {
        return rows.stream().filter(r -> r.text() != null && r.text().contains(part)).count();
    }

    @Test
    void routineFoulsFoldIntoATallyBelowTheFullFeed() {
        MatchTickerText text = new MatchTickerText("Liverpool", "United", ref -> "Stiles");
        assertEquals(MatchEventLevel.EXTENDED, text.level());
        List<MatchWatchView.TickerRow> rows = MatchWatchView.rows(match(), text);
        // 7 routine fouls: tallies at 3 and 6; the near-goal foul (8th) and the sending-off foul (9th) printed
        assertEquals(2, count(rows, "Fouls are piling up"), rows.toString());
        assertTrue(rows.stream().anyMatch(r -> r.text().equals("Fouls are piling up: 6 for United.")), rows.toString());
        assertTrue(rows.stream().anyMatch(r -> r.text().equals("Fouls are piling up: 3 for United.")), rows.toString());
        assertEquals(2 + 2 + 1, rows.size(), "two tallies, two fouls told on their own, the sending-off: " + rows);
        assertEquals("35'", rows.get(0).minute(), "newest first");
        assertTrue(rows.get(rows.size() - 1).text().contains("3 for United"), "oldest last");
    }

    @Test
    void theFullFeedListsEveryFoul() {
        MatchTickerText text = new MatchTickerText("Liverpool", "United", ref -> "Stiles");
        text.setLevel(MatchEventLevel.FULL);
        List<MatchWatchView.TickerRow> rows = MatchWatchView.rows(match(), text);
        assertEquals(0, count(rows, "Fouls are piling up"));
        assertEquals(9 + 1, rows.size(), "nine fouls and the sending-off: " + rows);
    }

    @Test
    void theKeyFeedTellsNoRoutineFoul() {
        MatchTickerText text = new MatchTickerText("Liverpool", "United", ref -> "Stiles");
        text.setLevel(MatchEventLevel.KEY);
        List<MatchWatchView.TickerRow> rows = MatchWatchView.rows(match(), text);
        assertEquals(0, count(rows, "Fouls are piling up"));
        assertEquals(1, rows.size(), "only the sending-off: " + rows);
    }
}
