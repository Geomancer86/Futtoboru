package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Currency;
import com.rndmodgames.futtoboru.data.ExpectedGate;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.ClubEconomies;
import com.rndmodgames.futtoboru.engine.finances.GateBook;
import com.rndmodgames.futtoboru.engine.finances.GatePrice;

/**
 * FIX-ECORATE: a non-£ club's pound figures reach its books at the dated rate of the day (FxRates), not the 1890s
 * {@code currencyPerPound}; before its money's table starts the era rate holds (an 1893 career is identical). The gate
 * book's forecast charges the very price the sale charges (ECO-12's tables from 1946).
 */
class EcoRateTests extends BaseTest {

    private static final BigDecimal ERA = new BigDecimal("11.45");
    /** 1965: m$n 172 per US$ (exchange_rates.json) x US$ 2.80 per £ */
    private static final BigDecimal RATE_1965 = new BigDecimal("481.6");

    @AfterEach
    void noDay() {
        BookMoney.useDay(null);
    }

    private static Club argentine(Club club) {
        Country c = new Country();
        c.setDataId("argentina");
        c.setCurrency(new Currency("m$n", "ARS", ERA, null));
        club.setCountry(c);
        club.setBookCurrency("ars-mn");
        return club;
    }

    @Test
    void a1965ArgentineClubBooksPoundsAtThe1965Rate() {
        Club club = argentine(new Club("Racing"));
        BookMoney.useDay(LocalDate.of(1965, 6, 6));
        assertEquals(0, RATE_1965.compareTo(BookMoney.rate(club)), "not the 1890s 11.45");
        assertEquals(new BigDecimal("4816.00"), BookMoney.toBooks(club, BigDecimal.TEN));
        assertEquals(0, BigDecimal.TEN.compareTo(BookMoney.toPounds(club, new BigDecimal("4816.00"))));
        club.setClubBalance(new BigDecimal("963.20"));
        assertEquals(0, new BigDecimal("2").compareTo(BookMoney.balancePounds(club)));
        assertEquals(new BigDecimal("963.20"), club.getClubBalance(), "the stored pesos are never rescaled");
    }

    @Test
    void a1965ArgentineGateIsBookedAtThe1965Rate() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = argentine(world.club(0));
        Club away = argentine(world.club(1));
        Match match = world.leagueMatch(home, away);
        match.setMatchDateTime(LocalDateTime.of(1965, 6, 6, 15, 0));
        BookMoney.useDay(LocalDate.of(1965, 6, 6));
        new MatchScheduler(application).bookGateShares(match, home, away, new BigDecimal("10"));
        MatchIncome entry = home.getMatchIncomes().stream().filter(i -> match.getId().equals(i.getMatchId()))
                .findFirst().orElseThrow();
        assertEquals(0, new BigDecimal("481.60").compareTo(entry.getLeagueLevy()), "£1 levy = m$n 481.60 in 1965");

