package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.AdmissionChoice;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.CommitteeMotion;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.SigningProposal;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.committee.Motions;
import com.rndmodgames.futtoboru.engine.finances.ClubBooksTests;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.finances.Budget;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * MEANS-01 (playtest 5 Dec, D31): the champions Preston of a fresh 1889-90 start had eleven men and every signing
 * struck, as their means (ground 21 pounds a week, bill 19) carried no man. A club short of men may sign up to its
 * minimum, its means read its own price, stature and crowds, and it may ask the committee for more for wages.
 */
class WageReliefTests extends BaseTest {

    private static final LocalDateTime MONDAY = LocalDateTime.of(1889, 5, 6, 0, 0);
    private static final LocalDate DAY = MONDAY.toLocalDate();
    /** a 2-3-5 by its positions, so a squad of eleven or more can field one */
    private static final Position[] ELEVEN = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK,
            Position.HALF_BACK, Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
            Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING };

    /** a club outside the League (band "other": minimum 12), {@code men} amateurs, a year of books */
    private static SaveGame world(int men, double yearResult, BigDecimal balance) {
        SaveGame g = new SaveGame();
        Club c = new Club();
        c.setId(g.getIdAllocator().nextId());
        c.setDataId("witton");
        c.setName("Witton");
        c.setClubBalance(balance);
        g.getAllClubs().add(c);
        g.setGameDate(MONDAY);
        CommitteeManager.ensure(g, c, RandomSource.seeded(3L));
        c.getCommittee().setWageBandPence(300);
        for (int i = 0; i < men; i++) {
            Player p = man(g, "Man" + i, i);
            p.getPerson().setCurrentClubId(c.getId());
            c.getPlayers().add(p);
            PlayerContract k = new PlayerContract(p.getId(), c.getId(), ContractType.AMATEUR);
            k.setId(g.getIdAllocator().nextId());
            k.setSeason(ContractCalendar.seasonOf(DAY));
            k.setStartDate(MONDAY);
            k.setEndDate(ContractCalendar.seasonEnd(k.getSeason()));
            k.setWeeklyExpenses(ContractBand.ofShillings(2));
            k.setIsActive(true);
            c.addPlayerContract(k);
        }
        ClubBooksTests.booked(c, 40, yearResult, 4, 0.3);
        return g;
    }

    private static Player man(SaveGame g, String last, int n) {
        Player p = new Player();
        p.setId(g.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(p.getId());
        person.setName("Jack");
        person.setLastname(last);
        person.setBirthDate(LocalDateTime.of(1864, 3, 1, 0, 0));
        p.setPerson(person);
        p.setPosition(ELEVEN[n % ELEVEN.length]);
        return p;
    }

    private static Club club(SaveGame g) {
        return g.getAllClubs().get(0);
    }

    // ------------------------------------------------------------------------------------------------ rule 1

    @Test
    void aClubUnderItsMinimumIsShortByTheMenAndTheOffersOut() {
        SaveGame g = world(8, 0, new BigDecimal("50"));
        Club c = club(g);
        ContractBand band = ContractManager.bandOf(g, c, ContractCalendar.seasonOf(DAY));
        assertEquals(12, band.getMinimumSquad());
        assertEquals(4, WageRelief.menShort(g, c, band));
        Offer out = new Offer();
        out.setClub(c.getId());
        out.setStatus(Offer.SENT);
        g.getOffers().add(out);
        assertEquals(3, WageRelief.menShort(g, c, band), "an offer out counts as a man coming");
        assertEquals(0, WageRelief.menShort(g, club(world(12, 0, BigDecimal.TEN)), band));
    }

    @Test
    void aShortClubSignsWithinTheBandWhateverItsMeansAndDebt() {
        SaveGame g = world(8, -150, new BigDecimal("-50"));
        Club c = club(g);
        assertEquals(0, BigDecimal.ZERO.compareTo(StartingTerms.engagingMeans(g, c, 1889, DAY)), "books carry nothing");
        Committee.WageDecision d = Committee.approveSigning(g, c, ContractBand.ofShillings(5));
        assertTrue(d.approved(), "short of men: " + d);
        assertFalse(d.voted(), "no vote on the means or the money in hand");
        assertEquals(4, d.shortOfMen());
        assertTrue(Committee.previewSigning(g, c, ContractBand.ofShillings(5)).letShort(), "the form foresees it");
        // paid terms for a man already there add no man: the old vote stands
        assertFalse(Committee.approveTurn(g, c, ContractBand.ofShillings(5)).approved());
        // above the band's season maximum (25s) the leave does not hold
        assertFalse(WageRelief.letsSign(g, c, ContractBand.ofShillings(26), DAY));
        // a full squad is voted on its books as before
        SaveGame full = world(16, -150, new BigDecimal("-50"));
        assertFalse(Committee.approveSigning(full, club(full), ContractBand.ofShillings(5)).approved());
    }

    /**
     * FIX-SOAK4 (soak #136: 18 of 35 clubs in debt by April 1890): a short club with no means engages its men as
     * professionals at the least wage, not at their asking up to the band's maximum.
     */
    @Test
    void aShortClubWithoutMeansEngagesAtTheLeastWageNotHisAsking() {
        // FIX-LINDEBT2: books that still carry a little wage (an eighth of last year's pay, about 10s a week, less than
        // the men's expenses already take); books that carry none engage amateurs (aShortClubWhoseBooksCarryNoWage...)
        SaveGame g = world(8, 25 - 0.875 * ClubBooksTests.paid(4, 0.3), new BigDecimal("-50"));
        Club c = club(g);
        assertFalse(StartingTerms.booksBare(c, 1889, DAY), "the books carry a little wage");
        ContractBand band = new ContractBand();
        band.setStanding("test");
        band.setProfessionalShare(1.0);
        band.setSeasonWageMin(ContractBand.ofShillings(20));
        band.setSeasonWageMax(ContractBand.ofShillings(50));
        band.setSummerWageMin(BigDecimal.ZERO);
        band.setSummerWageMax(BigDecimal.ZERO);
        band.setAmateurExpenses(ContractBand.ofShillings(2));
        band.setMinimumSquad(12);
        band.setSquadSize(16);
        assertTrue(WageRelief.menShort(g, c, band) > 0);
        Player p = man(g, "Short", 3);
        ContractManager.sign(g, c, p, band, 1889, MONDAY, RandomSource.seeded(5L));
        PlayerContract k = null;
        for (PlayerContract x : c.getPlayerContracts()) {
            if (p.getId().equals(x.getPlayerId())) {
                k = x;
            }
        }
        assertNotNull(k);
        assertEquals(ContractType.PROFESSIONAL, k.getContractType(), "short of men: still engaged on paid terms");
        assertEquals(StartingTerms.MIN_WAGE_SHILLINGS, ContractBand.shillings(k.getWeeklyWage()),
                "the books carry nothing: the least wage, not his asking of 20s or more");
    }

    /**
     * FIX-LINDEBT2 (D31): a short club whose last year's books carry no wage at all (a year lost and a debt to pay
     * down) engages the men it lacks as amateurs, expenses only: MEANS-01 rule 1's relief would put a wage on an
     * overdraft the books can never pay back.
     */
    @Test
    void aShortClubWhoseBooksCarryNoWageEngagesAmateurs() {
        SaveGame g = world(8, -150, new BigDecimal("-50"));
        Club c = club(g);
        assertTrue(StartingTerms.booksBare(c, 1889, DAY));
        ContractBand band = new ContractBand();
        band.setStanding("test");
        band.setProfessionalShare(1.0);
        band.setSeasonWageMin(ContractBand.ofShillings(20));
        band.setSeasonWageMax(ContractBand.ofShillings(50));
        band.setSummerWageMin(BigDecimal.ZERO);
        band.setSummerWageMax(BigDecimal.ZERO);
        band.setAmateurExpenses(ContractBand.ofShillings(2));
        band.setMinimumSquad(12);
        band.setSquadSize(16);
        assertTrue(WageRelief.menShort(g, c, band) > 0);
        Player p = man(g, "Bare", 3);
        ContractManager.sign(g, c, p, band, 1889, MONDAY, RandomSource.seeded(5L));
        PlayerContract k = null;
        for (PlayerContract x : c.getPlayerContracts()) {
            if (p.getId().equals(x.getPlayerId())) {
                k = x;
            }
        }
        assertNotNull(k);
        assertEquals(ContractType.AMATEUR, k.getContractType(), "the books carry no wage: an amateur");
        assertEquals(0, BigDecimal.ZERO.compareTo(k.getWeeklyWage()));
        assertEquals(0, band.getAmateurExpenses().compareTo(k.getWeeklyExpenses()));
    }

    @Test
    void theCommitteeKeepsTheCheapestUpToTheMinimumOfAProposal() {
        SaveGame g = world(8, -150, new BigDecimal("-50"));
        Club c = club(g);
        SigningProposal proposal = new SigningProposal();
        proposal.setClub(c.getId());
        proposal.setSeason(ContractCalendar.seasonOf(DAY));
        for (int i = 0; i < 6; i++) {
            Player p = man(g, "Free" + i, i);
            g.getFreeAgents().add(p);
            proposal.getPlayers().add(p.getId());
        }
        Set<Long> struck = ContractManager.unaffordable(g, c, proposal, DAY);
        assertEquals(2, struck.size(), "four men to the minimum of 12 kept, the two beyond it struck: " + struck);
        SaveGame full = world(16, -150, new BigDecimal("-50"));
        SigningProposal more = new SigningProposal();
        more.setClub(club(full).getId());
        more.setSeason(proposal.getSeason());
        Player extra = man(full, "Extra", 0);
        full.getFreeAgents().add(extra);
        more.getPlayers().add(extra.getId());
        assertEquals(1, ContractManager.unaffordable(full, club(full), more, DAY).size(), "a full squad: struck");
    }

    // ------------------------------------------------------------------------------------------------ rule 2

    private static Club ground(int capacity) {
        Club c = new Club();
        c.setId(1L);
        c.setDataId("test");
        Stadium s = new Stadium();
        s.setCapacity(capacity);
        c.setStadium(s);
        return c;
    }

    private static ClubEconomy fourPence() {
        ClubEconomy e = ClubEconomy.defaults(ContractBand.LEAGUE);
        e.setLeagueAdmissionPence(4);
        return e;
    }

    @Test
    void theMeansReadTheClubsOwnPriceAndStature() {
        ClubEconomy economy = fourPence();
        Club plain = ground(10000);
        BigDecimal base = StartingTerms.weeklyMeans(plain, 10000, economy, 11);
        Club dear = ground(10000);
        dear.setAdmissionChoice(new AdmissionChoice());
        dear.getAdmissionChoice().set(Match.LEAGUE_MATCH, 6);
        assertTrue(StartingTerms.weeklyMeans(dear, 10000, economy, 11).compareTo(base) > 0, "a 6d gate: more");
        Club great = ground(10000);
        great.setStature(95.0);
        assertTrue(StartingTerms.weeklyMeans(great, 10000, economy, 11).compareTo(base) > 0, "a great name: more");
        Club parish = ground(10000);
        parish.setStature(5.0);
        assertTrue(StartingTerms.weeklyMeans(parish, 10000, economy, 11).compareTo(base) < 0, "a parish side: less");
    }

    private static void homeGate(Club c, int day, String pounds) {
        Match m = new Match();
        m.setId((long) day);
        m.setHomeClubId(c.getId());
        m.setAwayClubId(99L);
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setIsPlayed(true);
        m.setMatchDateTime(LocalDateTime.of(1889, 1, 1, 15, 0).plusDays(day));
        m.setMatchRevenue(new BigDecimal(pounds));
        c.getPlayedMatches().add(m);
    }

    @Test
    void fourHomeGatesAndTheMeansReadTheClubsOwnCrowds() {
        Club c = ground(10000);
        homeGate(c, 1, "200");
        homeGate(c, 8, "200");
        homeGate(c, 15, "200");
        assertNull(WageRelief.recentHomeGate(c), "three gates are not enough");
        Match away = new Match();
        away.setHomeClubId(99L);
        away.setMatchType(Match.LEAGUE_MATCH);
        away.setIsPlayed(true);
        away.setMatchRevenue(new BigDecimal("900"));
        away.setMatchDateTime(LocalDateTime.of(1889, 2, 1, 15, 0));
        c.getPlayedMatches().add(away);
        assertNull(WageRelief.recentHomeGate(c), "an away gate is not the club's");
        homeGate(c, 22, "400");
        assertEquals(0, new BigDecimal("250").compareTo(WageRelief.recentHomeGate(c)));
        ClubEconomy economy = fourPence();
        BigDecimal means = StartingTerms.weeklyMeans(c, 10000, economy, 11);
        assertEquals(0, StartingTerms.meansOf(new BigDecimal("250"), 11, economy, StartingTerms.yearlyCharges(c))
                .compareTo(means), "the champions' crowds: " + means);
    }

    // ------------------------------------------------------------------------------------------------ rule 3

    private static void generous(Club c, double generosity, int confidence) {
        for (CommitteeMember m : c.getCommittee().getMembers()) {
            m.setGenerosity(generosity);
        }
        c.getCommittee().setConfidence(confidence);
    }

    private static void facility(Club c, String pounds) {
        Budget b = new Budget();
        b.setFacilityLimit(new BigDecimal(pounds));
        c.setBudget(b);
    }

    @Test
    void aCarriedMotionRaisesTheSeasonsMeansOnTheFacility() {
        SaveGame g = world(16, 0, new BigDecimal("50"));
        Club c = club(g);
        assertEquals("motion_means_no_facility", Motions.whyNot(g, c, CommitteeMotion.WAGE_MEANS, MONDAY));
        facility(c, "200");
        assertNull(Motions.whyNot(g, c, CommitteeMotion.WAGE_MEANS, MONDAY));
        generous(c, 1.0, 90);
        BigDecimal before = StartingTerms.engagingMeans(g, c, 1889, DAY);
        assertNotNull(before);
        CommitteeMotion m = Motions.put(g, c, CommitteeMotion.WAGE_MEANS, MONDAY, RandomSource.seeded(1L));
        assertNotNull(m);
        assertTrue(m.isPassed(), "a trusted secretary, open-handed members");
        assertEquals(WageRelief.GRANT_PERCENT, WageRelief.grantPercent(c, 1889));
        assertEquals(0, WageRelief.withGrant(before.subtract(BigDecimal.ZERO), c, 1889)
                .compareTo(StartingTerms.engagingMeans(g, c, 1889, DAY)));
        assertTrue(StartingTerms.engagingMeans(g, c, 1889, DAY).compareTo(before) > 0, "more for wages");
        assertEquals(0, WageRelief.grantPercent(c, 1890), "this season's only");
        assertEquals("motion_this_month", Motions.whyNot(g, c, CommitteeMotion.WAGE_MEANS, MONDAY.plusDays(3)));
        assertNotNull(Motions.put(g, c, CommitteeMotion.WAGE_MEANS, MONDAY.plusMonths(1), RandomSource.seeded(1L)));
        assertEquals(2 * WageRelief.GRANT_PERCENT, WageRelief.grantPercent(c, 1889));
        assertEquals("motion_means_enough", Motions.whyNot(g, c, CommitteeMotion.WAGE_MEANS, MONDAY.plusMonths(2)));
    }

    @Test
    void anUneasyCommitteeRefusesAndGrantsNothing() {
        SaveGame g = world(16, 0, new BigDecimal("50"));
        Club c = club(g);
        facility(c, "200");
        generous(c, 0.0, 10);
        assertEquals("motion_forecast_unlikely", Motions.forecast(g, c, CommitteeMotion.WAGE_MEANS, MONDAY));
        CommitteeMotion m = Motions.put(g, c, CommitteeMotion.WAGE_MEANS, MONDAY, RandomSource.seeded(1L));
        assertFalse(m.isPassed());
        assertEquals(0, WageRelief.grantPercent(c, 1889));
        assertFalse(m.getVotes().isEmpty(), "each man's reason is minuted: the why line");
    }

    @Test
    void anAiSecretaryShortOfWagesAsksByTheSameRule() {
        SaveGame g = world(8, -150, new BigDecimal("50"));
        Club c = club(g);
        facility(c, "200");
        LocalDateTime eighth = LocalDateTime.of(1889, 5, Motions.AI_DAY, 0, 0);
        Motions.aiMonthly(g, eighth, RandomSource.seeded(5L));
        assertTrue(c.getCommittee().getMotions().stream().anyMatch(m -> CommitteeMotion.WAGE_MEANS.equals(m.getKind())),
                "no room for a man at the band's maximum: he asks for more for wages");
    }
}
