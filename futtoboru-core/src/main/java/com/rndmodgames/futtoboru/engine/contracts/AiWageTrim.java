package com.rndmodgames.futtoboru.engine.contracts;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.finances.BudgetManager;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-ARGM-07 (D31): an AI club whose wage bill is over its means and which is in debt asks its men to take less, as a
 * real committee did when the gates and dues did not cover the pay. On the first Monday of a month the bill comes down
 * by at most {@link #MONTHLY_CUT} of itself towards the means ({@link StartingTerms#engagingMeans}); the new wage is
 * the man's ask too. A club not in debt, within its means, or the player's own club is left alone. Draw-free.
 */
public final class AiWageTrim {

    /** placeholder (D30): the largest share of the bill a committee takes off in a month */
    public static final double MONTHLY_CUT = 0.10;

    private AiWageTrim() {
    }

    /** @return how many clubs trimmed their bill today */
    public static int daily(SaveGame game, int season, LocalDate day) {
        if (game == null || day == null || day.getDayOfWeek() != DayOfWeek.MONDAY || day.getDayOfMonth() > 7) {
            return 0;
        }
        int trimmed = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club != null && trim(game, club, season, day)) {
                trimmed++;
            }
        }
        return trimmed;
    }

    /** @return true when the club's bill was cut */
    static boolean trim(SaveGame game, Club club, int season, LocalDate day) {
        if (club.getPlayerContracts() == null || Shortlists.isHuman(game, club) || BudgetManager.debtLevel(club) < 1) {
            return false;
        }
        BigDecimal means = StartingTerms.engagingMeans(game, club, season, day);
        BigDecimal bill = ContractTerms.wageBill(club, false);
        if (means == null || means.signum() <= 0 || bill.compareTo(means) <= 0) {
            return false;
        }
        BigDecimal floor = bill.multiply(BigDecimal.valueOf(1.0 - MONTHLY_CUT)).setScale(2, RoundingMode.HALF_UP);
        java.util.Map<PlayerContract, BigDecimal> before = new java.util.IdentityHashMap<>();
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c != null && c.getWeeklyWage() != null) {
                before.put(c, c.getWeeklyWage());
            }
        }
        StartingTerms.cutToMeans(club, means.max(floor));
        int men = 0;
        for (var e : before.entrySet()) {
            if (e.getKey().getWeeklyWage() != null && e.getKey().getWeeklyWage().compareTo(e.getValue()) < 0) {
                men++;
            }
        }
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c != null && !c.isAmateur() && c.getWeeklyWage() != null && c.getWeeklyWage().signum() > 0
                    && c.getSeason() != null) {
                c.signAsk(c.getWeeklyWage());
            }
        }
        boolean cut = ContractTerms.wageBill(club, false).compareTo(bill) < 0;
        if (cut) {
            // PAR-LINE: the world says so, with an estimate of the saving (at most one line a month per club)
            com.rndmodgames.futtoboru.engine.finances.AiClubEvents.noteTrim(game, club, day, Math.max(1, men),
                    bill.subtract(ContractTerms.wageBill(club, false)));
            com.rndmodgames.futtoboru.engine.report.AiLedger.hit(club, com.rndmodgames.futtoboru.engine.report.AiLedger.Kind.TRIM);
        }
        return cut;
    }
}
