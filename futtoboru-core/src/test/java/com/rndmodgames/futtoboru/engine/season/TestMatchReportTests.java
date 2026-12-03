package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.data.TestMatchSeries;
import com.rndmodgames.futtoboru.data.TestMatchTie;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.messages.WeeklyPaper;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager.Divisions;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.tables.competitions.LeagueZones;

/**
 * LG-1892g: the 1892 on paper and in the tables, with a stubbed era (testMatchPairs 3): the zone marks of both
 * divisions, the test-match report read from the save, the weekly paper's meeting (two ballots) and test-match
 * sections, and that the divisions' tables are never mixed. Same hand-built world as TestMatchesTests: a First
 * Division of 16 (clubs 0-15, best first) and a Second of 12 (clubs 16-27).
 */
class TestMatchReportTests extends BaseTest {

    private static final int FIRST = 16;
    private static final int SECOND = 12;

    private EngineTestWorld world;
    private League second;
    private CompetitionEdition fl92;

    private void build(int pairs) {
        world = new EngineTestWorld(new Futtoboru(7L), FIRST + SECOND);
        world.league.setName("Football League");
        world.league.setDataId(Leagues.FOOTBALL_LEAGUE);
        world.league.getLeagueClubs().removeAll(world.clubs.subList(FIRST, FIRST + SECOND));
        for (int i = 0; i < world.clubs.size(); i++) {
            Club c = world.club(i);
            c.setCommittee(AnnualMeetingTests.committee(60, 4));
            c.getStadium().setDataId("ground-" + i);
            c.getStadium().setName("Ground " + i);
        }
        second = new League();
        second.setId(world.game.getIdAllocator().nextId());
        second.setName("Football League Second Division");
        second.setDataId(SecondDivision.DATA_ID);
        second.setLevel(2);
        second.setRules(CompetitionRules.createHistoricalRules());
        second.setLeagueClubs(new ArrayList<>());
        world.game.getMainAuthority().getLeagues().add(second);
        for (int i = FIRST; i < FIRST + SECOND; i++) {
            Leagues.join(world.game, second, world.club(i));
        }
        ReElectionManager rm = world.authorityManager.getReElectionManager();
        rm.setRules(l -> SecondDivision.DATA_ID.equals(l.getDataId()) ? ReElectionRule.of(null, l.getDataId())
                : new ReElectionRule(4, 1888, 1900, 7));
        rm.setSizes((l, d) -> null);
        rm.setDivisions((l, d) -> Divisions.NONE);
        rm.setCupHolder(year -> null);
        world.authorityManager.getTestMatches().setPairs((l, d) -> pairs);
        fl92 = season(world.league, 0, FIRST);
        season(second, FIRST, SECOND);
        world.game.setGameDate(LocalDateTime.of(1893, 4, 15, 12, 0));
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(world.club(15).getId()); // the First Division's last club
        world.game.setOwner(owner);
        world.game.setAllMessages(new ArrayList<>());
    }

    private CompetitionEdition season(League league, int from, int size) {
        CompetitionEdition e = new CompetitionEdition();
        e.setId(world.game.getIdAllocator().nextId());
        e.setName(league.getName() + " 1892-93");
        e.setStartDate(LocalDateTime.of(1892, 9, 3, 0, 0));
        e.setEndDate(LocalDateTime.of(1893, 4, 15, 0, 0));
        int games = (size - 1) * 2;
        for (int i = 0; i < size; i++) {
            Club c = world.club(from + i);
            e.getParticipantClubsIds().add(c.getId());
            int points = Math.max(0, 2 * games - 4 - 3 * i);
            c.setMatchesPlayed(games);
            c.setMatchesWon(points / 2);
            c.setMatchesDrawn(points % 2);
            c.setMatchesLost(games - points / 2 - points % 2);
            c.setGoalsScored(50 - i);
            c.setGoalsConceded(20 + i);
            c.setPoints(points);
        }
        league.getEditions().add(e);
        return e;
    }

    private void playTheTies(Function<Match, int[]> result) {
        world.authorityManager.checkCompetitionsSchedule();
        LocalDate today = world.game.getGameDate().toLocalDate();
        while (today.isBefore(LocalDate.of(1893, 4, 23))) {
            for (Club c : world.clubs) {
                for (Match m : new ArrayList<>(c.getScheduledMatches())) {
                    if (m.isTestMatch() && !Boolean.TRUE.equals(m.getIsPlayed())
                            && m.getMatchDateTime().toLocalDate().equals(today)) {
                        int[] score = result.apply(m);
                        EngineTestWorld.score(m, score[0], score[1]);
                        for (Long id : new Long[] { m.getHomeClubId(), m.getAwayClubId() }) {
                            Club club = world.game.getClubById(id);
                            club.getScheduledMatches().remove(m);
                            if (!club.getPlayedMatches().contains(m)) {
                                club.getPlayedMatches().add(m);
                            }
                        }
                    }
                }
            }
            world.game.setGameDate(world.game.getGameDate().plusDays(1));
            world.authorityManager.checkCompetitionsSchedule();
            today = world.game.getGameDate().toLocalDate();
        }
    }

