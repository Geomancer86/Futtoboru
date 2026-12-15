package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMotion;

/** NAC67-33: a carried "give the trainer notice" keeps the committee from tabling it again for a while. */
class FixNac67KSackGraceTests {

    @Test
    void aCarriedNoticeHoldsTheMotionForTheGraceMonthsOnly() {
        ClubCommittee c = new ClubCommittee();
        LocalDateTime put = LocalDateTime.of(1967, 9, 15, 4, 0);
        CommitteeMotion m = new CommitteeMotion();
        m.setKind(CommitteeMotion.SACK_TRAINER);
        m.setPutOn(put);
        m.setPassed(true);
        c.getMotions().add(m);
        assertTrue(TabledMotions.sackedRecently(c, put.plusMonths(2)));
        assertFalse(TabledMotions.sackedRecently(c, put.plusMonths(TabledMotions.SACK_GRACE_MONTHS)));
        m.setPassed(false);
        assertFalse(TabledMotions.sackedRecently(c, put.plusMonths(2)));
    }
}
