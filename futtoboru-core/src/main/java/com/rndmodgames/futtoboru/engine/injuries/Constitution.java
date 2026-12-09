package com.rndmodgames.futtoboru.engine.injuries;

import java.util.LinkedHashMap;
import java.util.Map;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.discipline.DrinkHabits;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.engine.vices.VicesTuning;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * VH-3a: a man's hidden constitution, 0..100 (never shown as a number). Generated once from his id by a fixed hash
 * (the mean of two draws, so most men are middling and a few are delicate or hardy; mean 50), saved on
 * {@link Player#getConstitution()} once it moves. It scales, around 1 at the mean (so a club of average men falls ill,
 * heals and is knocked as often as before): his chance of influenza ({@link #illnessFactor}), the days he is out of
 * an injury or abed ({@link #scaleDays}) and a little of his chance of a knock in a match ({@link #knockFactor}).
 * It drifts on Mondays ({@link #weekly}): down with age past 30, while he lies ill, after a long illness and for a
 * heavy drinker; up slowly under a club's light training week. Every club alike (D31). Every number is a
 * placeholder (D30): VH-1 found no sourced spread for 1888-92.
 */
public final class Constitution {

    /** placeholder (D30): his chance of an illness moves this much over the spread (c = 0: x1.6, c = 100: x0.4) */
    static final double ILLNESS_SPREAD = 0.6;
    /** placeholder (D30): his days out move this much (c = 0: x1.3, c = 100: x0.7) */
    static final double RECOVERY_SPREAD = 0.3;
    /** placeholder (D30): his knock chance moves this much (c = 0: x1.1, c = 100: x0.9) */
    static final double KNOCK_SPREAD = 0.1;
    static final double MID = 50;
    /** placeholder (D30): weekly drift */
    static final double AGE_30 = -0.05;
    static final double AGE_35 = -0.10;
    static final double ILL_WEEK = -0.3;
    static final double LONG_ILLNESS = -0.5;
    static final int LONG_ILLNESS_DAYS = 14;
    static final double HEAVY_DRINK = -0.1;
    static final double HEAVY_DRINK_AT = 60;
    static final double LIGHT_WEEK = 0.06;
    /** hash salts (the habit uses 1) */
    private static final long SALT_A = 5;
    private static final long SALT_B = 6;

    private Constitution() {
    }

    /** @return the constitution a man of this id is born with (0..100, one decimal, mean 50) */
    public static double generate(long id) {
        double u = (DrinkHabits.hash(id, SALT_A) + DrinkHabits.hash(id, SALT_B)) / 2.0;
        return Math.round(1000.0 * u) / 10.0;
    }

    /** @return his constitution; generated from his id the first time (and kept) */
    public static double of(Player p) {
        if (p.getConstitution() == null) {
            p.setConstitution(p.getId() != null ? generate(p.getId()) : MID);
        }
        return p.getConstitution();
    }

    static void shift(Player p, double delta) {
        p.setConstitution(Math.max(0, Math.min(100, of(p) + delta)));
    }

    /** VH-2a: the code defaults of the "constitution" tuning group (health/tuning.json overlays them per era). */
    public static Map<String, Double> codeDefaults() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("illness-spread", (double) ILLNESS_SPREAD);
        m.put("recovery-spread", (double) RECOVERY_SPREAD);
        m.put("knock-spread", (double) KNOCK_SPREAD);
        m.put("age-30", (double) AGE_30);
        m.put("age-35", (double) AGE_35);
        m.put("ill-week", (double) ILL_WEEK);
        m.put("long-illness", (double) LONG_ILLNESS);
        m.put("long-illness-days", (double) LONG_ILLNESS_DAYS);
        m.put("heavy-drink", (double) HEAVY_DRINK);
        m.put("heavy-drink-at", (double) HEAVY_DRINK_AT);
        m.put("light-week", (double) LIGHT_WEEK);
        return m;
    }

    private static double around(Player p, double spread) {
        return 1 + spread * (MID - of(p)) / MID;
    }

    /** @return the factor on his chance of an illness (a delicate man is likelier) */
    public static double illnessFactor(Player p) {
        return around(p, VicesTuning.num("constitution", "illness-spread", ILLNESS_SPREAD));
    }

    /** @return the factor on his days out of an injury or abed */
    public static double recoveryFactor(Player p) {
        return around(p, VicesTuning.num("constitution", "recovery-spread", RECOVERY_SPREAD));
    }

    /** @return the factor on his knock chance in a match (no extra draw) */
    public static double knockFactor(Player p) {
        return around(p, VicesTuning.num("constitution", "knock-spread", KNOCK_SPREAD));
    }

    /** @return his days out scaled by his constitution (one day or none stays as it is, never below one day) */
    public static int scaleDays(Player p, int days) {
        if (days <= 1 || p == null) {
            return days;
        }
        return Math.max(1, (int) Math.round(days * recoveryFactor(p)));
    }

    // ------------------------------------------------------------------------------------------------ words

    /** @return the band 0 (delicate) to 4 (hardy) */
    public static int band(double c) {
        return c < 20 ? 0 : c < 38 ? 1 : c < 62 ? 2 : c < 80 ? 3 : 4;
    }

    /** @return the bundle key of his word (what a judge who has seen enough says) */
    public static String wordKey(Player p) {
        return "makeup_const_" + band(of(p));
    }

    /** @return 1-5 stars of how robust he is (the same bands) */
    public static int stars(Player p) {
        return band(of(p)) + 1;
    }

    // ------------------------------------------------------------------------------------------------ the week

    /** Mondays: every man's constitution drifts (every club, the AI's too). */
    public static void weekly(SaveGame game, LocalDateTime today) {
        if (game == null || today == null || today.getDayOfWeek() != DayOfWeek.MONDAY || game.getAllClubs() == null) {
            return;
        }
        TrainingRules rules = TrainingRules.of(DatabaseLoader.getInstance());
        LocalDate day = today.toLocalDate();
        VicesTuning.setDay(day);
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getPlayers() == null) {
                continue;
            }
            boolean light = "light".equals(Training.intensityOf(club, day.getYear(), rules));
            for (Player p : club.getPlayers()) {
                if (p != null && p.getId() != null) {
                    double d = drift(p, day, light);
                    if (d != 0) {
                        shift(p, d);
                    }
                }
            }
        }
    }

    /** @return this week's change for the man (placeholders) */
    static double drift(Player p, LocalDate day, boolean lightWeek) {
        double d = 0;
        if (p.getPerson() != null && p.getPerson().getBirthDate() != null) {
            long age = ChronoUnit.YEARS.between(p.getPerson().getBirthDate().toLocalDate(), day);
            d += age >= 35 ? VicesTuning.num("constitution", "age-35", AGE_35)
                    : age >= 30 ? VicesTuning.num("constitution", "age-30", AGE_30) : 0;
        }
        if (p.getInjury() != null && p.getInjury().getKindEnum() == InjuryKind.INFLUENZA) {
            d += p.getInjury().getDaysOut() != null && p.getInjury().getDaysOut()
                    >= VicesTuning.num("constitution", "long-illness-days", LONG_ILLNESS_DAYS)
                            ? VicesTuning.num("constitution", "long-illness", LONG_ILLNESS)
                            : VicesTuning.num("constitution", "ill-week", ILL_WEEK);
        }
        d += DrinkHabits.of(p) >= VicesTuning.num("constitution", "heavy-drink-at", HEAVY_DRINK_AT)
                ? VicesTuning.num("constitution", "heavy-drink", HEAVY_DRINK) : 0;
        d += lightWeek ? VicesTuning.num("constitution", "light-week", LIGHT_WEEK) : 0;
        return d;
    }
}
