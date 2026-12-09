package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.era.FormatProposal;
import com.rndmodgames.futtoboru.engine.era.PoliticsState;
import com.rndmodgames.futtoboru.engine.temporal.LeagueFixtureGenerator;
import com.rndmodgames.futtoboru.game.Futtoboru;

/**
 * ASM-17: a passed format row of 30 clubs is what the league's next season is sized by (the re-election meeting puts
 * the new places to the vote) and thirty clubs have a fixture list; with no row the size stays.
 */
class FormatSeasonTests extends BaseTest {

    private static final int MEMBERS = 14;
    private static final int OUTSIDERS = 20;
    private static final String COMP = "test-primera";

    private EngineTestWorld world;
    private CompetitionEdition season;

    private void build(long seed) {
        world = new EngineTestWorld(new Futtoboru(seed), MEMBERS + OUTSIDERS);
        world.league.setName("Test Primera");
        world.league.setDataId(COMP);
        world.league.getLeagueClubs().removeAll(world.clubs.subList(MEMBERS, MEMBERS + OUTSIDERS));
        rm().setRules(l -> new ReElectionRule(4, 1888, 1900, 7));
        rm().setDivisions((l, d) -> ReElectionManager.Divisions.NONE);
        rm().setCupHolder(year -> null);
        season = new CompetitionEdition();
        season.setId(world.game.getIdAllocator().nextId());
        season.setName("Test Primera 1891-92");
        season.setStartDate(LocalDateTime.of(1891, 9, 5, 0, 0));
        season.setEndDate(LocalDateTime.of(1892, 4, 23, 0, 0));
        for (int i = 0; i < MEMBERS + OUTSIDERS; i++) {
            Club c = world.club(i);
            c.setDataId("c" + i);
            ClubCommittee committee = new ClubCommittee();
            committee.setConfidence(50);
            c.setCommittee(committee);
            if (i < MEMBERS) {
                season.getParticipantClubsIds().add(c.getId());
                int points = 40 - 3 * i;
                c.setMatchesPlayed(26);
                c.setMatchesWon(points / 2);
                c.setMatchesDrawn(points % 2);
                c.setMatchesLost(26 - points / 2 - points % 2);
                c.setGoalsScored(50 - i);
                c.setGoalsConceded(20 + i);
                c.setPoints(points);
            } else {
                c.getStadium().setCapacity(20000);
                c.setClubBalance(new BigDecimal("1500"));
            }
        }
        world.league.getEditions().add(season);
        world.game.setGameDate(LocalDateTime.of(1892, 3, 23, 12, 0));
    }

    private ReElectionManager rm() {
        return world.authorityManager.getReElectionManager();
    }

    @Test
    void aPassedThirtyClubFormatSizesNextSeasonAndItHasFixtures() {
        build(1);
        PoliticsState.of(world.game).formats().put(COMP + "/1892",
                new FormatProposal.Proposal("assoc", COMP, 1892, 30, 1, 0, 2, 2, null).encode());
        world.game.setGameDate(LocalDateTime.of(1892, 4, 24, 12, 0));
        world.authorityManager.checkCompetitionsSchedule();
        ReElection vote = season.getReElection();
        assertNotNull(vote, "the new places are put to the vote");
        assertEquals(30, vote.getGrowsTo());
        assertEquals(30 - MEMBERS, vote.getExtraPlaces());

        League thirty = new League();
        thirty.setName("Thirty");
        thirty.setLeagueClubs(new ArrayList<>(world.clubs.subList(0, 30)));
        for (Club c : thirty.getLeagueClubs()) {
            if (c.getPlayers() == null || c.getPlayers().size() < 11) {
                c.setPlayers(new ArrayList<>(world.club(0).getPlayers()));
            }
        }
        List<Match> fixtures = new LeagueFixtureGenerator(world.game).generateLeagueFixtures(thirty,
                LocalDateTime.of(1892, 9, 3, 0, 0), LocalDateTime.of(1893, 6, 30, 0, 0));
        assertEquals(30 * 29, fixtures.size(), "every pair twice");
    }

    @Test
    void withoutAPassedRowTheSizeStays() {
        build(2);
        assertNull(FormatProposal.sizeFor(world.game, COMP, 1892));
        world.game.setGameDate(LocalDateTime.of(1892, 4, 24, 12, 0));
        world.authorityManager.checkCompetitionsSchedule();
        ReElection vote = season.getReElection();
        assertEquals(0, vote == null ? 0 : vote.getExtraPlaces(), "a failed or absent proposal grows nothing");
    }
}
