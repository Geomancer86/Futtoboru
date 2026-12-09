package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * LG-14: the League grows from 12 to 14 for 1891-92 through the game's own vote. The size comes from the era rule
 * ({@code league.topDivisionClubs}, sourced event league-1891-fourteen-clubs) read on the next season's opening day;
 * the places go to the save's own applicants by the same ballot as every year (D17: nothing reads the real 1891 list).
 * The League here carries the data's name, so its rule and size come from the shipped data, not from a test stub.
 */
class LeagueGrowthTests extends BaseTest {

    private EngineTestWorld world;
    private CompetitionEdition season;

    /** 12 League clubs (A..L, best first) and {@code outsiders} keen clubs outside, for the season starting {@code year}. */
    private void build(long seed, int year, int outsiders, boolean outsidersCanPlay) {
        world = new EngineTestWorld(new com.rndmodgames.futtoboru.game.Futtoboru(seed), 12 + outsiders);
        world.league.setName("Football League"); // the competition record football-league: its rule and era size
        world.league.getLeagueClubs().removeAll(world.clubs.subList(12, 12 + outsiders));
        season = new CompetitionEdition();
        season.setId(world.game.getIdAllocator().nextId());
        season.setName("Football League " + com.rndmodgames.futtoboru.data.Season.label(year));
        season.setStartDate(LocalDateTime.of(year, 9, 6, 0, 0));
        season.setEndDate(LocalDateTime.of(year + 1, 4, 20, 0, 0));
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
        for (int i = 12; i < 12 + outsiders; i++) {
            Club c = world.club(i);
            c.getStadium().setCapacity(20000);
            c.setClubBalance(new BigDecimal("1500"));
            if (!outsidersCanPlay) {
                c.getPlayers().subList(5, c.getPlayers().size()).clear(); // no XI: cannot apply
            }
        }
        for (Club c : world.clubs) {
            ClubCommittee committee = new ClubCommittee();
            committee.setConfidence(50);
            c.setCommittee(committee);
        }
        world.game.setGameDate(LocalDateTime.of(year + 1, 4, 21, 12, 0));
    }

    private ReElection runToMeeting() {
        world.authorityManager.checkCompetitionsSchedule();
        ReElection vote = season.getReElection();
        assertNotNull(vote, "opened at the end of the season");
        world.game.setGameDate(vote.getMeeting().withHour(12));
        world.authorityManager.checkCompetitionsSchedule();
        return vote;
    }

    @Test
    void placesAreTheNewSizeLessTheMembersWhoSitOn() {
        assertEquals(4, ReElectionManager.placesToFill(12, 4, 12));
        assertEquals(6, ReElectionManager.placesToFill(12, 4, 14), "1891: 4 retiring + 2 new");
        assertEquals(4, ReElectionManager.placesToFill(12, 4, null), "no rule: the size stays");
        assertEquals(4, ReElectionManager.placesToFill(14, 4, 12), "a smaller League is not modelled");
        assertEquals(2, ReElectionManager.placesToFill(14, 0, 16), "growth without re-election");
    }

    @Test
    void theEraSaysTwelveUntil1891AndFourteenFrom1891() {
        assertEquals(12, com.rndmodgames.futtoboru.engine.era.EraRules
                .at(LocalDateTime.of(1890, 9, 6, 0, 0).toLocalDate(), "football-league").getInt(ReElectionManager.TOP_DIVISION_CLUBS));
        assertEquals(14, com.rndmodgames.futtoboru.engine.era.EraRules
                .at(com.rndmodgames.futtoboru.engine.AuthorityManager.nextSeasonStart(1891).toLocalDate(), "football-league")
                .getInt(ReElectionManager.TOP_DIVISION_CLUBS));
    }

    @Test
    void theMeetingsBefore1891KeepTwelve() {
        for (int year = 1888; year <= 1889; year++) {
            build(3, year, 4, true);
            ReElection vote = runToMeeting();
            assertEquals(4, vote.getPlaces(), "season " + year);
            assertEquals(0, vote.getExtraPlaces(), "season " + year);
            assertNull(vote.getGrowsTo(), "season " + year + ": nothing new is saved");
            assertEquals(12, world.league.getLeagueClubs().size(), "season " + year);
        }
    }

