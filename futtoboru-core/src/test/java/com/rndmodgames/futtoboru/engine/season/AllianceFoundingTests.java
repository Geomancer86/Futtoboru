package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueFounding;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.AuthorityManager;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.game.Futtoboru;

/**
 * ALL-01b: the Football Alliance's founding by rule on a hand-built world (a 12-club Football League and non-League
 * clubs): who is invited (a club voted out of the League first, League clubs skipped), the player's join / decline /
 * no answer, the ballot for the empty chairs, the lapse below the minimum and the retry next spring, and the first
 * season's fixtures with their own dates.
 */
class AllianceFoundingTests extends BaseTest {

    private static final LocalDateTime OPEN_DAY = LocalDateTime.of(1889, 5, 10, 12, 0);

    private EngineTestWorld world;
    private CompetitionEdition flSeason;

    /** 12 League clubs (0-11, data ids "fl-i"), the rest outside (data ids "nl-i"); club 3 voted out this spring. */
    private void build(long seed, int clubs, boolean votedOut) {
        world = new EngineTestWorld(new Futtoboru(seed), clubs);
        world.league.setDataId("football-league");
        world.league.getLeagueClubs().removeAll(world.clubs.subList(12, clubs));
        for (int i = 0; i < clubs; i++) {
            world.club(i).setDataId((i < 12 ? "fl-" : "nl-") + i);
        }
        flSeason = leagueSeason(1888);
        if (votedOut) {
            ReElection vote = new ReElection();
            vote.setPlaces(4);
            vote.setMeeting(LocalDateTime.of(1889, 4, 28, 0, 0));
            vote.getRetiringIds().add(world.club(3).getId());
            vote.setHeld(true);
            flSeason.setReElection(vote);
            Leagues.leave(world.league, world.club(3));
        }
        world.game.setGameDate(OPEN_DAY);
    }

    private CompetitionEdition leagueSeason(int year) {
        CompetitionEdition e = new CompetitionEdition();
        e.setId(world.game.getIdAllocator().nextId());
        e.setName("Test League " + year);
        e.setStartDate(LocalDateTime.of(year, 9, 8, 0, 0));
        e.getFinalStandings().add(new LeagueStandingRow());
        world.league.getEditions().add(e);
        return e;
    }

    private static FoundingRule rule(List<String> invitations, int chairs, int minimum) {
        return new FoundingRule(FoundingRule.ALLIANCE, "Football Alliance", 2, LocalDate.of(1889, 5, 1), 7, 7, chairs,
                minimum, invitations);
    }

