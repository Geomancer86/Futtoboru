package com.rndmodgames.futtoboru.engine.finances;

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

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Currency;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.committee.CommitteeBodies;

/**
 * ECO-15 (D73): member clubs book their socios' dues monthly, socios follow results, the election risk rises after a
 * bad run; a board club's dividend is capped; an English club before its board date is untouched.
 */
@org.junit.jupiter.api.Tag("slow")
class MemberClubsTests extends BaseTest {

    private static final LocalDate JAN = LocalDate.of(1894, 1, 1);

    @AfterEach
    void noDay() {
        BookMoney.useDay(null);
    }

    private static Club argentine(long id) {
        Club club = new Club("Lomas " + id);
        club.setId(id);
        Country c = new Country();
        c.setDataId("argentina");
        c.setCurrency(new Currency("$", "m$n", new BigDecimal("11.45"), null));
        club.setCountry(c);
        club.setBookCurrency("ars-mn");
        club.setClubBalance(new BigDecimal("1000"));
        ClubCommittee committee = new ClubCommittee();
        committee.setKind(CommitteeBodies.COMISION_DIRECTIVA);
        club.setCommittee(committee);
        club.setStature(50.0);
        return club;
    }

    private static Club english(long id, int year) {
        Club club = new Club("Preston " + id);
        club.setId(id);
        Country c = new Country();
        c.setDataId("england");
        club.setCountry(c);
        club.setBookCurrency(Amount.GBP);
        club.setClubBalance(new BigDecimal("500"));
        ClubCommittee committee = new ClubCommittee();
        committee.setKind(year >= 1900 ? CommitteeBodies.BOARD : CommitteeBodies.MEMBERS_COMMITTEE);
        CommitteeMember m = new CommitteeMember();
        m.setGenerosity(1.0);
        committee.getMembers().add(m);
        club.setCommittee(committee);
        return club;
    }

    /** {@code n} matches in the month before {@code day}, each with the club scoring {@code own} against {@code other} */
    private static void results(Club club, LocalDate day, int n, int own, int other) {
        List<Match> played = new ArrayList<>(club.getPlayedMatches() != null ? club.getPlayedMatches() : List.of());
        for (int i = 0; i < n; i++) {
            Match m = new Match();
            m.setHomeClubId(club.getId());
            m.setAwayClubId(999L);
            m.setHomeGoals(own);
            m.setAwayGoals(other);
            m.setMatchDateTime(day.minusDays(3 + 3L * i).atTime(15, 0));
            played.add(m);
        }
        club.setPlayedMatches(played);
    }

    @Test
    void anArgentineClubsDuesAreBookedMonthly() {
        Club club = argentine(1);
        BigDecimal before = club.getClubBalance();
        assertNotNull(MemberClubs.memberRow(null, club, JAN), "a comision directiva club counts socios");
        assertTrue(MemberClubs.monthly(null, club, JAN));
        assertNotNull(club.getMembership());
        int socios = club.getMembership().getSocios();
        assertEquals(MemberClubs.target(club, MemberClubs.row("argentina", JAN)), socios, "starts at its stature's draw");
        BigDecimal dues = MemberClubs.lastDues(club).getAmount();
        assertTrue(dues.signum() > 0, "dues booked");
        // socios x 24 pence a month, in pesos at the era rate
        BigDecimal expected = BookMoney.toBooks(club, BigDecimal.valueOf(socios * 24L)
                .divide(BigDecimal.valueOf(240), 4, java.math.RoundingMode.HALF_UP)
                .setScale(2, java.math.RoundingMode.HALF_UP), JAN);
        assertEquals(0, expected.compareTo(dues), "dues in the club's book money: " + dues);
        assertEquals(0, before.add(dues).compareTo(club.getClubBalance()), "the balance takes them");
        assertEquals(0, dues.compareTo(club.getMonthIncome()), "the month's income takes them");
        assertEquals(0, dues.compareTo(club.getSeasonIncome()), "the season's income takes them");

        assertFalse(MemberClubs.monthly(null, club, JAN), "once a month");
        assertTrue(MemberClubs.monthly(null, club, JAN.plusMonths(1)));
        assertEquals(2, club.getMembership().getDues().size(), "a ledger line a month");
        assertEquals(0, MemberClubs.duesSince(club, JAN.atStartOfDay()).compareTo(
                dues.add(MemberClubs.lastDues(club).getAmount())));
        assertEquals(0, MemberClubs.duesSince(club, JAN.plusDays(1).atStartOfDay())
                .compareTo(MemberClubs.lastDues(club).getAmount()));
    }

    @Test
    void sociosFollowResults() {
        Club winners = argentine(1);
        Club losers = argentine(2);
        MemberClubs.monthly(null, winners, JAN);
        MemberClubs.monthly(null, losers, JAN);
        int start = winners.getMembership().getSocios();
        assertEquals(start, losers.getMembership().getSocios());
        LocalDate feb = JAN.plusMonths(1);
        results(winners, feb, 4, 3, 0);
        results(losers, feb, 4, 0, 3);
        MemberClubs.monthly(null, winners, feb);
        MemberClubs.monthly(null, losers, feb);
        assertTrue(winners.getMembership().getSocios() > start, "wins bring socios in");
        assertTrue(losers.getMembership().getSocios() < start, "defeats send them away");
        assertTrue(MemberClubs.lastDues(winners).getAmount().compareTo(MemberClubs.lastDues(losers).getAmount()) > 0,
                "dues track success");
    }

