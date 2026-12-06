package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager.Divisions;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * ELECT-92: the campaign meets LG-1892b's two ballots. The field on 23 March (places, voters, the bottom four), the
 * player's canvass line in the result letter, and a Historical meeting decided by the save's own vote with the campaign
 * counted (D17: real history never decides a played career). Hand-built world: a 14-club League, 20 outsiders.
 */
class ExpansionMeetingTests extends BaseTest {

    private static final int MEMBERS = 14;
    private static final int OUTSIDERS = 20;

    private EngineTestWorld world;
    private CompetitionEdition season;

    private void build(long seed) {
        world = new EngineTestWorld(new Futtoboru(seed), MEMBERS + OUTSIDERS);
        world.league.setName("Football League");
        world.league.setDataId(Leagues.FOOTBALL_LEAGUE);
        world.league.getLeagueClubs().removeAll(world.clubs.subList(MEMBERS, MEMBERS + OUTSIDERS));
        rm().setRules(l -> new ReElectionRule(4, 1888, 1900, 7));
        rm().setSizes((l, d) -> 16);
        rm().setDivisions((l, d) -> new Divisions(12, false));
        rm().setCupHolder(year -> null);
        season = new CompetitionEdition();
        season.setId(world.game.getIdAllocator().nextId());
        season.setName("Football League 1891-92");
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

    private ReElection openAndMeet() {
        world.game.setGameDate(LocalDateTime.of(1892, 4, 24, 12, 0));
        world.authorityManager.checkCompetitionsSchedule();
        ReElection vote = season.getReElection();
        assertNotNull(vote);
        return vote;
    }

    private void meet(ReElection vote) {
        world.game.setGameDate(vote.getMeeting().withHour(12));
        world.authorityManager.checkCompetitionsSchedule();
        assertTrue(vote.isHeld());
    }

    private void owner(Club club) {
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(club.getId());
        world.game.setOwner(owner);
    }

    private Set<Long> ids(int... index) {
        Set<Long> out = new HashSet<>();
        for (int i : index) {
            out.add(world.club(i).getId());
        }
        return out;
    }

    @Test
    void theFieldOnTheResolutionDay() {
        build(1);
        ExpansionCampaign.Field f = rm().campaignField(LocalDate.of(1892, 3, 23));
        assertNotNull(f);
        assertEquals(10, f.voters(), "the members who sit on vote");
        assertEquals(6, f.firstPlaces(), "16 less the 10 who sit on");
        assertEquals(12, f.secondPlaces());
        assertEquals(ids(10, 11, 12, 13), new HashSet<>(f.retiring().stream().map(Club::getId).toList()));
        assertEquals(OUTSIDERS, f.outsiders().size());
        assertTrue(f.standing().applyAsDouble(world.club(14)) > 0);
        rm().setDivisions((l, d) -> Divisions.NONE);
        assertNull(rm().campaignField(LocalDate.of(1892, 3, 23)), "no split, no campaign");
    }

    @Test
    void theCanvassIsInTheResultLetter() {
        build(2);
        Club own = world.club(14);
        owner(own);
        ExpansionCampaign.open(world.game, LocalDate.of(1892, 3, 23), world.app.random(), null,
                rm().campaignField(LocalDate.of(1892, 3, 23)));
        assertEquals(ExpansionCampaign.ROLE_CANDIDATE, ExpansionCampaign.role(world.game));
        assertTrue(ExpansionCampaign.take(world.game, ExpansionCampaign.LETTERS, world.game.getGameDate()));
        ReElection vote = openAndMeet();
        vote.setOwnAnswer(ReElection.APPLY);
        meet(vote);
        assertTrue(ExpansionCampaign.closed(world.game));
        List<Message> results = world.game.getAllMessages().stream()
                .filter(m -> ReElectionManager.MSG_RESULT.equals(m.getMessageType())).toList();
        assertEquals(1, results.size());
        assertTrue(results.get(0).getPlainTextMessage().contains("remembered our canvass (letters)"),
                results.get(0).getPlainTextMessage());
    }

    @Test
    void aHistoricalMeetingIsTheSavesOwnVoteWithTheCampaignCounted() {
        build(3);
        WorldOptions.recordWorldMode(world.game, WorldMode.HISTORICAL);
        Club own = world.club(33);
        owner(own);
        ExpansionCampaign.open(world.game, LocalDate.of(1892, 3, 23), world.app.random(), null,
                rm().campaignField(LocalDate.of(1892, 3, 23)));
        for (String act : ExpansionCampaign.acts()) {
            ExpansionCampaign.take(world.game, act, world.game.getGameDate());
        }
        assertEquals(ExpansionCampaign.MAX_BONUS, ExpansionCampaign.bonus(world.game, own.getId(), 1892), 1e-9);
        ReElection vote = openAndMeet();
        vote.setOwnAnswer(ReElection.APPLY);
        meet(vote);
        assertEquals(6, vote.getElectedIds().size());
        assertTrue(vote.candidates().containsAll(vote.getElectedIds()), "the save's own candidates");
        assertTrue(vote.candidates().containsAll(vote.getSecondElectedIds()));
        assertTrue(ExpansionCampaign.closed(world.game), "judged at the meeting");
    }
}
