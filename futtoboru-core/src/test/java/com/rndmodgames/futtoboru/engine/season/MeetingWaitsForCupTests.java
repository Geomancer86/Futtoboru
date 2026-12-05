package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;

/**
 * FIX-SOAK3: from 1889-90 the League closes on 22 Mar and the FA Cup final is a week later, so a drawn final's
 * replay fell after the annual meeting (seed 100804, 1891: final 28 Mar, replay 1 Apr, meeting and next season
 * before it). The meeting now waits for the season's Cup winner (at most MAX_WAIT_DAYS).
 */
class MeetingWaitsForCupTests extends BaseTest {

    private EngineTestWorld world;
    private CompetitionEdition season;
    private CompetitionEdition cup;

    private void build() {
        world = new EngineTestWorld(new com.rndmodgames.futtoboru.game.Futtoboru(1891), 16);
        world.league.getLeagueClubs().removeAll(world.clubs.subList(12, 16));
        world.authorityManager.getReElectionManager().setRules(l -> new ReElectionRule(4, 1888, 1895, 7));
        season = new CompetitionEdition();
        season.setId(world.game.getIdAllocator().nextId());
        season.setName("Test League 1890-91");
        season.setStartDate(LocalDateTime.of(1890, 9, 6, 0, 0));
        season.setEndDate(LocalDateTime.of(1891, 3, 21, 0, 0));
        for (int i = 0; i < 12; i++) {
            season.getParticipantClubsIds().add(world.club(i).getId());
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
        world.league.getEditions().add(season);
        Competition faCup = new Competition();
        faCup.setId(world.game.getIdAllocator().nextId());
        faCup.setName("FA Cup");
        faCup.setDataId("fa-cup");
        faCup.setCompetitionType(Competition.COMPETITION_CUP);
        cup = new CompetitionEdition();
        cup.setId(world.game.getIdAllocator().nextId());
        cup.setName("FA Cup 1890-91");
        cup.setStartDate(LocalDateTime.of(1890, 10, 11, 4, 0));
        cup.setEndDate(LocalDateTime.of(1891, 4, 28, 23, 59));
        faCup.getEditions().add(cup);
        world.game.getAllCups().add(faCup);
        world.game.setGameDate(LocalDateTime.of(1891, 3, 22, 12, 0));
    }

    @Test
    void theMeetingWaitsForADrawnFinalsReplayThenMeetsTheDayAfter() {
        build();
        world.authorityManager.checkCompetitionsSchedule();
        ReElection vote = season.getReElection();
        assertNotNull(vote, "opened at the end of the season");
        LocalDateTime meeting = vote.getMeeting();
        assertEquals(LocalDateTime.of(1891, 3, 29, 0, 0), meeting);

        world.game.setGameDate(meeting.withHour(12)); // the final was drawn on the 28th: no winner yet
        world.authorityManager.checkCompetitionsSchedule();
        assertFalse(vote.isHeld(), "not while the Cup is undecided");
        assertEquals(1, world.league.getEditions().size(), "no next season before the Cup is decided");

        cup.setChampionsId(world.club(0).getId()); // the replay on 1 Apr
        cup.setRunnersUpId(world.club(1).getId());
        world.game.setGameDate(LocalDateTime.of(1891, 4, 2, 12, 0));
        world.authorityManager.checkCompetitionsSchedule();
        assertTrue(vote.isHeld(), "held once the Cup has its winner");
        assertEquals(LocalDateTime.of(1891, 4, 2, 0, 0), vote.getMeeting(), "held on the day it met");
    }

    @Test
    void anUndecidedCupNeverHoldsTheMeetingPastTheCap() {
        build();
        world.authorityManager.checkCompetitionsSchedule();
        ReElection vote = season.getReElection();
        world.game.setGameDate(vote.getMeeting().plusDays(ReElectionManager.MAX_WAIT_DAYS + 1).withHour(12));
        world.authorityManager.checkCompetitionsSchedule();
        assertTrue(vote.isHeld(), "no dead end (INV-01)");
    }

    @Test
    void aDecidedCupDoesNotDelayTheMeeting() {
        build();
        cup.setChampionsId(world.club(0).getId());
        world.authorityManager.checkCompetitionsSchedule();
        ReElection vote = season.getReElection();
        world.game.setGameDate(vote.getMeeting().withHour(12));
        world.authorityManager.checkCompetitionsSchedule();
        assertTrue(vote.isHeld());
        assertEquals(LocalDateTime.of(1891, 3, 29, 0, 0), vote.getMeeting());
    }
}
