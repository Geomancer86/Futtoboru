package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager;
import com.rndmodgames.futtoboru.engine.temporal.LeagueFixtureGenerator;

/**
 * FIX-SECTION-VOTE (D31): a club elected out of a division keeps no orphan fixtures there, the division's tables and
 * its completion count the same clubs, a season never hangs on an orphan fixture, and a division's next season waits
 * for a vote above it that may still take one of its clubs. Fictional clubs (LeagueSectionsTests' seven, two sections).
 */
class SectionVoteTests extends BaseTest {

    private static final LocalDateTime START = LeagueSectionsTests.START;

    /** the sections world with a competition record, so its league matches carry an id; fixtures drawn */
    private static EngineTestWorld drawn() {
        EngineTestWorld w = LeagueSectionsTests.world();
        Competition c = new Competition();
        c.setId(w.game.getIdAllocator().nextId());
        c.setDataId(w.league.getDataId());
        c.setName(w.league.getName());
        if (w.game.getAllLeagues() == null) {
            w.game.setAllLeagues(new ArrayList<>());
        }
        w.game.getAllLeagues().add(c);
        new LeagueFixtureGenerator(w.game).generateLeagueFixtures(w.league, START, START.plusMonths(8));
        return w;
    }

    private static League upper(EngineTestWorld w) {
        League up = new League();
        up.setId(w.game.getIdAllocator().nextId());
        up.setName("Upper League");
        up.setLevel(1);
        up.setLeagueClubs(new ArrayList<>());
        w.game.getMainAuthority().getLeagues().add(up);
        w.league.setLevel(2);
        return up;
    }

    private static Long cid(EngineTestWorld w) {
        return Leagues.competitionIdOf(w.game, w.league);
    }

