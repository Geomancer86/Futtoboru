package com.rndmodgames.futtoboru.system.newgame;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Locale;

import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * CRAM-INFLATION: the World option "money and inflation" (ERA_ECONOMY_MONEY, SETTINGS_V2). Off, Reduced or Historical
 * (default): a small, deterministic drift of the clubs' running costs, compounded once a season from the start season.
 * The 1888-92 price level moves only 1-3% a year, so the default is nearly invisible in 1.0. It touches finance only
 * (never a match or a result) and uses no random draw. {@code placeholder} rates (D30), reviewed with the economy data.
 */
public final class Inflation {

    public static final String OFF = "off";
    public static final String REDUCED = "reduced";
    public static final String HISTORICAL = "historical";
    public static final String[] MODES = { OFF, REDUCED, HISTORICAL };

    /** the default mode of a new career */
    public static final String DEFAULT = HISTORICAL;

    /** placeholder yearly rate of the historical mode (2%); reduced is half of it */
    public static final double HISTORICAL_RATE = 0.02;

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

    /** The yearly rate of a mode. */
    public static double rate(String mode) {
        switch (parse(mode)) {
        case OFF:
            return 0;
        case REDUCED:
            return HISTORICAL_RATE / 2;
        default:
            return HISTORICAL_RATE;
        }
    }

    /** The price level after {@code seasons} whole seasons (1.0 in the start season). */
    public static double factor(String mode, int seasons) {
        return seasons <= 0 ? 1.0 : Math.pow(1 + rate(mode), seasons);
    }

    /**
     * The multiplier for running costs on {@code day} in this game: 1.0 in the start season and for a game with no
     * recorded mode (an older save, a bare test fixture), compounding each season after.
     */
    public static BigDecimal costFactor(SaveGame game, LocalDate day) {
        if (game == null || day == null || game.getGameStartDate() == null) {
            return BigDecimal.ONE;
        }
        String mode = game.getWorld().get(WorldOptions.INFLATION);
        if (mode == null) {
            return BigDecimal.ONE;
        }
        int seasons = ContractCalendar.seasonOf(day) - ContractCalendar.seasonOf(game.getGameStartDate().toLocalDate());
        return BigDecimal.valueOf(factor(mode, seasons)).setScale(6, RoundingMode.HALF_UP);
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
