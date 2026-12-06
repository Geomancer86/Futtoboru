package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.committee.CommitteeBodies;

/**
 * FIX-DUES (D31): ECO-15's monthly socio dues replace the weekly members' subscriptions for every club MemberClubs
 * counts socios for, from the day its country's row is in force; an English members' club keeps its subscriptions.
 */
class MemberDuesReplaceSubscriptionsTests extends BaseTest {

    private static final LocalDateTime OCT_1894 = LocalDateTime.of(1894, 10, 1, 0, 0);
    private static final LocalDateTime OCT_1890 = LocalDateTime.of(1890, 10, 6, 0, 0);

    @AfterEach
    void noDay() {
        BookMoney.useDay(null);
    }

    private static Club club(long id, String country, String kind) {
        Club club = new Club("Club " + id);
        club.setId(id);
        Country c = new Country();
        c.setDataId(country);
        club.setCountry(c);
        club.setBookCurrency(Amount.GBP);
        club.setClubBalance(new BigDecimal("500"));
        ClubCommittee committee = new ClubCommittee();
        committee.setKind(kind);
        club.setCommittee(committee);
        club.setStature(50.0);
        return club;
    }

    @Test
    void anArgentineMemberClubBooksDuesAndNoWeeklySubscription() {
        Club lomas = club(1, "argentina", CommitteeBodies.COMISION_DIRECTIVA);
        ExpenseCalculator calc = new ExpenseCalculator(application);

        // before Argentina's member row (1891) the club still takes the old subscriptions
        assertNull(MemberClubs.memberRow(null, lomas, OCT_1890.toLocalDate()));
        ClubExpenses before = calc.calculateWeeklyExpenses(lomas, OCT_1890);
        assertTrue(before.getSubscriptions().signum() > 0, "subscriptions before the row: " + before.getSubscriptions());

        // once MemberClubs counts its socios: dues monthly, no weekly subscription
        assertNotNull(MemberClubs.memberRow(null, lomas, OCT_1894.toLocalDate()));
        assertEquals(0, calc.calculateWeeklyExpenses(lomas, OCT_1894).getSubscriptions().signum());
        assertTrue(MemberClubs.monthly(null, lomas, LocalDate.of(1894, 10, 1)));
        assertTrue(MemberClubs.lastDues(lomas).getAmount().signum() > 0, "dues booked");
    }

    @Test
    void anEnglishMembersClubBefore1900StillBooksSubscriptions() {
        Club preston = club(2, "england", CommitteeBodies.MEMBERS_COMMITTEE);
        assertNull(MemberClubs.memberRow(null, preston, OCT_1894.toLocalDate()));
        ClubExpenses week = new ExpenseCalculator(application).calculateWeeklyExpenses(preston, OCT_1894);
        assertTrue(week.getSubscriptions().signum() > 0, "subscriptions kept: " + week.getSubscriptions());
        assertFalse(MemberClubs.monthly(null, preston, LocalDate.of(1894, 10, 1)), "no dues");
    }
}