    @Test
    void the1891MeetingFillsTwoNewPlacesByVoteAndTheNextSeasonHasFourteen() {
        int fourteen = 0;
        for (long seed = 1; seed <= 6; seed++) {
            build(seed, 1890, 6, true);
            ReElection vote = runToMeeting();
            assertEquals(6, vote.getPlaces(), "4 retiring + 2 new (seed " + seed + ")");
            assertEquals(2, vote.getExtraPlaces());
            assertEquals(Integer.valueOf(14), vote.getGrowsTo());
            assertEquals(4, vote.getRetiringIds().size(), "the bottom four retire as every year");
            int candidates = vote.candidates().size();
            int elected = Math.min(6, candidates);
            assertEquals(elected, vote.getElectedIds().size(), "seed " + seed);
            assertEquals(8 * Math.min(6, candidates), vote.getVotes().stream().mapToInt(Integer::intValue).sum(),
                    "8 voters name as many as there are places (seed " + seed + ")");
            assertEquals(8 + elected, world.league.getLeagueClubs().size(), "seed " + seed);

            // D17: every new member is one of the save's own applicants
            Set<Long> outsiders = new HashSet<>();
            for (int i = 12; i < 18; i++) {
                outsiders.add(world.club(i).getId());
            }
            for (Long id : vote.getElectedIds()) {
                assertTrue(vote.getRetiringIds().contains(id) || (vote.getApplicantIds().contains(id) && outsiders.contains(id)),
                        "elected from the ballot: " + id);
            }

            // the AGM record of every club names the extra places
            AnnualMeetingRecord r = AnnualMeeting.find(world.game, world.club(0).getId(), 1890);
            assertNotNull(r);
            assertEquals(Integer.valueOf(14), r.getLeagueGrowsTo());
            assertEquals(Integer.valueOf(2), r.getExtraPlaces());

            // the League's notice and the meeting report name the new places
            String growth = LanguageModLoader.format("msg_reelection_meeting_grows", 14, 2);
            assertTrue(letters(ReElectionManager.MSG_MEETING).stream().anyMatch(m -> m.getPlainTextMessage().contains(growth)));
            assertTrue(letters(ReElectionManager.MSG_CALL).stream().anyMatch(m -> m.getPlainTextMessage().contains("14")));

            // the next season: the new membership, a full double round robin
            assertEquals(2, world.league.getEditions().size(), "seed " + seed);
            CompetitionEdition next = world.league.getEditions().get(1);
            assertTrue(next.getName().contains("1891-92"), next.getName());
            int n = world.league.getLeagueClubs().size();
            assertEquals(n, next.getParticipantClubsIds().size());
            assertEquals(n * (n - 1), leagueFixtures(next), "home and away (seed " + seed + ")");
            if (n == 14) {
                fourteen++;
                assertEquals(182, leagueFixtures(next));
                for (Club c : world.league.getLeagueClubs()) {
                    assertEquals(26, (int) c.getScheduledMatches().stream()
                            .filter(m -> m.getMatchType() == Match.LEAGUE_MATCH && inSeason(m, next)).count(), c.getName());
                }
            }
        }
        assertTrue(fourteen > 0, "with six keen outsiders the League reaches fourteen on some seed");
    }

    @Test
    void noApplicantsNoNewMembersTheRealListIsNeverRead() {
        build(4, 1890, 4, false); // nobody outside can field an XI: no one applies
        ReElection vote = runToMeeting();
        assertEquals(6, vote.getPlaces());
        assertTrue(vote.getApplicantIds().isEmpty());
        assertEquals(4, vote.getElectedIds().size(), "only the four retiring clubs stood");
        assertEquals(12, world.league.getLeagueClubs().size(), "the places stay empty: no club is invented");
    }

    private List<Message> letters(String type) {
        return world.game.getAllMessages().stream().filter(m -> type.equals(m.getMessageType())).toList();
    }

    private long leagueFixtures(CompetitionEdition next) {
        Set<Long> ids = new HashSet<>();
        for (Club c : world.league.getLeagueClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m.getMatchType() == Match.LEAGUE_MATCH && inSeason(m, next)) {
                    ids.add(m.getId());
                }
            }
        }
        return ids.size();
    }

    private static boolean inSeason(Match m, CompetitionEdition next) {
        return m.getMatchDateTime() != null && !m.getMatchDateTime().isBefore(next.getStartDate().minusDays(1));
    }
}
