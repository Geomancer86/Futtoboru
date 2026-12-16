package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ExpectedGate;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;
import com.rndmodgames.futtoboru.engine.discipline.AllianceFines;
import com.rndmodgames.futtoboru.engine.finances.GateBook;
import com.rndmodgames.futtoboru.engine.finances.LeagueGate;
import com.rndmodgames.futtoboru.engine.jobs.ClubHearsay;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ALL-01e: money, men and the committee in the Alliance. The wage band follows the club's league (League, Alliance,
 * other); an Alliance match draws between a League match and a friendly; the committee asks an Alliance club for the
 * top half and an application; hearsay rates an Alliance place below a League one; the AI never books a friendly over
 * an Alliance fixture, and the manager who does has the match put back and is fined once.
 * Hand-built world: clubs 0-3 the League, 4-7 the Alliance, 8-9 outsiders (5,000 grounds).
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class AllianceMoneyTests extends BaseTest {

    private static final LocalDateTime MONDAY = LocalDateTime.of(1889, 9, 2, 12, 0);
    private static final LocalDate SATURDAY = LocalDate.of(1889, 9, 14);

    private EngineTestWorld world;
    private League alliance;

    private void build() {
        world = new EngineTestWorld(new Futtoboru(1889L), 10);
        world.league.setDataId("football-league");
        world.league.setName("Football League");
        world.league.setLevel(1);
        world.league.getLeagueClubs().removeAll(world.clubs.subList(4, 10));
        alliance = new League();
        alliance.setId(world.game.getIdAllocator().nextId());
        alliance.setName("Football Alliance");
        alliance.setDataId(FoundingRule.ALLIANCE);
        alliance.setLevel(2);
        alliance.setRules(CompetitionRules.createHistoricalRules());
        alliance.setLeagueClubs(new ArrayList<>());
        world.game.getMainAuthority().getLeagues().add(alliance);
        for (int i = 4; i < 8; i++) {
            Leagues.join(world.game, alliance, world.club(i));
        }
        for (Club c : world.clubs) {
            c.setClubBalance(new BigDecimal("100"));
        }
        world.game.setGameDate(MONDAY);
    }

    private Match fixture(League league, Club home, Club away, LocalDate day) {
        Match m = new Match();
        m.setId(world.game.getIdAllocator().nextId());
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setCompetitionId(league.getId());
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(day.atTime(15, 0));
        m.setIsAccepted(true);
        home.getScheduledMatches().add(m);
        away.getScheduledMatches().add(m);
        return m;
    }

    private void manage(Club club) {
        Person manager = new Person();
        manager.setId(world.game.getIdAllocator().nextId());
        manager.setCurrentClubId(club.getId());
        world.game.setOwner(manager);
    }

    private List<Message> fines() {
        List<Message> out = new ArrayList<>();
        for (Message m : world.game.getAllMessages()) {
            if (AllianceFines.MSG_FINE.equals(m.getMessageType())) {
                out.add(m);
            }
        }
        return out;
    }

    @Test
    void theWageBandFollowsTheClubsLeague() {
        build();
        int season = 1889;
        assertEquals(ContractBand.LEAGUE, ContractManager.bandOf(world.game, world.club(0), season).getStanding());
        assertEquals(ContractBand.ALLIANCE, ContractManager.bandOf(world.game, world.club(4), season).getStanding());
        assertEquals(ContractBand.OTHER, ContractManager.bandOf(world.game, world.club(8), season).getStanding());
        assertEquals(ContractBand.ALLIANCE, ContractManager.standingOf(world.game, world.club(5), season));

        ContractBand league = ContractManager.bandOf(world.game, world.club(0), season);
        ContractBand mid = ContractManager.bandOf(world.game, world.club(4), season);
        ContractBand other = ContractManager.bandOf(world.game, world.club(8), season);
        assertTrue(other.getSeasonWageMax().compareTo(mid.getSeasonWageMax()) < 0
                && mid.getSeasonWageMax().compareTo(league.getSeasonWageMax()) < 0, "Alliance wages between");
        assertTrue(other.getSeasonWageMin().compareTo(mid.getSeasonWageMin()) < 0
                && mid.getSeasonWageMin().compareTo(league.getSeasonWageMin()) <= 0);
        assertTrue(other.getProfessionalShare() < mid.getProfessionalShare()
                && mid.getProfessionalShare() < league.getProfessionalShare());

        // a club elected to the League takes the League band; one leaving the Alliance the other band
        Leagues.join(world.game, world.league, world.club(4));
        assertEquals(ContractBand.LEAGUE, ContractManager.bandOf(world.game, world.club(4), season).getStanding());
        Leagues.leave(alliance, world.club(5));
        assertEquals(ContractBand.OTHER, ContractManager.bandOf(world.game, world.club(5), season).getStanding());
    }

    @Test
    void anAllianceGateSitsBetweenALeagueGateAndAFriendly() {
        build();
        Match leagueMatch = fixture(world.league, world.club(0), world.club(1), SATURDAY);
        Match allianceMatch = fixture(alliance, world.club(4), world.club(5), SATURDAY);
        assertEquals(1.0, LeagueGate.crowdFactor(world.game, leagueMatch));
        assertEquals(LeagueGate.ALLIANCE_CROWD, LeagueGate.crowdFactor(world.game, allianceMatch));
        assertTrue(LeagueGate.ALLIANCE_CROWD < 1.0);

        LocalDate weekBefore = SATURDAY.minusDays(7);
        ExpectedGate league = GateBook.forecast(world.game, leagueMatch, weekBefore);
        ExpectedGate ally = GateBook.forecast(world.game, allianceMatch, weekBefore);
        ExpectedGate friendly = GateBook.forecastFriendly(world.game, world.club(4), SATURDAY.plusWeeks(1));
        assertNotNull(league);
        assertNotNull(ally);
        assertNotNull(friendly);
        assertTrue(ally.getHigh().compareTo(league.getHigh()) < 0,
                "Alliance " + ally.getHigh() + " below the League " + league.getHigh());
        assertTrue(ally.getHigh().compareTo(friendly.getHigh()) > 0,
                "Alliance " + ally.getHigh() + " above a friendly " + friendly.getHigh());

        // the committee's means of an Alliance club count its Alliance gates (an outsider has no ground limit)
        assertNotNull(StartingTerms.meansOf(world.game, world.club(4), 1889));
        assertNull(StartingTerms.meansOf(world.game, world.club(8), 1889));
    }

    @Test
    void aBigRentedGroundOutsideTheLeaguePaysOnlyTheRentItsGatesBear() {
        build();
        BigDecimal rent = new BigDecimal("200"); // Olive Grove's estimate
        for (int i : new int[] { 0, 4, 8 }) {
            world.club(i).getStadium().setCapacity(10000);
            world.club(i).getStadium().setOwned(false);
            world.club(i).getStadium().setAnnualRent(rent);
        }
        LocalDate day = SATURDAY;
        BigDecimal outsider = com.rndmodgames.futtoboru.engine.finances.GroundRent.annual(world.game, world.club(8), day);
        assertTrue(outsider.signum() > 0 && outsider.compareTo(rent) < 0, "outside any league: " + outsider);
        // four-club leagues here (three home games): the Alliance's gates carry more of it, the League's more still
        BigDecimal ally = com.rndmodgames.futtoboru.engine.finances.GroundRent.annual(world.game, world.club(4), day);
        BigDecimal league = com.rndmodgames.futtoboru.engine.finances.GroundRent.annual(world.game, world.club(0), day);
        assertTrue(ally.compareTo(outsider) > 0, "an Alliance club's gates carry more: " + ally);
        assertTrue(league.compareTo(ally) >= 0 && league.compareTo(rent) <= 0, "a League club's: " + league);
        for (int i = 9; i < 20; i++) { // a twelve-club Alliance: eleven home games carry the whole rent
            Club extra = new Club("Extra " + i);
            extra.setId(world.game.getIdAllocator().nextId());
            world.game.getAllClubs().add(extra);
            Leagues.join(world.game, alliance, extra);
        }
        assertEquals(0, rent.compareTo(com.rndmodgames.futtoboru.engine.finances.GroundRent.annual(world.game,
                world.club(4), day)), "a full Alliance's gates carry the rent");
        world.club(8).getStadium().setOwned(true);
        assertEquals(0, com.rndmodgames.futtoboru.engine.finances.GroundRent.annual(world.game, world.club(8), day)
                .signum(), "an owner pays none");
        world.club(8).getStadium().setOwned(false);
        world.club(8).getStadium().setAnnualRent(new BigDecimal("40"));
        assertEquals(0, new BigDecimal("40").compareTo(com.rndmodgames.futtoboru.engine.finances.GroundRent.annual(
                world.game, world.club(8), day)), "a small rent stands");
    }

    @Test
    void theCommitteeAsksAnAllianceClubForTheTopHalfAndAnApplication() {
        build();
        Club ally = world.club(7);
        Club fl = world.club(3);
        // the smallest club of its league, last the season before: the League asks for any place, the Alliance the top half
        Integer allianceTarget = CommitteeManager.nextTargetPosition(world.game, ally, 4);
        Integer leagueTarget = CommitteeManager.nextTargetPosition(world.game, fl, 4);
        assertEquals(Integer.valueOf(2), allianceTarget, "top half of four");
        assertEquals(Integer.valueOf(4), leagueTarget);

        ClubCommittee c = new ClubCommittee();
        c.setSeasonYear(1889);
        c.setTargetPosition(allianceTarget);
        c.setLeagueSize(4);
        c.setStartBalance(BigDecimal.TEN);
        c.setKeepBalancePositive(true);
        List<String> lines = CommitteeManager.expectationLines(world.game, c, ally);
        assertTrue(lines.stream().anyMatch(l -> l.contains("Football League")), "an application: " + lines);
        List<String> flLines = CommitteeManager.expectationLines(world.game, c, fl);
        assertFalse(flLines.stream().anyMatch(l -> l.contains("apply")), "no application asked of a League club");
    }

    @Test
    void hearsayRatesAnAlliancePlaceBelowALeaguePlace() {
        build();
        for (Club c : world.clubs) {
            c.setMatchesPlayed(6);
        }
        world.club(0).setPoints(12);
        world.club(4).setPoints(12);
        ClubHearsay.Facts fl = ClubHearsay.factsOf(world.game, null, world.club(0));
        ClubHearsay.Facts ally = ClubHearsay.factsOf(world.game, null, world.club(4));
        assertEquals(1, fl.leagueLevel());
        assertEquals(2, ally.leagueLevel());
        assertEquals(fl.leaguePosition(), ally.leaguePosition());
        assertTrue(ClubHearsay.of(ally).centre() < ClubHearsay.of(fl).centre(), "the Alliance leader below the League's");
    }

    @Test
    void aManagerWhoBooksAFriendlyOverHisAllianceFixtureIsFinedOnceAndTheMatchIsPutBack() {
        build();
        Club own = world.club(4);
        Club rival = world.club(5);
        Club guests = world.club(8);
        manage(own);
        Match fixture = fixture(alliance, own, rival, SATURDAY);
        fixture(alliance, world.club(6), world.club(7), SATURDAY);
        FriendlyArranger arranger = new FriendlyArranger(world.app, 1.0);
        // an AI Alliance club is engaged that day; the manager may still book, warned on the form
        assertEquals(FriendlyArranger.Reason.OWN_ENGAGED, arranger.check(world.club(6), guests, SATURDAY));
        assertEquals(FriendlyArranger.Reason.NONE, arranger.check(own, guests, SATURDAY));
        assertEquals(fixture, arranger.allianceClashOn(own, SATURDAY));
        BigDecimal before = own.getClubBalance();

        Match friendly = arranger.propose(own, guests, SATURDAY, true);
        assertNotNull(friendly);
        world.game.setGameDate(MONDAY.plusDays(1));
        assertEquals(FriendlyArranger.Reason.NONE, arranger.answerProposals(own).get(friendly.getId()));
        for (int d = 0; d < 3; d++) { // the daily check, every club, a few days
            for (Club c : world.clubs) {
                arranger.cancelClashes(c);
            }
            world.game.setGameDate(world.game.getGameDate().plusDays(1));
        }

        assertTrue(own.getScheduledMatches().contains(friendly), "the friendly stands");
        assertEquals(SATURDAY.plusWeeks(1), fixture.getMatchDateTime().toLocalDate(), "the Alliance match put back");
        assertEquals(1, fines().size(), "one letter");
        assertEquals(0, before.subtract(AllianceFines.CLASH_FINE).compareTo(own.getClubBalance()),
                "fined once: " + before + " -> " + own.getClubBalance());
        assertEquals(0, rival.getClubBalance().compareTo(before), "the other Alliance club is not fined");
    }

    @Test
    void aFriendlyAgreedBeforeTheFixtureListIsCalledOffWithoutAFine() {
        build();
        Club own = world.club(4);
        Club guests = world.club(8);
        manage(own);
        Match friendly = new Match();
        friendly.setId(world.game.getIdAllocator().nextId());
        friendly.setMatchType(Match.FRIENDLY_MATCH);
        friendly.setHomeClubId(own.getId());
        friendly.setAwayClubId(guests.getId());
        friendly.setMatchDateTime(SATURDAY.atTime(15, 0));
        friendly.setIsAccepted(true);
        own.getScheduledMatches().add(friendly);
        guests.getScheduledMatches().add(friendly);
        Match fixture = fixture(alliance, own, world.club(5), SATURDAY); // the list came out after
        BigDecimal before = own.getClubBalance();

        new FriendlyArranger(world.app, 1.0).cancelClashes(own);

        assertFalse(own.getScheduledMatches().contains(friendly), "called off");
        assertEquals(SATURDAY, fixture.getMatchDateTime().toLocalDate());
        assertTrue(fines().isEmpty());
        assertEquals(0, before.compareTo(own.getClubBalance()));
    }

    @Test
    void aiClubsNeverBookAFriendlyOverAnAllianceFixture() {
        SaveGame game = NewGameFixture.newGame(application);
        League fl = Leagues.topOf(game, "england-fl");
        League ally = new League();
        ally.setId(game.getIdAllocator().nextId());
        ally.setName("Football Alliance");
        ally.setDataId(FoundingRule.ALLIANCE);
        ally.setLevel(2);
        ally.setRules(CompetitionRules.createHistoricalRules());
        ally.setLeagueClubs(new ArrayList<>());
        game.getMainAuthority().getLeagues().add(ally);
        List<Club> members = new ArrayList<>();
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (members.size() < 8 && !Leagues.lists(fl, c) && c != game.getCurrentClub() && c.getStadium() != null
                    && c.getPlayers().size() >= 11) {
                Leagues.join(game, ally, c);
                members.add(c);
            }
        }
        assertEquals(8, members.size());
        LocalDate monday = LocalDate.of(1888, 9, 3);
        LocalDate day = monday.plusDays(12);
        for (int i = 0; i < members.size(); i += 2) {
            Match m = new Match();
            m.setId(game.getIdAllocator().nextId());
            m.setMatchType(Match.LEAGUE_MATCH);
            m.setCompetitionId(ally.getId());
            m.setHomeClubId(members.get(i).getId());
            m.setAwayClubId(members.get(i + 1).getId());
            m.setMatchDateTime(day.atTime(15, 0));
            members.get(i).getScheduledMatches().add(m);
            members.get(i + 1).getScheduledMatches().add(m);
        }
        game.setGameDate(monday.atStartOfDay());
        List<Match> fixed = new FriendlyArranger(application).arrangeAiFriendlies();
        assertFalse(fixed.isEmpty(), "the free clubs still book friendlies");
        for (Match f : fixed) {
            for (Club c : members) {
                assertFalse(c.getId().equals(f.getHomeClubId()) || c.getId().equals(f.getAwayClubId()),
                        c.getName() + " booked a friendly over its Alliance fixture");
            }
        }
        for (Club c : members) {
            assertTrue(c.getProposedMatches().stream().noneMatch(m -> m.getMatchDateTime() != null
                    && day.equals(m.getMatchDateTime().toLocalDate())), "no invitation out either");
        }
    }
}
