package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;

/**
 * W-07 (WORLD_SETTINGS 4.5 and 7): how AI clubs adapt once a law or an invention is in force. Pure readers of the
 * world's state; Living History only (Historical and Sandbox clubs keep the era profile's own dates).
 * <ul>
 * <li><b>Rough play</b>: once a keeper-charge law holds ({@code rules.keeperChargeProtected}), AI clubs choose rough
 * play less: {@link #roughPlayScale} is the multiplier for the AI's charge choices (1 before the law).</li>
 * <li><b>T purchase lag</b>: a T-class invention (nets, boots) reaches a club later the poorer it is: a club buys it
 * {@code purchaseLagMonths} times its wealth shortfall after the invention's date ({@link #purchaseDate}).
 * Wealth is the club's rank by balance in the world, so the richest buys at once and the poorest waits the full lag.
 * An optional per-event {@code affordability} line (WORLD_SETTINGS 4.5) is a data-lane card.</li>
 * </ul>
 */
public final class Adaptations {

    private static final String KEEPER_CHARGE = "rules.keeperChargeProtected";

    private Adaptations() {
    }

    /** True when {@code game} adapts (Living History only). */
    public static boolean adapts(SaveGame game) {
        return Meetings.living(game);
    }

    /** The multiplier on AI rough-play choices on {@code today}: below 1 once the keeper-charge law is in force. */
    public static double roughPlayScale(SaveGame game, EraProfile scheduled, LocalDate today,
            LivingHistoryData data) {
        if (!adapts(game) || scheduled == null || today == null) {
            return 1;
        }
        return scheduled.at(today).getBoolean(KEEPER_CHARGE) ? 1 - data.tuning().roughPlayEase() : 1;
    }

    /** The wealth of {@code club} between 0 (poorest) and 1 (richest): the share of clubs it out-balances. */
    public static double wealth(SaveGame game, Club club) {
        Set<Long> seen = new HashSet<>();
        int below = 0;
        int n = 0;
        double mine = com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club).doubleValue();
        // AI-DOUBT-B (D31): the rivals' balances are read through the doubt the player's screens show, not as the books say
        // (the club's own balance is exact)
        for (Club c : game.getAllClubs()) {
            if (c == null || c.getId() == null || !seen.add(c.getId())) {
                continue;
            }
            n++;
            double b = com.rndmodgames.futtoboru.engine.recruitment.RivalDoubt.money(game, club, c, "balance",
                    com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(c)).doubleValue();
            if (b < mine) {
                below++;
            }
        }
        return n <= 1 ? 1 : (double) below / (n - 1);
    }

    /** Months the club waits after an invention's date: the full lag for the poorest, none for the richest. */
    public static int purchaseLagMonths(SaveGame game, Club club, LivingHistoryData data) {
        if (!adapts(game)) {
            return 0;
        }
        return (int) Math.round(data.tuning().purchaseLagMonths() * (1 - wealth(game, club)));
    }

    /** The day {@code club} has bought the T invention that came on {@code inventionDate}. */
    public static LocalDate purchaseDate(SaveGame game, Club club, LocalDate inventionDate, LivingHistoryData data) {
        return inventionDate.plusMonths(purchaseLagMonths(game, club, data));
    }

    /** True when {@code club} has bought the invention by {@code today}. */
    public static boolean hasBought(SaveGame game, Club club, LocalDate inventionDate, LocalDate today,
            LivingHistoryData data) {
        return !today.isBefore(purchaseDate(game, club, inventionDate, data));
    }
}
