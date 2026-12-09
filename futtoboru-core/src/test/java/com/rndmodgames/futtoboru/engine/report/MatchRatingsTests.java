package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;

/** F-06: the rating model, the instant fallback, the man of the match and the saved form. */
class MatchRatingsTests {

    private static Position[] xi() {
        return TeamShape.TWO_THREE_FIVE.slots().toArray(new Position[0]);
    }

    private static int home(int slot) {
        return slot;
    }

    private static int away(int slot) {
        return TeamShape.SLOTS + slot;
    }

    /** Home 2-0 away: centre forward (slot 8) scores both, away keeper (slot 0) saves four, home keeper none. */
    private static MatchEventLog script() {
        MatchEventLog log = new MatchEventLog(30, 45, -1, 0);
        long t = 0;
        log.add(t, MatchEventType.KICK_OFF, 0, MatchEvent.ref(0, 8), -1, 0, 0, 1);
        for (int i = 0; i < 4; i++) {
            log.add(t += 100, MatchEventType.SHOT, 0, MatchEvent.ref(0, 6), -1, 30, 2, 0);
            log.add(t += 10, MatchEventType.SAVE, 1, MatchEvent.ref(1, 0), MatchEvent.ref(0, 6), 49, 1, 4);
        }
        log.add(t += 100, MatchEventType.SHOT, 0, MatchEvent.ref(0, 8), -1, 30, 2, 0);
        log.add(t += 10, MatchEventType.GOAL, 0, MatchEvent.ref(0, 8), -1, 50, 0, 0);
        log.add(t += 100, MatchEventType.SHOT, 0, MatchEvent.ref(0, 8), -1, 30, 2, 0);
        log.add(t += 10, MatchEventType.GOAL, 0, MatchEvent.ref(0, 8), -1, 50, 0, 0);
        log.add(t += 100, MatchEventType.FOUL, 1, MatchEvent.ref(1, 1), MatchEvent.ref(0, 8), 10, -5,
                MatchEvent.appeal(1, 1, false, -1, true, 1));
        log.add(t += 100, MatchEventType.FULL_TIME, -1, -1, -1, 0, 0, 2);
        return log;
    }

    @Test
    void theScorerIsRatedHighestAndTheBusyKeeperWell() {
        MatchRatings r = MatchRatings.fromEvents(script(), xi(), xi(), 2, 0);
        int striker = r.tenths(home(8));
        for (int i = 0; i < MatchRatings.N; i++) {
            assertTrue(r.tenths(i) >= 10 && r.tenths(i) <= 100, "1.0..10.0, was " + r.tenths(i));
            if (i != home(8)) {
                assertTrue(striker > r.tenths(i), "the double scorer tops index " + i);
            }
        }
        assertEquals(home(8), r.motm());
        assertTrue(r.isMotm(true, 8));
        // the beaten keeper, with four saves, is above the other losers who did nothing
        assertTrue(r.tenths(away(0)) > r.tenths(away(7)), "keeper " + r.tenths(away(0)) + " vs " + r.tenths(away(7)));
        // a back who gave a foul away is below his fellow back
        assertTrue(r.tenths(away(1)) < r.tenths(away(2)));
        // the side that won rates above the side that lost, man for man, where nothing else happened
        assertTrue(r.tenths(home(3)) > r.tenths(away(3)));
    }

    @Test
    void aKeeperWhoConcedesIsRatedBelowOneWhoKeepsAClean() {
        MatchEventLog log = new MatchEventLog(30, 45, -1, 0);
        log.add(10, MatchEventType.GOAL, 1, MatchEvent.ref(1, 8), -1, 50, 0, 0);
        MatchRatings r = MatchRatings.fromEvents(log, xi(), xi(), 0, 1);
        assertTrue(r.tenths(home(0)) < r.tenths(away(0)));
        assertTrue(r.tenths(home(1)) < r.tenths(away(1)), "backs by goals conceded");
        assertEquals(away(8), r.motm());
    }

    @Test
    void anInstantMatchStillGetsRatingsFromTheResultAndScorers() {
        MatchRatings r = MatchRatings.fallback(xi(), xi(), 1, 0, new int[] {9}, new int[0], 42L);
        assertEquals(home(9), r.motm(), "the lone scorer of the winners");
        for (int i = 0; i < MatchRatings.N; i++) {
            assertTrue(r.tenths(i) >= 10, "everyone is rated");
        }
        assertTrue(r.tenths(home(0)) > r.tenths(away(0)), "clean sheet against a goal let in");
        assertEquals(r.encode(), MatchRatings.fallback(xi(), xi(), 1, 0, new int[] {9}, new int[0], 42L).encode(),
                "the same match rates the same");
    }

    @Test
    void anEmptySlotIsUnratedAndNeverTheManOfTheMatch() {
        Position[] home = xi();
        home[8] = null;
        MatchRatings r = MatchRatings.fromEvents(script(), home, xi(), 2, 0);
        assertEquals(0, r.tenths(home(8)));
        assertTrue(r.motm() != home(8));
    }

    @Test
    void aGoallessDrawStillNamesAManOfTheMatch() {
        MatchRatings f = MatchRatings.fallback(xi(), xi(), 0, 0, new int[0], new int[0], 1L);
        assertTrue(f.motm() >= 0);
    }

    @Test
    void theSavedFormRoundTripsAndAnUnreadableOneIsNull() {
        MatchRatings r = MatchRatings.fromEvents(script(), xi(), xi(), 2, 0);
        MatchRatings back = MatchRatings.decode(r.encode());
        assertEquals(r.encode(), back.encode());
        assertEquals(r.motm(), back.motm());
        assertEquals(r.rating(true, 8), back.rating(true, 8));
        assertNull(MatchRatings.decode(null));
        assertNull(MatchRatings.decode("garbage"));
        assertNull(MatchRatings.decode("1,2,3;0"));
    }
}
