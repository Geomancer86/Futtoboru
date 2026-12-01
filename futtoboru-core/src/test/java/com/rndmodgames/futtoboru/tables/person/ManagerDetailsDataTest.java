package com.rndmodgames.futtoboru.tables.person;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Person;

class ManagerDetailsDataTest {

    private static Club club(long id, int points, int gf, int ga) {
        Club c = new Club("Club " + id);
        c.setId(id);
        c.setPoints(points);
        c.setGoalsScored(gf);
        c.setGoalsConceded(ga);
        c.setMatchesPlayed(10);
        c.setMatchesWon(points / 2);
        return c;
    }

    @Test
    void personWithoutClubOrFieldsDoesNotCrash() {
        ManagerDetailsData d = ManagerDetailsData.of(new Person(), null, null);
        assertFalse(d.hasClub());
        assertEquals(-1, d.age);
        assertEquals(0, d.leaguePosition);
        assertEquals(-1, d.confidence);
        assertTrue(d.seasons.isEmpty());
        assertEquals(50, d.reputation);
        ManagerDetailsData none = ManagerDetailsData.of(null, null, null);
        assertEquals(0, none.played);
    }

    @Test
    void leaguePositionOrdersByPointsThenGoalDifference() {
        Club a = club(1, 10, 10, 5);
        Club b = club(2, 12, 8, 8);
        Club c = club(3, 10, 12, 5);
        League league = new League();
        league.setLeagueClubs(new ArrayList<>(List.of(a, b, c)));
        a.setCurrentLeague(league);
        ManagerDetailsData d = ManagerDetailsData.of(new Person(), a, LocalDateTime.of(1888, 10, 1, 0, 0));
        assertEquals(3, d.leaguePosition);
        assertEquals(3, d.leagueSize);
        assertEquals(10, d.points);
        assertEquals(5, d.won);
    }

    @Test
    void committeeAndPastSeasonsAreRead() {
        Club a = club(1, 0, 0, 0);
        ClubCommittee committee = new ClubCommittee();
        committee.setConfidence(70);
        committee.setTargetPosition(4);
        committee.setWageBandPence(600);
        a.setCommittee(committee);
        League league = new League();
        league.setLeagueClubs(new ArrayList<>(List.of(a)));
        a.setCurrentLeague(league);
        CompetitionEdition won = new CompetitionEdition();
        won.setName("1888-89");
        won.setChampionsId(1L);
        a.setPoints(40);
        won.setFinalStandings(List.of(LeagueStandingRow.of(1, a)));
        CompetitionEdition other = new CompetitionEdition();
        other.setName("1889-90");
        other.setChampionsId(9L);
        other.setFinalStandings(List.of(LeagueStandingRow.of(5, a)));
        league.setEditions(new ArrayList<>(List.of(won, other, new CompetitionEdition())));
        ManagerDetailsData d = ManagerDetailsData.of(new Person(), a, null);
        assertEquals(70, d.confidence);
        assertEquals(4, d.targetPosition);
        assertEquals(600, d.wageBandPence);
        assertEquals(2, d.seasons.size());
        assertEquals(1, d.titles);
        assertTrue(d.seasons.get(0).champion());
        assertEquals(5, d.seasons.get(1).position());
    }
}
