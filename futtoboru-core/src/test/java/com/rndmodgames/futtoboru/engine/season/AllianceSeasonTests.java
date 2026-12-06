package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.game.Futtoboru;

/**
 * ALL-01c: the Alliance's season ends with its own table and champion (a flag, no money); its own annual meeting comes
 * after the League's; its bottom four seek re-election by the Alliance members' vote, empty chairs and clubs the
 * League voted out are put to the same vote; a club the League elects leaves the Alliance; both next seasons are
 * generated. Hand-built world: a 12-club League (clubs 0-11), an Alliance (from club 12), outsiders after it.
 */
class AllianceSeasonTests extends BaseTest {

    private static final LocalDateTime LAST_DAY = LocalDateTime.of(1890, 4, 21, 12, 0);

    private EngineTestWorld world;
    private League alliance;
    private CompetitionEdition flSeason;
    private CompetitionEdition allianceSeason;

    private void build(long seed, int allianceClubs, int outsiders) {
        int n = 12 + allianceClubs + outsiders;
        world = new EngineTestWorld(new Futtoboru(seed), n);
        world.league.setDataId(Leagues.FOOTBALL_LEAGUE);
        world.league.setName("Football League");
        for (Club c : world.clubs) {
            c.setCommittee(AnnualMeetingTests.committee(60, 4)); // every club holds its annual meeting
        }
        world.league.getLeagueClubs().removeAll(world.clubs.subList(12, n));
        world.authorityManager.getReElectionManager().setRules(l -> FoundingRule.ALLIANCE.equals(l.getDataId())
                ? ReElectionRule.of(null, FoundingRule.ALLIANCE) : new ReElectionRule(4, 1888, 1891, 7));
        world.authorityManager.getReElectionManager().setSizes((l, d) -> null);
        flSeason = season(world.league, "Football League 1889-90", 0, 12);

        alliance = new League();
        alliance.setId(world.game.getIdAllocator().nextId());
        alliance.setName("Football Alliance");
        alliance.setDataId(FoundingRule.ALLIANCE);
        alliance.setLevel(2);
        alliance.setRules(CompetitionRules.createHistoricalRules());
        alliance.setLeagueClubs(new ArrayList<>());
        world.game.getMainAuthority().getLeagues().add(alliance);
        for (int i = 12; i < 12 + allianceClubs; i++) {
            Leagues.join(world.game, alliance, world.club(i));
        }
        allianceSeason = season(alliance, "Football Alliance 1889-90", 12, allianceClubs);
        for (int i = 12 + allianceClubs; i < n; i++) { // keen outsiders
            world.club(i).getStadium().setCapacity(20000);
            world.club(i).setClubBalance(new BigDecimal("1500"));
        }
        world.game.setGameDate(LAST_DAY);
    }

    /** A completed table: club {@code from} first, each 3 points behind the one above, all games played. */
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

    /** Runs day by day until both meetings are held (at most 40 days). */
    private void runMeetings() {
        world.authorityManager.checkCompetitionsSchedule();
        for (int d = 0; d < 40 && (rm().isPending(world.league) || rm().isPending(alliance)); d++) {
            world.game.setGameDate(world.game.getGameDate().plusDays(1));
            world.authorityManager.checkCompetitionsSchedule();
        }
    }

