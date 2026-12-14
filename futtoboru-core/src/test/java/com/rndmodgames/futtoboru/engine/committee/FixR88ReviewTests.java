package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;

/** FIX-R88 R88-06: an aim as big as the league has no threshold in the review. */
class FixR88ReviewTests extends BaseTest {

    @Test
    void aLeagueAimAsBigAsTheLeagueHasNoThresholdInTheReview() {
        String any = CommitteeManager.leagueReviewLine(2, 12, 12);
        assertFalse(any.contains("top 12"));
        assertFalse(any.contains("Expectation met"));
        assertTrue(CommitteeManager.leagueReviewLine(2, 12, 6).contains("Expectation met"));
    }
}
