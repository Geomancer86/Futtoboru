package com.rndmodgames.futtoboru.tables.club;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMover;

/** WHY-01b: the committee read-out: its last causes, the place against the target, weeks to a warning. */
class CommitteeReadoutTest {

    private static final LocalDateTime W = LocalDateTime.of(1888, 11, 3, 12, 0);

    private static ClubCommittee committee(int confidence, int warnings) {
        ClubCommittee c = new ClubCommittee();
        c.setConfidence(confidence);
        c.setWarnings(warnings);
        return c;
    }

    private static void week(ClubCommittee c, int days, CommitteeMover... movers) {
        for (CommitteeMover m : movers) {
            m.setWeek(W.plusDays(days));
        }
        c.addMovers(List.of(movers));
    }

    @Test
    void placeAgainstTarget() {
        assertTrue(CommitteeReadout.belowTarget(9, 6));
        assertFalse(CommitteeReadout.belowTarget(6, 6));
        assertFalse(CommitteeReadout.belowTarget(null, 6));
        assertFalse(CommitteeReadout.belowTarget(3, null));
    }

    @Test
    void weeksToAWarningAtTheRecentRate() {
        ClubCommittee c = committee(50, 0);
        week(c, 0, new CommitteeMover(null, CommitteeMover.HEAVY_DEFEAT, false, 5, 1L));
        week(c, 7, new CommitteeMover(null, CommitteeMover.DEFEAT, false, 3, 2L),
                new CommitteeMover(null, CommitteeMover.BIG_GATE, true, 1, null));
        // two weeks: -5 and -2, about -3.5 a week; 50 must fall under 40: 11 / 3.5 -> 4 weeks
        assertEquals(-3.5, CommitteeReadout.weeklyRate(c.getMovers()), 1e-9);
        assertEquals(4, CommitteeReadout.weeksToNext(c));
        assertEquals("committee_why_next_warning", CommitteeReadout.nextStepKey(0));

        c.setConfidence(38);
        assertEquals(0, CommitteeReadout.weeksToNext(c), "already under the line");

        c.setConfidence(38);
        c.setWarnings(1);
        assertEquals(CommitteeReadout.FINAL_WARNING_BELOW, CommitteeReadout.nextThreshold(1));
        assertEquals(2, CommitteeReadout.weeksToNext(c), "7 to fall under 32 at 3.5 a week");
        assertEquals("committee_why_next_final", CommitteeReadout.nextStepKey(1));
    }

    @Test
    void noWarningInSightWhenTheMoodRisesOrNothingMoved() {
        ClubCommittee c = committee(45, 0);
        assertNull(CommitteeReadout.weeksToNext(c), "nothing kept");
        week(c, 0, new CommitteeMover(null, CommitteeMover.WIN, true, 3, 1L));
        assertNull(CommitteeReadout.weeksToNext(c), "rising");
        ClubCommittee slow = committee(90, 0);
        week(slow, 0, new CommitteeMover(null, CommitteeMover.DEFEAT, false, 1, 1L));
        assertNull(CommitteeReadout.weeksToNext(slow), "beyond the horizon");
    }

    @Test
    void theLastThreeCausesNewestFirst() {
        ClubCommittee c = committee(50, 0);
        week(c, 0, new CommitteeMover(null, CommitteeMover.WIN, true, 3, 1L));
        week(c, 7, new CommitteeMover(null, CommitteeMover.HEAVY_DEFEAT, false, 5, 2L),
                new CommitteeMover(null, CommitteeMover.BIG_GATE, true, 1, null),
                new CommitteeMover(null, CommitteeMover.DEBT, false, 1, null));
        List<CommitteeMover> lately = CommitteeReadout.lately(c);
        assertEquals(3, lately.size());
        assertEquals(CommitteeMover.HEAVY_DEFEAT, lately.get(0).getCause());
        assertEquals(CommitteeMover.DEBT, lately.get(2).getCause());
    }
}
