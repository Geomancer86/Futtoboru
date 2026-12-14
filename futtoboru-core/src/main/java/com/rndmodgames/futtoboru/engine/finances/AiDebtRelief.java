package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-ARGM-08 (D31): an AI member club in debt spends less beyond its wages (staff, secretary, upkeep, kit, offices:
 * {@link #SPEND_FACTOR}), and on the first Monday of a month its members make an appeal that pays a small share of the
 * debt back ({@link #APPEAL_SHARE}). The player's own club is left alone; ENG65C-06: a club without members trims too, without the appeal. Draw-free;
 * both numbers are placeholders (D30).
 */
public final class AiDebtRelief {

    /** placeholder (D30): the share of its non-wage spending an AI member club in debt keeps */
    public static final double SPEND_FACTOR = 0.5;

    /** placeholder (D30): the share of its debt the members' appeal brings in each month */
    public static final double APPEAL_SHARE = 0.04;

    private AiDebtRelief() {
    }

    static boolean applies(SaveGame game, Club club) {
        return trims(game, club) && club.getMembership() != null && club.getMembership().getSocios() > 0;
    }

    /**
     * ENG65C-06 (D31): any AI club in debt trims its running lines, a member club or not (an English 1965 club has no
     * socios: Wealdstone sat at -3.2k with every line untouched); only the members' appeal needs members
     */
    static boolean trims(SaveGame game, Club club) {
        return game != null && club != null && club != game.getCurrentClub() && !Shortlists.isHuman(game, club)
                && BudgetManager.debtLevel(club) >= 1;
    }

    /** @return the factor (at most 1) on the week's non-wage spending of {@code club} */
    public static BigDecimal spendFactor(SaveGame game, Club club) {
        return trims(game, club) ? BigDecimal.valueOf(SPEND_FACTOR) : BigDecimal.ONE;
    }

    /** @return how many clubs held an appeal today */
    public static int daily(SaveGame game, LocalDate day) {
        if (game == null || day == null || day.getDayOfWeek() != DayOfWeek.MONDAY || day.getDayOfMonth() > 7) {
            return 0;
        }
        int held = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club != null && appeal(game, club, day.atStartOfDay())) {
                held++;
            }
        }
        return held;
    }

    /** @return true when the members paid something in */
    static boolean appeal(SaveGame game, Club club, LocalDateTime now) {
        if (!applies(game, club)) {
            return false;
        }
        BigDecimal paid = BudgetManager.debt(club).multiply(BigDecimal.valueOf(APPEAL_SHARE)).setScale(2,
                RoundingMode.HALF_UP);
        if (paid.signum() <= 0) {
            return false;
        }
        Guarantors.book(club, paid, now);
        return true;
    }
}
