package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.localization.LanguageModLoader;

/** FIX-REV88-09b: the wage bill against the committee's budget in words and stars; the gate line's sum is the takings. */
class FixRev88NineBTests extends BaseTest {

    @Test
    void aBillAboveTheBudgetIsSaidInWordsAndStars() {
        WageBudget w = new WageBudget(new BigDecimal("7.45"), new BigDecimal("19.6"));
        assertTrue(w.over());
        assertEquals(0, new BigDecimal("12.15").compareTo(w.overBy()));
        assertEquals(1, w.keeping()); // 7.45 / 19.6 = 0.38: far beyond
        String line = w.keepingLine(new Club());
        assertTrue(line.contains("over the committee's budget by"), line);
        assertTrue(line.contains(LanguageModLoader.getValue("wage_keeping_1")), line);
    }

    @Test
    void aBillWithinTheBudgetSaysSo() {
        WageBudget w = new WageBudget(new BigDecimal("20"), new BigDecimal("19.6"));
        assertFalse(w.over());
        assertEquals(5, w.keeping());
        assertTrue(w.keepingLine(new Club()).contains("within the committee's budget"));
        assertEquals(null, new WageBudget(null, new BigDecimal("5")).keepingLine(new Club()));
    }

    @Test
    void theGateLineIsTheTakingsAndNotHeadsTimesPrice() {
        // 7,422 heads at 4d (1/60 of a pound) would make 123.7 a match; the books took 108.3
        SeasonForecast.Inputs in = new SeasonForecast.Inputs(BigDecimal.ZERO, 10, 4, new BigDecimal("7422"),
                new BigDecimal("0.0166667"), null, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                0, BigDecimal.ZERO, 0, 0, null, SeasonForecast.BASIS_SOURCED, BigDecimal.ZERO, 0,
                new BigDecimal("108.30"));
        SeasonForecast.Forecast f = SeasonForecast.compute(in, Money::formatDecimal);
        SeasonForecast.Line gate = f.lines().get(0);
        assertEquals(0, new BigDecimal("433.20").compareTo(gate.amount()));
        assertEquals(4, gate.args().size());
        String why = LanguageModLoader.format("finances_season_gate_why",
                java.util.stream.Stream.concat(gate.args().stream(), java.util.stream.Stream.of("gross, before the visitors' share",
                        ", season-ticket holders having paid beforehand")).toArray());
        assertTrue(why.contains(gate.args().get(3)) && why.contains("gross") && why.contains("season-ticket"), why);
    }
}
