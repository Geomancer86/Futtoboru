package com.rndmodgames.futtoboru.engine.messages;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.function.Function;

import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.finances.PriceIndex;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Inflation;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * PRESS-FIN (ERA_ECONOMY_MONEY §7 item 2): the price line of the season's-end letter and of the Finances screen, in
 * words, from the drift the World option "money and inflation" already applies ({@link Inflation}; no second index).
 * Off (or a save with no option) holds prices; Reduced rises "a very little", Historical "a little". The letter speaks
 * of the coming season (the level the rollover sets), the Finances line of today's level since the start season.
 */
public final class PriceLine {

    /** what the line prices: a round £100 of 1888, so a 1-2% drift shows in whole shillings */
    static final BigDecimal BASKET = BigDecimal.valueOf(100);

    private PriceLine() {
    }

    /** @return the game's inflation mode, {@link Inflation#OFF} when the save has none */
    static String mode(SaveGame game) {
        String mode = game == null || game.getWorld() == null ? null : game.getWorld().get(WorldOptions.INFLATION);
        return mode == null ? Inflation.OFF : Inflation.parse(mode);
    }

    /** @return the start season's first year (1888), or the year of {@code day} when the game has no start date */
    static int startYear(SaveGame game, LocalDate day) {
        return game != null && game.getGameStartDate() != null
                ? ContractCalendar.seasonOf(game.getGameStartDate().toLocalDate())
                : ContractCalendar.seasonOf(day);
    }

    /**
     * The letter's line at the season's end on {@code day}: what £100 of the start season will cost next season.
     *
     * @param text the language: key to template
     */
    public static String seasonEnd(SaveGame game, LocalDate day, Function<String, String> text) {
        String mode = mode(game);
        int start = startYear(game, day);
        int seasons = ContractCalendar.seasonOf(day) - start + 1; // the coming season's level
        // ECO-08: the price index's drift from the start season to the coming one (the costs' own ratio, rebased)
        BigDecimal next = Inflation.apply(BASKET, BigDecimal.valueOf(
                Inflation.drift(PriceIndex.table(), mode, start, start + seasons)));
        String key = Inflation.OFF.equals(mode) ? "price_line_held"
                : Inflation.REDUCED.equals(mode) ? "price_line_rose_little" : "price_line_rose";
        return fill(text.apply(key), Money.format(BASKET), String.valueOf(start), Money.format(next));
    }

    /** The Finances line on {@code day}: "Prices since 1888: what cost £100 then costs £102 now." */
    public static String since(SaveGame game, LocalDate day, Function<String, String> text) {
        String mode = mode(game);
        int start = startYear(game, day);
        if (Inflation.OFF.equals(mode)) {
            return fill(text.apply("finances_prices_held"), Money.format(BASKET), String.valueOf(start), "");
        }
        BigDecimal now = Inflation.apply(BASKET, Inflation.drift(game, day)); // ECO-08: since the start, not 1888
        return fill(text.apply("finances_prices_since"), Money.format(BASKET), String.valueOf(start),
                Money.format(now));
    }

    /**
     * ARGREV-14: {@link #since} for the Finances screen: null while prices drift and the day is still in the start
     * season ("what cost 48,160 then costs 48,160 now" tells nothing); a held-prices line is kept.
     */
    public static String sinceOrNull(SaveGame game, LocalDate day, Function<String, String> text) {
        if (!Inflation.OFF.equals(mode(game)) && ContractCalendar.seasonOf(day) <= startYear(game, day)) {
            return null;
        }
        return since(game, day, text);
    }

    private static String fill(String template, String a, String b, String c) {
        return template.replace("{0}", a).replace("{1}", b).replace("{2}", c);
    }
}