    /** plays every scheduled league match of the league's clubs as the recorder would (counters and lists) */
    private static int playAll(EngineTestWorld w, int keep) {
        List<Match> todo = new ArrayList<>();
        for (Club c : w.league.getLeagueClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m.getMatchType() == Match.LEAGUE_MATCH && !todo.contains(m)) {
                    todo.add(m);
                }
            }
        }
        for (int i = 0; i < todo.size() - keep; i++) {
            Match m = todo.get(i);
            EngineTestWorld.score(m, 1, 0);
            for (Long id : List.of(m.getHomeClubId(), m.getAwayClubId())) {
                Club c = w.game.getClubById(id);
                c.getScheduledMatches().remove(m);
                c.getPlayedMatches().add(m);
                c.setMatchesPlayed(c.getMatchesPlayed() + 1);
            }
        }
        return todo.size();
    }

    @Test
    void aClubElectedAwayAfterTheFixturesTakesThemAlong() {
        EngineTestWorld w = drawn();
        Club gone = w.club(0); // the North section's (four clubs: three games each way)
        assertEquals(6, gone.getScheduledMatches().size());
        League up = upper(w);
        Leagues.join(w.game, up, gone); // elected to the league above after fixture day

        assertTrue(gone.getScheduledMatches().isEmpty(), "its division fixtures are expunged");
        for (Club c : w.league.getLeagueClubs()) {
            for (Match m : c.getScheduledMatches()) {
                assertFalse(gone.getId().equals(m.getHomeClubId()) || gone.getId().equals(m.getAwayClubId()),
                        "no fixture against the club that left: " + c.getName());
            }
        }
        CompetitionEdition e = w.league.getEditions().get(0);
        assertFalse(e.getSections().get(0).getClubIds().contains(gone.getId()), "it leaves its section");
        assertEquals(3, LeagueSections.groups(w.league, START.plusDays(1)).get(0).size(), "the table holds three");

        LeagueStandingsManager manager = new LeagueStandingsManager();
        w.game.setGameDate(START.plusDays(1));
        assertEquals(3 * 2 + 3 * 2, playAll(w, 1), "the North's three play home and away, the South's three too");
        assertFalse(manager.isLeagueComplete(w.league, w.game.getGameDate(), cid(w)), "one fixture is left");
        playAll(w, 0);
        assertTrue(manager.isLeagueComplete(w.league, w.game.getGameDate(), cid(w)),
                "complete: the tables and the count agree on the clubs left");
        for (Club c : LeagueSections.groups(w.league, w.game.getGameDate()).get(0)) {
            assertEquals(4, c.getMatchesPlayed(), c.getName() + ": two opponents, home and away");
        }
    }

    @Test
    void aSeasonNeverHangsOnAClubWithoutFixtures() {
        EngineTestWorld w = drawn();
        // a club that joins after fixture day has no fixtures: its count stays short, the season still ends
        Club late = w.club(0);
        CompetitionEdition e = w.league.getEditions().get(0);
        Leagues.leave(w.league, late);
        w.league.getLeagueClubs().add(late);
        e.getSections().get(0).getClubIds().add(late.getId());
        w.game.setGameDate(START.plusDays(1));
        LeagueStandingsManager manager = new LeagueStandingsManager();
        playAll(w, 0);
        assertEquals(0, late.getMatchesPlayed());
        assertFalse(manager.isLeagueComplete(w.league, w.game.getGameDate()), "the count alone would wait for ever");
        assertTrue(manager.isLeagueComplete(w.league, w.game.getGameDate(), cid(w)),
                "every fixture played: the season is over");
    }

    @Test
    void aFixtureLeftToPlayHoldsTheSeasonEvenWhenTheCountIsMet() {
        EngineTestWorld w = drawn();
        w.game.setGameDate(START.plusDays(1));
        playAll(w, 0);
        LeagueStandingsManager manager = new LeagueStandingsManager();
        assertTrue(manager.isLeagueComplete(w.league, w.game.getGameDate(), cid(w)));
        Match orphan = w.leagueMatch(w.club(1), w.club(2)); // dated today, unplayed
        orphan.setCompetitionId(cid(w));
        assertFalse(manager.isLeagueComplete(w.league, w.game.getGameDate(), cid(w)), "today's fixture is still to come");
        w.game.setGameDate(w.game.getGameDate().plusDays(3));
        assertTrue(manager.isLeagueComplete(w.league, w.game.getGameDate(), cid(w)),
                "a fixture dated before today is never played: it does not hold the season");
    }

    @Test
    void theNextSeasonWaitsForAVoteAboveThatMayTakeOneOfItsClubs() {
        EngineTestWorld w = drawn();
        League up = upper(w);
        List<Club> upClubs = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Club c = new Club("Upper " + i);
            c.setId(w.game.getIdAllocator().nextId());
            w.game.getAllClubs().add(c);
            upClubs.add(c);
        }
        up.getLeagueClubs().addAll(upClubs);
        CompetitionEdition running = new CompetitionEdition();
        running.setId(w.game.getIdAllocator().nextId());
        running.setName("Upper League 1888-89");
        running.setStartDate(START);
        up.getEditions().add(running);
        ReElectionManager votes = new ReElectionManager(application);
        LocalDateTime nextOpening = START.plusYears(1);

        assertTrue(votes.voteMayTakeFrom(w.league, nextOpening), "the league above is still playing: its vote may come");
        running.setFinalStandings(List.of(LeagueStandingRow.of(1, upClubs.get(0))));
        assertFalse(votes.voteMayTakeFrom(w.league, nextOpening), "its season over and no vote: nothing waits");
        assertFalse(votes.voteMayTakeFrom(up, nextOpening), "the league above never waits for the one below");
    }

    @Test
    void aClubTheVoteElectedAwayIsNotTakenBackByTheRollCall() {
        EngineTestWorld w = drawn();
        League up = upper(w);
        Club elected = w.club(0);
        CompetitionEdition last = new CompetitionEdition();
        last.setId(w.game.getIdAllocator().nextId());
        last.setStartDate(START); // the 1888 season, whose meeting elected it
        ReElection vote = new ReElection();
        vote.getElectedIds().add(elected.getId());
        vote.setHeld(true);
        last.setReElection(vote);
        up.getEditions().add(last);
        Leagues.join(w.game, up, elected);

        assertTrue(LeagueRollCall.electedAway(w.game, w.league, elected, START.getYear() + 1),
                "elected at the summer's meeting: the next season's roll call leaves it where the vote put it");
        assertFalse(LeagueRollCall.electedAway(w.game, w.league, elected, START.getYear() + 2),
                "a later season's list may take it back (it was not elected that summer)");
        assertFalse(LeagueRollCall.electedAway(w.game, w.league, w.club(1), START.getYear() + 1),
                "a club still in the division was elected nowhere");
    }
}
