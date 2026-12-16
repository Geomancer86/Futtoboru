package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.system.SaveGame;

/** FAN-02: the committee hears the supporters' mood as a mover, for the player's club and an AI club alike. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class SupportersMoverTests extends BaseTest {

    private SaveGame game;

    @org.junit.jupiter.api.BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
    }

    private static void mood(Club club, int mood) {
        Supporters.of(club).setMood(mood);
    }

    private List<CommitteeMover> week(Club club) {
        LocalDateTime from = LocalDateTime.of(1888, 11, 5, 12, 0);
        List<CommitteeMover> movers = new ArrayList<>();
        club.getCommittee().setConfidence(50);
        CommitteeManager.weeklyDelta(club, null, club.getCommittee(), from, from.plusDays(7), new HashMap<>(), movers);
        return movers;
    }

    private static boolean has(List<CommitteeMover> movers, String cause) {
        return movers.stream().anyMatch(m -> cause.equals(m.getCause()));
    }

    @Test
    void theCommitteeHearsAWarmOrACrossCrowdAndSoDoesAnAiClub() {
        for (Club club : new Club[] { game.getCurrentClub(), game.getAllClubs().stream()
                .filter(c -> c.getCommittee() != null && !c.getId().equals(game.getCurrentClub().getId())).findFirst()
                .get() }) {
            club.getPlayedMatches().clear();
            club.getMatchIncomes().clear();
            mood(club, 75);
            List<CommitteeMover> warm = week(club);
            assertTrue(has(warm, CommitteeMover.SUPPORTERS_WARM), warm.toString());
            assertTrue(warm.stream().filter(m -> CommitteeMover.SUPPORTERS_WARM.equals(m.getCause())).findFirst().get()
                    .isUp());
            mood(club, 20);
            List<CommitteeMover> cross = week(club);
            assertTrue(has(cross, CommitteeMover.SUPPORTERS_CROSS), cross.toString());
            assertFalse(cross.stream().filter(m -> CommitteeMover.SUPPORTERS_CROSS.equals(m.getCause())).findFirst()
                    .get().isUp());
            mood(club, 50);
            List<CommitteeMover> even = week(club);
            assertFalse(has(even, CommitteeMover.SUPPORTERS_WARM) || has(even, CommitteeMover.SUPPORTERS_CROSS));
        }
    }
}
