package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-ARG-WAGES: a 1965 Argentine club whose pack states its wage bill prices every later band (signings, renewals,
 * AI offers) in m$n on the same scale as its opening contracts, pays the playing wage the year round (January, outside
 * the calendar-year league, included), and its "(about £X)" line reads the day's exchange rate. England and every
 * 1888-1893 club are unchanged.
 */
class FixArgWagesTests extends BaseTest {

    private static final LocalDate JAN_1965 = LocalDate.of(1965, 1, 15);
    /** 1965: m$n 172 per US$ x US$ 2.80 per £ (EcoRateTests) */
    private static final BigDecimal RATE_1965 = new BigDecimal("481.6");

    @AfterEach
    void reset() {
        BookMoney.useDay(null);
        ContractCalendar.useEngland();
        GameOptions.reset();
        CareerCurrency.useGame(null);
    }

    private static Club argentine(Club club) {
        club.setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        club.setBookCurrency("ars-mn");
        return club;
    }

    private static PlayerContract contract(String weekly, String summer) {
        PlayerContract c = new PlayerContract();
        c.setIsActive(true);
        c.setWeeklyWage(new BigDecimal(weekly));
        c.setSummerWage(new BigDecimal(summer));
        c.setStartDate(LocalDateTime.of(1965, 1, 1, 0, 0));
        c.setEndDate(LocalDateTime.of(1965, 12, 31, 0, 0));
        return c;
    }

    private static ContractBand leagueBand() {
        return ContractBand.forStanding(DatabaseLoader.getInstance().getContractBands(1888), null, ContractBand.LEAGUE);
    }

    /** a club whose opening terms (m$n 2,000 + 3,000 a week) the pack's bill (m$n 52 x 50,000) scales by 10 */
    private static Club packClub(Club club) {
        argentine(club);
        club.getPlayerContracts().add(contract("2000", "1000"));
        club.getPlayerContracts().add(contract("3000", "0"));
        PackBooks.scaleWages(club, new BigDecimal("2600000"), null); // no band: the opening factor
        return club;
    }

    @Test
    void aSigningOrRenewalBandIsInPesosOnThePacksScale() {
        BookMoney.useDay(JAN_1965);
        Club club = packClub(new Club("Boca"));
        assertEquals(0, BigDecimal.TEN.compareTo(club.getWageScale()), "the pack's factor is kept");
        assertEquals(0, new BigDecimal("50000").compareTo(ContractTerms.wageBill(club, false)));
        ContractBand band = leagueBand();
        ContractBand own = BookMoney.termsBand(club, band);
        BigDecimal factor = RATE_1965.multiply(BigDecimal.TEN);
        assertEquals(0, band.getSeasonWageMax().multiply(factor).setScale(2, RoundingMode.HALF_UP)
                .compareTo(own.getSeasonWageMax()), "the band times the day's rate times the pack's scale");
        assertEquals(0, band.getSeasonWageMin().multiply(factor).setScale(2, RoundingMode.HALF_UP)
                .compareTo(own.getSeasonWageMin()));
        ContractBand plain = band.inMoney(RATE_1965);
        assertTrue(own.getSeasonWageMax().compareTo(plain.getSeasonWageMax().multiply(BigDecimal.valueOf(9))) > 0,
                "not the £ band at the rate alone: " + own.getSeasonWageMax() + " vs " + plain.getSeasonWageMax());
        // an asking wage (a new signing, a renewal offer) lands inside that band
        BigDecimal ask = ContractTerms.askingWage(new com.rndmodgames.futtoboru.data.Player(), own, JAN_1965);
        assertTrue(ask.compareTo(own.getSeasonWageMin()) >= 0 && ask.compareTo(own.getSeasonWageMax()) <= 0,
                "asking " + ask + " in " + own.getSeasonWageMin() + ".." + own.getSeasonWageMax());
    }

