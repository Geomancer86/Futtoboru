package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * FX-ARG (D82): m$n has dated rows before 1930 (5.04 gold pesos a pound x Williams' printed gold premium), and the
 * reader ({@link BookMoney#dated}) takes a money's table from its first row, whatever year that is: no year constant,
 * so a country's dated rows work from data alone.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class FxArgDatedRatesTests {

    private static GameData data;
    private static FxRates.Table fx;

    @BeforeAll
    static void load() {
        data = GameData.loadDefault();
        fx = FxRates.table(data);
    }

    private static void near(String expected, BigDecimal actual) {
        assertEquals(new BigDecimal(expected).setScale(4, RoundingMode.HALF_UP), actual.setScale(4, RoundingMode.HALF_UP));
    }

    @Test
    void mnPerPoundIsFiveOhFourTimesTheYearsPremium() {
        near("19.5048", fx.rate("gbp", "ars-mn", LocalDate.of(1891, 9, 1))); // 3.87
        near("16.3296", fx.rate("gbp", "ars-mn", LocalDate.of(1893, 9, 1))); // 3.24
        near("11.4544", fx.rate("gbp", "ars-mn", LocalDate.of(1905, 1, 1))); // the 1899 parity holds
        near("13.608", fx.rate("gbp", "ars-mn", LocalDate.of(1920, 1, 1))); // 2.70 float average
        near("11.4544", fx.rate("gbp", "ars-mn", LocalDate.of(1929, 1, 1))); // back at parity
        near("11.45", fx.rate("gbp", "ars-mn", LocalDate.of(1883, 1, 1))); // before a staged figure: placeholder
    }

    @Test
    void everyDatedRowBeforeTheDollarSeriesIsSourcedOrPlaceholder() {
        List<FxRates.Rate> own = fx.records("ars-mn");
        assertEquals(LocalDate.of(1881, 11, 5), own.get(0).day(), "the table starts with the money");
        int before1930 = 0;
        for (FxRates.Rate r : own) {
            if (r.day().isBefore(LocalDate.of(1930, 1, 1))) {
                before1930++;
                assertEquals("gold", r.pivot());
            }
        }
        assertEquals(19, before1930);
    }

    @Test
    void theReaderUsesADatedRowBefore1930() {
        BigDecimal era = new BigDecimal("11.45");
        near("19.5048", BookMoney.dated(fx, "ars-mn", era, LocalDate.of(1891, 6, 1)));
        near("16.3296", BookMoney.dated(fx, "ars-mn", era, LocalDate.of(1893, 6, 1)));
        assertEquals(era, BookMoney.dated(fx, "ars-mn", era, null), "no day: the era rate");
    }

    @Test
    void aFictionalMoneyWithDatedRowsFromDataAloneIsRead() {
        Map<String, List<FxRates.Rate>> by = Map.of("gbp", List.of(new FxRates.Rate("gbp", LocalDate.of(1880, 1, 1), "gold",
                BigDecimal.ONE, BigDecimal.ONE, "gold")), "zzz", List.of(
                new FxRates.Rate("zzz", LocalDate.of(1890, 1, 1), "gold", new BigDecimal("8"), BigDecimal.ONE, "paper"),
                new FxRates.Rate("zzz", LocalDate.of(1900, 1, 1), "gold", new BigDecimal("4"), BigDecimal.ONE, "paper")));
        FxRates.Table table = new FxRates.Table(by, Map.of(), fx.currencies());
        BigDecimal fallback = new BigDecimal("5");
        assertEquals(fallback, BookMoney.dated(table, "zzz", fallback, LocalDate.of(1889, 1, 1)), "before the first row");
        near("8", BookMoney.dated(table, "zzz", fallback, LocalDate.of(1895, 1, 1)));
        near("4", BookMoney.dated(table, "zzz", fallback, LocalDate.of(1905, 1, 1)));
    }
}
