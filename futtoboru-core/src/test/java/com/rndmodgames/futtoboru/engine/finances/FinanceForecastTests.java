package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.FinancialSnapshot;

/** FIN-02: how long the money lasts at the rate of the last weekly snapshots. */
class FinanceForecastTests {

    private static List<FinancialSnapshot> weeks(int... balances) {
        List<FinancialSnapshot> out = new ArrayList<>();
        LocalDateTime d = LocalDateTime.of(1888, 9, 1, 12, 0);
        for (int i = 0; i < balances.length; i++) {
            FinancialSnapshot s = new FinancialSnapshot(1L, d.plusWeeks(i), BigDecimal.valueOf(balances[i]));
            s.setPeriodType("WEEKLY");
            out.add(s);
        }
        return out;
    }

    @Test
    void theFacilityIsUsedUpInAboutSevenWeeks() {
        // falling 10 a week; 20 in hand and a facility of 50: 70 / 10 = 7 weeks
        FinanceForecast.Forecast f = FinanceForecast.of(weeks(60, 50, 40, 30, 20), BigDecimal.valueOf(20),
                BigDecimal.valueOf(50));
        assertEquals(FinanceForecast.Kind.FACILITY, f.kind());
        assertEquals(7, f.weeks());
        assertEquals(0, new BigDecimal("-10").compareTo(f.weeklyRate()));
        assertEquals(5, f.recent().size());
    }

    @Test
    void withoutAFacilityTheBalanceRunsOut() {
        FinanceForecast.Forecast f = FinanceForecast.of(weeks(60, 50, 40), BigDecimal.valueOf(40), null);
        assertEquals(FinanceForecast.Kind.BALANCE, f.kind());
        assertEquals(4, f.weeks());
    }

    @Test
    void risingOrSpentOrTooEarly() {
        assertEquals(FinanceForecast.Kind.HOLDS,
                FinanceForecast.of(weeks(10, 20, 30), BigDecimal.valueOf(30), BigDecimal.TEN).kind());
        assertEquals(FinanceForecast.Kind.SPENT,
                FinanceForecast.of(weeks(0, -40), BigDecimal.valueOf(-60), BigDecimal.valueOf(50)).kind());
        assertEquals(FinanceForecast.Kind.UNKNOWN,
                FinanceForecast.of(weeks(30), BigDecimal.valueOf(30), BigDecimal.TEN).kind());
        assertEquals(FinanceForecast.Kind.HOLDS,
                FinanceForecast.of(weeks(1000, 999), BigDecimal.valueOf(999), null).kind(), "past the horizon");
    }

    @Test
    void onlyTheLastSixAreListedAndTheRateUsesTheLastEight() {
        FinanceForecast.Forecast f = FinanceForecast.of(weeks(500, 400, 90, 80, 70, 60, 50, 40, 30, 20),
                BigDecimal.valueOf(20), BigDecimal.valueOf(100));
        assertEquals(FinanceForecast.LISTED, f.recent().size());
        assertEquals(0, new BigDecimal("-10").compareTo(f.weeklyRate()), "the old fall is out of the window");
        assertEquals(12, f.weeks());
    }
}