    private AllianceFounding founding(FoundingRule rule) {
        return new AllianceFounding(world.app, world.authorityManager.getReElectionManager(),
                world.engine.getMessageManager(), rule);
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

    /** Opens the invitations today and holds the meeting on its day. */
    private LeagueFounding openAndHold(AllianceFounding f) {
        f.step(world.game.getGameDate());
        LeagueFounding state = world.game.getAllianceFounding();
        assertNotNull(state, "the invitations went out");
        assertTrue(state.isOpen());
        world.game.setGameDate(state.getMeeting().withHour(12));
        f.step(world.game.getGameDate());
        return state;
    }

    @Test
    void theRuleIsReadFromItsClasspathRecord() {
        FoundingRule r = FoundingRule.alliance(null);
        assertNotNull(r);
        assertEquals("football-alliance", r.dataId());
        assertEquals(LocalDate.of(1889, 5, 1), r.from());
        assertEquals(12, r.chairs());
        assertEquals(6, r.minimum());
        assertEquals(12, r.invitations().size());
        assertTrue(r.invitations().contains("sheffield-wednesday"));
    }

    @Test
    void nothingHappensBeforeMayOrBeforeTheLeaguesSeasonHasEnded() {
        build(1888, 24, false);
        FoundingRule r = rule(List.of("nl-12", "nl-13", "nl-14", "nl-15", "nl-16", "nl-17"), 12, 6);
        world.game.setGameDate(LocalDateTime.of(1889, 4, 30, 12, 0));
        founding(r).step(world.game.getGameDate());
        assertNull(world.game.getAllianceFounding(), "not before 1 May 1889");

        flSeason.getFinalStandings().clear(); // the League's season is still being played
        world.game.setGameDate(OPEN_DAY);
        founding(r).step(world.game.getGameDate());
        assertNull(world.game.getAllianceFounding(), "not before the League's season has ended");
    }

    @Test
    void aClubVotedOutOfTheLeagueIsInvitedFirstAndLeagueClubsAreSkipped() {
        build(1888, 24, true);
        // the list names a League club (fl-0, a founder in history that is in the League in this save)
        FoundingRule r = rule(List.of("fl-0", "nl-12", "nl-13", "nl-14", "nl-15", "nl-16", "nl-17"), 12, 6);
        world.game.setGameDate(LocalDateTime.of(1889, 5, 2, 12, 0));
        founding(r).step(world.game.getGameDate());
        assertNull(world.game.getAllianceFounding(), "not before the League's meeting + 7 days (5 May)");

        world.game.setGameDate(OPEN_DAY);
        founding(r).step(world.game.getGameDate());
        LeagueFounding f = world.game.getAllianceFounding();
        assertNotNull(f);
        assertEquals(world.club(3).getId(), f.getInvitedIds().get(0), "the club voted out is asked first");
        assertFalse(f.getInvitedIds().contains(world.club(0).getId()), "a League club is not asked");
        assertEquals(7, f.getInvitedIds().size());
        assertEquals(7, f.getAcceptedIds().size() + f.getDeclinedIds().size(), "every AI club answered");
        assertEquals(1, messages(AllianceFounding.MSG_NEWS).size(), "no owner in the test world: a news line");
    }

    @Test
    void thePlayersClubJoinsWhenItSaysSo() {
        build(1888, 24, false);
        owner(world.club(12));
        FoundingRule r = rule(List.of("nl-12", "nl-13", "nl-14", "nl-15", "nl-16", "nl-17", "nl-18"), 12, 6);
        AllianceFounding f = founding(r);
        f.step(world.game.getGameDate());
        Message letter = messages(AllianceFounding.MSG_INVITATION).get(0);
        assertEquals(MessagePriority.URGENT, letter.getPriority());
        assertTrue(ReplyMarks.awaiting(world.game, letter, OPEN_DAY.toLocalDate()), "the letter needs a reply");
        assertTrue(AllianceFounding.answer(world.game, LeagueFounding.JOIN));
        assertFalse(ReplyMarks.awaiting(world.game, letter, OPEN_DAY.toLocalDate()), "answered");
        assertFalse(AllianceFounding.answer(world.game, LeagueFounding.DECLINE), "one answer");

        LeagueFounding state = world.game.getAllianceFounding();
        world.game.setGameDate(state.getMeeting().withHour(12));
        f.step(world.game.getGameDate());
        League alliance = Leagues.byDataId(world.game, FoundingRule.ALLIANCE);
        assertNotNull(alliance, "founded");
        assertTrue(Leagues.lists(alliance, world.club(12)), "the player's club is a founder");
        assertEquals(alliance, world.club(12).getCurrentLeague());
        assertEquals(MessagePriority.URGENT, messages(AllianceFounding.MSG_FOUNDED).get(0).getPriority());
        assertTrue(Leagues.inTwoLeagues(world.game).isEmpty());
    }

    /**
     * PACK-91 (D31): the player at a club of another country (Linfield in a soak) is not asked to stand for an empty
     * chair and is never balloted in: elected in 1889, the Irish League took it mid-season with its Alliance games.
     */
    @Test
    void thePlayersClubOfAnotherCountryDoesNotStand() {
        build(1888, 40, false);
        com.rndmodgames.futtoboru.data.Country england = new com.rndmodgames.futtoboru.data.Country();
        england.setId(9001L);
        england.setDataId("england");
        com.rndmodgames.futtoboru.data.Country ireland = new com.rndmodgames.futtoboru.data.Country();
        ireland.setId(9002L);
        ireland.setDataId("ireland");
        for (Club c : world.clubs) {
            c.setCountry(england);
        }
        world.club(30).setCountry(ireland);
        owner(world.club(30));
        FoundingRule r = rule(List.of("nl-12", "nl-13", "nl-14", "nl-15", "nl-16"), 12, 6);
        LeagueFounding state = openAndHold(founding(r));
        assertNull(state.getPlayerClubId(), "not asked to stand");
        assertTrue(messages(AllianceFounding.MSG_INVITATION).isEmpty(), "no letter to stand");
        assertFalse(state.getCandidateIds().contains(world.club(30).getId()), "not a candidate");
        assertNull(Leagues.of(world.game, world.club(30)), "in no league");
        assertFalse(state.getCandidateIds().isEmpty(), "the English clubs still stood");
    }

    @Test
    void thePlayersClubStaysOutWhenItDeclinesAndTheCommitteeAcceptsWhenNoAnswerCame() {
        build(1888, 24, false);
        owner(world.club(12));
        FoundingRule r = rule(List.of("nl-12", "nl-13", "nl-14", "nl-15", "nl-16", "nl-17", "nl-18"), 12, 6);
        AllianceFounding f = founding(r);
        f.step(world.game.getGameDate());
        assertTrue(AllianceFounding.answer(world.game, LeagueFounding.DECLINE));
        LeagueFounding state = world.game.getAllianceFounding();
        world.game.setGameDate(state.getMeeting().withHour(12));
        f.step(world.game.getGameDate());
        assertTrue(state.getDeclinedIds().contains(world.club(12).getId()));
        assertNull(Leagues.of(world.game, world.club(12)), "declined: in no league");
        assertFalse(state.getElectedIds().contains(world.club(12).getId()), "and not balloted in");

        build(1888, 24, false);
        owner(world.club(12));
        LeagueFounding silent = openAndHold(founding(r));
        assertEquals(LeagueFounding.JOIN, silent.getPlayerAnswer(), "no answer: the committee accepted");
        assertTrue(Leagues.lists(Leagues.byDataId(world.game, FoundingRule.ALLIANCE), world.club(12)));
        assertTrue(messages(AllianceFounding.MSG_FOUNDED).get(0).getPlainTextMessage().contains("\n"));
    }

    /**
     * Only clubs of the League's country stand for the empty chairs, the player's own club too (the 1888 bot's
     * secretary, moved to Linfield, stood and was elected to the English Alliance, and Linfield then founded the Irish
     * League mid-season with an Alliance record), also when the countries carry no runtime id.
     */
    @Test
    void onlyClubsOfTheLeaguesCountryStandThePlayersOwnClubToo() {
        build(1888, 40, false);
        com.rndmodgames.futtoboru.data.Country england = new com.rndmodgames.futtoboru.data.Country();
        england.setDataId("england");
        com.rndmodgames.futtoboru.data.Country ireland = new com.rndmodgames.futtoboru.data.Country();
        ireland.setDataId("ireland");
        List<Long> irish = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            boolean abroad = i >= 30;
            world.club(i).setCountry(abroad ? ireland : england);
            if (abroad) {
                irish.add(world.club(i).getId());
            }
        }
        owner(world.club(35)); // the player's club is Irish and asks to stand
        FoundingRule r = rule(List.of("nl-12", "nl-13", "nl-14", "nl-15", "nl-16"), 12, 6);
        AllianceFounding founding = founding(r);
        founding.step(world.game.getGameDate());
        LeagueFounding state = world.game.getAllianceFounding();
        assertNotNull(state);
        state.setPlayerAnswer(LeagueFounding.JOIN);
        world.game.setGameDate(state.getMeeting().withHour(12));
        founding.step(world.game.getGameDate());
        assertFalse(state.getCandidateIds().isEmpty(), "English clubs stood");
        for (Long id : irish) {
            assertFalse(state.getCandidateIds().contains(id), "an Irish club stood for the Alliance: " + id);
        }
    }

