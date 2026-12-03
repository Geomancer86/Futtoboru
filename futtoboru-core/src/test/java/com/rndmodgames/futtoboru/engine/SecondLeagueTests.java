package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.ReElectionRule;
import com.rndmodgames.futtoboru.game.Futtoboru;

/**
 * ALL-01a: a world of two leagues (a 12-club Football League and a 4-club second league, "the Alliance"): fixtures
 * carry their league's competition and a league founded later starts from its own season; another league's season
 * ends with one line for the player and its prize goes to its own champion; a club elected to the League leaves the
 * Alliance (the one-league rule).
 */
@Tag("slow")
class SecondLeagueTests extends BaseTest {

    private EngineTestWorld world;
    private League alliance;
    private Competition flRecord;
    private Competition allianceRecord;

    private void build(long seed) {
        world = new EngineTestWorld(new Futtoboru(seed), 16);
        world.league.setDataId(Leagues.FOOTBALL_LEAGUE);
        flRecord = record(world.league);
        world.league.getLeagueClubs().removeAll(world.clubs.subList(12, 16));

        alliance = new League();
        alliance.setId(world.game.getIdAllocator().nextId());
        alliance.setName("Football Alliance");
        alliance.setDataId("football-alliance");
        alliance.setRules(CompetitionRules.createHistoricalRules());
        alliance.setLeagueClubs(new ArrayList<>());
        world.game.getMainAuthority().getLeagues().add(alliance);
        allianceRecord = record(alliance);
        for (int i = 12; i < 16; i++) {
            Leagues.join(world.game, alliance, world.club(i));
        }
        // the era's League size is not this test's subject (LG-14): no vote for new places in either league
        world.authorityManager.getReElectionManager().setSizes((l, d) -> null);
    }

    private Competition record(League league) {
        Competition c = new Competition();
        c.setId(world.game.getIdAllocator().nextId());
        c.setName(league.getName());
        c.setDataId(league.getDataId());
        c.setCompetitionType(Competition.COMPETITION_LEAGUE);
        world.game.getAllLeagues().add(c);
        return c;
    }

    private CompetitionEdition edition(League league, String name, LocalDateTime start) {
        CompetitionEdition e = new CompetitionEdition();
        e.setId(world.game.getIdAllocator().nextId());
        e.setName(name);
        e.setStartDate(start);
        for (Club c : league.getLeagueClubs()) {
            e.getParticipantClubsIds().add(c.getId());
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
    void aLeagueFoundedLaterIsScheduledFromItsOwnSeasonAndItsMatchesCarryItsCompetition() {
        build(1888);
        edition(world.league, "Test League 1888-89", world.game.getGameStartDate());
        LocalDateTime allianceStart = LocalDateTime.of(1889, 9, 7, 0, 0);
        edition(alliance, "Football Alliance 1889-90", allianceStart);
        world.game.setGameDate(LocalDateTime.of(1889, 5, 20, 12, 0));

        assertEquals(world.game.getGameStartDate(), world.authorityManager.seasonStartFor(world.league));
        assertEquals(allianceStart, world.authorityManager.seasonStartFor(alliance), "its own season, not 1888");

        world.authorityManager.checkCompetitionsSchedule();

        int allianceMatches = 0;
        for (int i = 12; i < 16; i++) {
            for (Match m : world.club(i).getScheduledMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH) {
                    allianceMatches++;
                    assertEquals(allianceRecord.getId(), m.getCompetitionId());
                    assertFalse(m.getMatchDateTime().isBefore(allianceStart), "no Alliance match before its season: "
                            + m.getMatchDateTime());
                    assertEquals(alliance, Leagues.ofMatchCompetition(world.game, m.getCompetitionId()));
                }
            }
        }
        assertEquals(4 * 6, allianceMatches, "4 clubs, home and away, each match in both lists");
        for (Match m : world.club(0).getScheduledMatches()) {
            if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH) {
                assertEquals(flRecord.getId(), m.getCompetitionId());
            }
        }
    }

