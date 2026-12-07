package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionKind;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Currency;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.FxRates;
import com.rndmodgames.futtoboru.engine.temporal.MatchScheduler;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;

/**
 * CONT-14: the gate of a continental tie. The home club keeps its home leg's gate less the organiser's levy; a neutral
 * play-off or the one-match final is split; a share from a gate in another money lands in the club's own money at the
 * dated rate; AI clubs book through the same daily sale; each entry names the competition.
 */
class ContinentalGateTests extends BaseTest {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private ContinentalCompetitions data;
    private EngineTestWorld world;
    private Club home;
    private Club away;
    private Competition ec;

    @BeforeEach
    void setUp() throws Exception {
        data = ContinentalCupsTests.data();
        world = new EngineTestWorld(application, 2);
        home = world.club(0);
        away = world.club(1);
        home.setClubBalance(BigDecimal.ZERO);
        away.setClubBalance(BigDecimal.ZERO);
        ec = new Competition();
        ec.setId(world.game.getIdAllocator().nextId());
        ec.setDataId("european-cup");
        ec.setName("European Champion Clubs' Cup");
        ec.setKind(CompetitionKind.CONTINENTAL);
        world.game.setAllCups(new ArrayList<>(List.of(ec)));
    }

    @AfterEach
    void noDay() {
        BookMoney.useDay(null);
    }

    private Match tie(int round, String path, LocalDateTime when) {
        Match m = world.leagueMatch(home, away);
        m.setMatchType(Match.CUP_MATCH);
        m.setCompetitionKind(CompetitionKind.CONTINENTAL);
        m.setCompetitionId(ec.getId());
        m.setRound(round);
        m.setBracketPath(path);
        m.setMatchDateTime(when);
        return m;
    }

    private static MatchIncome entry(Club club, Match m) {
        for (MatchIncome i : club.getMatchIncomes()) {
            if (m.getId().equals(i.getMatchId())) {
                return i;
            }
        }
        return null;
    }

