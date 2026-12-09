package com.rndmodgames.futtoboru.engine.contracts;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.rndmodgames.futtoboru.data.PlayerContract;

/**
 * RET-02a (docs/design/RETAINED_LIST.md 3): the retained list's state on a day, headless. CLOSED from 1 May to
 * 15 April (the screen is "The men on our books", a read-only register), OPEN from 16 to 30 April (the April business,
 * the only state with action controls), SETTLED after 30 April until the season rolls over (read-only, the answers are
 * final). The screen and the Squad button read it; no control is drawn that the state does not offer.
 */
public enum RetainedListState {
    CLOSED, OPEN, SETTLED;

    /** @return the state on {@code today} for the engagements of season {@code runningSeason} (1888 = 1888-89) */
    public static RetainedListState of(int runningSeason, LocalDate today) {
        return of((com.rndmodgames.futtoboru.data.Club) null, runningSeason, today);
    }

    /** FIX-CAL-COUNTRY: the same for a club's list, on its country's calendar (null = the career's) */
    public static RetainedListState of(com.rndmodgames.futtoboru.data.Club club, int runningSeason, LocalDate today) {
        if (today == null) {
            return CLOSED;
        }
        if (today.isAfter(ContractCalendar.seasonEnd(club, runningSeason).toLocalDate())) {
            return SETTLED;
        }
        return today.isBefore(ContractCalendar.retainedListOpens(club, runningSeason)) ? CLOSED : OPEN;
    }

    /** FIX-CAL-COUNTRY: the days until a club's list opens, on its country's calendar */
    public static long daysUntilOpen(com.rndmodgames.futtoboru.data.Club club, int runningSeason, LocalDate today) {
        if (today == null) {
            return 0;
        }
        return Math.max(0, ChronoUnit.DAYS.between(today, ContractCalendar.retainedListOpens(club, runningSeason)));
    }

    /** @return true only when the list can be changed: Retain, Release, the offer and Send are drawn */
    public boolean offersActions() {
        return this == OPEN;
    }

    /** @return the days from {@code today} until the list opens (0 when open or settled) */
    public static long daysUntilOpen(int runningSeason, LocalDate today) {
        if (today == null) {
            return 0;
        }
        return Math.max(0, ChronoUnit.DAYS.between(today, ContractCalendar.retainedListOpens(runningSeason)));
    }

    /** @return the men still to decide: no decision, no terms with him, no acceptance */
    public static int toDecide(List<PlayerContract> ending) {
        int n = 0;
        if (ending == null) {
            return n;
        }
        for (PlayerContract c : ending) {
            if (c != null && c.getRetain() == null && c.getAnswer() != PlayerContract.Answer.ACCEPTED
                    && !ContractManager.isSentAndWaiting(c)) {
                n++;
            }
        }
        return n;
    }

    /** @return what the engagement costs the club over a year: 35 season weeks (wage and expenses) and 17 summer weeks */
    public static BigDecimal yearCost(PlayerContract c) {
        if (c == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal season = nz(c.getWeeklyWage()).add(nz(c.getWeeklyExpenses()))
                .multiply(BigDecimal.valueOf(ContractCalendar.SEASON_WEEKS));
        return season.add(nz(c.getSummerWage()).multiply(BigDecimal.valueOf(ContractCalendar.SUMMER_WEEKS)));
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }
}
