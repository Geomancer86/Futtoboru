package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.data.TestMatchSeries;
import com.rndmodgames.futtoboru.data.TestMatchTie;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager.Divisions;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * LG-1892f: the test matches after 1892-93 (stubbed era: league.testMatchPairs 3). Hand-built world: a First Division
 * of 16 (clubs 0-15, best first) and a Second of 12 (clubs 16-27, best first), both seasons over on Saturday 15 April
 * 1893; each club has its own ground. The ties are played by hand (a result set on the day, as the day loop would).
 */
@Tag("slow") // D111: 8 s, over the 2 s of a per-merge test
class TestMatchesTests extends BaseTest {

    private static final int FIRST = 16;
    private static final int SECOND = 12;
    private static final LocalDateTime LAST_DAY = LocalDateTime.of(1893, 4, 15, 12, 0);

    private EngineTestWorld world;
    private League second;
    private CompetitionEdition fl92;
    private CompetitionEdition sd92;

    private void build(long seed, int pairs) {
        world = new EngineTestWorld(new Futtoboru(seed), FIRST + SECOND);
        world.league.setName("Football League");
        world.league.setDataId("football-league");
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
        second.setDataId("football-league-second");
        second.setLevel(2);
        second.setRules(CompetitionRules.createHistoricalRules());
        second.setLeagueClubs(new ArrayList<>());
        world.game.getMainAuthority().getLeagues().add(second);
        for (int i = FIRST; i < FIRST + SECOND; i++) {
            Leagues.join(world.game, second, world.club(i));
        }
        rm().setRules(l -> "football-league-second".equals(l.getDataId()) ? ReElectionRule.of(null, l.getDataId())
                : new ReElectionRule(4, 1888, 1900, 7));
        rm().setSizes((l, d) -> null);
        rm().setDivisions((l, d) -> Divisions.NONE);
        rm().setCupHolder(year -> null);
        world.authorityManager.getTestMatches().setPairs((l, d) -> pairs);
        fl92 = season(world.league, "Football League 1892-93", 0, FIRST);
        sd92 = season(second, "Football League Second Division 1892-93", FIRST, SECOND);
        world.game.setGameDate(LAST_DAY);
    }

