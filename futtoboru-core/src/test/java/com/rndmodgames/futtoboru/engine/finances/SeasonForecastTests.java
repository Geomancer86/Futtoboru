package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

/** GP-11: the season forecast's lines, total (the cup left out), end balance and warning, in the club's own money. */
class SeasonForecastTests {

    private static SeasonForecast.Line line(SeasonForecast.Forecast f, String id) {
        return f.lines().stream().filter(l -> l.id().equals(id)).findFirst().orElseThrow();
    }

    @Test
    void aMidSeason1965ClubAddsUpAndTheCupStaysOut() {
        // 11 home games x 18,400 x 0.30 a head = 60,720; wages 4,000 x 20 weeks; 150 a week dues; 900 running; a fee out and in
        SeasonForecast.Inputs in = new SeasonForecast.Inputs(new BigDecimal("10000"), 20, 11, new BigDecimal("18400"),
                new BigDecimal("0.30"), null, new BigDecimal("4000"), new BigDecimal("150"), new BigDecimal("900"),
                new BigDecimal("5000"), 1, new BigDecimal("2000"), 1, 1, new BigDecimal("7000"));
        SeasonForecast.Forecast f = SeasonForecast.compute(in, Money::formatDecimal);
        assertEquals(0, new BigDecimal("60720.00").compareTo(line(f, "gate").amount()));
        assertEquals(0, new BigDecimal("-80000").compareTo(line(f, "wages").amount()));
        assertEquals(0, new BigDecimal("3000").compareTo(line(f, "dues").amount()));
        assertEquals(0, new BigDecimal("-18000").compareTo(line(f, "running").amount()));
        assertEquals(0, new BigDecimal("-3000").compareTo(line(f, "fees").amount()));
        assertFalse(line(f, "cup").included());
        // 60720 - 80000 + 3000 - 18000 - 3000 = -37280, the cup's 7,000 not in it
        assertEquals(0, new BigDecimal("-37280.00").compareTo(f.total()));
        assertEquals(0, new BigDecimal("-27280.00").compareTo(f.endBalance()));
        assertTrue(f.overdrawn());
        assertEquals("11", line(f, "gate").args().get(0));
        assertEquals("18,400", line(f, "gate").args().get(1));
    }

    @Test
    void an1888ClubReadsInPoundsShillingsAndPenceWithoutCupOrFees() {
        // 6 home games x 2,000 x 6d (0.025 pounds) = 300; wages 20 a week x 10; no dues; no history of running costs
        SeasonForecast.Inputs in = new SeasonForecast.Inputs(new BigDecimal("150"), 10, 6, new BigDecimal("2000"),
                new BigDecimal("0.025"), null, new BigDecimal("20"), BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, 0, BigDecimal.ZERO, 0, 0, null);
        SeasonForecast.Forecast f = SeasonForecast.compute(in, Money::formatSd);
        assertEquals(2, f.lines().size(), "gate and wages only");
        assertEquals("6d", line(f, "gate").args().get(2));
        assertEquals("£20", line(f, "wages").args().get(0));
        assertEquals(0, new BigDecimal("100.000").compareTo(f.total()));
        assertEquals(0, new BigDecimal("250.000").compareTo(f.endBalance()));
        assertFalse(f.overdrawn());
    }

    @Test
    void aClubWithNoGateOnTheBooksUsesTheGuessAndNoHomeGamesMeansNoGateLine() {
        SeasonForecast.Inputs guess = new SeasonForecast.Inputs(BigDecimal.ZERO, 4, 3, null, null,
                new BigDecimal("100"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0,
                BigDecimal.ZERO, 0, 0, null);
        SeasonForecast.Forecast f = SeasonForecast.compute(guess, Money::formatSd);
        assertEquals(0, new BigDecimal("300").compareTo(line(f, "gate_guess").amount()));
        SeasonForecast.Inputs none = new SeasonForecast.Inputs(BigDecimal.ZERO, 4, 0, null, null, null,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0, BigDecimal.ZERO, 0, 0, null);
        assertTrue(SeasonForecast.compute(none, Money::formatSd).lines().isEmpty());
    }

    /** MON-65a: a 1965 club's closing balance, each line's basis mark, transfers so far shown but not added */
    @Test
    void a1965ClubMarksEachRateAndShowsTransfersSoFarOutsideTheTotal() {
        SeasonForecast.Inputs in = new SeasonForecast.Inputs(new BigDecimal("10000"), 20, 11, new BigDecimal("18400"),
                new BigDecimal("0.30"), null, new BigDecimal("4000"), BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, 0, BigDecimal.ZERO, 0, 1, new BigDecimal("7000"), SeasonForecast.BASIS_SOURCED,
                new BigDecimal("-12000"), 2);
        SeasonForecast.Forecast f = SeasonForecast.compute(in, Money::formatDecimal);
        assertEquals(SeasonForecast.BASIS_SOURCED, line(f, "gate").basis());
        assertEquals(SeasonForecast.BASIS_SOURCED, line(f, "cup").basis());
        assertEquals(SeasonForecast.BASIS_BOOKS, line(f, "wages").basis());
        assertFalse(line(f, "paid").included());
        assertEquals(0, new BigDecimal("-12000").compareTo(line(f, "paid").amount()));
        // 60720 - 80000 = -19280; the paid line and the cup are not in it
        assertEquals(0, new BigDecimal("-19280.00").compareTo(f.total()));
        assertEquals(0, new BigDecimal("-9280.00").compareTo(f.endBalance()));
        SeasonForecast.Inputs guess = new SeasonForecast.Inputs(BigDecimal.ZERO, 4, 3, null, null,
                new BigDecimal("100"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0,
                BigDecimal.ZERO, 0, 0, null);
        assertEquals(SeasonForecast.BASIS_PLACEHOLDER, line(SeasonForecast.compute(guess, Money::formatSd), "gate_guess").basis());
    }
}