    private static Function<String, String> english() {
        Properties p = new Properties();
        try (InputStream in = TestMatchReportTests.class.getResourceAsStream("/mods/language/BaseBundle_en_uk.properties")) {
            assertNotNull(in);
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        return key -> p.getProperty(key, key);
    }

    // ------------------------------------------------------------------------------------------------ the zones

    @Test
    void theTestMatchZoneMarksTheFirstsBottomAndTheSecondsTop() {
        build(3);
        Map<Integer, LeagueZones.Kind> first = LeagueZones.marks(world.game, world.league, FIRST, (l, d) -> 3, (l, d) -> 4);
        assertEquals(Map.of(14, LeagueZones.Kind.TEST_MATCH, 15, LeagueZones.Kind.TEST_MATCH,
                16, LeagueZones.Kind.TEST_MATCH), first, "the tests replace the First's re-election");
        Map<Integer, LeagueZones.Kind> other = LeagueZones.marks(world.game, second, SECOND, (l, d) -> 3, (l, d) -> 4);
        assertEquals(LeagueZones.Kind.TEST_MATCH, other.get(1));
        assertEquals(LeagueZones.Kind.TEST_MATCH, other.get(3));
        assertNull(other.get(4));
        assertNull(other.get(8));
        for (int place = 9; place <= 12; place++) {
            assertEquals(LeagueZones.Kind.RE_ELECTION, other.get(place), "the bottom four seek re-election");
        }
        assertEquals(7, other.size());
    }

    @Test
    void withoutTestMatchesTheFirstsBottomSeekReElection() {
        build(0);
        Map<Integer, LeagueZones.Kind> first = LeagueZones.marks(world.game, world.league, FIRST, (l, d) -> 0, (l, d) -> 4);
        assertEquals(4, first.size());
        assertEquals(LeagueZones.Kind.RE_ELECTION, first.get(13));
        assertEquals(LeagueZones.Kind.RE_ELECTION, first.get(16));
        assertTrue(LeagueZones.marks(world.game, world.league, FIRST, (l, d) -> 0, (l, d) -> 0).isEmpty(),
                "no zone when the era and the rule say none");
    }

    // ------------------------------------------------------------------------------------------------ the series

    @Test
    void theSeriesIsReadFromTheSaveWithItsGroundDatesAndResults() {
        build(3);
        world.authorityManager.checkCompetitionsSchedule();
        TestMatchReport.Series arranged = TestMatchReport.latest(world.game);
        assertNotNull(arranged);
        assertEquals("1892-93", arranged.season());
        assertEquals(3, arranged.ties().size());
        TestMatchReport.Tie tie = arranged.ties().get(0);
        assertEquals(world.club(15).getName(), tie.first());
        assertEquals(world.club(16).getName(), tie.second());
        assertEquals(1, tie.games().size());
        assertFalse(tie.games().get(0).played());
        assertNull(tie.meaning(), "undecided");
        assertFalse(arranged.applied());

        playTheTies(m -> {
            TestMatchSeries s = fl92.getTestMatches();
            TestMatchTie t = s.tieOf(m.getHomeClubId());
            return t.getFirstClubId().equals(m.getHomeClubId()) ? new int[] { 2, 1 } : new int[] { 1, 2 };
        });
        TestMatchReport.Series done = TestMatchReport.latest(world.game);
        assertTrue(done.applied());
        TestMatchReport.Tie decided = done.ties().get(0);
        assertTrue(decided.games().get(0).played());
        assertTrue(decided.games().get(0).score().contains("2-1") || decided.games().get(0).score().contains("1-2"),
                decided.games().get(0).score());
        assertNotNull(decided.meaning());
    }

    // ------------------------------------------------------------------------------------------------ the paper

    @Test
    void thePaperReportsTheTiesArrangedTheirResultsAndWhoGoesUpOrDown() {
        build(3);
        world.authorityManager.checkCompetitionsSchedule();
        Function<String, String> en = english();
        Message arranged = WeeklyPaper.build(world.game, LocalDate.of(1893, 4, 17), en);
        assertNotNull(arranged, "a paper even in a week without a League match: the ties are the news");
        String body = arranged.getPlainTextMessage();
        assertTrue(body.contains(WeeklyPaper.HEADING + "Test matches"), body);
        assertTrue(body.contains(world.club(15).getName() + " (16 of the Football League) v "
                + world.club(16).getName() + " (1 of the Football League Second Division)"), body);
        assertFalse(body.contains("paper_"), body);
        assertEquals(1, body.split(WeeklyPaper.HEADING + "The Football League Table", -1).length - 1,
                "the First's own table once");

        playTheTies(m -> {
            TestMatchTie t = fl92.getTestMatches().tieOf(m.getHomeClubId());
            // the Second's champion beats the First's last; the other two ties go to the First
            boolean up = t.getSecondPlace() == 1;
            boolean homeIsSecond = t.getSecondClubId().equals(m.getHomeClubId());
            return up == homeIsSecond ? new int[] { 3, 1 } : new int[] { 1, 3 };
        });
        Message result = WeeklyPaper.build(world.game, LocalDate.of(1893, 4, 24), en);
        assertNotNull(result);
        String after = result.getPlainTextMessage();
        String tests = after.substring(after.indexOf(WeeklyPaper.HEADING + "Test matches"));
        assertTrue(tests.contains(world.club(16).getName() + " 3-1 " + world.club(15).getName())
                || tests.contains(world.club(15).getName() + " 1-3 " + world.club(16).getName()), tests);
        assertTrue(tests.contains(world.club(16).getName() + " goes up to the Football League"), tests);
        assertTrue(tests.contains(world.club(15).getName() + " goes down to the Football League Second Division"), tests);
        assertFalse(tests.contains("paper_"), tests);
    }

    @Test
    void thePaperReportsTheMeetingWithBothBallotsOnceInSeptember() {
        build(0);
        // the May 1893 meeting that elected two clubs at ballot one and filled the Second Division at ballot two
        CompetitionEdition e = new CompetitionEdition();
        e.setId(world.game.getIdAllocator().nextId());
        e.setName("Football League 1892-93 meeting");
        e.setStartDate(LocalDateTime.of(1892, 9, 3, 0, 0));
        e.setEndDate(LocalDateTime.of(1893, 4, 15, 0, 0));
        ReElection v = new ReElection();
        v.setPlaces(2);
        v.setMeeting(LocalDateTime.of(1893, 5, 18, 14, 0));
        v.getRetiringIds().add(world.club(14).getId());
        v.getRetiringIds().add(world.club(15).getId());
        v.getApplicantIds().add(world.club(16).getId());
        v.setVotes(new ArrayList<>(List.of(5, 3, 9)));
        v.setElectedIds(new ArrayList<>(List.of(world.club(16).getId(), world.club(14).getId())));
        v.setSecondPlaces(12);
        v.setSecondCandidateIds(new ArrayList<>(List.of(world.club(15).getId(), world.club(17).getId())));
        v.setSecondVotes(new ArrayList<>(List.of(4, 8)));
        v.setSecondElectedIds(new ArrayList<>(List.of(world.club(17).getId())));
        v.setHeld(true);
        e.setReElection(v);
        world.league.getEditions().add(e);

        List<MeetingReport.Meeting> held = MeetingReport.held(world.game);
        assertEquals(1, held.size());
        MeetingReport.Meeting m = held.get(0);
        assertEquals("Football League", m.league().getName());
        assertEquals(List.of(world.club(16).getName() + " (9)", world.club(14).getName() + " (5)"), m.one().elected());
        assertEquals(List.of(world.club(15).getName() + " (3)"), m.one().left());
        assertEquals(List.of(world.club(17).getName() + " (8)"), m.two().elected());
        assertEquals(12, m.two().places());

        Function<String, String> en = english();
        // the close season prints no paper; the first of September carries the May meeting
        Message september = WeeklyPaper.build(world.game, LocalDate.of(1893, 9, 4), en);
        assertNotNull(september, "the meeting is news even when no match was played in the week");
        String body = september.getPlainTextMessage();
        assertTrue(body.contains(WeeklyPaper.HEADING + "The annual meeting"), body);
        assertTrue(body.contains("elected " + world.club(16).getName() + " (9), " + world.club(14).getName() + " (5)"), body);
        assertTrue(body.contains("second ballot") || body.contains("Second Division"), body);
        assertTrue(body.contains(world.club(17).getName() + " (8)"), body);
        assertFalse(body.contains("paper_"), body);

        // a number that already holds the line is not printed twice
        september.setMessageType(WeeklyPaper.MSG_TYPE);
        world.game.getAllMessages().add(september);
        assertNull(WeeklyPaper.build(world.game, LocalDate.of(1893, 9, 11), en), "nothing new the week after");
    }
}