    @Test
    void theBandOfEveryClubOfThePackAiIncludedIsScaled() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        world.game.setGameDate(LocalDateTime.of(1965, 1, 15, 12, 0));
        BookMoney.useDay(JAN_1965);
        Club ai = argentine(world.club(1));
        ai.getPlayerContracts().add(contract("1000", "0"));
        Club other = argentine(world.club(0)); // no row: untouched
        other.getPlayerContracts().add(contract("1000", "0"));
        ai.setDataId("fix-arg-wages-ai");
        other.setDataId("fix-arg-wages-other");
        int set = PackBooks.apply(world.game, Map.of(ai.getDataId(),
                new PackBooks.Row("ars-mn", new BigDecimal("500000"), new BigDecimal("520000"), 0, null)), null);
        assertEquals(1, set);
        assertEquals(0, new BigDecimal("10000").compareTo(ContractTerms.wageBill(ai, false)), "520,000 / 52 a week");
        assertNull(other.getWageScale(), "a club the pack states nothing for keeps the plain rate");
        ContractBand ownAi = ContractManager.bandOf(world.game, ai, 1965);
        ContractBand ownOther = ContractManager.bandOf(world.game, other, 1965);
        assertTrue(ownOther.getSeasonWageMax().signum() > 0, "a paid band");
        // FIX-ARG-LONG: the later band is scaled so its middle is the pack's average week (one man: m$n 10,000)
        BigDecimal mid = ownAi.getSeasonWageMin().add(ownAi.getSeasonWageMax()).divide(BigDecimal.valueOf(2), 2,
                RoundingMode.HALF_UP);
        assertEquals(0, new BigDecimal("10000").compareTo(mid.setScale(0, RoundingMode.HALF_UP)),
                "the band's middle is the pack's week per man: " + mid);
        // FIX-ARG-LONG (D31): the old check "plain max x opening scale = AI max" was stale (red before FX-ARG): the later
        // band's scale puts its middle at the pack's week, which the assertion above pins; the two clubs' plain bands
        // differ, so their tops are no longer one scale apart.
        assertTrue(ownAi.getSeasonWageMax().compareTo(ownAi.getSeasonWageMin()) > 0, "a paid band");
    }

    @Test
    void januaryPaysThePlayingWageInACalendarYearPackClub() {
        ContractCalendar.useCalendarYear("argentina", Month.APRIL, Month.DECEMBER);
        assertTrue(ContractCalendar.isCloseSeason("argentina", JAN_1965), "January is outside the league");
        Club club = packClub(new Club("Racing"));
        PlayerContract withSummer = club.getPlayerContracts().get(0);
        PlayerContract without = club.getPlayerContracts().get(1);
        assertTrue(ContractTerms.yearRoundPay(club));
        assertEquals(0, withSummer.getWeeklyWage().compareTo(ContractTerms.weeklyPay(club, withSummer, JAN_1965)),
                "the pre-season pays the playing wage, as the pack's 52-week bill");
        assertEquals(0, without.getWeeklyWage().compareTo(ContractTerms.weeklyPay(club, without, JAN_1965)),
                "a man without summer pay is still paid in January");
        assertEquals(0, ContractTerms.wageBill(club, false).compareTo(ContractTerms.wageBill(club, true)));
        // the year's pay is the pack's bill
        assertEquals(0, new BigDecimal("2600000").compareTo(ContractTerms.wageBill(club, false)
                .multiply(BigDecimal.valueOf(52))));
    }

    @Test
    void oldCareersAndEnglandAreUnchanged() {
        ContractCalendar.useCalendarYear("argentina", Month.APRIL, Month.AUGUST); // 1893: league April to August
        Club old = argentine(new Club("Lomas"));
        PlayerContract c = contract("2.5", "1");
        c.setStartDate(LocalDateTime.of(1893, 1, 1, 0, 0));
        c.setEndDate(LocalDateTime.of(1893, 12, 31, 0, 0));
        old.getPlayerContracts().add(c);
        LocalDate oct1893 = LocalDate.of(1893, 10, 1);
        assertFalse(ContractTerms.yearRoundPay(old));
        assertEquals(0, BigDecimal.ONE.compareTo(ContractTerms.weeklyPay(old, c, oct1893)), "summer pay as before");
        assertEquals(0, BigDecimal.ONE.compareTo(ContractTerms.wageBill(old, true)));
        BookMoney.useDay(oct1893);
        ContractBand band = leagueBand();
        assertEquals(0, band.inMoney(new BigDecimal("16.3296")).getSeasonWageMax()
                .compareTo(BookMoney.termsBand(old, band).getSeasonWageMax()), "1893: the dated m$n row (FX-ARG)");
        Club england = new Club("Everton");
        england.setCountry(DatabaseLoader.getInstance().getCountryByDataId("england"));
        england.setBookCurrency("gbp");
        BookMoney.useDay(LocalDate.of(1965, 8, 1));
        assertSame(band, BookMoney.termsBand(england, band), "a £ club's band is the data band itself");
        assertNull(BookMoney.tableRate(england, LocalDate.of(1965, 8, 1)));
        assertEquals(0, new BigDecimal("16.3296").compareTo(BookMoney.tableRate(old, oct1893)),
                "FX-ARG: the m$n table starts in 1881, 5.04 x Williams 3.24 in 1893");
    }

    @Test
    void thePoundLineReadsTheDaysExchangeRateIn1965() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(world.club(0).getId());
        world.game.setOwner(owner);
        world.game.setGameDate(LocalDateTime.of(1965, 6, 6, 12, 0));
        argentine(world.club(0));
        CareerCurrency.useGame(world.game);
        LocalDate day = LocalDate.of(1965, 6, 6);
        assertEquals(0, RATE_1965.compareTo(BookMoney.tableRate(world.club(0), day)));
        assertEquals(LanguageModLoader.format("money_pound_line", "£10"),
                CareerCurrency.referenceLine(Amount.of(new BigDecimal("4816"), "ars-mn"), day),
                "m$n 4,816 at 481.6 to the pound");
        assertEquals(LanguageModLoader.format("money_pound_line", "£10"),
                CareerCurrency.poundLine(BigDecimal.TEN, day), "engine pounds are sterling on the dated table");
        // 1891 (FX-ARG): the dated m$n row (5.04 x 3.87) makes an engine pound a sterling pound, as in 1965
        world.game.setGameDate(LocalDateTime.of(1891, 6, 1, 12, 0));
        CareerCurrency.useGame(world.game);
        assertEquals(LanguageModLoader.format("money_pound_line", "£100"),
                CareerCurrency.poundLine(new BigDecimal("100"), LocalDate.of(1891, 6, 1)));
    }
}