    private CompetitionEdition season(League league, String name, int from, int size) {
        CompetitionEdition e = new CompetitionEdition();
        e.setId(world.game.getIdAllocator().nextId());
        e.setName(name);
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

    private ReElectionManager rm() {
        return world.authorityManager.getReElectionManager();
    }

    private TestMatches tm() {
        return world.authorityManager.getTestMatches();
    }

    /**
     * Day by day until {@code until}: each test match due that day gets {@code result} (home, away goals) before the
     * day ends, as the day loop plays it, then the next day's authority work runs.
     */
    private void runTo(LocalDate until, Function<Match, int[]> result) {
        world.authorityManager.checkCompetitionsSchedule();
        while (world.game.getGameDate().toLocalDate().isBefore(until)) {
            LocalDate today = world.game.getGameDate().toLocalDate();
            for (Match m : testMatchesOn(today)) {
                int[] score = result.apply(m);
                EngineTestWorld.score(m, score[0], score[1]);
                for (Long id : new Long[] { m.getHomeClubId(), m.getAwayClubId() }) {
                    Club c = world.game.getClubById(id);
                    c.getScheduledMatches().remove(m);
                    c.getPlayedMatches().add(m);
                }
            }
            world.game.setGameDate(world.game.getGameDate().plusDays(1));
            world.authorityManager.checkCompetitionsSchedule();
            assertTrue(Leagues.inTwoLeagues(world.game).isEmpty(), "one league per club");
        }
    }

    private List<Match> testMatchesOn(LocalDate day) {
        List<Match> out = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (Club c : world.clubs) {
            for (Match m : c.getScheduledMatches()) {
                if (m != null && m.isTestMatch() && !Boolean.TRUE.equals(m.getIsPlayed())
                        && m.getMatchDateTime().toLocalDate().equals(day) && seen.add(m.getId())) {
                    out.add(m);
                }
            }
        }
        return out;
    }

    /** The First Division club wins every match. */
    private static int[] firstWins(Match m, TestMatchSeries s) {
        TestMatchTie t = s.tieOf(m.getHomeClubId());
        return t.getFirstClubId().equals(m.getHomeClubId()) ? new int[] { 2, 1 } : new int[] { 1, 2 };
    }

    private List<Message> letters(String type) {
        return world.game.getAllMessages().stream().filter(m -> type.equals(m.getMessageType())).toList();
    }

    private void owner(Club club) {
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(club.getId());
        world.game.setOwner(owner);
    }

    private static CompetitionEdition edition(League league, int year) {
        for (CompetitionEdition e : league.getEditions()) {
            if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == year) {
                return e;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ the ties

    @Test
    void threeTiesFromTheTablesOnOneSaturdayAtNeutralGrounds() {
        build(7, 3);
        world.authorityManager.checkCompetitionsSchedule();
        TestMatchSeries s = fl92.getTestMatches();
        assertNotNull(s, "arranged once both tables are final");
        assertEquals(3, s.getTies().size());
        int[][] pairs = { { 15, 16 }, { 14, 17 }, { 13, 18 } }; // 16th v 1st, 15th v 2nd, 14th v 3rd, as 1893
        int[][] places = { { 16, 1 }, { 15, 2 }, { 14, 3 } };
        Set<String> grounds = new HashSet<>();
        for (int i = 0; i < 3; i++) {
            TestMatchTie t = s.getTies().get(i);
            assertEquals(world.club(pairs[i][0]).getId(), t.getFirstClubId());
            assertEquals(world.club(pairs[i][1]).getId(), t.getSecondClubId());
            assertEquals(places[i][0], t.getFirstPlace());
            assertEquals(places[i][1], t.getSecondPlace());
            Match m = TestMatches.find(world.game, t, t.lastMatchId());
            assertNotNull(m, "in the clubs' fixtures");
            assertTrue(m.isTestMatch());
            assertEquals(Match.CUP_MATCH, m.getMatchType(), "a one-off tie, not a league match");
            assertNull(m.getCompetitionEditionId(), "no cup edition: never a cup bracket");
            assertEquals(LocalDate.of(1893, 4, 22), m.getMatchDateTime().toLocalDate(), "the Saturday after");
            assertEquals(DayOfWeek.SATURDAY, m.getMatchDateTime().getDayOfWeek());
            assertNotNull(m.getVenue(), "a neutral ground");
            assertNotEquals(world.club(pairs[i][0]).getStadium().getDataId(), m.getVenue());
            assertNotEquals(world.club(pairs[i][1]).getStadium().getDataId(), m.getVenue());
            for (int[] p : pairs) {
                assertNotEquals("ground-" + p[0], m.getVenue(), "no playing club's ground");
                assertNotEquals("ground-" + p[1], m.getVenue());
            }
            assertTrue(grounds.add(m.getVenue()), "one tie per ground that day");
            assertTrue(world.game.getClubById(t.getFirstClubId()).getScheduledMatches().contains(m));
            assertTrue(world.game.getClubById(t.getSecondClubId()).getScheduledMatches().contains(m));
        }
        assertEquals(1, letters(TestMatches.MSG_ARRANGED).size(), "everybody reads the ties in the news");
        assertTrue(letters(TestMatches.MSG_FIXTURE).isEmpty(), "no fixture letter: the player's club is not in a tie");
        assertNull(edition(world.league, 1893), "no next season before the ties");
        assertNull(edition(second, 1893));
    }

    @Test
    void theSameSeedGivesTheSameGrounds() {
        build(11, 3);
        world.authorityManager.checkCompetitionsSchedule();
        List<String> a = fl92.getTestMatches().getTies().stream().map(TestMatchTie::getVenue).toList();
        build(11, 3);
        world.authorityManager.checkCompetitionsSchedule();
        List<String> b = fl92.getTestMatches().getTies().stream().map(TestMatchTie::getVenue).toList();
        assertEquals(a, b);
    }

    @Test
    void aDrawIsReplayedAtAnotherNeutralGroundThenDecided() {
        build(7, 3);
        world.authorityManager.checkCompetitionsSchedule();
        TestMatchSeries s = fl92.getTestMatches();
        TestMatchTie first = s.getTies().get(0);
        Match original = TestMatches.find(world.game, first, first.lastMatchId());
        runTo(LocalDate.of(1893, 4, 23), m -> m.getId().equals(original.getId()) ? new int[] { 1, 1 } : firstWins(m, s));
        assertFalse(first.isDecided(), "drawn: not decided");
        assertEquals(2, first.getMatchIds().size(), "a replay");
        Match replay = TestMatches.find(world.game, first, first.lastMatchId());
        assertEquals(LocalDate.of(1893, 4, 27), replay.getMatchDateTime().toLocalDate(), "the Thursday after");
        assertNotEquals(original.getVenue(), replay.getVenue(), "another neutral ground when one is near");
        assertNotNull(replay.getVenue());
        assertEquals(original.getAwayClubId(), replay.getHomeClubId(), "ends swapped");
        assertTrue(s.getTies().get(1).isDecided() && s.getTies().get(2).isDecided());
        assertFalse(s.isApplied(), "the clubs wait for the replay");
        assertEquals(1, letters(TestMatches.MSG_REPLAY).size());

        runTo(LocalDate.of(1893, 4, 28), m -> m.getHomeClubId().equals(first.getSecondClubId()) ? new int[] { 5, 2 }
                : new int[] { 2, 5 });
        assertEquals(first.getSecondClubId(), first.getWinnerId(), "the Second Division club won the replay");
        assertTrue(s.isApplied());
    }

    @Test
    void drawnEveryTimeTheFirstDivisionClubKeepsItsPlace() {
        build(7, 1);
        runTo(LocalDate.of(1893, 5, 20), m -> new int[] { 0, 0 });
        TestMatchTie t = fl92.getTestMatches().getTies().get(0);
        assertEquals(1 + TestMatches.MAX_REPLAYS, t.getMatchIds().size(), "capped replays");
        assertTrue(t.isDecidedByCommittee());
        assertEquals(t.getFirstClubId(), t.getWinnerId());
        assertTrue(Leagues.lists(world.league, world.game.getClubById(t.getFirstClubId())));
    }

    @Test
    void theWinnersSwapDivisionsBeforeTheNextSeasons() {
        build(7, 3);
        world.authorityManager.checkCompetitionsSchedule();
        TestMatchSeries s = fl92.getTestMatches();
        TestMatchTie up = s.getTies().get(0); // the Second's champion beats the First's last
        TestMatchTie stays = s.getTies().get(1);
        runTo(LocalDate.of(1893, 6, 30), m -> up.involves(m.getHomeClubId())
                ? (m.getHomeClubId().equals(up.getSecondClubId()) ? new int[] { 3, 2 } : new int[] { 2, 3 })
                : firstWins(m, s));
        assertTrue(s.isApplied());
        Club promoted = world.game.getClubById(up.getSecondClubId());
        Club relegated = world.game.getClubById(up.getFirstClubId());
        assertTrue(Leagues.lists(world.league, promoted), "the winner plays in the First");
        assertEquals(world.league, promoted.getCurrentLeague());
        assertTrue(Leagues.lists(second, relegated), "the loser goes down");
        assertEquals(second, relegated.getCurrentLeague());
        assertTrue(Leagues.lists(world.league, world.game.getClubById(stays.getFirstClubId())), "a First winner stays");
        assertTrue(Leagues.lists(second, world.game.getClubById(stays.getSecondClubId())));
        assertEquals(FIRST, world.league.getLeagueClubs().size(), "sizes kept");

        CompetitionEdition fl93 = edition(world.league, 1893);
        CompetitionEdition sd93 = edition(second, 1893);
        assertNotNull(fl93, "the First's 1893-94 after the ties");
        assertNotNull(sd93, "the Second's 1893-94 after its meeting");
        assertTrue(fl93.getParticipantClubsIds().contains(promoted.getId()));
        assertFalse(fl93.getParticipantClubsIds().contains(relegated.getId()));
        assertTrue(sd93.getParticipantClubsIds().contains(relegated.getId()));
        assertEquals(1, letters(TestMatches.MSG_DECIDED).size(), "the results in the news");
        String news = letters(TestMatches.MSG_DECIDED).get(0).getPlainTextMessage();
        assertTrue(news.contains(promoted.getName() + " goes up"), news);
    }

    @Test
    void theMeetingsComeAfterTheLastTie() {
        build(7, 3);
        world.authorityManager.checkCompetitionsSchedule();
        TestMatchSeries s = fl92.getTestMatches();
        TestMatchTie first = s.getTies().get(0);
        Long drawn = first.lastMatchId();
        ReElection secondVote = sd92.getReElection();
        assertNotNull(secondVote, "the Second's bottom clubs seek re-election");
        assertEquals(4, secondVote.getRetiringIds().size());
        for (TestMatchTie t : s.getTies()) {
            assertFalse(secondVote.getRetiringIds().contains(t.getSecondClubId()));
        }
        assertTrue(secondVote.getMeeting().toLocalDate().isAfter(LocalDate.of(1893, 4, 22)),
                "moved after the ties' Saturday: " + secondVote.getMeeting());
        runTo(LocalDate.of(1893, 6, 30), m -> m.getId().equals(drawn) ? new int[] { 0, 0 } : firstWins(m, s));
        LocalDate last = TestMatches.lastTieDay(world.game, s);
        assertEquals(LocalDate.of(1893, 4, 27), last, "the replay is the last tie");
        assertTrue(secondVote.isHeld());
        assertTrue(secondVote.getMeeting().toLocalDate().isAfter(last), "meeting " + secondVote.getMeeting()
                + " after the last tie " + last);
    }

    @Test
    void theFirstHoldsNoReElectionForPlacesTheTiesDecide() {
        build(7, 3);
        world.authorityManager.checkCompetitionsSchedule();
        ReElection firstVote = fl92.getReElection();
        if (firstVote != null) {
            for (TestMatchTie t : fl92.getTestMatches().getTies()) {
                assertFalse(firstVote.getRetiringIds().contains(t.getFirstClubId()), "a test-match club seeks no votes");
            }
        }
        assertNull(firstVote, "nothing else to vote on: no First Division meeting");
        assertEquals(3, tm().placesFor(world.league, LocalDate.of(1893, 9, 2)));
        assertEquals(0, tm().placesFor(second, LocalDate.of(1893, 9, 2)), "only the First's places");
    }

    @Test
    void withoutTheEraNothingChanges() {
        build(7, 0);
        runTo(LocalDate.of(1893, 6, 30), m -> new int[] { 1, 0 });
        assertNull(fl92.getTestMatches(), "no test matches");
        assertTrue(letters(TestMatches.MSG_ARRANGED).isEmpty());
        for (Club c : world.clubs) {
            assertTrue(c.getScheduledMatches().stream().noneMatch(Match::isTestMatch));
        }
        ReElection firstVote = fl92.getReElection();
        assertNotNull(firstVote, "the First's bottom four seek re-election as before");
        assertEquals(4, firstVote.getRetiringIds().size());
        assertTrue(firstVote.isHeld());
        assertNotNull(edition(world.league, 1893));
        assertEquals(0, tm().placesFor(world.league, LocalDate.of(1893, 9, 2)));
    }

    @Test
    void noSecondDivisionSeasonNoTies() {
        build(7, 3);
        second.getEditions().clear(); // the Second formed this spring: it has not played the season
        assertEquals(0, tm().pairsAfter(1892));
        world.authorityManager.checkCompetitionsSchedule();
        assertNull(fl92.getTestMatches());
    }

    // ------------------------------------------------------------------------------------------------ letters, save

    @Test
    void thePlayersClubGetsItsFixtureWithWhyThenTheOutcome() {
        build(7, 3);
        Club own = world.club(14); // 15th of the First
        owner(own);
        world.authorityManager.checkCompetitionsSchedule();
        TestMatchSeries s = fl92.getTestMatches();
        List<Message> fixture = letters(TestMatches.MSG_FIXTURE);
        assertEquals(1, fixture.size());
        Message letter = fixture.get(0);
        assertEquals(MessagePriority.URGENT, letter.getPriority());
        String text = letter.getPlainTextMessage();
        assertTrue(text.contains("finished in place 15 of the Football League"), text);
        assertTrue(text.contains(world.club(17).getName()), "names the opponent: " + text);
        assertTrue(text.contains("Ground"), "names the ground: " + text);
        runTo(LocalDate.of(1893, 4, 24), m -> m.getHomeClubId().equals(own.getId()) ? new int[] { 0, 2 }
                : m.getAwayClubId().equals(own.getId()) ? new int[] { 2, 0 } : firstWins(m, s));
        List<Message> outcome = letters(TestMatches.MSG_OUTCOME);
        assertEquals(1, outcome.size());
        assertTrue(outcome.get(0).getPlainTextMessage().contains(own.getName() + " goes down to the Football League Second Division"),
                outcome.get(0).getPlainTextMessage());
        assertTrue(Leagues.lists(second, own));
    }

    @Test
    void theSeriesSurvivesTheSave() throws Exception {
        build(7, 3);
        world.authorityManager.checkCompetitionsSchedule();
        String text = SaveCodec.encode(world.game, "lg1892f", LAST_DAY);
        assertTrue(java.util.regex.Pattern.compile("\"testMatch\"\\s*:\\s*true").matcher(text).find(),
                "the match flag (additive)");
        assertTrue(text.contains("\"testMatches\""), "the series on the season (additive)");
        assertTrue(text.contains("\"firstClubId\""));
    }

    private static final String[] REAL = { "deepdale", "wellington-road", "dudley-road", "ewood-park", "pikes-lane",
            "stoney-lane", "thorneyholme-road", "anfield", "turf-moor", "racecourse-ground", "trent-bridge",
            "victoria-ground", "olive-grove", "bramall-lane", "alexandra-recreation-ground", "muntz-street",
            "cape-hill", "chuckery-ground", "kennington-oval", "abbey-park", "gregory-ground", "hawthorne-road",
            "south-shore-ground", "blue-house-field", "heeley-ground", "recreation-ground", "castle-ground",
            "leamington-road" };

    /** TM-GROUND: clubs 15 and 16 are the Birmingham pair (Muntz Street v Cape Hill); the rest sit on real grounds. */
    private void realGrounds() {
        for (int i = 0; i < world.clubs.size(); i++) {
            world.club(i).getStadium().setDataId(REAL[i]);
        }
    }

    @Test
    void theBirminghamPairPlaysInTheMidlandsNotAtBolton() {
        for (long seed = 1; seed <= 6; seed++) {
            build(seed, 3);
            realGrounds();
            world.authorityManager.checkCompetitionsSchedule();
            TestMatchTie t = fl92.getTestMatches().getTies().get(0);
            assertEquals(world.club(15).getId(), t.getFirstClubId());
            assertEquals(world.club(16).getId(), t.getSecondClubId());
            String v = t.getVenue();
            assertNotEquals("pikes-lane", v);
            assertNotEquals("muntz-street", v, "not the first club's own ground");
            assertNotEquals("cape-hill", v, "not the second club's own ground");
            assertTrue(TestMatches.fair(v, "muntz-street", "cape-hill"), "another town, 15 km or more from both: " + v);
            for (TestMatchTie other : fl92.getTestMatches().getTies()) {
                for (Club c : world.clubs) {
                    if (other.involves(c.getId())) {
                        assertNotEquals(c.getStadium().getDataId(), other.getVenue(), "never a playing club's ground");
                    }
                }
            }
        }
    }

    @Test
    void theNearestGroundForBothIsChosenAndLetterSaysWhy() {
        build(7, 1);
        realGrounds();
        Club own = world.club(15);
        owner(own);
        world.authorityManager.checkCompetitionsSchedule();
        TestMatchTie t = fl92.getTestMatches().getTies().get(0);
        double best = Double.MAX_VALUE;
        for (String g : REAL) {
            if (TestMatches.fair(g, "muntz-street", "cape-hill")) { // TM-NEUTRAL: re-pinned, best fair ground (cost 25.83 km; was 7.18 at West Bromwich/Walsall)
                best = Math.min(best, cost(g));
            }
        }
        assertEquals(best, cost(t.getVenue()), 1e-6, "the nearest to both");
        String text = letters(TestMatches.MSG_FIXTURE).get(0).getPlainTextMessage();
        assertTrue(text.contains("neutral ground at") && text.contains("between the towns of Birmingham and Smethwick"),
                text);
    }

    // ------------------------------------------------------------------------------------------------ TM-NEUTRAL

    @Test
    void bootleAtAnfieldIsRefusedAndAFarGroundIsFair() {
        // Bootle v Halliwell (Bolton): Anfield is a ground of neither club but in Liverpool, 3 km from Bootle
        assertFalse(TestMatches.fair("anfield", "hawthorne-road", "halliwell-road-ground"));
        assertFalse(TestMatches.fair("hawthorne-road", "anfield", "halliwell-road-ground"), "own town");
        assertFalse(TestMatches.fair("pikes-lane", "hawthorne-road", "halliwell-road-ground"), "the other club's town");
        assertFalse(TestMatches.fair("stoney-lane", "muntz-street", "cape-hill"), "West Bromwich is near Birmingham");
        assertTrue(TestMatches.fair("deepdale", "hawthorne-road", "halliwell-road-ground"), "Preston: another town, far");
        assertTrue(TestMatches.fair("victoria-ground", "hawthorne-road", "halliwell-road-ground"));
        assertTrue(TestMatches.fair("unlisted-ground", "hawthorne-road", "halliwell-road-ground"), "no place counts as far");
    }

    @Test
    void neverAGroundWithin15kmOfEitherClubOverSeeds1To6() {
        for (long seed = 1; seed <= 6; seed++) {
            build(seed, 3);
            realGrounds();
            world.authorityManager.checkCompetitionsSchedule();
            for (TestMatchTie t : fl92.getTestMatches().getTies()) {
                String a = world.game.getClubById(t.getFirstClubId()).getStadium().getDataId();
                String b = world.game.getClubById(t.getSecondClubId()).getStadium().getDataId();
                assertTrue(TestMatches.fair(t.getVenue(), a, b), seed + ": " + a + " v " + b + " at " + t.getVenue());
                assertTrue(GroundPlaces.km(t.getVenue(), a) >= 15 && GroundPlaces.km(t.getVenue(), b) >= 15);
            }
        }
    }

    @Test
    void whenNoGroundIsFairTheOldRuleAppliesAndTheLetterSaysSo() {
        build(7, 1);
        String[] near = { "muntz-street", "cape-hill", "stoney-lane", "chuckery-ground" };
        for (int i = 0; i < world.clubs.size(); i++) {
            world.club(i).getStadium().setDataId(near[i % near.length]);
        }
        world.club(15).getStadium().setDataId("muntz-street");
        world.club(16).getStadium().setDataId("cape-hill");
        Club own = world.club(15);
        owner(own);
        world.authorityManager.checkCompetitionsSchedule();
        TestMatchTie t = fl92.getTestMatches().getTies().get(0);
        assertNotNull(t.getVenue(), "the match still has a ground");
        assertNotEquals("muntz-street", t.getVenue());
        assertNotEquals("cape-hill", t.getVenue());
        assertFalse(TestMatches.fair(t.getVenue(), "muntz-street", "cape-hill"));
        String text = letters(TestMatches.MSG_FIXTURE).get(0).getPlainTextMessage();
        assertTrue(text.contains("No ground in another town 15 km or more"), text);
    }

    @Test
    void theFixtureLetterNamesTheFairnessWhenAFairGroundIsPicked() {
        build(7, 1);
        realGrounds();
        owner(world.club(15));
        world.authorityManager.checkCompetitionsSchedule();
        String text = letters(TestMatches.MSG_FIXTURE).get(0).getPlainTextMessage();
        assertTrue(text.contains("in another town than both and at least 15 km"), text);
    }

    private static double cost(String g) {
        double a = GroundPlaces.km(g, "muntz-street");
        double b = GroundPlaces.km(g, "cape-hill");
        return Math.max(a, b) + 0.1 * (a + b);
    }
}
