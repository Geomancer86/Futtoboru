package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.engine.finances.FinanceWords.HealthWhy;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.tables.finances.FinanceReadout;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/** FIN-WORDS: the finance words + stars, the short £sd style and the today's-value hover. Pure, no game. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class FinanceWordsTests {

    private static BigDecimal d(String s) {
        return new BigDecimal(s);
    }

    @AfterEach
    void reset() {
        GameOptions.reset();
    }

    // ------------------------------------------------------------------ health

    @Test
    void soundWhenTheGateCoversTheWagesWithAReserve() {
        FinanceWords.Health h = FinanceWords.health(d("500"), d("20"), d("300"), d("200")); // 25 weeks
        assertEquals(4, h.band());
        assertEquals(HealthWhy.COVERS, h.why());
        assertEquals("finances_health_4", h.wordKey());
        assertEquals(25, h.weeksInHand(), 1e-9);
    }

    @Test
    void healthAcrossTheBands() {
        assertEquals(1, FinanceWords.health(d("-50"), d("20"), d("100"), d("200")).band(), "in debt and losing");
        assertEquals(HealthWhy.DEBT, FinanceWords.health(d("-50"), d("20"), d("100"), d("200")).why());
        FinanceWords.Health mending = FinanceWords.health(d("-50"), d("20"), d("300"), d("200"));
        assertEquals(2, mending.band());
        assertEquals(HealthWhy.DEBT_MENDING, mending.why());

        FinanceWords.Health thinLosing = FinanceWords.health(d("40"), d("20"), d("100"), d("200")); // 2 weeks
        assertEquals(2, thinLosing.band());
        assertEquals(HealthWhy.SHORT_LOSING, thinLosing.why());

        FinanceWords.Health thinCovering = FinanceWords.health(d("40"), d("20"), d("300"), d("200"));
        assertEquals(3, thinCovering.band(), "a profitable club with little in hand gets by");

        FinanceWords.Health soundLosing = FinanceWords.health(d("500"), d("20"), d("100"), d("200"));
        assertEquals(3, soundLosing.band(), "a reserve, but losing: one word down");
        assertEquals(HealthWhy.LOSING, soundLosing.why());

        FinanceWords.Health wealthy = FinanceWords.health(d("2000"), d("20"), d("300"), d("200")); // 100 weeks
        assertEquals(5, wealthy.band());
        assertEquals(HealthWhy.RESERVE, wealthy.why());
    }

    @Test
    void beforeAnyGateTheWeeksInHandDecide() {
        FinanceWords.Health low = FinanceWords.health(d("40"), d("20"), BigDecimal.ZERO, d("40"));
        assertEquals(2, low.band());
        assertEquals(HealthWhy.WEEKS_LOW, low.why());
        FinanceWords.Health ok = FinanceWords.health(d("300"), d("20"), null, null); // 15 weeks
        assertEquals(4, ok.band());
        assertEquals(HealthWhy.WEEKS_OK, ok.why());
        FinanceWords.Health noCosts = FinanceWords.health(d("10"), BigDecimal.ZERO, null, null);
        assertEquals(5, noCosts.band());
        assertTrue(Double.isInfinite(noCosts.weeksInHand()));
    }

    // ------------------------------------------------------------------ wage bill

    @Test
    void wageBillAcrossTheBands() {
        assertEquals(1, FinanceWords.wageBill(d("95"), d("100")).band());
        assertEquals(2, FinanceWords.wageBill(d("70"), d("100")).band(), "Bentley's 70% is Heavy");
        assertEquals(3, FinanceWords.wageBill(d("45"), d("100")).band());
        assertEquals(4, FinanceWords.wageBill(d("25"), d("100")).band());
        assertEquals(5, FinanceWords.wageBill(d("5"), d("100")).band());
        assertEquals("finances_wagebill_2", FinanceWords.wageBill(d("70"), d("100")).wordKey());
        assertEquals(0.7, FinanceWords.wageBill(d("70"), d("100")).share(), 1e-9);
        FinanceWords.WageBill none = FinanceWords.wageBill(d("70"), BigDecimal.ZERO);
        assertFalse(none.known(), "no takings yet: no opinion");
        assertEquals("finances_wagebill_unknown", none.wordKey());
        assertEquals("finances_wagebill_why_unknown", none.whyKey());
    }

    // ------------------------------------------------------------------ any club, through the same function

    @Test
    void anyClubIsReadFromItsBooks() {
        Club club = new Club("Any Club");
        club.setClubBalance(d("500"));
        club.setSeasonIncome(d("300"));
        club.setSeasonExpenditure(d("200"));
        LocalDateTime start = LocalDateTime.of(1888, 9, 1, 0, 0);
        ClubExpenses old = week(club, start.minusWeeks(10), "999"); // last season: not in the wage bill
        club.getExpensesHistory().add(old);
        for (int w = 0; w < FinanceWords.COST_WEEKS; w++) {
            club.getExpensesHistory().add(week(club, start.plusWeeks(w), "20"));
        }
        FinanceWords.Reading r = FinanceWords.of(club, start);
        assertEquals(4, r.health().band(), "costs are the last weekly books, not last season's");
        assertEquals(HealthWhy.COVERS, r.health().why());
        assertEquals(160.0 / 300.0, r.wageBill().share(), 1e-9, "the season's wages against the takings");
        assertEquals(3, r.wageBill().band());
    }

    private static ClubExpenses week(Club club, LocalDateTime at, String wages) {
        ClubExpenses e = new ClubExpenses(club.getId(), at, at.plusWeeks(1), "WEEKLY");
        e.setPlayerWages(new BigDecimal(wages));
        return e;
    }

    @Test
    void ownBooksShowExactStarsAnotherClubsAStarEitherSide() {
        PerceptionStars.Rating own = FinanceReadout.stars(4, true);
        assertTrue(own.exact());
        assertEquals(8, own.lo());
        PerceptionStars.Rating other = FinanceReadout.stars(4, false);
        assertEquals(6, other.lo());
        assertEquals(10, other.hi());
        assertEquals(PerceptionStars.NONE, FinanceReadout.stars(0, true));
    }

    // ------------------------------------------------------------------ £sd style

    @Test
    void theShortStyleFollowsThePeriodTable() {
        assertEquals("£1/5/6", Money.formatShort(d("1.275")));
        assertEquals("5/6", Money.formatShort(d("0.275")));
        assertEquals("5/-", Money.formatShort(d("0.25")));
        assertEquals("4d", Money.formatShort(d("4").divide(d("240"), 6, java.math.RoundingMode.HALF_UP)));
        assertEquals("£12", Money.formatShort(d("12")));
        assertEquals("£1,234/10/-", Money.formatShort(d("1234.5")));
        assertEquals("£5/0/6", Money.formatShort(d("5.025")));
        assertEquals("-£3/2/6", Money.formatShort(d("-3.125")));
        assertEquals("-", Money.formatShort(BigDecimal.ZERO));
        assertEquals("-", Money.formatShort(null));
        assertEquals("1d", Money.formatShort(d("0.0041")), "rounded to the penny, half up");
    }

    @Test
    void theStyleIsUsedByGameFormatEverywhere() {
        BigDecimal amount = d("3.225"); // £3 4s 6d
        assertEquals(GameOptions.LsdStyle.LEDGER, GameOptions.lsdStyle(), "ledger by default");
        assertEquals("£3 4s 6d", Money.format(amount));
        GameOptions.setLsdStyle(GameOptions.LsdStyle.SHORT);
        assertEquals("£3/4/6", Money.format(amount));
        assertEquals("£3/4/6", com.rndmodgames.localization.GameFormat.money(amount));
        GameOptions.setMoneyFormat(GameOptions.MoneyFormat.DECIMAL);
        assertEquals(Money.formatDecimal(amount), Money.format(amount), "decimal ignores the £sd style");
        assertEquals(d("3.225"), amount, "the stored amount is never touched");
        assertEquals(GameOptions.LsdStyle.SHORT, GameOptions.LsdStyle.parse("short"));
        assertEquals(GameOptions.LsdStyle.LEDGER, GameOptions.LsdStyle.parse("nonsense"));
    }

    // ------------------------------------------------------------------ today's value

    @Test
    void todaysValueIsOffByDefault() {
        assertFalse(GameOptions.DEFAULT_TODAY_VALUE);
        assertFalse(GameOptions.todayValue());
        assertNull(TodayValue.hover(d("100"), 1888), "no hover unless turned on");
    }

    @Test
    void todaysValueWhenOnIsLabelledAnAnachronism() {
        GameOptions.setTodayValue(true);
        assertEquals(150, TodayValue.multiplier(1888), 1e-9);
        assertEquals(d("15000"), TodayValue.of(d("100"), 1888));
        assertTrue(TodayValue.multiplier(1890) < 150 && TodayValue.multiplier(1890) > 148, "a straight line to 1892");
        assertEquals(1, TodayValue.multiplier(2030), 1e-9, "clamped at the table's end");
        String hover = TodayValue.hover(d("100"), 1888);
        assertTrue(hover.contains("£15,000"), hover);
        assertTrue(hover.toLowerCase(java.util.Locale.ROOT).contains("anachronism"), hover);
    }
}
