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

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;

/** POL-09: the forecast of the League's pools and television money, from last season's payment. */
class DistributionForecastTests {

    private static final LocalDateTime START_1965 = LocalDateTime.of(1965, 8, 1, 0, 0);
    private static final List<LeagueDistributions.Distribution> SERIES = LeagueDistributions.defaults();

    private static Club club() {
        Club c = new Club();
        c.setId(1L);
        c.setClubBalance(new BigDecimal("1000"));
        return c;
    }

    private static void paid(Club c, LocalDateTime at, String books) {
        Shortlists.receiveBooks(c, new BigDecimal(books), at, LeagueDistributions.TAG);
    }

    @Test
    void noLineBeforeThePaymentExistsInHistory() {
        // 1888-89: no distribution in force, whatever the books hold
        assertNull(DistributionForecast.of(club(), "football-league", 1888, LocalDateTime.of(1888, 9, 1, 0, 0), null,
                SERIES, 22));
        // an unknown league has none either
        assertNull(DistributionForecast.of(club(), "no-such-league", 1965, START_1965, null, SERIES, 22));
    }

    @Test
    void lastYearsFigureIsTheEstimate() {
        Club c = club();
        paid(c, LocalDateTime.of(1965, 5, 1, 12, 0), "1000");
        paid(c, LocalDateTime.of(1965, 5, 1, 12, 0), "200"); // a second record of the same day (TV)
        paid(c, LocalDateTime.of(1964, 5, 1, 12, 0), "7"); // an older year is not the last
        DistributionForecast.Forecast f = DistributionForecast.of(c, "football-league", 1965, START_1965,
                LocalDate.of(1966, 6, 4), SERIES, 22);
        assertNotNull(f);
        assertTrue(f.lastYear());
        assertEquals(0, new BigDecimal("1200").compareTo(f.books()));
        assertEquals(LocalDate.of(1966, 6, 4), f.due());
    }

    @Test
    void aPlaceholderWhenThereIsNoHistory() {
        DistributionForecast.Forecast f = DistributionForecast.of(club(), "football-league", 1965, START_1965, null,
                SERIES, 22);
        assertNotNull(f);
        assertFalse(f.lastYear());
        BigDecimal expected = new BigDecimal("245000").divide(new BigDecimal("92"), 2, java.math.RoundingMode.HALF_UP)
                .add(new BigDecimal("5000").divide(new BigDecimal("92"), 2, java.math.RoundingMode.HALF_UP));
        assertEquals(0, expected.compareTo(f.books()));
    }

    @Test
    void goneAfterThePaymentOfThisSeason() {
        League l = new League();
        l.setDataId("football-league");
        l.setLeagueClubs(new ArrayList<>(List.of(club())));
        Club c = l.getLeagueClubs().get(0);
        LeagueDistributions.pay(l, 1965, null, LocalDateTime.of(1966, 5, 1, 12, 0), SERIES, false);
        assertNull(DistributionForecast.of(c, "football-league", 1965, START_1965, null, SERIES, 1));
        // and the next season shows last year's figure again
        DistributionForecast.Forecast f = DistributionForecast.of(c, "football-league", 1966,
                LocalDateTime.of(1966, 8, 1, 0, 0), null, SERIES, 1);
        assertNotNull(f);
        assertTrue(f.lastYear());
    }
}