    @Test
    void sociosDriftTowardsStature() {
        assertTrue(MemberClubs.nextSocios(100, 200, Double.NaN) > 100);
        assertTrue(MemberClubs.nextSocios(300, 200, Double.NaN) < 300);
        Club big = argentine(1);
        big.setStature(90.0);
        Club small = argentine(2);
        small.setStature(10.0);
        MemberClubs.Row row = MemberClubs.row("argentina", JAN);
        assertTrue(MemberClubs.target(big, row) > MemberClubs.target(small, row));
    }

    @Test
    void electionRiskRisesAfterABadRun() {
        Club club = argentine(1);
        LocalDate day = JAN.plusMonths(1);
        results(club, day, 8, 2, 1);
        MemberClubs.Risk calm = MemberClubs.electionRisk(club, day);
        Club bad = argentine(2);
        results(bad, day, 8, 0, 2);
        MemberClubs.Risk risk = MemberClubs.electionRisk(bad, day);
        assertTrue(risk.points() > calm.points() + 30, calm + " vs " + risk);
        assertEquals("eco15_why_results", risk.whyKey());
        assertEquals("eco15_why_calm", calm.whyKey());
        assertTrue(MemberClubs.riskKey(risk.points()).compareTo(MemberClubs.riskKey(calm.points())) > 0);
        bad.setClubBalance(new BigDecimal("-50"));
        assertTrue(MemberClubs.electionRisk(bad, day).points() > risk.points(), "a treasury in the red adds");
        MemberClubs.monthly(null, bad, day);
        assertEquals(bad.getMembership().getElectionWhy(), "eco15_why_results", "the hook is kept for the career");
        assertTrue(bad.getMembership().getElectionRisk() > 50);
    }

    @Test
    void aBoardClubsDividendIsCapped() {
        LocalDate day = LocalDate.of(1905, 7, 1);
        assertEquals(0, new BigDecimal("5").compareTo(MemberClubs.dividendCap(day)));
        assertEquals(0, new BigDecimal("7.5").compareTo(MemberClubs.dividendCap(LocalDate.of(1925, 7, 1))));
        assertNull(MemberClubs.dividendCap(LocalDate.of(1890, 7, 1)));
        BigDecimal capital = new BigDecimal("2000");
        assertEquals(0, new BigDecimal("100.00").compareTo(MemberClubs.dividend(new BigDecimal("5000"), capital, day)),
                "5% of the capital, not half the profit");
        assertEquals(0, new BigDecimal("40.00").compareTo(MemberClubs.dividend(new BigDecimal("80"), capital, day)),
                "under the cap: half the profit");
        assertEquals(0, MemberClubs.dividend(new BigDecimal("-10"), capital, day).signum(), "no profit, no dividend");

        Club club = english(5, 1905);
        assertTrue(MemberClubs.boardRung(null, club, day.minusMonths(1)));
        MemberClubs.monthly(null, club, day.minusMonths(1)); // sets the year's base
        club.setClubBalance(club.getClubBalance().add(new BigDecimal("4000")));
        MemberClubs.monthly(null, club, day);
        assertEquals(0, new BigDecimal("100.00").compareTo(club.getMembership().getLastDividend()),
                "capped on the default capital: " + club.getMembership().getLastDividend());
        assertEquals(0, new BigDecimal("4400.00").compareTo(club.getClubBalance()));
    }

    @Test
    void directorsLendToABoardClubInTheRed() {
        LocalDate day = LocalDate.of(1905, 10, 1);
        Club club = english(5, 1905);
        club.setClubBalance(new BigDecimal("-100"));
        MemberClubs.monthly(null, club, day);
        assertEquals(0, club.getClubBalance().signum(), "the directors cover the debt");
        assertEquals(0, new BigDecimal("100").compareTo(club.getMembership().getDirectorsLoans()));
        club.setClubBalance(new BigDecimal("300"));
        MemberClubs.monthly(null, club, day.plusMonths(1));
        assertEquals(0, club.getMembership().getDirectorsLoans().signum(), "repaid when the books allow");
        assertEquals(0, new BigDecimal("200").compareTo(club.getClubBalance()));
    }

    @Test
    void anEnglishClubBeforeItsBoardDateIsUntouched() {
        LocalDate day = LocalDate.of(1890, 1, 1);
        Club club = english(6, 1890);
        BigDecimal before = club.getClubBalance();
        assertNull(MemberClubs.memberRow(null, club, day));
        assertFalse(MemberClubs.boardRung(null, club, day));
        assertFalse(MemberClubs.monthly(null, club, day));
        assertNull(club.getMembership());
        assertEquals(before, club.getClubBalance());
    }

    @Test
    void spainPortugalAndWestGermanyHavePlaceholderRows() {
        assertNotNull(MemberClubs.row("spain", LocalDate.of(1965, 1, 1)));
        assertNotNull(MemberClubs.row("portugal", LocalDate.of(1965, 1, 1)));
        assertNotNull(MemberClubs.row("west-germany", LocalDate.of(1965, 1, 1)));
        assertNull(MemberClubs.row("west-germany", LocalDate.of(1948, 1, 1)));
        assertNull(MemberClubs.row("england", LocalDate.of(1965, 1, 1)));
        assertNull(MemberClubs.row("argentina", LocalDate.of(1890, 1, 1)));
    }
}