    @Test
    void theEmptyChairsGoToABallotAmongTheOtherNonLeagueClubs() {
        build(1888, 40, false); // 28 clubs outside the League
        FoundingRule r = rule(List.of("nl-12", "nl-13", "nl-14", "nl-15", "nl-16"), 12, 6);
        LeagueFounding state = openAndHold(founding(r));
        League alliance = Leagues.byDataId(world.game, FoundingRule.ALLIANCE);
        assertNotNull(alliance);
        int empty = 12 - state.getAcceptedIds().size();
        assertTrue(empty >= 7, "at most five accepted, seven or more chairs empty");
        assertFalse(state.getCandidateIds().isEmpty(), "clubs stood for the empty chairs");
        assertEquals(Math.min(empty, state.getCandidateIds().size()), state.getElectedIds().size());
        for (Long id : state.getElectedIds()) {
            assertFalse(state.getInvitedIds().contains(id), "the ballot is among clubs not invited");
            assertTrue(state.getCandidateIds().contains(id));
        }
        assertEquals(state.getAcceptedIds().size() + state.getElectedIds().size(), alliance.getLeagueClubs().size());
        assertTrue(alliance.getLeagueClubs().size() <= 12);
        for (Club c : world.league.getLeagueClubs()) {
            assertFalse(Leagues.lists(alliance, c), "no League club in the Alliance");
        }

        // the same seed gives the same Alliance (seeded answers and votes)
        List<Long> first = new ArrayList<>(state.getElectedIds());
        build(1888, 40, false);
        assertEquals(first, openAndHold(founding(r)).getElectedIds());
    }

