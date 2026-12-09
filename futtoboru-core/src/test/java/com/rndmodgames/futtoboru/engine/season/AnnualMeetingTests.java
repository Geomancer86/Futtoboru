package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord.Line;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.finances.PrizeIncome;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** AGM-01a: the annual meeting's facts: accounts, the three questions, the vote, the secretary's re-engagement. */
public class AnnualMeetingTests extends BaseTest {

    private static final LocalDateTime FROM = LocalDateTime.of(1888, 4, 1, 0, 0);
    static final LocalDateTime NOW = LocalDateTime.of(1889, 4, 28, 12, 0);

    private static BigDecimal pounds(int n) {
        return new BigDecimal(n);
    }

    private static ClubExpenses week(int day, int players, int staff, int rent, int subs) {
        ClubExpenses e = new ClubExpenses();
        e.setPeriodStart(FROM.plusDays(day));
        e.setPlayerWages(pounds(players));
        e.setStaffWages(pounds(staff));
        e.setStadiumRent(pounds(rent));
        e.setSubscriptions(pounds(subs));
        return e;
    }

    /** A club whose year had these money lines: gates 500, prizes 120, subs 60 / players 300, staff 40, rent 80. */
    private static Club busyClub(String name) {
        Club club = new Club(name);
        club.setId(7L);
        club.addMatchIncome(new MatchIncome(1L, 7L, pounds(300), 4000, FROM.plusDays(60), Match.LEAGUE_MATCH));
        club.addMatchIncome(new MatchIncome(2L, 7L, pounds(200), 3000, FROM.plusDays(90), Match.FRIENDLY_MATCH));
        club.addMatchIncome(new MatchIncome(3L, 7L, pounds(999), 3000, FROM.minusDays(30), Match.FRIENDLY_MATCH)); // last year
        PrizeIncome.book(club, pounds(120));
        club.addExpense(week(10, 150, 20, 40, 30));
        club.addExpense(week(17, 150, 20, 40, 30));
        club.addExpense(week(-20, 5000, 5000, 5000, 5000)); // before the season
        return club;
    }

    static ClubCommittee committee(int confidence, int men) {
        ClubCommittee c = new ClubCommittee();
        for (int i = 0; i < men; i++) {
            CommitteeMember m = new CommitteeMember();
            m.setName("Man" + i);
            m.setLastname("Smith");
            m.setRole(i == 0 ? CommitteeMember.PRESIDENT : CommitteeMember.MEMBER);
            c.getMembers().add(m);
        }
        c.setConfidence(confidence);
        return c;
    }

    @Test
    void accountsAreTheSeasonsBooksAndNothingFromBefore() {
        List<Line> lines = AnnualMeeting.accounts(busyClub("Busy"), FROM, NOW);
        assertEquals(9, lines.size());
        assertEquals(0, pounds(500).compareTo(line(lines, AnnualMeeting.GATES)), "gates: the two matches of the year");
        assertEquals(0, pounds(120).compareTo(line(lines, AnnualMeeting.PRIZES)));
        assertEquals(0, pounds(60).compareTo(line(lines, AnnualMeeting.SUBSCRIPTIONS)));
        assertEquals(0, pounds(300).compareTo(line(lines, AnnualMeeting.PLAYER_WAGES)));
        assertEquals(0, pounds(40).compareTo(line(lines, AnnualMeeting.STAFF_WAGES)));
        assertEquals(0, pounds(80).compareTo(line(lines, AnnualMeeting.GROUND)));
        assertTrue(lines.get(0).isIncome());
        assertFalse(lines.get(8).isIncome());
    }

    private static BigDecimal line(List<Line> lines, String key) {
        return lines.stream().filter(l -> l.getKey().equals(key)).findFirst().orElseThrow().getAmount();
    }

    @Test
    void theThreeQuestionsPointAtTheThreeLargestLines() {
        List<Line> lines = AnnualMeeting.accounts(busyClub("Busy"), FROM, NOW);
        List<AnnualMeetingRecord.Question> qs = AnnualMeeting.questions(lines, committee(60, 5).getMembers(), 1888);
        assertEquals(3, qs.size());
        assertEquals(AnnualMeeting.GATES, qs.get(0).getLineKey()); // 500
        assertEquals(AnnualMeeting.PLAYER_WAGES, qs.get(1).getLineKey()); // 300
        assertEquals(AnnualMeeting.PRIZES, qs.get(2).getLineKey()); // 120
        assertEquals(0, pounds(500).compareTo(qs.get(0).getAmount()));
        for (AnnualMeetingRecord.Question q : qs) {
            assertTrue(q.getMember().startsWith("Man"), "a committee member asks");
        }
        assertFalse(qs.get(0).getMember().equals(qs.get(1).getMember()), "not one man for all three");
    }

    @Test
    void aCommitteeWithNoMembersStillAsksQuestions() {
        List<AnnualMeetingRecord.Question> qs = AnnualMeeting.questions(
                AnnualMeeting.accounts(busyClub("Busy"), FROM, NOW), new ArrayList<>(), 1888);
        assertEquals(3, qs.size());
        assertEquals("", qs.get(0).getMember());
    }

