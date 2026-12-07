package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;

/**
 * ER66-07: the re-election vote of 1969-70 and 1971-72 on a hand-built 12-club League with 4 outsiders: history's
 * pinned swaps (Bradford Park Avenue out and Cambridge United in, Barrow out and Hereford United in), the word NONE,
 * the member's ballot letter and a backed club.
 */
public class Er66ReElectionTests extends BaseTest {

    private EngineTestWorld world;
    private CompetitionEdition season;
    private LocalDateTime lastDay;

    /** Season starting in {@code startYear}; clubs 0..11 are the League (11 worst), 12..15 outsiders. */
    private void build(long seed, int startYear, Integer ownClub) {
        world = new EngineTestWorld(new com.rndmodgames.futtoboru.game.Futtoboru(seed), 16);
        world.league.getLeagueClubs().removeAll(world.clubs.subList(12, 16));
        var manager = world.authorityManager.getReElectionManager();
        manager.setRules(l -> new ReElectionRule(4, 1888, 1991, 7));
        manager.setSizes((l, d) -> null);
        manager.setDivisions((l, d) -> ReElectionManager.Divisions.NONE);
        season = new CompetitionEdition();
        season.setId(world.game.getIdAllocator().nextId());
        season.setName("Test Fourth Division " + startYear);
        season.setStartDate(LocalDateTime.of(startYear, 8, 20, 0, 0));
        season.setEndDate(LocalDateTime.of(startYear + 1, 4, 30, 0, 0));
        for (int i = 0; i < 12; i++) {
            season.getParticipantClubsIds().add(world.club(i).getId());
        }
        world.league.getEditions().add(season);
        for (int i = 0; i < 12; i++) {
            Club c = world.club(i);
            int points = 34 - 3 * i;
            c.setMatchesPlayed(22);
            c.setMatchesWon(points / 2);
            c.setMatchesDrawn(points % 2);
            c.setMatchesLost(22 - points / 2 - points % 2);
            c.setGoalsScored(40 - i);
            c.setGoalsConceded(20 + i);
            c.setPoints(points);
        }
        for (int i = 12; i < 16; i++) {
            world.club(i).getStadium().setCapacity(20000);
            world.club(i).setClubBalance(new BigDecimal("1500"));
        }
        if (ownClub != null) {
            Person owner = new Person();
            owner.setId(world.game.getIdAllocator().nextId());
            owner.setCurrentClubId(world.club(ownClub).getId());
            world.game.setOwner(owner);
        }
        lastDay = LocalDateTime.of(startYear + 1, 4, 21, 12, 0);
        world.game.setGameDate(lastDay);
    }

    private ReElection runToMeeting() {
        world.authorityManager.checkCompetitionsSchedule();
        ReElection vote = season.getReElection();
        assertNotNull(vote, "opened at the end of the season");
        world.game.setGameDate(vote.getMeeting().withHour(12));
        world.authorityManager.checkCompetitionsSchedule();
        return vote;
    }

    private int count(String type) {
        int n = 0;
        for (Message m : world.game.getAllMessages()) {
            if (type.equals(m.getMessageType())) {
                n++;
            }
        }
        return n;
    }

    private Message find(String type) {
        for (Message m : world.game.getAllMessages()) {
            if (type.equals(m.getMessageType())) {
                return m;
            }
        }
        return null;
    }

    @Test
    void theSwapsArePinnedByYear() {
        assertEquals("cambridge-united", ReElectionHistory.of(1969).inDataId());
        assertEquals("bradford-park-avenue", ReElectionHistory.of(1969).outDataId());
        assertEquals("hereford-united", ReElectionHistory.of(1971).inDataId());
        assertEquals("barrow", ReElectionHistory.of(1971).outDataId());
        assertNull(ReElectionHistory.of(1970));
    }

    @Test
    void bradfordParkAvenueGoOutAndCambridgeComeInWhateverTheSeed() {
        for (long seed = 1; seed <= 15; seed++) {
            build(seed, 1969, null);
            world.club(10).setDataId("bradford-park-avenue");
            world.club(12).setDataId("cambridge-united");
            ReElection vote = runToMeeting();
            assertTrue(vote.isHeld(), "seed " + seed);
            assertFalse(vote.getElectedIds().contains(world.club(10).getId()), "BPA out, seed " + seed);
            assertTrue(vote.getElectedIds().contains(world.club(12).getId()), "Cambridge in, seed " + seed);
            assertEquals(4, vote.getElectedIds().size(), "seed " + seed);
            assertNull(world.club(10).getCurrentLeague(), "the loser leaves the League");
            assertTrue(world.league.getLeagueClubs().contains(world.club(12)));
            String letter = find(ReElectionManager.MSG_MEETING).getPlainTextMessage();
            assertTrue(letter.contains("Out: ") && letter.contains("In: "), letter);
        }
    }