    @Test
    void anotherLeaguesSeasonEndsWithOneLineAndItsPrizeGoesToItsOwnChampion() {
        build(1888);
        owner(world.club(0)); // a Football League club
        edition(alliance, "Football Alliance 1888-89", LocalDateTime.of(1888, 9, 8, 0, 0));
        // the League has played fixtures pending (no season end); the Alliance's 4 clubs played their 6 each
        for (int i = 12; i < 16; i++) {
            Club c = world.club(i);
            c.setMatchesPlayed(6);
            c.setPoints(12 - 3 * (i - 12));
            c.setGoalsScored(10);
            c.setGoalsConceded(5 + (i - 12));
        }
        BigDecimal[] before = new BigDecimal[16];
        for (int i = 0; i < 16; i++) {
            before[i] = world.club(i).getClubBalance() != null ? world.club(i).getClubBalance() : BigDecimal.ZERO;
        }
        world.game.setGameDate(LocalDateTime.of(1889, 4, 21, 12, 0));
        world.authorityManager.checkCompetitionsSchedule();

        assertNotNull(alliance.getEditions().get(0).getChampionsId(), "the Alliance has its champion");
        assertEquals(world.club(12).getId(), alliance.getEditions().get(0).getChampionsId());
        BigDecimal champ = world.club(12).getClubBalance() != null ? world.club(12).getClubBalance() : BigDecimal.ZERO;
        assertEquals(0, champ.compareTo(before[12]),
                "ALL-01c: the Alliance gives its champion a flag, no money (its rule file: championPrize 0)");
        for (int i = 0; i < 16; i++) {
            BigDecimal now = world.club(i).getClubBalance() != null ? world.club(i).getClubBalance() : BigDecimal.ZERO;
            assertEquals(0, now.compareTo(before[i]), "no Alliance prize for League club " + i);
        }
        List<Message> complete = messages("LEAGUE_COMPLETE");
        assertEquals(1, complete.size());
        assertEquals(MessagePriority.NORMAL, complete.get(0).getPriority(), "one NORMAL line for another league");
        assertTrue(messages("LEAGUE_CHAMPION").isEmpty(), "no URGENT champion letter for another league");
        assertTrue(messages("LEAGUE_TOP_SCORER").isEmpty());
        assertTrue(messages("LEAGUE_BEST_DEFENSE").isEmpty());
    }

    @Test
    void thePlayersOwnLeagueSendsTheFullLetters() {
        build(1888);
        owner(world.club(12)); // an Alliance club
        edition(alliance, "Football Alliance 1888-89", LocalDateTime.of(1888, 9, 8, 0, 0));
        for (int i = 12; i < 16; i++) {
            world.club(i).setMatchesPlayed(6);
            world.club(i).setPoints(12 - 3 * (i - 12));
        }
        world.game.setGameDate(LocalDateTime.of(1889, 4, 21, 12, 0));
        world.authorityManager.checkCompetitionsSchedule();

        assertEquals(MessagePriority.URGENT, messages("LEAGUE_COMPLETE").get(0).getPriority());
        assertEquals(1, messages("LEAGUE_CHAMPION").size());
    }

    @Test
    void aClubElectedToTheLeagueLeavesTheAlliance() {
        int movedIn = 0;
        for (long seed = 1; seed <= 12; seed++) { // the vote is seeded: over a dozen meetings some applicant wins
            movedIn += meeting(seed);
        }
        assertTrue(movedIn > 0, "the strong Alliance applicants took at least one place");
    }

    /** One annual meeting with the Alliance clubs as applicants; @return the Alliance clubs elected. */
    private int meeting(long seed) {
        build(seed);
        world.authorityManager.getReElectionManager()
                .setRules(l -> l == world.league ? new ReElectionRule(4, 1888, 1891, 7) : null);
        CompetitionEdition season = edition(world.league, "Test League 1888-89", LocalDateTime.of(1888, 9, 8, 0, 0));
        for (int i = 0; i < 12; i++) {
            Club c = world.club(i);
            c.setMatchesPlayed(22);
            c.setPoints(34 - 3 * i);
        }
        for (int i = 12; i < 16; i++) { // strong applicants: big grounds, money in the bank
            world.club(i).getStadium().setCapacity(20000);
            world.club(i).setClubBalance(new BigDecimal("1500"));
        }
        world.game.setGameDate(LocalDateTime.of(1889, 4, 21, 12, 0));
        world.authorityManager.checkCompetitionsSchedule();
        ReElection vote = season.getReElection();
        assertNotNull(vote);
        world.game.setGameDate(vote.getMeeting().withHour(12));
        world.authorityManager.checkCompetitionsSchedule();
        assertTrue(vote.isHeld());

        int movedIn = 0;
        for (Long id : vote.getElectedIds()) {
            Club c = world.game.getClubById(id);
            assertTrue(Leagues.lists(world.league, c));
            if (!vote.getRetiringIds().contains(id)) {
                movedIn++;
                assertFalse(Leagues.lists(alliance, c), c.getName() + " left the Alliance");
                assertEquals(world.league, c.getCurrentLeague());
            }
        }
        assertTrue(Leagues.inTwoLeagues(world.game).isEmpty(), "no club in two leagues");
        int voted = 0; // a member voted out is in no league now (ALL-01c offers it the Alliance)
        for (Long id : vote.getRetiringIds()) {
            voted += vote.getElectedIds().contains(id) ? 0 : 1;
        }
        assertEquals(16, world.league.getLeagueClubs().size() + alliance.getLeagueClubs().size() + voted,
                "every other club in exactly one league");
        return movedIn;
    }
}