    @Test
    void theSecretaryStaysOnConfidenceAndTheVoteDecide() {
        assertTrue(AnnualMeeting.reengages(5L, 60, false));
        assertFalse(AnnualMeeting.reengages(5L, 20, false), "no confidence");
        assertFalse(AnnualMeeting.reengages(null, 90, false), "a dismissed man gets none");
        assertTrue(AnnualMeeting.reengages(5L, 40, false));
        assertFalse(AnnualMeeting.reengages(5L, 40, true), "a member voted out of the League asks for more");
        assertTrue(AnnualMeeting.reengages(5L, 55, true));
    }

    @Test
    void aSecretaryHiredMidSeasonIsReengagedWhateverTheConfidence() {
        // DISMISS-1891: his own weeks already moved the confidence; the meeting does not turn him away on them
        ClubCommittee c = committee(20, 5);
        c.setSecretaryId(5L);
        c.setSecretarySince(NOW.minusDays(100));
        assertTrue(AnnualMeeting.build(busyClub("Busy"), c, null, null, null, 1888, FROM, NOW).isReengaged());
        c.setSecretarySince(NOW.minusDays(CommitteeManager.NEW_MAN_DAYS + 30));
        assertFalse(AnnualMeeting.build(busyClub("Busy"), c, null, null, null, 1888, FROM, NOW).isReengaged());
    }

    @Test
    void onlyAMemberThatLostItsPlaceAsksForMoreNotAFailedApplicantNorTheDebt() {
        // FIX-AGM: every May most applicants fail the vote; their committees used to ask 45 of their secretaries
        // and the debt raised the bar again (5/10 for levels 2/3) on top of the weekly debt and the review
        ReElection vote = new ReElection();
        vote.getRetiringIds().add(1L);
        vote.getRetiringIds().add(2L);
        vote.getApplicantIds().add(3L);
        vote.getElectedIds().add(1L);
        assertFalse(AnnualMeeting.lostPlace(vote, 1L), "re-elected");
        assertTrue(AnnualMeeting.lostPlace(vote, 2L), "a member voted out");
        assertFalse(AnnualMeeting.lostPlace(vote, 3L), "an applicant not elected lost nothing");
        assertFalse(AnnualMeeting.lostPlace(vote, 9L));
        assertTrue(AnnualMeeting.reengages(5L, AnnualMeeting.REENGAGE_AT, AnnualMeeting.lostPlace(vote, 3L)));
    }

    @Test
    void theVoteOutcomeOfAClub() {
        ReElection vote = new ReElection();
        vote.getRetiringIds().add(1L);
        vote.getRetiringIds().add(2L);
        vote.getApplicantIds().add(3L);
        vote.getApplicantIds().add(4L);
        vote.getElectedIds().add(1L);
        vote.getElectedIds().add(3L);
        assertEquals(AnnualMeetingRecord.VOTE_REELECTED, AnnualMeeting.voteOutcome(vote, 1L));
        assertEquals(AnnualMeetingRecord.VOTE_OUT, AnnualMeeting.voteOutcome(vote, 2L));
        assertEquals(AnnualMeetingRecord.VOTE_ELECTED, AnnualMeeting.voteOutcome(vote, 3L));
        assertEquals(AnnualMeetingRecord.VOTE_OUT, AnnualMeeting.voteOutcome(vote, 4L));
        assertEquals(AnnualMeetingRecord.VOTE_NONE, AnnualMeeting.voteOutcome(vote, 9L));
        assertEquals(AnnualMeetingRecord.VOTE_NONE, AnnualMeeting.voteOutcome(null, 1L));
    }

    /** A 12-club League at the end of its season; every club has a committee and a secretary. */
    static EngineTestWorld meetingWorld(int ownClub) {
        EngineTestWorld world = new EngineTestWorld(new Futtoboru(1888L), 12);
        world.game.setGameStartDate(LocalDateTime.of(1888, 4, 1, 0, 0));
        world.game.setGameDate(NOW);
        CompetitionEdition season = new CompetitionEdition();
        season.setId(world.game.getIdAllocator().nextId());
        season.setName("Test League 1888-89");
        season.setStartDate(LocalDateTime.of(1888, 9, 8, 0, 0));
        ReElection vote = new ReElection();
        vote.setPlaces(2);
        vote.setHeld(true);
        for (int i = 0; i < 12; i++) {
            Club c = world.club(i);
            season.getFinalStandings().add(LeagueStandingRow.of(i + 1, c));
            ClubCommittee committee = committee(60, 4);
            Person secretary = new Person();
            secretary.setId(world.game.getIdAllocator().nextId());
            secretary.setCurrentClubId(c.getId());
            world.game.getAllPersons().add(secretary);
            committee.setSecretaryId(secretary.getId());
            c.setCommittee(committee);
        }
        vote.getRetiringIds().add(world.club(10).getId());
        vote.getRetiringIds().add(world.club(11).getId());
        vote.getElectedIds().add(world.club(10).getId());
        season.setReElection(vote);
        world.league.getEditions().add(season);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(world.club(ownClub).getId());
        world.game.setOwner(owner);
        return world;
    }

