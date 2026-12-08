package com.rndmodgames.futtoboru.system.newgame;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Locale;

import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.finances.Amount;
import com.rndmodgames.futtoboru.engine.finances.PriceIndex;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * CRAM-INFLATION: the World option "money and inflation" (ERA_ECONOMY_MONEY, SETTINGS_V2). Off, Reduced or Historical
 * (default): the clubs' running costs follow the price index ({@code price_index.json}, ECO-07), stepping once a
 * season. ECO-08: each figure is measured from its own base year, not from the start season. It touches finance only
 * (never a match, a result or the admission) and uses no random draw.
 */
public final class Inflation {

    public static final String OFF = "off";
    public static final String REDUCED = "reduced";
    public static final String HISTORICAL = "historical";
    public static final String[] MODES = { OFF, REDUCED, HISTORICAL };

    /** the default mode of a new career */
    public static final String DEFAULT = HISTORICAL;

    private static volatile String selected = DEFAULT;

    private Inflation() {
    }

    /** {@code value} as a mode id; anything unknown (or nothing) is the default. */
    public static String parse(String value) {
        if (value != null) {
            String v = value.trim().toLowerCase(Locale.ROOT);
            for (String mode : MODES) {
                if (mode.equals(v)) {
                    return mode;
                }
            }
        }
        return DEFAULT;
    }

    /** The mode the New Career wizard has selected now. */
    public static String selectedId() {
        return selected;
    }

    public static void select(String mode) {
        selected = parse(mode);
    }

    public static boolean nonDefault(String mode) {
        return !DEFAULT.equals(parse(mode));
    }

    /** The language key naming a mode. */
    public static String labelKey(String mode) {
        switch (parse(mode)) {
        case OFF:
            return "inflation_off";
        case REDUCED:
            return "inflation_reduced";
        default:
            return "inflation_historical";
        }
    }

    /** The year a money figure with no {@code baseYear} is counted in (the 1888 running costs, CAL-01e). */
    public static final int DEFAULT_BASE_YEAR = 1888;

    /** The money a figure with no {@code currency} is counted in. */
    public static final String DEFAULT_CURRENCY = Amount.GBP;

    /**
     * ECO-08 (D73, ECONOMY_1965 §4.1, finding 2): the multiplier for a running-cost figure counted in {@code currency}
     * at {@code baseYear}'s prices, on {@code day} in this game: the price-index ratio ({@link PriceIndex}) from the
     * figure's year to the game date's season. The level steps once a season (read on 1 January of the season's
     * first year), so the 1888-89 season pays the 1888 figures exactly. Historical = the index; Reduced = the start
     * level, then half the log-growth since; Off = the level frozen at the career start, not at the base year (an Off
     * 1965 game still pays 1965 prices). 1.0 for a game with no recorded mode (an older save, a bare test fixture).
     * Admission is not a price: gates have their own tables (ECO-12) and never take this factor.
     */
    public static BigDecimal costFactor(SaveGame game, LocalDate day, int baseYear, String currency) {
        if (game == null || day == null || game.getGameStartDate() == null || game.getWorld() == null) {
            return BigDecimal.ONE;
        }
        String mode = game.getWorld().get(WorldOptions.INFLATION);
        if (mode == null) {
            return BigDecimal.ONE;
        }
        return round(ratio(PriceIndex.table(), mode, baseYear, currency, game.getGameStartDate().toLocalDate(), day));
    }

    /** {@link #costFactor(SaveGame, LocalDate, int, String)} for a figure of 1888 in pounds (no base year given). */
    public static BigDecimal costFactor(SaveGame game, LocalDate day) {
        return costFactor(game, day, DEFAULT_BASE_YEAR, DEFAULT_CURRENCY);
    }

    /**
     * The drift since the career start (1.0 in the start season and Off): for money already counted in the game's
     * own days (a contract's wage) and the price line of the letters, never the base-year jump.
     */
    public static BigDecimal drift(SaveGame game, LocalDate day) {
        if (game == null || day == null || game.getGameStartDate() == null || game.getWorld() == null) {
            return BigDecimal.ONE;
        }
        String mode = game.getWorld().get(WorldOptions.INFLATION);
        if (mode == null) {
            return BigDecimal.ONE;
        }
        return round(drift(PriceIndex.table(), mode, ContractCalendar.seasonOf(game.getGameStartDate().toLocalDate()),
                ContractCalendar.seasonOf(day)));
    }

    /** The UK drift of {@code mode} from the season {@code fromSeason} to the season {@code toSeason}. */
    public static double drift(PriceIndex.Table t, String mode, int fromSeason, int toSeason) {
        String m = parse(mode);
        if (OFF.equals(m) || toSeason == fromSeason) {
            return 1.0;
        }
        double a = t.level(PriceIndex.reference(), seasonDay(fromSeason), DEFAULT_CURRENCY);
        double b = t.level(PriceIndex.reference(), seasonDay(toSeason), DEFAULT_CURRENCY);
        if (!(a > 0) || !(b > 0)) {
            return 1.0;
        }
        return REDUCED.equals(m) ? Math.sqrt(b / a) : b / a;
    }

    /** The ratio of {@link #costFactor(SaveGame, LocalDate, int, String)} on a given price table (unrounded). */
    public static double ratio(PriceIndex.Table t, String mode, int baseYear, String currency, LocalDate start,
            LocalDate day) {
        String money = currency != null ? currency : DEFAULT_CURRENCY;
        String country = countryOf(t, money);
        int startSeason = ContractCalendar.seasonOf(start);
        double base = t.level(country, LocalDate.of(baseYear, 1, 1), money); // SEASON-WINDOW-OK: a price index is kept by calendar year (1 January anchor), not a season window
        double atStart = t.level(country, seasonDay(startSeason), money);
        if (!(base > 0) || !(atStart > 0)) {
            return 1.0;
        }
        double toStart = atStart / base;
        String m = parse(mode);
        if (OFF.equals(m)) {
            return toStart;
        }
        double now = t.level(country, seasonDay(ContractCalendar.seasonOf(day)), money);
        if (!(now > 0)) {
            return toStart;
        }
        return REDUCED.equals(m) ? toStart * Math.sqrt(now / atStart) : now / base;
    }

    /** The country whose price series counts a money: the UK for pounds, else the first series kept in it. */
    static String countryOf(PriceIndex.Table t, String currency) {
        if (DEFAULT_CURRENCY.equals(currency)) {
            return PriceIndex.reference();
        }
        String country = t.countryKeeping(currency);
        return country != null ? country : PriceIndex.reference();
    }

    private static LocalDate seasonDay(int season) {
        return LocalDate.of(season, 1, 1); // SEASON-WINDOW-OK: a price index is kept by calendar year (1 January anchor), not a season window
    }

    private static BigDecimal round(double v) {
        return BigDecimal.valueOf(v).setScale(6, RoundingMode.HALF_UP);
    }

    /**
     * CRAM-POLISH: {@code amount} at the price level {@code factor} (wages, rent, gates), to the penny; unchanged
     * when the level is 1.0 (the start season, no mode), so nothing shifts there.
     */
    public static BigDecimal apply(BigDecimal amount, BigDecimal factor) {
        if (amount == null || factor == null || factor.compareTo(BigDecimal.ONE) == 0) {
            return amount;
        }
        return amount.multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }
}