    @Test
    void aPinnedClubAboveTheBottomFourStillGoesAndTheBestPlacedRetiringClubIsSpared() {
        build(3, 1971, null);
        world.club(5).setDataId("barrow"); // finished sixth from the top, history says out
        world.club(13).setDataId("hereford-united");
        world.authorityManager.checkCompetitionsSchedule();
        ReElection vote = season.getReElection();
        assertTrue(vote.getRetiringIds().contains(world.club(5).getId()));
        assertFalse(vote.getRetiringIds().contains(world.club(8).getId()), "the best of the four makes room");
        assertEquals(4, vote.getRetiringIds().size());
        world.game.setGameDate(vote.getMeeting().withHour(12));
        world.authorityManager.checkCompetitionsSchedule();
        assertFalse(vote.getElectedIds().contains(world.club(5).getId()));
        assertTrue(vote.getElectedIds().contains(world.club(13).getId()));
    }

    @Test
    void anUnpinnedYearIsTheSeededVoteAndSameSeedSameResult() {
        build(21, 1970, null);
        world.club(10).setDataId("bradford-park-avenue");
        ReElection a = runToMeeting();
        assertNull(a.getPinnedOutId(), "no pin in 1970-71");
        build(21, 1970, null);
        world.club(10).setDataId("bradford-park-avenue");
        ReElection b = runToMeeting();
        assertEquals(a.getVotes(), b.getVotes());
        assertEquals(a.getElectedIds(), b.getElectedIds());
        int retained = 0;
        for (long seed = 1; seed <= 20; seed++) {
            build(seed, 1970, null);
            ReElection v = runToMeeting();
            for (Long id : v.getRetiringIds()) {
                retained += v.getElectedIds().contains(id) ? 1 : 0;
            }
        }
        assertTrue(retained > 20, "re-applicants are usually re-elected: " + retained + " of 80");
    }

    @Test
    void theWordNoneHoldsNoVote() {
        build(4, 1969, null);
        world.authorityManager.getReElectionManager().setNoVote((l, d) -> true);
        world.authorityManager.checkCompetitionsSchedule();
        assertNull(season.getReElection());
        assertEquals(2, world.league.getEditions().size(), "next season at once");
    }

    @Test
    void aVotingMemberGetsTheBallotLetterAndBackingAClubNamesItFirst() {
        build(8, 1969, 2); // the player's club finished third
        world.authorityManager.checkCompetitionsSchedule();
        ReElection vote = season.getReElection();
        assertEquals(1, count(ReElectionManager.MSG_BALLOT), "the member's ballot letter");
        Message letter = find(ReElectionManager.MSG_BALLOT);
        assertTrue(letter.getPlainTextMessage().contains(world.club(11).getName()), "names a re-applying club");
        assertTrue(ReplyMarks.awaiting(world.game, letter, world.game.getGameDate().toLocalDate()));
        Long outsider = vote.getApplicantIds().isEmpty() ? null : vote.getApplicantIds().get(0);
        assertNotNull(outsider, "an outsider applies");
        assertFalse(ReElectionBallot.answer(world.game, letter, world.club(0).getId()), "not a candidate");
        assertTrue(ReElectionBallot.answer(world.game, letter, outsider));
        assertFalse(ReElectionBallot.answer(world.game, letter, null), "final");
        assertFalse(ReplyMarks.awaiting(world.game, letter, world.game.getGameDate().toLocalDate()), "answered");
        world.game.setGameDate(vote.getMeeting().withHour(12));
        world.authorityManager.checkCompetitionsSchedule();
        int row = vote.candidates().indexOf(outsider);
        assertTrue(vote.getVotes().get(row) >= 1, "our paper counted for the club we backed");
    }

    @Test
    void aClubUpForReElectionGetsNoBallotAndNoBallotBeforeThePostwarLeague() {
        build(8, 1969, 11);
        world.authorityManager.checkCompetitionsSchedule();
        assertEquals(0, count(ReElectionManager.MSG_BALLOT), "a retiring club does not vote");
        assertEquals(1, count(ReElectionManager.MSG_NOTICE), "it sees its own fate by letter");
        build(8, 1888, 2);
        world.authorityManager.checkCompetitionsSchedule();
        assertEquals(0, count(ReElectionManager.MSG_BALLOT), "none in 1888");
    }
}
