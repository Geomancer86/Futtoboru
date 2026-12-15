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

    @Test
    void clubsOverTheDailyLimitRollToTheNextFreeDay() {
        java.util.List<Club> clubs = new java.util.ArrayList<>();
        for (int i = 0; clubs.size() < 5; i++) { // five clubs that share one review day
            Club c = new Club("c" + i);
            c.setDataId("club-" + i);
            if (TrainerHiring.reviewOffset(c) == 3) {
                clubs.add(c);
            }
        }
        LocalDate turn = null;
        for (LocalDate d = LocalDate.of(1966, 1, 1); turn == null; d = d.plusDays(1)) {
            if (com.rndmodgames.futtoboru.engine.contracts.SeasonWindow.isTurnDay(d)) {
                turn = d;
            }
        }
        java.util.Set<Club> done = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (int day = 3; day < 3 + TrainerHiring.REVIEW_ROLL_DAYS && done.size() < clubs.size(); day++) {
            int today = 0;
            for (Club c : clubs) {
                if (!done.contains(c) && today < TrainerHiring.REVIEWS_PER_DAY
                        && TrainerHiring.isReviewDue(c, turn.plusDays(day))) {
                    done.add(c);
                    today++;
                }
            }
        }
        assertTrue(done.size() == clubs.size(), "reviewed: " + done.size());
    }
}
