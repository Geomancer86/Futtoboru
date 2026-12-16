package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.system.SaveGame;

/** FIX-ARG68-C ARG68-17: a club changes its trainer at most once a year; the chances are those of a sane turnover. */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class FixArg68CTrainerTests {

    @Test
    void arg6817AClubThatChangedItsManThisYearIsNeitherReviewedNorPoachedFrom() {
        SaveGame game = new SaveGame();
        Club club = new Club();
        club.setId(7L);
        LocalDateTime day = LocalDateTime.of(1968, 1, 10, 9, 0);
        assertFalse(TrainerHiring.changedRecently(game, club, day), "no search yet");
        TrainerSearch s = new TrainerSearch(7L, day.minusDays(100), day.minusDays(70));
        s.setOutgoing(55L);
        game.getTrainerSearches().add(s);
        assertTrue(TrainerHiring.changedRecently(game, club, day), "a man let go 100 days ago");
        assertFalse(TrainerHiring.changedRecently(game, club, day.plusDays(300)), "a year on, free again");
        Club other = new Club();
        other.setId(8L);
        assertFalse(TrainerHiring.changedRecently(game, other, day), "another club");
        assertEquals(365, TrainerHiring.TURNOVER_DAYS);
        assertTrue(TrainerHiring.POOR_AND_WEAK_CHANCE <= 0.15 && TrainerHiring.POACH_CHANCE <= 0.15);
    }

    @Test
    void revArg68ReAnAiCommitteeWithoutAManHasNoGroundsToSack() {
        SaveGame game = new SaveGame();
        Club club = new Club();
        club.setId(9L);
        assertFalse(TrainerHiring.committeeHasGroundsToSack(game, club, LocalDateTime.of(1967, 9, 15, 9, 0)));
    }
}
