package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.era.Hazards;

/** W-10: a club that folded leaves the table at the re-election and its place is put to the vote (the existing path). */
public class ReElectionFoldTests extends BaseTest {

    @Test
    void aFoldedClubLeavesAndItsPlaceOpensForTheApplicants() {
        EngineTestWorld world = new EngineTestWorld(new com.rndmodgames.futtoboru.game.Futtoboru(1888), 16);
        world.league.getLeagueClubs().removeAll(world.clubs.subList(12, 16));
        world.authorityManager.getReElectionManager().setRules(l -> new ReElectionRule(4, 1888, 1891, 7));
        world.authorityManager.getReElectionManager().setSizes((l, d) -> null);
        CompetitionEdition season = new CompetitionEdition();
        season.setId(world.game.getIdAllocator().nextId());
        season.setName("Test League 1888-89");
        season.setStartDate(LocalDateTime.of(1888, 9, 8, 0, 0));
        season.setEndDate(LocalDateTime.of(1889, 4, 20, 0, 0));
        for (int i = 0; i < 12; i++) {
            Club c = world.club(i);
            season.getParticipantClubsIds().add(c.getId());
            int points = 34 - 3 * i;
            c.setMatchesPlayed(22);
            c.setMatchesWon(points / 2);
            c.setMatchesDrawn(points % 2);
            c.setMatchesLost(22 - points / 2 - points % 2);
            c.setGoalsScored(40 - i);
            c.setGoalsConceded(20 + i);
            c.setPoints(points);
        }
        world.league.getEditions().add(season);
        for (int i = 12; i < 16; i++) {
            world.club(i).getStadium().setCapacity(20000);
            world.club(i).setClubBalance(new BigDecimal("1500"));
        }
        world.game.setGameDate(LocalDateTime.of(1889, 4, 21, 12, 0));

        Club folded = world.club(5);
        world.game.getHazardLog().put("1889-02-01 " + Hazards.CLUB + " " + folded.getId(),
                "cause=1.00;fold=pending;follow=done");
        assertTrue(Hazards.folded(world.game, folded));

        world.authorityManager.checkCompetitionsSchedule();
        ReElection vote = season.getReElection();
        assertNotNull(vote, "opened at the end of the season");
        assertFalse(world.league.getLeagueClubs().contains(folded), "the folded club is out of the League");
        assertFalse(vote.getRetiringIds().contains(folded.getId()), "it does not seek re-election");
        assertFalse(vote.getApplicantIds().contains(folded.getId()), "and does not apply");
        assertEquals(5, vote.getPlaces(), "the four bottom places plus the folded one");
        assertTrue(world.game.getHazardLog().values().iterator().next().contains("fold=done"));
    }
}
