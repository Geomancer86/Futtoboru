package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-RED4: a club that reaches its first wage vote without a committee (a fixture, a club joining mid-career) or with
 * an empty one gets it there, seated from the game's seed as at the setup, and the vote counts its members.
 */
class CommitteeAtFirstVoteTests extends BaseTest {

    private static final long SEED = 1888L;

    private static SaveGame game() {
        SaveGame g = new SaveGame();
        g.setSeed(SEED);
        g.setGameDate(LocalDateTime.of(1888, 10, 8, 4, 0));
        return g;
    }

    private static Club club(SaveGame g, String dataId) {
        Club c = new Club();
        c.setId(g.getIdAllocator().nextId());
        c.setDataId(dataId);
        c.setName(dataId);
        c.setClubBalance(new BigDecimal("1000"));
        g.getAllClubs().add(c);
        return c;
    }

    @Test
    void aClubWithoutACommitteeGetsItAtItsFirstVoteAndTheVoteCountsTheMembers() {
        SaveGame g = game();
        Club club = club(g, "preston-north-end");
        BigDecimal threeBands = Committee.bandWeekly(club).multiply(BigDecimal.valueOf(3));

        Committee.WageDecision vote = Committee.approveWage(g, club, threeBands);
        ClubCommittee c = club.getCommittee();
        assertNotNull(c, "made at the vote");
        assertTrue(c.getMembers().size() >= 4);
        assertTrue(vote.voted());
        assertEquals(c.getMembers().size(), vote.yes() + vote.no(), "every member votes: " + vote);

        // the same members the setup makes (CommitteeManager.ensure from the game's root)
        Club twin = club(game(), "preston-north-end");
        ClubCommittee setup = CommitteeManager.ensure(g, twin, RandomSource.seeded(SEED));
        assertEquals(setup.getMembers().size(), c.getMembers().size());
        for (int i = 0; i < c.getMembers().size(); i++) {
            assertEquals(setup.getMembers().get(i).getFullName(), c.getMembers().get(i).getFullName());
            assertEquals(setup.getMembers().get(i).getGenerosity(), c.getMembers().get(i).getGenerosity());
        }
    }

    @Test
    void anEmptyCommitteeIsSeatedAtTheVote() {
        SaveGame g = game();
        Club club = club(g, "stoke");
        ClubCommittee empty = new ClubCommittee();
        empty.setConfidence(70);
        club.setCommittee(empty);

        Committee.WageDecision vote = Committee.approveWage(g, club,
                Committee.bandWeekly(club).multiply(BigDecimal.valueOf(3)));
        assertTrue(empty == club.getCommittee(), "the same committee, seated");
        assertEquals(70, empty.getConfidence());
        assertTrue(empty.getMembers().size() >= 4);
        assertEquals(empty.getMembers().size(), vote.yes() + vote.no(), "every member votes: " + vote);
    }
}
