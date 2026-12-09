package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Currency;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.finances.AdmissionTables;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.ClubEconomies;
import com.rndmodgames.futtoboru.engine.finances.GatePrice;

/**
 * ECO-12 (D73, ECONOMY_1965): the post-war admission tables (England, Scotland, Argentina), the visitors' share and
 * the League levy as rule money. Before 1946 nothing changes.
 */
class AdmissionTablesTests extends BaseTest {

    private static final BigDecimal PESOS_PER_POUND = new BigDecimal("11.45");

    private static BigDecimal price(String country, LocalDate day) {
        AdmissionTables.Price p = AdmissionTables.priceOn(country, day);
        assertNotNull(p, country + " " + day);
        return p.price();
    }

    @Test
    void eachCountrysPriceIsInRangeEveryYearAndNeverFalls() {
        BigDecimal england = BigDecimal.ZERO;
        BigDecimal scotland = BigDecimal.ZERO;
        BigDecimal argentina = BigDecimal.ZERO;
        for (int year = 1946; year <= 1966; year++) {
            LocalDate autumn = LocalDate.of(year, 10, 1);
            BigDecimal e = price("england", autumn);
            BigDecimal s = price("scotland", autumn);
            BigDecimal a = price("argentina", LocalDate.of(year, 6, 1));
            assertTrue(e.compareTo(new BigDecimal("0.0625")) >= 0 && e.compareTo(new BigDecimal("0.15")) <= 0, year + " " + e);
            assertTrue(s.compareTo(new BigDecimal("0.05")) >= 0 && s.compareTo(new BigDecimal("0.15")) <= 0, year + " " + s);
            assertTrue(a.compareTo(BigDecimal.ONE) >= 0 && a.compareTo(new BigDecimal("80")) <= 0, year + " " + a);
            assertTrue(e.compareTo(england) >= 0 && s.compareTo(scotland) >= 0 && a.compareTo(argentina) >= 0);
            england = e;
            scotland = s;
            argentina = a;
        }
        assertEquals(0, new BigDecimal("0.075").compareTo(price("england", LocalDate.of(1951, 9, 1))), "1s 6d in 1951");
        assertEquals(0, new BigDecimal("0.125").compareTo(price("england", LocalDate.of(1963, 9, 1))), "2s 6d mid-60s");
    }

    @Test
    void argentinaStepsEachMonthAndEnglandHoldsTheSeason() {
        BigDecimal march = price("argentina", LocalDate.of(1960, 3, 15));
        BigDecimal july = price("argentina", LocalDate.of(1960, 7, 15));
        assertTrue(july.compareTo(march) > 0, "in-season inflation moves the gate monthly");
        assertEquals(0, price("argentina", LocalDate.of(1960, 7, 1)).compareTo(july), "one price a month");
        assertEquals(2, july.scale(), "to the centavo");
        assertEquals(0, price("england", LocalDate.of(1956, 8, 1)).compareTo(price("england", LocalDate.of(1957, 5, 1))));
    }

    @Test
    void before1946NoTableApplies() {
        for (String c : new String[] { "england", "scotland", "argentina" }) {
            assertNull(AdmissionTables.priceOn(c, LocalDate.of(1938, 10, 1)), c);
        }
        Club club = new Club("Pre-war");
        assertNull(AdmissionTables.leaguePounds(club, LocalDate.of(1945, 12, 1)));
        assertNull(AdmissionTables.shareOn(club, LocalDate.of(1945, 12, 1)));
    }

