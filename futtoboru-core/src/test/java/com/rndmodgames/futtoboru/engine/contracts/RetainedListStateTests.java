package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.PlayerContract;

/** RET-02a: the retained list's state by date, and that only the open list offers an action control. */
class RetainedListStateTests {

    @Test
    void theStateFollowsTheDate() {
        assertEquals(RetainedListState.CLOSED, RetainedListState.of(1888, LocalDate.of(1888, 8, 2)));
        assertEquals(RetainedListState.CLOSED, RetainedListState.of(1888, LocalDate.of(1889, 4, 15)));
        assertEquals(RetainedListState.OPEN, RetainedListState.of(1888, LocalDate.of(1889, 4, 16)));
        assertEquals(RetainedListState.OPEN, RetainedListState.of(1888, LocalDate.of(1889, 4, 30)));
        assertEquals(RetainedListState.SETTLED, RetainedListState.of(1888, LocalDate.of(1889, 5, 1)));
        // after the rollover the running season is 1889: closed again until 16 April 1890
        assertEquals(RetainedListState.CLOSED, RetainedListState.of(1889, LocalDate.of(1889, 5, 1)));
        assertEquals(RetainedListState.CLOSED, RetainedListState.of(1888, null));
    }

    @Test
    void aClosedListOffersNoActionControl() {
        assertFalse(RetainedListState.CLOSED.offersActions());
        assertFalse(RetainedListState.SETTLED.offersActions());
        assertTrue(RetainedListState.OPEN.offersActions());
        // August, where the pre-season letter used to send the player: nothing to press
        assertFalse(RetainedListState.of(1888, LocalDate.of(1888, 8, 15)).offersActions());
    }

    @Test
    void theBannerCountsTheDaysToTheOpening() {
        assertEquals(1, RetainedListState.daysUntilOpen(1888, LocalDate.of(1889, 4, 15)));
        assertEquals(0, RetainedListState.daysUntilOpen(1888, LocalDate.of(1889, 4, 20)));
        assertEquals(0, RetainedListState.daysUntilOpen(1888, LocalDate.of(1889, 5, 3)));
        assertEquals(245, RetainedListState.daysUntilOpen(1888, LocalDate.of(1888, 8, 14)));
    }

    @Test
    void toDecideCountsOnlyTheMenWithNoDecision() {
        PlayerContract undecided = new PlayerContract();
        PlayerContract retained = new PlayerContract();
        retained.setRetain(PlayerContract.Retain.RETAINED);
        PlayerContract released = new PlayerContract();
        released.setRetain(PlayerContract.Retain.NOT_RETAINED);
        PlayerContract waiting = new PlayerContract();
        waiting.setOfferSentDate(LocalDateTime.of(1889, 4, 20, 12, 0));
        PlayerContract accepted = new PlayerContract();
        accepted.setAnswer(PlayerContract.Answer.ACCEPTED);
        assertEquals(1, RetainedListState.toDecide(List.of(undecided, retained, released, waiting, accepted)));
        assertEquals(0, RetainedListState.toDecide(null));
    }

    @Test
    void theYearCostIsThirtyFiveSeasonWeeksAndSeventeenSummerWeeks() {
        PlayerContract c = new PlayerContract();
        c.setWeeklyWage(ContractBand.ofShillings(45));
        c.setSummerWage(ContractBand.ofShillings(20));
        c.setWeeklyExpenses(BigDecimal.ZERO);
        BigDecimal expected = ContractBand.ofShillings(45).multiply(BigDecimal.valueOf(35))
                .add(ContractBand.ofShillings(20).multiply(BigDecimal.valueOf(17)));
        assertEquals(0, expected.compareTo(RetainedListState.yearCost(c)));
        assertEquals(0, BigDecimal.ZERO.compareTo(RetainedListState.yearCost(null)));
    }
}
