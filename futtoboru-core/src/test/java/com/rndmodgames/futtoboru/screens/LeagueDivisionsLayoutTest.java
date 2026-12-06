package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.data.TestMatchSeries;
import com.rndmodgames.futtoboru.data.TestMatchTie;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.SecondDivision;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.competitions.LeagueZones;

/**
 * LG-1892g (D46), headless at 1280x720, on a stubbed 1892 world (two divisions, test-match pairs 3, re-election 4, a
 * series of two ties with a replay and a held meeting with both ballots): the league tables carry their zone marks and
 * the legend, the test-match card is on the league pages and Competitions, History lists the divisions apart with the
 * meeting's ballots and the ties; nothing past the window's edge, no error.
 */
@Tag("slow")
class LeagueDivisionsLayoutTest extends SaveScreenHarness {

    private League first;
    private League second;
    private Club firstClub;
    private Club firstClubB;
    private Club secondClub;
    private Club secondClubB;

    @AfterEach
    void unstub() {
        LeagueZones.stub(null, null);
    }

    private void world() {
        first = Leagues.topOf(game, Leagues.ENGLAND_FL);
        second = new League();
        second.setId(game.getIdAllocator().nextId());
        second.setName("Football League Second Division");
        second.setDataId(SecondDivision.DATA_ID);
        second.setLevel(2);
        second.setRules(CompetitionRules.createHistoricalRules());
        second.setLeagueClubs(new ArrayList<>());
        game.getMainAuthority().getLeagues().add(second);
        List<Club> outside = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            if (outside.size() == 6) {
                break;
            }
            if (c != null && Leagues.of(game, c) == null && c != game.getCurrentClub()) {
                outside.add(c);
            }
        }
        for (Club c : outside) {
            Leagues.join(game, second, c);
        }
        secondClub = outside.get(0);
        secondClubB = outside.get(1);
        List<Club> members = first.getLeagueClubs();
        firstClub = members.get(members.size() - 1);
        firstClubB = members.get(members.size() - 2);
        if (firstClub == game.getCurrentClub() || firstClubB == game.getCurrentClub()) {
            firstClub = members.get(0);
            firstClubB = members.get(1);
        }
        LeagueZones.stub((l, d) -> 3, (l, d) -> 4);

        CompetitionEdition e = first.getEditions().isEmpty() ? new CompetitionEdition() : first.getEditions().get(0);
        if (first.getEditions().isEmpty()) {
            e.setId(game.getIdAllocator().nextId());
            e.setName("Football League 1888-89");
            e.setStartDate(LocalDateTime.of(1888, 9, 8, 0, 0));
            first.getEditions().add(e);
        }
        TestMatchSeries series = new TestMatchSeries(1888);
        series.getTies().add(tie(firstClub, 12, secondClub, 1, true));
        series.getTies().add(tie(firstClubB, 11, secondClubB, 2, false));
        e.setTestMatches(series);

