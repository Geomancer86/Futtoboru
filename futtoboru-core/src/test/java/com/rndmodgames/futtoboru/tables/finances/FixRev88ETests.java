package com.rndmodgames.futtoboru.tables.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.engine.report.MatchReport;
import com.rndmodgames.localization.LanguageModLoader;

/** FIX-REV88-E: the visitors' bare gate entry is not a home friendly (REV88-10); the report's sky (REV88-11). */
class FixRev88ETests {

    @Test
    void aVisitorsGuaranteeEntryIsNotAHomeMatch() {
        Club me = new Club();
        me.setId(1L);
        Match away = new Match();
        away.setId(10L);
        away.setHomeClubId(2L);
        away.setAwayClubId(1L);
        Match home = new Match();
        home.setId(11L);
        home.setHomeClubId(1L);
        home.setAwayClubId(2L);
        me.setPlayedMatches(new ArrayList<>(java.util.List.of(away, home)));
        LocalDateTime d = LocalDateTime.of(1888, 10, 1, 15, 0);
        MatchIncome visitor = new MatchIncome(10L, 1L, BigDecimal.ZERO, 0, d, Match.FRIENDLY_MATCH);
        MatchIncome gate = new MatchIncome(11L, 1L, new BigDecimal("12"), 400, d, Match.FRIENDLY_MATCH);
        assertTrue(FinancesScreenTable.visitorsEntry(me, visitor));
        assertFalse(FinancesScreenTable.visitorsEntry(me, gate));
    }

    @Test
    void theReportSkyFollowsTheForecastCuts() {
        assertEquals("report_weather_fine", MatchReport.skyKey(0.0));
        assertEquals("report_weather_grey", MatchReport.skyKey(0.05));
        assertEquals("report_weather_drizzle", MatchReport.skyKey(0.12));
        assertEquals("report_weather_rain", MatchReport.skyKey(0.4));
    }

    @Test
    void theNewWordsExist() {
        for (String k : new String[] { "gate_sum_basis", "finances_budget_wages_basis", "finances_budget_outside",
                "report_weather_grey_1", "report_weather_drizzle_2" }) {
            assertFalse(LanguageModLoader.getValue(k).isEmpty(), k);
        }
    }
}
