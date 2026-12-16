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

import org.junit.jupiter.api.Tag;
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
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * ALL-01d: applying to the League. The player's club outside it gets "Apply to the League?" (Apply / Not this year;
 * no reply = the committee's default, said in the letter) instead of the AI dice; an Alliance club's case rests on its
 * Alliance table plus a bonus; a club voted out of the League is offered the Alliance (Seek a place / Not this year).
 * Hand-built world: a 12-club League (clubs 0-11), an Alliance of 12 (clubs 12-23), outsiders after it.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class LeagueApplicationTests extends BaseTest {

    private static final LocalDateTime LAST_DAY = LocalDateTime.of(1890, 4, 21, 12, 0);

    private EngineTestWorld world;
    private League alliance;
    private CompetitionEdition flSeason;
    private CompetitionEdition allianceSeason;

    private void build(long seed, int outsiders) {
        int n = 24 + outsiders;
        world = new EngineTestWorld(new Futtoboru(seed), n);
        world.league.setDataId("football-league");
        world.league.setName("Football League");
        world.league.getLeagueClubs().removeAll(world.clubs.subList(12, n));
        rm().setRules(l -> FoundingRule.ALLIANCE.equals(l.getDataId())
                ? ReElectionRule.of(null, FoundingRule.ALLIANCE) : new ReElectionRule(4, 1888, 1891, 7));
        rm().setSizes((l, d) -> null);
        flSeason = season(world.league, "Football League 1889-90", 0, 12);
        alliance = new League();
        alliance.setId(world.game.getIdAllocator().nextId());
        alliance.setName("Football Alliance");
        alliance.setDataId(FoundingRule.ALLIANCE);
        alliance.setLevel(2);
        alliance.setRules(CompetitionRules.createHistoricalRules());
        alliance.setLeagueClubs(new ArrayList<>());
        world.game.getMainAuthority().getLeagues().add(alliance);
        for (int i = 12; i < 24; i++) {
            Leagues.join(world.game, alliance, world.club(i));
        }
        allianceSeason = season(alliance, "Football Alliance 1889-90", 12, 12);
        for (int i = 24; i < n; i++) { // keen outsiders
            world.club(i).getStadium().setCapacity(20000);
            world.club(i).setClubBalance(new BigDecimal("1500"));
        }
        world.game.setGameDate(LAST_DAY);
    }

    private CompetitionEdition season(League league, String name, int from, int size) {
        CompetitionEdition e = new CompetitionEdition();
        e.setId(world.game.getIdAllocator().nextId());
        e.setName(name);
        e.setStartDate(LocalDateTime.of(1889, 9, 7, 0, 0));
        e.setEndDate(LocalDateTime.of(1890, 4, 19, 0, 0));
        int games = (size - 1) * 2;
        for (int i = 0; i < size; i++) {
            Club c = world.club(from + i);
            e.getParticipantClubsIds().add(c.getId());
            int points = Math.max(0, 2 * games - 4 - 3 * i);
            c.setMatchesPlayed(games);
            c.setMatchesWon(points / 2);
            c.setMatchesDrawn(points % 2);
            c.setMatchesLost(games - points / 2 - points % 2);
            c.setGoalsScored(40 - i);
            c.setGoalsConceded(20 + i);
            c.setPoints(points);
        }
        league.getEditions().add(e);
        return e;
    }

    private void owner(Club club) {
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(club.getId());
        world.game.setOwner(owner);
    }

    private ReElectionManager rm() {
        return world.authorityManager.getReElectionManager();
    }

    private void nextDay() {
        world.game.setGameDate(world.game.getGameDate().plusDays(1));
        world.authorityManager.checkCompetitionsSchedule();
    }

    private void runMeetings() {
        for (int d = 0; d < 40 && (rm().isPending(world.league) || rm().isPending(alliance)); d++) {
            nextDay();
        }
    }

    private List<Message> messages(String type) {
        List<Message> out = new ArrayList<>();
        for (Message m : world.game.getAllMessages()) {
            if (type.equals(m.getMessageType())) {
                out.add(m);
            }
        }
        return out;
    }

    /** The "Apply?" letter of the League's vote. */
    private Message leagueLetter() {
        for (Message m : messages(ReElectionManager.MSG_APPLY)) {
            if (ReElectionManager.voteOfLetter(world.game, m) == flSeason.getReElection()) {
                return m;
            }
        }
        return null;
    }

    private static void played(Club club, Club other, int us, int them, LocalDateTime when) {
        Match m = new Match();
        m.setHomeClubId(club.getId());
        m.setAwayClubId(other.getId());
        m.setHomeGoals(us);
        m.setAwayGoals(them);
        m.setIsPlayed(true);
        m.setMatchDateTime(when);
        club.getPlayedMatches().add(m);
    }

    @Test
    void theAllianceChampionsCaseBeatsAMidTableOutsiders() {
        build(3, 1);
        Club champion = world.club(12);
        Club outsider = world.club(24);
        for (Club c : List.of(champion, outsider)) { // the same ground, money and men: only the record differs
            c.getStadium().setCapacity(10000);
            c.setClubBalance(new BigDecimal("500"));
        }
        outsider.setPlayers(champion.getPlayers());
        played(outsider, world.club(1), 3, 1, LocalDateTime.of(1889, 10, 5, 15, 0));
        played(outsider, world.club(0), 0, 2, LocalDateTime.of(1889, 11, 9, 15, 0)); // won half: mid-table
        world.authorityManager.checkCompetitionsSchedule();
        assertNotNull(allianceSeason.getFinalStandings());

        ReElectionManager.Parts champ = rm().parts(champion, world.league, flSeason, LAST_DAY, false);
        ReElectionManager.Parts mid = rm().parts(outsider, world.league, flSeason, LAST_DAY, false);
        assertEquals(alliance, champ.otherLeague(), "the case rests on its Alliance place");
        assertEquals(ReElectionManager.ALLIANCE_BONUS, champ.bonus(), 1e-9);
        assertTrue(champ.record() > 0.85, "the Alliance table's record: " + champ.record());
        assertNull(mid.otherLeague());
        assertEquals(0.5, mid.record(), 1e-9);
        assertTrue(champ.total() > mid.total(), champ.total() + " vs " + mid.total());
        assertTrue(rm().standing(champion, world.league, flSeason, LAST_DAY, false)
                > rm().standing(outsider, world.league, flSeason, LAST_DAY, false));
        // the Alliance's own vote: no bonus for its own members' place
        assertNull(rm().parts(world.club(24), alliance, allianceSeason, LAST_DAY, false).otherLeague());
    }

    @Test
    void theOutsiderGetsTheLetterNotTheDiceAndApplyIsRespected() {
        build(5, 2);
        Club own = world.club(24);
        owner(own);
        world.authorityManager.checkCompetitionsSchedule();
        ReElection vote = flSeason.getReElection();
        assertEquals(own.getId(), vote.getOwnClubId());
        assertFalse(vote.getApplicantIds().contains(own.getId()), "no dice for the player's club");
        Message letter = leagueLetter();
        assertNotNull(letter, "Apply to the League?");
        assertTrue(letter.getTitle().contains("Football League"), letter.getTitle());
        String text = letter.getPlainTextMessage();
        assertTrue(text.contains("Why:"), "a why line: " + text);
        assertTrue(text.contains("committee will"), "the default is said: " + text);
        assertTrue(ReplyMarks.awaiting(world.game, letter, world.game.getGameDate().toLocalDate()));

        assertTrue(ReElectionManager.answer(world.game, letter, ReElection.APPLY));
        assertFalse(ReElectionManager.answer(world.game, letter, ReElection.DECLINE), "the answer is final");
        assertTrue(vote.getApplicantIds().contains(own.getId()));
        assertFalse(ReplyMarks.awaiting(world.game, letter, world.game.getGameDate().toLocalDate()));
        nextDay();
        assertEquals(1, messages(ReElectionManager.MSG_NOTICE).size(), "the notice follows");
        assertEquals(1, messages(ReElectionManager.MSG_CANVASS).size(), "the canvass follows");
        nextDay();
        assertEquals(1, messages(ReElectionManager.MSG_CANVASS).size(), "once");

        runMeetings();
        assertTrue(vote.isHeld());
        assertTrue(vote.candidates().contains(own.getId()), "stood at the meeting");
        boolean heard = false;
        for (Message m : messages(ReElectionManager.MSG_RESULT)) {
            heard |= m.getTitle().contains("Football League");
        }
        assertTrue(heard, "the result letter");
    }

    @Test
    void notThisYearIsRespected() {
        build(5, 2);
        Club own = world.club(24);
        owner(own);
        world.authorityManager.checkCompetitionsSchedule();
        ReElection vote = flSeason.getReElection();
        Message letter = leagueLetter();
        assertTrue(ReElectionManager.answer(world.game, letter, ReElection.DECLINE));
        runMeetings();
        assertTrue(vote.isHeld());
        assertFalse(vote.candidates().contains(own.getId()), "did not apply");
        assertTrue(messages(ReElectionManager.MSG_NOTICE).isEmpty());
        assertFalse(Leagues.lists(Leagues.topOf(world.game, "england-fl"), own));
    }

    @Test
    void noReplyIsTheCommitteesDefault() {
        // a keen outsider: big ground, money: the committee applies
        build(7, 2);
        Club strong = world.club(24);
        owner(strong);
        world.authorityManager.checkCompetitionsSchedule();
        ReElection vote = flSeason.getReElection();
        assertEquals(ReElection.APPLY, vote.getOwnDefault(), "a good case: the committee applies");
        assertTrue(leagueLetter().getPlainTextMessage().contains("will apply"));
        runMeetings();
        assertNull(vote.getOwnAnswer(), "no reply");
        assertTrue(vote.candidates().contains(strong.getId()), "the committee applied");

        // a poor outsider: a small ground, no money, no record: the committee does not
        build(7, 2);
        Club weak = world.club(25);
        weak.getStadium().setCapacity(500);
        weak.setClubBalance(BigDecimal.ZERO);
        owner(weak);
        world.authorityManager.checkCompetitionsSchedule();
        vote = flSeason.getReElection();
        assertEquals(ReElection.DECLINE, vote.getOwnDefault(), "a weak case: the committee waits");
        assertTrue(leagueLetter().getPlainTextMessage().contains("will not apply"));
        runMeetings();
        assertFalse(vote.candidates().contains(weak.getId()));
    }

    @Test
    void aClubVotedOutIsOfferedTheAllianceAndMayDecline() {
        for (String answer : new String[] { null, ReElection.DECLINE }) {
            build(9, 0);
            Club own = world.club(11);
            owner(own);
            world.authorityManager.checkCompetitionsSchedule();
            ReElection flVote = flSeason.getReElection();
            ReElection aVote = allianceSeason.getReElection();
            flVote.getApplicantIds().clear();
            flVote.setPlaces(0); // every retiring club is voted out: the test is the offer, not the dice
            while (!flVote.isHeld()) {
                nextDay();
            }
            assertFalse(Leagues.lists(Leagues.topOf(world.game, "england-fl"), own));
            Message result = messages(ReElectionManager.MSG_RESULT).get(0);
            assertTrue(result.getPlainTextMessage().contains("Shall we seek a place"), result.getPlainTextMessage());
            assertEquals(aVote, ReElectionManager.voteOfLetter(world.game, result), "the offer is the Alliance's vote");
            assertTrue(ReplyMarks.awaiting(world.game, result, world.game.getGameDate().toLocalDate()));
            if (answer != null) {
                assertTrue(ReElectionManager.answer(world.game, result, answer));
            }
            runMeetings();
            assertTrue(aVote.isHeld());
            assertEquals(answer == null, aVote.candidates().contains(own.getId()),
                    "no reply: our name goes forward; not this year: it does not (" + answer + ")");
        }
    }

    @Test
    void theAnswerSurvivesASaveAndAnOldVoteHasNone() {
        build(5, 2);
        owner(world.club(24));
        world.authorityManager.checkCompetitionsSchedule();
        ReElectionManager.answer(world.game, leagueLetter(), ReElection.DECLINE);
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(world.game, "all01d", LAST_DAY));
        assertTrue(loaded.isLoaded(), loaded.toString());
        ReElection back = Leagues.topOf(loaded.getGame(), "england-fl").getEditions().get(0).getReElection();
        assertEquals(ReElection.DECLINE, back.getOwnAnswer());
        assertEquals(flSeason.getReElection().getOwnLetterId(), back.getOwnLetterId());
        ReElection old = new ReElection();
        assertNull(old.ownDecision(), "nobody asked");
        assertFalse(old.isOwnCanvassSent());
    }
}
