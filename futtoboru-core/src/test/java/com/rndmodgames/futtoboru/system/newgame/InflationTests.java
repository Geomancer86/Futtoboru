package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.finances.PriceIndex;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** CRAM-INFLATION: the drift per mode, the badge and the save round-trip. */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class InflationTests {

    @AfterEach
    void reset() {
        Inflation.select(Inflation.DEFAULT);
    }

    private static SaveGame game(String mode) {
        SaveGame game = new SaveGame();
        game.setSeed(1L);
        game.setGameStartDate(LocalDateTime.of(1888, 9, 1, 0, 0));
        Season season = new Season();
        season.setStartDate(LocalDateTime.of(1888, 9, 1, 0, 0));
        Inflation.select(mode);
        WorldOptions.record(game, season, "ecs"); // E06-FLIP: the default engine (D53)
        return game;
    }

    @Test
    void driftPerMode() {
        PriceIndex.Table t = PriceIndex.table(null);
        assertEquals(1.0, Inflation.drift(t, Inflation.HISTORICAL, 1888, 1888), 0);
        assertEquals(1.0, Inflation.drift(t, Inflation.OFF, 1888, 1892), 0);
        assertEquals(1.01, Inflation.drift(t, Inflation.HISTORICAL, 1888, 1892), 1e-12, "UK index 100 -> 101");
        assertEquals(Math.sqrt(1.01), Inflation.drift(t, Inflation.REDUCED, 1888, 1892), 1e-12, "half the log-growth");
        assertEquals(Inflation.DEFAULT, Inflation.parse("nonsense"));
    }

    @Test
    void costFactorFollowsSeasonsFromTheStart() {
        SaveGame game = game(Inflation.HISTORICAL);
        assertEquals(0, BigDecimal.ONE.compareTo(Inflation.costFactor(game, LocalDate.of(1889, 3, 1))));
        assertEquals(0, new BigDecimal("1.002500").compareTo(Inflation.costFactor(game, LocalDate.of(1889, 10, 1))),
                "1889 on the UK index (100 in 1888, 101 in 1892)");
        assertEquals(0, BigDecimal.ONE.compareTo(Inflation.costFactor(game("off"), LocalDate.of(1891, 10, 1))));
        assertEquals(0, BigDecimal.ONE.compareTo(Inflation.costFactor(new SaveGame(), LocalDate.of(1891, 10, 1))));
    }

    /** ECO-08 (finding 2): the factor is the index ratio from the figure's base year, not from the start season. */
    @Test
    void costFactorIsTheIndexRatioFromTheFiguresBaseYear() {
        PriceIndex.Table t = PriceIndex.table(null);
        LocalDate start1965 = LocalDate.of(1965, 8, 1);
        // UK 1965 = 340 + 15/20 x (740 - 340) = 640 on 1888 = 100
        assertEquals(6.4, Inflation.ratio(t, Inflation.HISTORICAL, 1888, "gbp", start1965, LocalDate.of(1965, 10, 2)),
                1e-9, "a 1965 start pays 1965 prices for an 1888 figure");
        assertEquals(7.4, Inflation.ratio(t, Inflation.HISTORICAL, 1888, "gbp", start1965, LocalDate.of(1970, 10, 3)),
                1e-9);
        assertEquals(1.0, Inflation.ratio(t, Inflation.HISTORICAL, 1965, "gbp", start1965, LocalDate.of(1965, 10, 2)),
                1e-9, "a figure of 1965 is 1965 money");
        assertEquals(740.0 / 103, Inflation.ratio(t, Inflation.HISTORICAL, 1900, "gbp", start1965,
                LocalDate.of(1970, 10, 3)), 1e-9, "measured from the figure's own year");
        assertEquals(6.4 * Math.sqrt(740.0 / 640), Inflation.ratio(t, Inflation.REDUCED, 1888, "gbp", start1965,
                LocalDate.of(1970, 10, 3)), 1e-9, "reduced: the start level, then half the log-growth");
        assertEquals(0, new BigDecimal("6.400000").compareTo(Inflation.costFactor(game(Inflation.HISTORICAL,
                LocalDateTime.of(1965, 8, 1, 0, 0)), LocalDate.of(1965, 10, 2))), "the save path reads the same");
    }

    /** ECO-08: Off freezes the price level at the career start's index, not at 1888 and not at 1.0. */
    @Test
    void offFreezesAtTheStartDate() {
        PriceIndex.Table t = PriceIndex.table(null);
        LocalDate start1965 = LocalDate.of(1965, 8, 1);
        double atStart = Inflation.ratio(t, Inflation.OFF, 1888, "gbp", start1965, LocalDate.of(1965, 10, 2));
        assertEquals(6.4, atStart, 1e-9);
        assertEquals(atStart, Inflation.ratio(t, Inflation.OFF, 1888, "gbp", start1965, LocalDate.of(1975, 10, 4)),
                0, "frozen ten seasons on");
        assertEquals(1.0, Inflation.ratio(t, Inflation.OFF, 1888, "gbp", LocalDate.of(1888, 9, 1),
                LocalDate.of(1899, 10, 7)), 0, "an Off 1888 game never moves");
        SaveGame off1965 = game(Inflation.OFF, LocalDateTime.of(1965, 8, 1, 0, 0));
        assertEquals(0, new BigDecimal("6.400000").compareTo(Inflation.costFactor(off1965, LocalDate.of(1975, 10, 4))));
        assertEquals(0, BigDecimal.ONE.compareTo(Inflation.drift(off1965, LocalDate.of(1975, 10, 4))),
                "no drift since the start");
    }

    private static SaveGame game(String mode, LocalDateTime start) {
        SaveGame game = new SaveGame();
        game.setGameStartDate(start);
        game.getWorld().put(WorldOptions.INFLATION, mode);
        return game;
    }

    @Test
    void recordedBadgedAndSaved() {
        SaveGame def = game(Inflation.HISTORICAL);
        assertTrue(WorldOptions.nonDefault(def).isEmpty());
        SaveGame reduced = game(Inflation.REDUCED);
        assertEquals("reduced", WorldOptions.nonDefault(reduced).get(WorldOptions.INFLATION));
        String text = SaveCodec.encode(reduced, "World", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult result = SaveCodec.decode(text);
        assertEquals("reduced", result.getGame().getWorld().get(WorldOptions.INFLATION));
    }

    @Test
    void wagesAndRentFollowTheSameLevel() {
        SaveGame game = game(Inflation.HISTORICAL);
        BigDecimal start = Inflation.costFactor(game, LocalDate.of(1888, 11, 1));
        BigDecimal later = Inflation.costFactor(game, LocalDate.of(1890, 11, 1));
        BigDecimal wages = new BigDecimal("120.00");
        assertEquals(wages, Inflation.apply(wages, start), "1.0 in the start season: untouched");
        assertEquals(new BigDecimal("120.60"), Inflation.apply(wages, later), "1890 on the UK index: 100.5");
        assertEquals(new BigDecimal("0.0300"), Inflation.apply(new BigDecimal("0.0300"), start));
        assertEquals(new BigDecimal("0.03"), Inflation.apply(new BigDecimal("0.0250"), Inflation.costFactor(game, LocalDate.of(1889, 10, 1))),
                "rounded to the penny");
        assertEquals(new BigDecimal("55.00"), Inflation.apply(new BigDecimal("55.00"),
                Inflation.costFactor(game("off"), LocalDate.of(1891, 10, 1))));
        assertEquals(null, Inflation.apply(null, later));
    }
}