    private static void same(String expected, BigDecimal actual, String what) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), what + ": " + actual);
    }

    @Test
    void theRuleIsReadFromTheData() {
        ContinentalGate.Rule r = ContinentalGate.rule(data.get("european-cup"));
        same("0.05", r.levy(), "UEFA's placeholder levy");
        assertEquals(ContinentalGate.Neutral.SHARED, r.neutral());
        assertEquals(ContinentalGate.DEFAULT, ContinentalGate.rule(null), "no data: no levy, shared");
    }

    @Test
    void theHomeClubKeepsItsHomeGateLessTheLevy() {
        Match m = tie(2, "2-1", LocalDateTime.of(1965, 10, 20, 19, 30));
        assertFalse(ContinentalGate.neutral(m, data.get("european-cup"), 1965), "a first leg is at home");
        BigDecimal kept = ContinentalGate.book(world.game, m, home, away, 30000, HUNDRED, LocalDate.of(1965, 10, 20),
                data);
        same("95", kept, "kept, in pounds");
        MatchIncome h = entry(home, m);
        same("95", h.getTicketRevenue(), "home takings");
        same("5", h.getOrganiserLevy(), "the organiser's levy");
        same("0", h.getVisitorsShare(), "nothing to the visitors");
        assertEquals(30000, h.getAttendance());
        assertEquals("European Champion Clubs' Cup", h.getCompetitionName(), "the ledger line names the cup");
        same("95", home.getClubBalance(), "home balance");
        assertNull(entry(away, m), "the visitors book nothing at a home leg");
        same("0", away.getClubBalance(), "away balance");
    }

    @Test
    void aNeutralPlayOffSplitsTheGateAfterTheLevy() {
        Match m = tie(2, "2-1L2R", LocalDateTime.of(1965, 11, 17, 19, 30));
        assertTrue(ContinentalGate.neutral(m, data.get("european-cup"), 1965), "the play-off is neutral");
        ContinentalGate.book(world.game, m, home, away, 20000, HUNDRED, LocalDate.of(1965, 11, 17), data);
        MatchIncome h = entry(home, m);
        MatchIncome a = entry(away, m);
        same("47.50", h.getTicketRevenue(), "half of the rest");
        same("5", h.getOrganiserLevy(), "levy");
        same("-47.50", h.getVisitorsShare(), "paid to the visitors");
        same("47.50", a.getTicketRevenue(), "the visitors' half");
        same("47.50", a.getVisitorsShare(), "received");
        same("47.50", away.getClubBalance(), "away balance");
        assertNull(a.getGateCurrency(), "same money: no foreign record");
        assertEquals("European Champion Clubs' Cup", a.getCompetitionName());
    }

    @Test
    void theOneMatchFinalIsNeutralTheSecondLegIsNot() {
        ContinentalCompetitions.Competition c = data.get("european-cup");
        assertTrue(ContinentalGate.neutral(tie(5, "F", LocalDateTime.of(1966, 5, 11, 19, 30)), c, 1965));
        assertFalse(ContinentalGate.neutral(tie(2, "2-1L2", LocalDateTime.of(1965, 11, 3, 19, 30)), c, 1965));
        ContinentalGate.Split s = ContinentalGate.split(new ContinentalGate.Rule(new BigDecimal("0.05"),
                ContinentalGate.Neutral.ORGANISER), true, HUNDRED);
        same("100", s.levy(), "the organiser takes a neutral gate");
        same("0", s.home().add(s.away()), "the clubs nothing");
    }

    @Test
    void aForeignGateLandsInTheVisitorsMoneyAtTheDatedRate() {
        portuguese(home);
        argentine(away);
        LocalDate day = LocalDate.of(1966, 3, 2);
        BookMoney.useDay(day);
        Match m = tie(3, "3-1L2R", day.atTime(19, 30));
        ContinentalGate.book(world.game, m, home, away, 40000, HUNDRED, day, data);

        BigDecimal gateEsc = BookMoney.toBooks(home, HUNDRED, day);
        same("8050.00", gateEsc, "£100 = 80.50 escudos a pound in 1966 (28.75 per US$ x US$ 2.80)");
        MatchIncome h = entry(home, m);
        same("402.50", h.getOrganiserLevy(), "levy in escudos");
        same("3823.75", h.getTicketRevenue(), "the home half in escudos");

        BigDecimal rate = FxRates.rate("pte", "ars-mn", day);
        assertNotNull(rate);
        same(new BigDecimal("190").divide(new BigDecimal("28.75"), MathContext.DECIMAL64).toPlainString(), rate,
                "m$n 190 per US$ / 28.75 escudos per US$ on the day");
        MatchIncome a = entry(away, m);
        BigDecimal expected = new BigDecimal("3823.75").multiply(rate).setScale(2, RoundingMode.HALF_UP);
        same(expected.toPlainString(), a.getTicketRevenue(), "the visitors' half in pesos m$n");
        same(expected.toPlainString(), away.getClubBalance(), "Racing's balance in pesos");
        assertEquals("pte", a.getGateCurrency(), "the gate's money kept on the entry");
        same("3823.75", a.getGateAmount(), "and the escudos it was");
        BigDecimal later = FxRates.rate("pte", "ars-mn", LocalDate.of(1966, 8, 1));
        assertNotEquals(0, rate.compareTo(later), "a later day crosses at another rate (July 1966 step)");
    }

    @Test
    void aiClubsBookTheirGateThroughTheDailySale() {
        LocalDateTime when = LocalDateTime.of(1965, 10, 20, 19, 30);
        world.game.setGameDate(when.withHour(12));
        Match m = tie(2, "2-1", when);
        assertNull(world.game.getOwner(), "neither club is the player's");
        new MatchScheduler(application).checkClubSheduledMatches(home);
        MatchIncome h = entry(home, m);
        assertNotNull(h, "the home club sold tickets for its tie");
        assertTrue(h.getOrganiserLevy().signum() > 0, "the levy came off");
        assertEquals("European Champion Clubs' Cup", h.getCompetitionName());
        BigDecimal gross = h.getTicketRevenue().add(h.getOrganiserLevy());
        same(gross.multiply(new BigDecimal("0.05")).setScale(2, RoundingMode.HALF_UP).toPlainString(),
                h.getOrganiserLevy(), "5 per cent of the day's gate");
        assertNull(entry(away, m), "nothing to the visitors at a home leg");
    }

    private static void portuguese(Club club) {
        Country c = new Country();
        c.setDataId("portugal");
        c.setCurrency(new Currency("esc", "PTE", new BigDecimal("80"), null));
        club.setCountry(c);
        club.setBookCurrency("pte");
    }

    private static void argentine(Club club) {
        Country c = new Country();
        c.setDataId("argentina");
        c.setCurrency(new Currency("m$n", "ARS", new BigDecimal("11.45"), null));
        club.setCountry(c);
        club.setBookCurrency("ars-mn");
    }
}