    @Test
    void thePre1946TicketPriceIsIdentical() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Match match = world.leagueMatch(home, world.club(1));
        match.setMatchDateTime(LocalDateTime.of(1899, 10, 7, 15, 0));
        BigDecimal before = ClubEconomy.pounds(GatePrice.matchPence(home,
                ClubEconomies.of(world.game, home, match.getMatchDateTime().toLocalDate()), match));
        assertEquals(0, before.compareTo(new MatchScheduler(application).ticketPrice(home, match)));
    }

    @Test
    void aLeagueMatchIn1965ChargesTheTablePrice() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0); // no country, pound books: England's table
        Match match = world.leagueMatch(home, world.club(1));
        match.setMatchDateTime(LocalDateTime.of(1965, 10, 2, 15, 0));
        assertEquals(0, new BigDecimal("0.2").compareTo(new MatchScheduler(application).ticketPrice(home, match)),
                "the club's own 4s (FIX-GATE65), above the League's 2s 6d minimum");
    }

    @Test
    void anArgentineClubChargesTheTableInPesos() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = argentine(world.club(0));
        Match match = world.leagueMatch(home, world.club(1));
        match.setMatchDateTime(LocalDateTime.of(1966, 5, 1, 15, 0));
        BigDecimal pounds = new MatchScheduler(application).ticketPrice(home, match);
        assertEquals(0, new BigDecimal("80.00").compareTo(
                BookMoney.toBooks(home, pounds).setScale(2, RoundingMode.HALF_UP)), "m$n 80 at the gate");
    }

    @Test
    void theVisitorsShareAndLevyAreBookedInEngland() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Club away = world.club(1);
        home.setClubBalance(BigDecimal.ZERO);
        away.setClubBalance(BigDecimal.ZERO);
        Match match = world.leagueMatch(home, away);
        match.setMatchDateTime(LocalDateTime.of(1965, 10, 2, 15, 0));

        BigDecimal kept = new MatchScheduler(application).bookGateShares(match, home, away, new BigDecimal("100"));
        assertEquals(0, new BigDecimal("76.8").compareTo(kept), "4% levy, then 20% of the rest to the visitors");
        MatchIncome h = entry(home, match);
        assertEquals(0, new BigDecimal("4").compareTo(h.getLeagueLevy()));
        assertEquals(0, new BigDecimal("-19.2").compareTo(h.getVisitorsShare()));
        MatchIncome a = entry(away, match);
        assertEquals(0, new BigDecimal("19.2").compareTo(a.getVisitorsShare()));
        assertEquals(0, new BigDecimal("19.2").compareTo(a.getTicketRevenue()));
        assertEquals(0, new BigDecimal("19.2").compareTo(away.getClubBalance()), "the visitors are paid");
        assertEquals(0, BigDecimal.ZERO.compareTo(home.getClubBalance()), "the home club books its own share apart");
    }

    @Test
    void noShareBeforeTheRuleOrOffALeagueMatch() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Club away = world.club(1);
        Match match = world.leagueMatch(home, away);
        match.setMatchDateTime(LocalDateTime.of(1938, 10, 1, 15, 0));
        BigDecimal gate = new BigDecimal("100");
        assertEquals(gate, new MatchScheduler(application).bookGateShares(match, home, away, gate));
        match.setMatchDateTime(LocalDateTime.of(1965, 10, 2, 15, 0));
        match.setMatchType(Match.FRIENDLY_MATCH);
        assertEquals(gate, new MatchScheduler(application).bookGateShares(match, home, away, gate));
        assertTrue(home.getMatchIncomes().isEmpty() && away.getMatchIncomes().isEmpty());
    }

    @Test
    void anArgentineGatePaysTheLevyInPesosAndNoVisitorsShare() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = argentine(world.club(0));
        Club away = argentine(world.club(1));
        away.setClubBalance(BigDecimal.ZERO);
        Match match = world.leagueMatch(home, away);
        match.setMatchDateTime(LocalDateTime.of(1965, 6, 6, 15, 0));
        // FX-ARG (D82): the books convert at the game's day, and the m$n table now has rows from 1881, so the day is
        // the match's 1965 (m$n 172 per US$ x US$ 2.80 per pound = 481.6, exchange_rates.json fx-ars-mn-1965-01-01),
        // no longer the 1888 default day that read the era 11.45
        LocalDate before = BookMoney.day();
        BookMoney.useDay(LocalDate.of(1965, 6, 6));
        BigDecimal kept;
        try {
            kept = new MatchScheduler(application).bookGateShares(match, home, away, new BigDecimal("10"));
        } finally {
            BookMoney.useDay(before);
        }
        assertEquals(0, new BigDecimal("9").compareTo(kept));
        assertEquals(0, new BigDecimal("481.60").compareTo(entry(home, match).getLeagueLevy()), "£1 = m$n 481.60 in 1965");
        assertEquals(0, BigDecimal.ZERO.compareTo(away.getClubBalance()));
    }

    private static Club argentine(Club club) {
        Country c = new Country();
        c.setDataId("argentina");
        c.setCurrency(new Currency("m$n", "ARS", PESOS_PER_POUND, null));
        club.setCountry(c);
        club.setBookCurrency("ars-mn");
        return club;
    }

    private static MatchIncome entry(Club club, Match match) {
        for (MatchIncome i : club.getMatchIncomes()) {
            if (match.getId().equals(i.getMatchId())) {
                return i;
            }
        }
        throw new AssertionError("no gate entry for " + club.getName());
    }
}
