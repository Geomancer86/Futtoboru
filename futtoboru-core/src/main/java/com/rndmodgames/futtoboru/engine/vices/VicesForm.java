package com.rndmodgames.futtoboru.engine.vices;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.discipline.DrinkHabits;
import com.rndmodgames.futtoboru.engine.injuries.Constitution;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * VH-4b: what drink and illness cost on the field and in the books (consequences only; no new lever, D57).
 * <ul>
 * <li><b>Form.</b> A man with a drink habit above {@code wobble-from} has, on some Saturdays, an off day (a dip of the
 * side's form, up to {@code wobble-dip}); how often follows his habit. The Saturday is picked by a fixed hash of
 * his id and the week, no random draw, so seeded runs of sober sides do not move. A man just up from influenza
 * plays below himself for {@code conv-days} days, the dip fading, larger for a delicate man (constitution).</li>
 * <li><b>Books.</b> A week with men abed costs the club the doctor ({@code medical-week-pence} a man a week, every
 * club alike), booked as a one-off tagged {@link #TAG_MEDICAL}; fines collected are tagged {@link #TAG_FINE}.
 * Wages go on being paid to a man abed (the contract is not touched).</li>
 * </ul>
 * Every number is a placeholder (D30), tuning group {@code vices-form}.
 */
public final class VicesForm {

    public static final String TAG_MEDICAL = "MEDICAL";
    public static final String TAG_FINE = "FINE";
    public static final String GROUP = "vices-form";

    /** placeholder (D30): habit above which a man can have an off Saturday */
    static final double WOBBLE_FROM = 30;
    /** placeholder (D30): chance of an off Saturday per habit point above the line (habit 70: 32 %) */
    static final double WOBBLE_CHANCE = 0.008;
    /** placeholder (D30): the full dip of a man's form on an off day */
    static final double WOBBLE_DIP = 0.06;
    /** placeholder (D30): days after an illness he plays below himself */
    static final double CONV_DAYS = 14;
    /** placeholder (D30): the dip on the first day back (fades to nothing over {@link #CONV_DAYS}) */
    static final double CONV_DIP = 0.07;
    /** placeholder (D30): a delicate man (constitution 0) feels it x1.5, a hardy one (100) x0.5 */
    static final double CONV_SPREAD = 0.5;
    /** placeholder (D30): the doctor's bill for a man abed, pence a week */
    static final double MEDICAL_WEEK_PENCE = 24;
    private static final long SALT_WOBBLE = 11;

    private VicesForm() {
    }

    /** The code defaults of the {@code vices-form} tuning group (health/tuning.json overlays them per era). */
    public static Map<String, Double> codeDefaults() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("wobble-from", WOBBLE_FROM);
        m.put("wobble-chance", WOBBLE_CHANCE);
        m.put("wobble-dip", WOBBLE_DIP);
        m.put("conv-days", CONV_DAYS);
        m.put("conv-dip", CONV_DIP);
        m.put("conv-spread", CONV_SPREAD);
        m.put("medical-week-pence", MEDICAL_WEEK_PENCE);
        return m;
    }

    private static double num(String key) {
        return VicesTuning.num(GROUP, key, codeDefaults().get(key));
    }

    // ------------------------------------------------------------------------------------------------ form

    /** @return the dip (0..1) of his form on this day from drink: 0 on most days, a bad Saturday now and then */
    public static double wobble(Player p, LocalDate day) {
        if (p == null || p.getId() == null || day == null || DrinkHabits.pledged(p)) {
            return 0;
        }
        double habit = DrinkHabits.of(p);
        double from = num("wobble-from");
        if (habit <= from) {
            return 0;
        }
        double chance = Math.min(0.6, (habit - from) * num("wobble-chance"));
        double roll = DrinkHabits.hash(p.getId() + 7919L * Math.floorDiv(day.toEpochDay(), 7L), SALT_WOBBLE);
        return roll < chance ? num("wobble-dip") * Math.min(1.0, 0.5 + habit / 100.0) : 0;
    }

    /** @return the dip (0..1) of his form on this day from a recent illness: fades over the days, bigger if delicate */
    public static double convalescence(Player p, LocalDate day) {
        if (p == null || day == null || p.getBackFromIllnessOn() == null) {
            return 0;
        }
        long days = ChronoUnit.DAYS.between(p.getBackFromIllnessOn().toLocalDate(), day);
        double span = num("conv-days");
        if (days < 0 || days >= span) {
            return 0;
        }
        double scale = 1 + num("conv-spread") * (50 - Constitution.of(p)) / 50.0;
        return num("conv-dip") * (1 - days / span) * Math.max(0, scale);
    }

    /**
     * ENG-SIDE: one man's share of {@link #sideFactor}, for the ECS engine, which plays men, not a side: 1 less his
     * drink wobble and his convalescence dip on that day (exactly 1 for a sober, well man or a null day).
     */
    public static double manFactor(Player p, LocalDate day) {
        if (p == null || day == null) {
            return 1.0;
        }
        double dip = wobble(p, day) + convalescence(p, day);
        return dip == 0 ? 1.0 : 1.0 - dip;
    }

    /** @return the factor on a side's form from its eleven's drink and illness (1 for a sober, well side) */
    public static double sideFactor(List<Player> onField, LocalDate day) {
        if (onField == null || onField.isEmpty() || day == null) {
            return 1.0;
        }
        double dip = 0;
        for (Player p : onField) {
            dip += wobble(p, day) + convalescence(p, day);
        }
        return 1.0 - dip / onField.size();
    }

    // ------------------------------------------------------------------------------------------------ books

    /** Mondays: the doctor's week for every club with men abed ill (the AI clubs too, D31). */
    public static void weekly(SaveGame game, LocalDateTime today) {
        if (game == null || today == null || today.getDayOfWeek() != DayOfWeek.MONDAY || game.getAllClubs() == null) {
            return;
        }
        VicesTuning.setDay(today.toLocalDate());
        for (Club club : ContractManager.uniqueClubs(game)) {
            int abed = abedIll(club, today.toLocalDate());
            if (abed > 0) {
                book(club, BigDecimal.valueOf(abed * num("medical-week-pence")).divide(BigDecimal.valueOf(240), 4,
                        RoundingMode.HALF_UP), today);
            }
        }
    }

    /** @return the club's men abed with an illness on that day */
    public static int abedIll(Club club, LocalDate day) {
        int n = 0;
        if (club != null && club.getPlayers() != null) {
            for (Player p : club.getPlayers()) {
                if (p != null && p.getInjury() != null && p.getInjury().getKindEnum() != null
                        && p.getInjury().getKindEnum().isIllness()
                        && (p.getInjury().getUntil() == null || p.getInjury().getUntil().toLocalDate().isAfter(day))) {
                    n++;
                }
            }
        }
        return n;
    }

    /** Books the doctor's bill once (administrative expenses of a tagged one-off), off the balance. */
    static void book(Club club, BigDecimal pounds, LocalDateTime now) {
        if (club == null || pounds == null || pounds.signum() <= 0) {
            return;
        }
        BigDecimal cost = com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, pounds); // ECO-06: in the club's own money
        ClubExpenses e = new ClubExpenses(club.getId(), now, now, Shortlists.ONE_OFF);
        e.setAdministrativeExpenses(cost);
        e.setTag(TAG_MEDICAL);
        e.calculateTotal();
        club.addExpense(e);
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        club.setClubBalance(balance.subtract(cost));
        club.setSeasonExpenditure(club.getSeasonExpenditure().add(cost));
        club.setMonthExpenditure(club.getMonthExpenditure().add(cost));
    }

    /** @return the doctor's and bone-setter's bills booked since {@code from} */
    public static BigDecimal medicalSince(Club club, LocalDateTime from) {
        return sum(club, from, TAG_MEDICAL, false);
    }

    /** @return the fines collected since {@code from} */
    public static BigDecimal finesSince(Club club, LocalDateTime from) {
        return sum(club, from, TAG_FINE, true);
    }

    private static BigDecimal sum(Club club, LocalDateTime from, String tag, boolean income) {
        BigDecimal total = BigDecimal.ZERO;
        if (club == null || club.getExpensesHistory() == null) {
            return total;
        }
        for (ClubExpenses e : club.getExpensesHistory()) {
            if (e != null && tag.equals(e.getTag()) && e.getPeriodStart() != null
                    && (from == null || !e.getPeriodStart().isBefore(from))) {
                BigDecimal v = income ? e.getOtherIncome() : e.getTotalExpenses();
                total = total.add(v != null ? v : BigDecimal.ZERO);
            }
        }
        return total;
    }

    /** @return the weekly wage still paid to the men abed (ill or hurt) today: the books carry them */
    public static BigDecimal wagesToMenAbed(Club club, LocalDate day) {
        BigDecimal total = BigDecimal.ZERO;
        if (club == null || club.getPlayers() == null || club.getPlayerContracts() == null) {
            return total;
        }
        for (Player p : club.getPlayers()) {
            if (p == null || p.getInjury() == null || p.getId() == null || p.getInjury().getUntil() != null
                    && !p.getInjury().getUntil().toLocalDate().isAfter(day)) {
                continue;
            }
            for (PlayerContract c : club.getPlayerContracts()) {
                if (c != null && Boolean.TRUE.equals(c.getIsActive()) && p.getId().equals(c.getPlayerId())
                        && c.getWeeklyWage() != null) {
                    total = total.add(c.getWeeklyWage());
                }
            }
        }
        return total;
    }
}