    @Test
    void everyClubHoldsOneMeetingAndAnAiSecretaryWithoutConfidenceIsDismissed() {
        EngineTestWorld world = meetingWorld(0);
        Club mine = world.club(0);
        Club sacked = world.club(3);
        Club kept = world.club(4);
        mine.getCommittee().setConfidence(10); // the player's: offered nothing, but never dismissed here
        sacked.getCommittee().setConfidence(10);
        Long sackedSecretary = sacked.getCommittee().getSecretaryId();
        Long keptSecretary = kept.getCommittee().getSecretaryId();
        PrizeIncome.book(kept, pounds(75));
        CompetitionEdition season = world.league.getEditions().get(0);

        List<AnnualMeetingRecord> made = AnnualMeeting.hold(world.app, world.league, season, NOW);
        assertEquals(12, made.size(), "every club of the League (D31)");
        AnnualMeetingRecord mineRecord = AnnualMeeting.find(world.game, mine.getId(), 1888);
        assertNotNull(mineRecord);
        assertFalse(mineRecord.isReengaged(), "no confidence: the committee offers no terms");
        assertFalse(mineRecord.isDecided(), "the player answers in AGM-01b");
        assertEquals(mine.getCommittee().getSecretaryId(), mineRecord.getSecretaryId());
        assertNotNull(mine.getCommittee().getSecretaryId(), "the player's secretary is not dismissed here");

        AnnualMeetingRecord sackedRecord = AnnualMeeting.find(world.game, sacked.getId(), 1888);
        assertFalse(sackedRecord.isReengaged());
        assertTrue(sackedRecord.isDecided());
        assertNull(sacked.getCommittee().getSecretaryId(), "the AI secretary was dismissed");
        assertTrue(sacked.getCommittee().getDismissedIds().contains(sackedSecretary));

        AnnualMeetingRecord keptRecord = AnnualMeeting.find(world.game, kept.getId(), 1888);
        assertTrue(keptRecord.isReengaged());
        assertEquals(keptSecretary, kept.getCommittee().getSecretaryId(), "re-engaged: still the club's man");
        assertEquals(0, pounds(75).compareTo(line(keptRecord.getAccounts(), AnnualMeeting.PRIZES)));
        assertEquals(3, keptRecord.getQuestions().size());
        assertEquals(Integer.valueOf(5), keptRecord.getPlace());
        assertEquals(Integer.valueOf(12), keptRecord.getLeagueSize());

        assertEquals(AnnualMeetingRecord.VOTE_REELECTED,
                AnnualMeeting.find(world.game, world.club(10).getId(), 1888).getVote());
        assertEquals(AnnualMeetingRecord.VOTE_OUT, AnnualMeeting.find(world.game, world.club(11).getId(), 1888).getVote());

        // a second call (a repeated meeting day) makes nothing new
        assertEquals(0, AnnualMeeting.hold(world.app, world.league, season, NOW).size());
        assertEquals(12, world.game.getAnnualMeetings().size());
    }

    @Test
    void aDismissedSecretaryGetsNoReengagement() {
        EngineTestWorld world = meetingWorld(0);
        Club club = world.club(5);
        club.getCommittee().setSecretaryId(null); // dismissed earlier, nobody judged
        club.getCommittee().setConfidence(90);
        AnnualMeeting.hold(world.app, world.league, world.league.getEditions().get(0), NOW);
        AnnualMeetingRecord r = AnnualMeeting.find(world.game, club.getId(), 1888);
        assertFalse(r.isReengaged());
        assertNull(r.getSecretaryId());
    }

    @Test
    void theRecordsAreSavedAndAnOldSaveWithoutThemLoads() {
        EngineTestWorld world = meetingWorld(0);
        AnnualMeeting.hold(world.app, world.league, world.league.getEditions().get(0), NOW);
        AnnualMeetingRecord r = AnnualMeeting.find(world.game, world.club(4).getId(), 1888);
        String text = SaveCodec.encode(world.game, "AGM", NOW);
        assertTrue(text.contains("annualMeetings"));
        LoadResult back = SaveCodec.decode(text);
        assertNotNull(back.getGame(), String.valueOf(back.getProblems()));
        AnnualMeetingRecord again = AnnualMeeting.find(back.getGame(), r.getClubId(), 1888);
        assertNotNull(again);
        assertEquals(r.getQuestions().size(), again.getQuestions().size());
        assertEquals(r.getQuestions().get(0).getLineKey(), again.getQuestions().get(0).getLineKey());
        assertEquals(0, r.getAccounts().get(0).getAmount().compareTo(again.getAccounts().get(0).getAmount()));
        assertEquals(r.getVote(), again.getVote());
        assertEquals(r.getPlace(), again.getPlace());
        assertTrue(again.isReengaged() == r.isReengaged() && again.isDecided() == r.isDecided());

        String old = text.replace("annualMeetings", "annualMeetingsFromTheFuture");
        LoadResult oldLoad = SaveCodec.decode(old);
        assertNotNull(oldLoad.getGame());
        assertEquals(0, oldLoad.getGame().getAnnualMeetings().size());
    }
}
