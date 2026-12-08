package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;

/**
 * FIX-PACK98-DIV1 (D31): a club that applied and became a member before the meeting (up by test match, played between
 * the vote's opening and the meeting) is no candidate: elected again, it filled a new place and left the League a club
 * short of its size (1898: 17 instead of 18).
 */
class ReElectionMemberApplicantTests extends BaseTest {

    @Test
    void anApplicantAlreadyInTheLeagueIsDroppedAtTheMeeting() {
        EngineTestWorld world = new EngineTestWorld(new com.rndmodgames.futtoboru.game.Futtoboru(1888), 20);
        world.league.getLeagueClubs().removeAll(world.clubs.subList(16, 20));
        Club promoted = world.club(16);
        Club outsiderA = world.club(17);
        Club outsiderB = world.club(18);
        ReElection vote = new ReElection();
        vote.getApplicantIds().addAll(List.of(promoted.getId(), outsiderA.getId(), outsiderB.getId()));
        vote.setPlaces(2);

        world.league.getLeagueClubs().add(promoted); // the test match took it up after it applied
        ReElectionManager.dropMembers(world.game, world.league, vote);

        assertEquals(List.of(outsiderA.getId(), outsiderB.getId()), vote.getApplicantIds(),
                "the member is no candidate; both new places go to clubs outside the League");
        assertEquals(2, vote.getPlaces(), "the places stay");
    }

    @Test
    void applicantsOutsideTheLeagueAllStand() {
        EngineTestWorld world = new EngineTestWorld(new com.rndmodgames.futtoboru.game.Futtoboru(1888), 18);
        world.league.getLeagueClubs().removeAll(world.clubs.subList(16, 18));
        ReElection vote = new ReElection();
        vote.getApplicantIds().addAll(List.of(world.club(16).getId(), world.club(17).getId()));
        ReElectionManager.dropMembers(world.game, world.league, vote);
        assertEquals(2, vote.getApplicantIds().size());
    }
}