    @Test
    void anAmateurClubByStanceNeverStandsForAnEmptyChair() {
        // FIX-ALLIANCE-AM (D31): Corinthians and Old Brightonians (the data's amateur band, amateurs only) never sought
        // league football: they do not stand, so the ballot never fills a chair with them; a professional club still may
        for (long seed = 1888; seed < 1896; seed++) {
            build(seed, 40, false);
            Club corinthians = world.club(20);
            Club oldBoys = world.club(21);
            corinthians.setDataId("corinthians");
            oldBoys.setDataId("old-brightonians");
            FoundingRule r = rule(List.of("nl-12", "nl-13", "nl-14", "nl-15", "nl-16"), 12, 6);
            AllianceFounding founding = founding(r);
            assertFalse(founding.mayStand(corinthians, 1889), "Corinthians stood for the Alliance");
            assertFalse(founding.mayStand(oldBoys, 1889), "Old Brightonians stood for the Alliance");
            assertTrue(founding.mayStand(world.club(22), 1889), "a professional club may stand");
            LeagueFounding state = openAndHold(founding);
            assertFalse(state.getCandidateIds().isEmpty(), "seed " + seed + ": clubs stood");
            for (Club c : List.of(corinthians, oldBoys)) {
                assertFalse(state.getCandidateIds().contains(c.getId()), "seed " + seed + ": " + c.getDataId() + " stood");
                assertFalse(Leagues.lists(Leagues.byDataId(world.game, FoundingRule.ALLIANCE), c),
                        "seed " + seed + ": " + c.getDataId() + " is in the Alliance");
            }
        }
    }

    @Test
    void fewerThanSixClubsLapsesWithALetterAndIsTriedAgainNextSpring() {
        build(1888, 15, false); // only three clubs outside the League
        FoundingRule r = rule(List.of("nl-12", "nl-13", "nl-14"), 12, 6);
        AllianceFounding f = founding(r);
        LeagueFounding state = openAndHold(f);
        assertEquals(LeagueFounding.LAPSED, state.getState());
        assertNull(Leagues.byDataId(world.game, FoundingRule.ALLIANCE), "no Alliance");
        assertEquals(1, messages(AllianceFounding.MSG_LAPSED).size());

        world.game.setGameDate(LocalDateTime.of(1889, 6, 20, 12, 0));
        f.step(world.game.getGameDate());
        assertEquals(1889, world.game.getAllianceFounding().getYear(), "not again this close season");

        leagueSeason(1889); // next spring, after the League's next season
        world.game.setGameDate(LocalDateTime.of(1890, 5, 10, 12, 0));
        f.step(world.game.getGameDate());
        assertEquals(1890, world.game.getAllianceFounding().getYear(), "tried again");
        assertTrue(world.game.getAllianceFounding().isOpen());
    }

    @Test
    void theFirstSeasonHasItsOwnDatesAndFixturesThatCarryItsCompetition() {
        build(1888, 24, true);
        FoundingRule r = rule(List.of("nl-12", "nl-13", "nl-14", "nl-15", "nl-16", "nl-17", "nl-18", "nl-19"), 12,
                6);
        openAndHold(founding(r));
        League alliance = Leagues.byDataId(world.game, FoundingRule.ALLIANCE);
        assertNotNull(alliance);
        assertEquals(2, alliance.getLevel());
        CompetitionEdition first = alliance.getEditions().get(0);
        assertEquals("Football Alliance 1889-90", first.getName());
        LocalDateTime opens = AuthorityManager.nextSeasonStart(1889);
        assertEquals(opens, first.getStartDate());
        Long competitionId = Leagues.competitionIdOf(world.game, alliance);
        assertNotNull(competitionId, "the Alliance has its competition record in the game");
        int n = alliance.getLeagueClubs().size();
        int fixtures = 0;
        for (Club c : alliance.getLeagueClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH) {
                    fixtures++;
                    assertEquals(competitionId, m.getCompetitionId());
                    assertFalse(m.getMatchDateTime().isBefore(opens), "no Alliance match before its season");
                    assertFalse(m.getMatchDateTime().isAfter(first.getEndDate().plusDays(1)), "within its season");
                }
            }
        }
        assertEquals(n * (n - 1) * 2, fixtures, "home and away, each match in both clubs' lists");

        // the authority's daily check neither schedules it twice nor makes a second 1889-90 season
        world.game.setGameDate(world.game.getGameDate().plusDays(1));
        world.authorityManager.checkCompetitionsSchedule();
        assertEquals(1, alliance.getEditions().size());
        int again = 0;
        for (Club c : alliance.getLeagueClubs()) {
            for (Match m : c.getScheduledMatches()) {
                again += m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH ? 1 : 0;
            }
        }
        assertEquals(fixtures, again);

        // founded once: the step does nothing more
        founding(r).step(world.game.getGameDate().plusDays(1));
        assertEquals(1, Leagues.all(world.game).stream().filter(l -> l.getDataId() != null
                && l.getDataId().equals(FoundingRule.ALLIANCE)).count());
    }
}
