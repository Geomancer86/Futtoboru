package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMotion;

/** NAC67-37: a decided admission motion (carried or lost) holds the next for the cooldown months. */
class FixNac67LAdmissionTests {

    @Test
    void aDecidedAdmissionMotionHoldsTheNextForTheCooldown() {
        ClubCommittee c = new ClubCommittee();
        LocalDateTime put = LocalDateTime.of(1967, 2, 15, 4, 0);
        CommitteeMotion m = new CommitteeMotion();
        m.setKind(CommitteeMotion.ADMISSION);
        m.setPutOn(put);
        m.setPassed(false); // lost
        c.getMotions().add(m);
        assertTrue(TabledMotions.decidedRecently(c, CommitteeMotion.ADMISSION, TabledMotions.ADMISSION_COOLDOWN_MONTHS,
                put.plusMonths(2)));
        assertFalse(TabledMotions.decidedRecently(c, CommitteeMotion.ADMISSION, TabledMotions.ADMISSION_COOLDOWN_MONTHS,
                put.plusMonths(TabledMotions.ADMISSION_COOLDOWN_MONTHS)));
        assertFalse(TabledMotions.decidedRecently(c, CommitteeMotion.BAN_DRINK, TabledMotions.ADMISSION_COOLDOWN_MONTHS,
                put.plusMonths(2)));
    }
}
