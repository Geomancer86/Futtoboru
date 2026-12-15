package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Currency;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ARG-PLAY-4 (D71 Q3): an Argentine career shows pesos m$n ("m$n 1,250.50", "m$n 1.250,50"), a £ career keeps
 * its £sd text, the "(about £X)" line follows the dated gold premium, and imports cost premium x gold price.
 */
class CareerCurrencyTest extends BaseTest {

    /** pesos m$n at one peso to the engine pound (format tests), and at the shipped era rate */
    private static final Currency ONE_TO_ONE = new Currency("$", "m$n", BigDecimal.ONE, new BigDecimal("5.04"));
    private static final Currency PESOS = new Currency("$", "m$n", new BigDecimal("11.45"), new BigDecimal("5.04"));

    @AfterEach
    void reset() {
        GameOptions.reset();
        CareerCurrency.useGame(null); // no peso career leaks into the next test class
    }

    @Test
    void pesosReadInEnglishAndSpanish() {
        BigDecimal sum = new BigDecimal("1250.50");
        assertEquals("m$n 1,250.50", CareerCurrency.format(sum, ONE_TO_ONE, Locale.UK));
        assertEquals("m$n 1,250.50", CareerCurrency.format(sum, ONE_TO_ONE, Locale.US));
        assertEquals("m$n 1.250,50", CareerCurrency.format(sum, ONE_TO_ONE, GameFormat.localeOf("sp_SP")));
        assertEquals("m$n 1.250,50", CareerCurrency.format(sum, ONE_TO_ONE, GameFormat.localeOf("sp_LA")));
        assertEquals("-m$n 12.05", CareerCurrency.format(new BigDecimal("-12.05"), ONE_TO_ONE, Locale.UK));
        assertEquals("m$n 0.00", CareerCurrency.format(null, ONE_TO_ONE, Locale.UK));
        // ARG67R-11: the peso symbol is written once, never "$2,460,092.99 m$n"
        String big = CareerCurrency.format(new BigDecimal("2460092.99"), ONE_TO_ONE, Locale.UK);
        assertEquals("m$n 2,460,092.99", big);
        assertEquals(1, big.chars().filter(c -> c == '$').count(), big);
    }

    @Test
    void enginePoundsTurnIntoPesosAtTheEraRate() {
        assertEquals(new BigDecimal("1145.00"), CareerCurrency.toLocal(new BigDecimal("100"), PESOS));
        assertEquals("m$n 1,145.00", CareerCurrency.format(new BigDecimal("100"), PESOS, Locale.UK));
    }

    @Test
    void theCurrencyComesFromCountriesJson() {
        Country argentina = DatabaseLoader.getInstance().getCountryByDataId("argentina");
        assertNotNull(argentina.getCurrency(), "countries.json gives Argentina its pesos");
        assertEquals("m$n", argentina.getCurrency().code());
        assertEquals("$", argentina.getCurrency().symbol());
        assertNull(DatabaseLoader.getInstance().getCountryByDataId("england").getCurrency(), "England keeps pounds");
    }

    @Test
    void aPoundCareerKeepsItsLsdTextAndAPesoCareerShowsPesos() {
        EngineTestWorld world = careerWorld();
        BigDecimal sum = new BigDecimal("3.375");
        assertNull(CareerCurrency.active(), "an English club: pounds");
        assertEquals(Money.formatSd(sum), GameFormat.money(sum));
        assertEquals("£3 7s 6d", Money.format(sum));
        assertNull(CareerCurrency.poundLine(sum, LocalDate.of(1893, 6, 1)), "no £ line in a £ career");

        world.club(0).setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        assertNotNull(CareerCurrency.active());
        assertTrue(Money.format(sum).startsWith("m$n "), Money.format(sum));
        assertEquals(CareerCurrency.format(sum, CareerCurrency.active()), GameFormat.money(sum));
    }