    private ReElectionManager rm() {
        return world.authorityManager.getReElectionManager();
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

    @Test
    void theAlliancesRuleIsReadFromItsRuleFile() {
        ReElectionRule r = ReElectionRule.of(null, FoundingRule.ALLIANCE);
        assertNotNull(r);
        assertEquals(4, r.getPlaces());
        assertTrue(r.appliesTo(1889));
        assertEquals(Leagues.FOOTBALL_LEAGUE, r.getAfterCompetition());
        assertEquals(Integer.valueOf(12), r.getChairs());
        Leagues.Prizes prizes = Leagues.prizesOf(null, FoundingRule.ALLIANCE, new BigDecimal("50"), new BigDecimal("10"));
        assertEquals(0, prizes.champion().signum(), "no prize money in the Alliance");
        assertEquals(0, prizes.runnerUp().signum());
        assertEquals("flag", Leagues.honourOf(null, FoundingRule.ALLIANCE));
        assertEquals(new BigDecimal("50"), Leagues.prizesOf(null, "no-such-league", new BigDecimal("50"),
                new BigDecimal("10")).champion(), "other leagues keep the fallback");
    }

    @Test
    void theAllianceCompletesWithItsOwnChampionAndFlag() {
        build(11, 12, 0);
        Club champion = world.club(12);
        owner(champion);
        BigDecimal before = champion.getClubBalance();
        world.authorityManager.checkCompetitionsSchedule();
        assertEquals(champion.getId(), allianceSeason.getChampionsId(), "the Alliance's own champion");
        assertEquals(world.club(0).getId(), flSeason.getChampionsId(), "the League's champion");
        assertEquals(12, allianceSeason.getFinalStandings().size(), "its own table");
        assertEquals(before, champion.getClubBalance(), "a flag, no money");
        boolean flagLetter = false;
        for (Message m : messages("LEAGUE_CHAMPION")) {
            flagLetter |= m.getPlainTextMessage().contains("Football Alliance") && m.getPlainTextMessage().contains("flag");
        }
        assertTrue(flagLetter, "the player's league letter names the flag");
    }

    @Test
    void theAllianceMeetsAfterTheLeagueAndKeepsTwelveClubs() {
        for (long seed = 1; seed <= 6; seed++) {
            build(seed, 12, 4);
            world.authorityManager.checkCompetitionsSchedule();
            ReElection flVote = flSeason.getReElection();
            ReElection aVote = allianceSeason.getReElection();
            assertNotNull(flVote);
            assertNotNull(aVote, "the Alliance opens its re-election (seed " + seed + ")");
            assertTrue(aVote.getMeeting().isAfter(flVote.getMeeting()), "the Alliance meets after the League");
            List<Long> bottom = new ArrayList<>();
            for (int i = 20; i < 24; i++) {
                bottom.add(world.club(i).getId());
            }
            assertEquals(bottom, aVote.getRetiringIds(), "the Alliance's bottom four");
            for (Long id : aVote.getApplicantIds()) {
                assertFalse(Leagues.lists(Leagues.topOf(world.game, Leagues.ENGLAND_FL), world.game.getClubById(id)),
                        "no League club applies to the Alliance");
            }

            runMeetings();
            assertTrue(flVote.isHeld() && aVote.isHeld(), "both meetings held (seed " + seed + ")");
            assertTrue(aVote.getMeeting().toLocalDate().isAfter(flVote.getMeeting().toLocalDate()));
            assertTrue(Leagues.inTwoLeagues(world.game).isEmpty(), "a club in two leagues (seed " + seed + ")");
            assertEquals(12, world.league.getLeagueClubs().size());
            assertTrue(alliance.getLeagueClubs().size() <= 12);
            assertEquals(12, alliance.getLeagueClubs().size(), "the chairs are filled (seed " + seed + ")");
            assertEquals(2, alliance.getEditions().size(), "the Alliance's next season (seed " + seed + ")");
            CompetitionEdition next = alliance.getEditions().get(1);
            assertEquals("Football Alliance 1890-91", next.getName());
            assertEquals(alliance.getLeagueClubs().size(), next.getParticipantClubsIds().size(), "size follows members");
            assertEquals(2, world.league.getEditions().size(), "the League's next season");
        }
    }

    @Test
    void aClubTheLeagueElectsLeavesTheAllianceAndItsChairIsFilled() {
        build(3, 12, 0);
        world.authorityManager.checkCompetitionsSchedule();
        ReElection flVote = flSeason.getReElection();
        ReElection aVote = allianceSeason.getReElection();
        Club champion = world.club(12);
        flVote.getApplicantIds().clear();
        flVote.getApplicantIds().add(champion.getId()); // the Alliance champions apply
        flVote.setPlaces(5); // every candidate is elected: the test is the move, not the dice
        world.game.setGameDate(flVote.getMeeting().withHour(12));
        world.authorityManager.checkCompetitionsSchedule();
        assertTrue(flVote.isHeld());
        assertFalse(aVote.isHeld(), "the Alliance meets on a later day");
        assertTrue(Leagues.lists(Leagues.topOf(world.game, Leagues.ENGLAND_FL), champion), "elected to the League");
        assertFalse(Leagues.lists(alliance, champion), "left the Alliance at once");
        assertTrue(Leagues.inTwoLeagues(world.game).isEmpty());
        assertEquals(13, world.league.getLeagueClubs().size());
        assertTrue(AnnualMeeting.find(world.game, champion.getId(), 1889) == null,
                "its annual meeting is the Alliance's, not the League's");

        runMeetings();
        assertTrue(aVote.isHeld());
        assertEquals(5, aVote.getPlaces().intValue(), "four retiring places and the champion's empty chair");
        assertFalse(aVote.candidates().contains(champion.getId()));
        assertTrue(Leagues.lists(Leagues.topOf(world.game, Leagues.ENGLAND_FL), champion), "still in the League");
        AnnualMeetingRecord r = AnnualMeeting.find(world.game, champion.getId(), 1889);
        assertNotNull(r, "the champion held its meeting with the Alliance's table");
        assertEquals(Integer.valueOf(1), r.getPlace());
        assertEquals("Football Alliance", r.getLeagueName());
        assertTrue(alliance.getLeagueClubs().size() <= 11, "no applicants: fewer clubs, byes");
        assertEquals(alliance.getLeagueClubs().size(), alliance.getEditions().get(1).getParticipantClubsIds().size());
    }

    @Test
    void aClubTheLeagueVotedOutAppliesToTheAlliance() {
        build(5, 8, 0); // eight Alliance clubs: four chairs empty, room for every candidate
        Club out = world.club(11);
        owner(out);
        world.authorityManager.checkCompetitionsSchedule();
        ReElection flVote = flSeason.getReElection();
        ReElection aVote = allianceSeason.getReElection();
        assertEquals(8, aVote.getPlaces().intValue(), "four retiring places and four empty chairs");
        // the League votes club 11 out
        flVote.getApplicantIds().clear();
        flVote.setPlaces(3);
        for (int d = 0; d < 40 && !flVote.isHeld(); d++) {
            world.game.setGameDate(world.game.getGameDate().plusDays(1));
            world.authorityManager.checkCompetitionsSchedule();
        }
        assertTrue(flVote.isHeld());
        Long lost = null;
        for (Long id : flVote.getRetiringIds()) {
            if (!flVote.getElectedIds().contains(id)) {
                lost = id;
            }
        }
        assertNotNull(lost, "one member lost its place");
        Club loser = world.game.getClubById(lost);
        assertTrue(Leagues.of(world.game, loser) == null, "out of the League");

        runMeetings();
        assertTrue(aVote.isHeld());
        assertTrue(aVote.getApplicantIds().contains(lost), "the League's loser applied to the Alliance");
        assertTrue(Leagues.lists(alliance, loser), "and took an empty chair");
        assertTrue(Leagues.inTwoLeagues(world.game).isEmpty());
        if (lost.equals(out.getId())) {
            assertFalse(messages(ReElectionManager.MSG_RESULT).isEmpty(), "the player hears the result");
        }
    }

    @Test
    void thePlayersAllianceClubGetsItsMeetingFromTheAlliance() {
        build(7, 12, 2);
        Club own = world.club(23); // bottom of the Alliance
        owner(own);
        runMeetings();
        AnnualMeetingRecord r = AnnualMeeting.find(world.game, own.getId(), 1889);
        assertNotNull(r, "the player's Alliance club has its annual meeting");
        assertEquals("Football Alliance", r.getLeagueName());
        assertEquals(Integer.valueOf(12), r.getPlace());
        assertFalse(AnnualMeetingRecord.VOTE_NONE.equals(r.getVote()), "it stood for re-election");
        AnnualMeetingPage page = AnnualMeetingPage.of(world.game, own);
        assertEquals("agm_vote_in_" + r.getVote(), page.voteKey());
        assertTrue(page.voteLine().contains("Football Alliance"), page.voteLine());
        assertFalse(messages(ReElectionManager.MSG_NOTICE).isEmpty(), "the re-election notice");
        assertFalse(messages(ReElectionManager.MSG_RESULT).isEmpty(), "the result letter");
    }
}