        ReElection vote = new ReElection(); // a meeting with both ballots, held in May
        vote.setPlaces(2);
        vote.setMeeting(LocalDateTime.of(1889, 5, 20, 14, 0));
        vote.getRetiringIds().add(firstClub.getId());
        vote.getRetiringIds().add(firstClubB.getId());
        vote.getApplicantIds().add(secondClub.getId());
        vote.setVotes(new ArrayList<>(List.of(4, 6, 9)));
        vote.setElectedIds(new ArrayList<>(List.of(secondClub.getId(), firstClubB.getId())));
        vote.setSecondPlaces(12);
        vote.setSecondCandidateIds(new ArrayList<>(List.of(firstClub.getId(), secondClubB.getId())));
        vote.setSecondVotes(new ArrayList<>(List.of(3, 7)));
        vote.setSecondElectedIds(new ArrayList<>(List.of(secondClubB.getId())));
        vote.setHeld(true);
        CompetitionEdition meeting = new CompetitionEdition();
        meeting.setId(game.getIdAllocator().nextId());
        meeting.setName("Football League 1887-88");
        meeting.setStartDate(LocalDateTime.of(1887, 9, 8, 0, 0));
        meeting.setReElection(vote);
        first.getEditions().add(0, meeting);
    }

    private TestMatchTie tie(Club firstSide, int firstPlace, Club secondSide, int secondPlace, boolean replayed) {
        TestMatchTie t = new TestMatchTie(firstSide.getId(), firstPlace, secondSide.getId(), secondPlace);
        t.getMatchIds().add(match(firstSide, secondSide, LocalDateTime.of(1889, 4, 20, 15, 0), replayed ? 1 : null).getId());
        if (replayed) {
            t.getMatchIds().add(match(secondSide, firstSide, LocalDateTime.of(1889, 4, 25, 15, 0), null).getId());
        }
        return t;
    }

    private Match match(Club home, Club away, LocalDateTime when, Integer drawnGoals) {
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setMatchType(Match.CUP_MATCH);
        m.setTestMatch(true);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(when);
        if (drawnGoals != null) {
            m.setHomeGoals(drawnGoals);
            m.setAwayGoals(drawnGoals);
            m.setIsPlayed(true);
            home.getPlayedMatches().add(m);
            away.getPlayedMatches().add(m);
        } else {
            m.setIsAccepted(true);
            home.getScheduledMatches().add(m);
            away.getScheduledMatches().add(m);
        }
        return m;
    }

    @Test
    void theFirstDivisionsTableMarksTheTestMatchPlacesAndTheCardListsTheTies() {
        world();
        openScreen(1280, 720);
        screen.menuManager.setSelectedLeague(first);
        open(GameScreenId.LEAGUE_DETAIL);
        String page = text(stage().getRoot());
        assertTrue(page.contains("Marked places:"), page);
        assertTrue(page.contains("test-match places"), page);
        assertFalse(page.contains("re-election places"), "the tests replace the First's re-election: " + page);
        assertTrue(page.contains("Test matches 1888-89"), page);
        assertTrue(page.contains(firstClub.getName() + " (12 of the"), page);
        assertTrue(page.contains("Replay"), "the drawn tie's replay: " + page);
        assertSound("League page, First Division with the test-match zone and card");
    }

    @Test
    void theSecondDivisionsTableMarksBothZones() {
        world();
        openScreen(1280, 720);
        screen.menuManager.setSelectedLeague(second);
        open(GameScreenId.LEAGUE_DETAIL);
        String page = text(stage().getRoot());
        assertTrue(page.contains("test-match places") && page.contains("re-election places"), page);
        assertTrue(page.contains("Test matches 1888-89"), "the card is on the Second's page too: " + page);
        assertSound("League page, Second Division with both zones");
    }

    @Test
    void competitionsShowsTheCardAndBothDivisions() {
        world();
        openScreen(1280, 720);
        open(GameScreenId.COMPETITIONS);
        String page = text(stage().getRoot());
        assertTrue(page.contains("Football League Second Division"), page);
        assertTrue(page.contains("Test matches 1888-89"), page);
        assertSound("Competitions with the test-match card");
    }

    @Test
    void historyKeepsTheDivisionsApartWithTheMeetingsBallotsAndTheTies() {
        world();
        openScreen(1280, 720);
        open(GameScreenId.HISTORY);
        String page = text(stage().getRoot());
        assertTrue(page.contains("Annual meetings"), page);
        assertTrue(page.contains("First ballot, 2 places"), page);
        assertTrue(page.contains("Second ballot, 12 places in the Second Division"), page);
        assertTrue(page.contains(secondClubB.getName() + " (7)"), page);
        assertTrue(page.contains("Test matches 1888-89"), page);
        assertNotNull(first);
        assertSound("History with the meeting's ballots and the test matches");
    }
}