    @Test
    void thePoundLineFollowsTheGoldPremiumAndTheSetting() {
        // 1145 m$n over 5.04 x 2.27 = 11.44 to the pound: about £100; at 3.87 (1891) the peso is worth less: about £59
        assertEquals(LanguageModLoader.format("money_pound_line", "£100"),
                CareerCurrency.poundLine(new BigDecimal("100"), PESOS, new BigDecimal("2.27")));
        assertEquals(LanguageModLoader.format("money_pound_line", "£59"),
                CareerCurrency.poundLine(new BigDecimal("100"), PESOS, new BigDecimal("3.87")));
        assertEquals(LanguageModLoader.format("money_pound_line", "10s"),
                CareerCurrency.poundLine(new BigDecimal("0.5"), PESOS, new BigDecimal("2.27")));

        EngineTestWorld world = careerWorld();
        world.club(0).setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        String line = CareerCurrency.poundLine(new BigDecimal("100"), LocalDate.of(1891, 6, 1));
        assertEquals(LanguageModLoader.format("money_pound_line", "£59"), line, "on by default, the 1891 premium");
        assertTrue(CareerCurrency.withPoundLine(new BigDecimal("100")).endsWith(" " + line));
        GameOptions.setPoundLine(false);
        assertNull(CareerCurrency.poundLine(new BigDecimal("100"), LocalDate.of(1891, 6, 1)), "the setting turns it off");
        assertEquals(GameFormat.money(new BigDecimal("100")), CareerCurrency.withPoundLine(new BigDecimal("100")));
    }

    @Test
    void thePremiumIsADatedEraFact() {
        List<GoldPremium.Change> arg = GoldPremium.series().get("argentina");
        assertNotNull(arg, "gold_premium.json has the Argentine series");
        assertEquals(0, new BigDecimal("1.37").compareTo(GoldPremium.on(arg, LocalDate.of(1884, 6, 1))), "before: the first");
        assertEquals(0, new BigDecimal("3.87").compareTo(GoldPremium.on(arg, LocalDate.of(1891, 6, 1))));
        assertEquals(0, new BigDecimal("3.24").compareTo(GoldPremium.on(arg, LocalDate.of(1893, 10, 6))));
        assertEquals(0, new BigDecimal("2.2727").compareTo(GoldPremium.on(arg, LocalDate.of(1905, 1, 1))), "conversion");
        assertEquals(0, new BigDecimal("2.7").compareTo(GoldPremium.on(arg, LocalDate.of(1920, 1, 1))));
        assertEquals(0, new BigDecimal("2.2727").compareTo(GoldPremium.on(arg, LocalDate.of(1928, 1, 1))));
        assertNull(GoldPremium.on(DatabaseLoader.getInstance().getCountryByDataId("england"), LocalDate.of(1891, 6, 1)));
        assertEquals(LanguageModLoader.format("finances_gold_premium_line", GameFormat.decimal(3.2, 1)),
                GoldPremium.note(new BigDecimal("3.2")));
        assertEquals(LanguageModLoader.format("finances_gold_premium_line", GameFormat.decimal(2.27, 2)),
                GoldPremium.note(new BigDecimal("2.27")));
        assertNull(GoldPremium.note(null));
    }

    @Test
    void importsCostThePremiumTimesTheirGoldPrice() {
        BigDecimal balls = new BigDecimal("10.00");
        // £10 of balls = 50.40 gold pesos; at 3.87 that is 195.05 m$n = 17.03 engine pounds at 11.45
        assertEquals(new BigDecimal("17.03"), GoldPremium.importCost(balls, PESOS, new BigDecimal("3.87")));
        assertEquals(new BigDecimal("9.99"), GoldPremium.importCost(balls, PESOS, new BigDecimal("2.27")));
        Country england = DatabaseLoader.getInstance().getCountryByDataId("england");
        assertSame(balls, GoldPremium.importCost(balls, england, LocalDate.of(1891, 6, 1)), "England pays the gold price");
        assertSame(balls, GoldPremium.importCost(balls, (Country) null, LocalDate.of(1891, 6, 1)));
        Country argentina = DatabaseLoader.getInstance().getCountryByDataId("argentina");
        assertEquals(new BigDecimal("17.03"), GoldPremium.importCost(balls, argentina, LocalDate.of(1891, 6, 1)));
    }

    /** a career at club 0 (an English test club) */
    private EngineTestWorld careerWorld() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(world.club(0).getId());
        world.game.setOwner(owner);
        world.game.setGameDate(LocalDateTime.of(1891, 6, 1, 12, 0));
        world.club(0).setCountry(DatabaseLoader.getInstance().getCountryByDataId("england"));
        return world;
    }
}