        // the table's m$n gate price comes back as itself through the day's rate
        match.setMatchDateTime(LocalDateTime.of(1966, 5, 1, 15, 0));
        BookMoney.useDay(LocalDate.of(1966, 5, 1));
        BigDecimal pounds = new MatchScheduler(application).ticketPrice(home, match);
        assertEquals(0, new BigDecimal("80.00").compareTo(
                BookMoney.toBooks(home, pounds).setScale(2, RoundingMode.HALF_UP)), "m$n 80 at the gate");
        assertEquals(-1, pounds.compareTo(new BigDecimal("1")), "a pound-sized price, not m$n 80 / 11.45 = £7");
    }

    @Test
    void an1893ArgentineCareerIsIdentical() {
        Club club = argentine(new Club("Lomas"));
        // before the m$n table starts (its first row is 1881-11-05) the era rate holds
        BookMoney.useDay(null);
        BigDecimal undated = BookMoney.toBooks(club, new BigDecimal("12.5"));
        BookMoney.useDay(LocalDate.of(1880, 6, 1));
        assertEquals(0, ERA.compareTo(BookMoney.rate(club)), "before the m$n table starts");
        assertEquals(undated, BookMoney.toBooks(club, new BigDecimal("12.5")));
        // FX-ARG (D82): from 1881 the market rate is the dated row, 5.04 gold pesos a pound x Williams' premium
        // (fx-ars-mn-1891-01-01 = 19.5048, fx-ars-mn-1893-01-01 = 16.3296; fx-ars-mn-1927-08-25 = 11.4544 holds to 1930)
        for (Object[] row : new Object[][] { { LocalDate.of(1891, 3, 1), "19.5048" },
                { LocalDate.of(1893, 4, 15), "16.3296" }, { LocalDate.of(1929, 12, 31), "11.4544" } }) {
            BookMoney.useDay((LocalDate) row[0]);
            assertEquals(0, new BigDecimal((String) row[1]).compareTo(BookMoney.rate(club)), "dated row on " + row[0]);
        }
        assertEquals(0, new BigDecimal("16.3296").compareTo(BookMoney.perPound("argentina", "ars-mn",
                com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getGameData(), LocalDate.of(1893, 1, 1))));
    }

    @Test
    void aPoundClubIsNeverConverted() {
        Club club = new Club("Preston");
        club.setBookCurrency("gbp");
        BookMoney.useDay(LocalDate.of(1965, 6, 6));
        assertNull(BookMoney.rate(club));
        BigDecimal p = new BigDecimal("3.15");
        assertEquals(p, BookMoney.toBooks(club, p));
    }

    @Test
    void theForecastChargesTheSalePriceAfter1946() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Match match = world.leagueMatch(home, world.club(1));
        LocalDate day = LocalDate.of(1965, 10, 2);
        match.setMatchDateTime(day.atTime(15, 0));
        BigDecimal sale = new MatchScheduler(application).ticketPrice(home, match);
        assertEquals(0, new BigDecimal("0.2").compareTo(sale), "the club's own 4s, above the 2s 6d minimum (FIX-GATE65)");
        ClubEconomy economy = ClubEconomies.of(world.game, home, day);
        BigDecimal standing = ClubEconomy.pounds(GatePrice.matchPence(home, economy, match));
        assertEquals(0, standing.compareTo(sale), "FIX-GATE65: the club's own 4s is the sale price");
        assertEquals(0, sale.compareTo(GatePrice.salePounds(home, economy, match, day)));

        ExpectedGate gate = GateBook.forecast(world.game, match, day);
        assertNotNull(gate);
        assertWholeTickets(home, match, gate.getLow(), sale);
        assertWholeTickets(home, match, gate.getHigh(), sale);

        // PRESS-01: a carried motion moves the forecast exactly as it moves the sale
        ClubCommittee committee = new ClubCommittee();
        committee.setAdmissionPercent(200);
        home.setCommittee(committee);
        BigDecimal dearer = new MatchScheduler(application).ticketPrice(home, match);
        assertEquals(0, sale.multiply(BigDecimal.valueOf(2)).compareTo(dearer));
        ExpectedGate doubled = GateBook.forecast(world.game, match, day);
        assertTrue(gate.getHigh().multiply(BigDecimal.valueOf(2)).subtract(doubled.getHigh()).abs().compareTo(new BigDecimal("0.02")) <= 0, "the same crowd at twice the price (a penny of rounding)");
    }

    @Test
    void thePre1946ForecastPriceIsUnchanged() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Match match = world.leagueMatch(home, world.club(1));
        LocalDate day = LocalDate.of(1899, 10, 7);
        match.setMatchDateTime(day.atTime(15, 0));
        ClubEconomy economy = ClubEconomies.of(world.game, home, day);
        BigDecimal old = ClubEconomy.pounds(GatePrice.matchPence(home, economy, match));
        assertEquals(0, old.compareTo(GatePrice.salePounds(home, economy, match, day)));
        assertNull(GatePrice.kindTablePounds(home, economy, Match.LEAGUE_MATCH, false, day), "the panel keeps pence");
    }

    /** FIX-RED-1214: the forecast is net of the gatemen's expected loss (ENGREV-17), so it is some whole crowd's gate through that */
    private static void assertWholeTickets(Club home, Match match, BigDecimal money, BigDecimal price) {
        int capacity = home.getStadium().getCapacity();
        for (int t = 0; t <= capacity; t++) {
            BigDecimal paid = price.multiply(BigDecimal.valueOf(t)).setScale(2, RoundingMode.HALF_UP);
            if (GateBook.counted(home, match, paid, t).compareTo(money) == 0) {
                return;
            }
        }
        org.junit.jupiter.api.Assertions.fail(money + " is no whole crowd's gate at " + price);
    }
}
