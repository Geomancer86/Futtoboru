package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;

/** FIX-CUP65-C (CUP65-12): the AI trainer review days. */
class FixCup65CReviewTests {

    @Test
    void noRivalTrainerReviewFallsInMidSeason() {
        for (int i = 0; i < 60; i++) {
            Club c = new Club("c" + i);
            c.setDataId("club-" + i);
            for (LocalDate d = LocalDate.of(1966, 2, 1); d.isBefore(LocalDate.of(1966, 4, 20)); d = d.plusDays(1)) {
                assertFalse(TrainerHiring.isReviewDay(c, d), c.getName() + " " + d);
            }
        }
        assertTrue(TrainerHiring.REVIEWS_PER_DAY >= 1);
    }
}
