package com.rndmodgames.futtoboru.tables.main;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.FinancialSnapshot;
import com.rndmodgames.futtoboru.engine.finances.FinanceForecast;
import com.rndmodgames.futtoboru.engine.finances.FinanceWords;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-REV3-MONEY (REV3-07, REV3-08): the money words of Home and Finances tell one story. Pure: a hand-built club and
 * game, no database.
 */
class FixRev3MoneyTests {

    private static final LocalDateTime START = LocalDateTime.of(1967, 1, 1, 9, 0);
    private static final LocalDateTime TODAY = LocalDateTime.of(1967, 4, 3, 9, 0);

    /** REV3-07: a week of a big gate reads "within" alone, but the season's wages swallow the takings: Home says so */
    @Test
    void homeReadsTheWagesAsFinancesDoesNotTheLastWeekAlone() {
        SaveGame game = new SaveGame();
        game.setGameStartDate(START);
        game.setGameDate(TODAY);
        Club club = new Club("Talleres");
        club.setId(7L);
        club.setClubBalance(new BigDecimal("1000"));
        FinancialSnapshot week = new FinancialSnapshot(7L, TODAY, new BigDecimal("1000"));
        week.setIncome(new BigDecimal("500"));
        week.setExpenditure(new BigDecimal("300"));
        week.setPlayerWages(new BigDecimal("150"));
        week.setStaffWages(BigDecimal.ZERO);
        club.addFinancialSnapshot(week);
        assertEquals("dashboard_wages_within", HomeDashboard.balanceCue(club).wageKey(), "the last week alone");

        List<ClubExpenses> history = new ArrayList<>();
        for (int w = 0; w < 13; w++) {
            ClubExpenses e = new ClubExpenses(7L, START.plusWeeks(w), START.plusWeeks(w + 1), "WEEKLY");
            e.setPlayerWages(new BigDecimal("180"));
            history.add(e);
        }
        club.setExpensesHistory(history);
        club.setSeasonIncome(new BigDecimal("1200")); // 13 weeks of wages, 2,340, against 1,200 taken
        club.setSeasonExpenditure(new BigDecimal("3000"));

        FinanceWords.WageBill finances = FinanceWords.of(club, FinanceWords.seasonStart(game, null)).wageBill();
        HomeDashboard.BalanceCue home = HomeDashboard.balanceCue(game, club);
        assertEquals(HomeDashboard.wageKeyOf(finances), home.wageKey(), "Home reads the Finances window");
        assertEquals("dashboard_wages_over", home.wageKey(), "Ruinous on Finances, never 'well within' on Home");
    }

    /** REV3-08: "used up in 22 weeks" never sits beside a season forecast that ends with money in hand */
    @Test
    void theRunOutLineAgreesWithTheSeasonForecast() {
        List<FinancialSnapshot> weeks = new ArrayList<>();
        for (int w = 0; w < 8; w++) {
            FinancialSnapshot s = new FinancialSnapshot(1L, START.plusWeeks(w), new BigDecimal(10_000 - 400 * w));
            s.setPeriodType("WEEKLY");
            weeks.add(s);
        }
        BigDecimal balance = new BigDecimal(10_000 - 400 * 7);
        FinanceForecast.Forecast rate = FinanceForecast.of(weeks, balance, new BigDecimal("2000"));
        assertEquals(FinanceForecast.Kind.FACILITY, rate.kind());

        FinanceForecast.Forecast carried = FinanceForecast.agree(rate, new BigDecimal("38077"), 35);
        assertEquals(FinanceForecast.Kind.SEASON_CARRIES, carried.kind(), "the season ends with money in hand");
        assertEquals(FinanceForecast.Kind.FACILITY, FinanceForecast.agree(rate, new BigDecimal("-5000"), 35).kind(),
                "a season that ends overdrawn keeps the run-out line");
        assertEquals(FinanceForecast.Kind.FACILITY, FinanceForecast.agree(rate, new BigDecimal("38077"), 10).kind(),
                "a run-out after the season's end contradicts nothing");

        List<FinancialSnapshot> rising = new ArrayList<>();
        for (int w = 0; w < 8; w++) {
            FinancialSnapshot s = new FinancialSnapshot(1L, START.plusWeeks(w), new BigDecimal(1_000 + 100 * w));
            s.setPeriodType("WEEKLY");
            rising.add(s);
        }
        FinanceForecast.Forecast holds = FinanceForecast.of(rising, new BigDecimal("1700"), null);
        assertEquals(FinanceForecast.Kind.HOLDS, holds.kind());
        assertEquals(FinanceForecast.Kind.SEASON_SHORT, FinanceForecast.agree(holds, new BigDecimal("-8000"), 35).kind(),
                "'the money holds' never sits beside a season that ends in debt");
        assertNotEquals(FinanceForecast.Kind.SEASON_SHORT, FinanceForecast.agree(holds, new BigDecimal("8000"), 35).kind());
    }
}
