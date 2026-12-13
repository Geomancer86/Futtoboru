package com.rndmodgames.futtoboru.engine.training;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.TrainingGrid;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * TR-2: the training week as a grid, Monday to Saturday by morning and afternoon ({@link TrainingGrid}). The week a
 * club trains to is, in order: a grid set for this week only, else its standing grid, else the single-session week of
 * its plan (its template or the era plan: mornings only, the week's pace: exactly the week of before TR-2, so a club
 * that never touches the grid trains, draws and saves as it did).
 * <ul>
 * <li>A second session in a day (an afternoon) gives {@link #pmGain()} of its gain on top of the morning's and costs
 * more: {@link #pmDrain()} x a session's condition drain, {@link #pmStrain()} x its fatigue strain, and its own knock
 * chance x {@link #pmKnock()} (a separate draw, {@code fork("training-pm:<club>:<day>")}, only on a day with an
 * afternoon, so a week without one draws exactly as before).</li>
 * <li>The match-day rule: no session on a match day (as before) and no afternoon on the eve of a match.</li>
 * <li>AI clubs (D31) build their grid by the same rules from their TR-6a profile: a hard club adds
 * {@link #aiHardCupAfternoons()} afternoon walks to a cup week; careful and thrifty clubs never train twice a day.</li>
 * </ul>
 * Every number is a placeholder (D30), in {@code training/tuning.json} group {@code grid}.
 */
public final class TrainingGrids {

    /** placeholder (D30): the share of an afternoon session's gain (on top of the morning's) */
    static final double PM_GAIN = 0.6;
    /** placeholder (D30): an afternoon's condition drain x a session's */
    static final double PM_DRAIN = 1.25;
    /** placeholder (D30): an afternoon's fatigue strain x a session's (tired legs work harder) */
    static final double PM_STRAIN = 1.4;
    /** placeholder (D30): an afternoon's knock chance x a session's */
    static final double PM_KNOCK = 1.5;
    /** placeholder (D30): afternoon walks a hard-profile AI club adds to a cup week (Tuesday, Thursday) */
    static final double AI_HARD_CUP_AFTERNOONS = 2;
    /** placeholder (D30): the day's strain cut into the five words of the legs (rising) */
    static final double[] LOAD_CUTS = { 0.5, 1.0, 1.6, 2.4 };
    /** placeholder (D30): the day's knock chance per man, per thousand, cut into five words (rising) */
    static final double[] RISK_CUTS = { 1, 2, 4, 7 };
    /** placeholder (D30): the day's sharpening work (ball work 1, runs 0.5, an afternoon at its gain share) */
    static final double[] SHARP_CUTS = { 0.3, 0.6, 0.9, 1.3 };

    private static final String G = "grid";

    /**
     * Test hook (TrainingGridPinTests): true runs the path before TR-2 (every club's week is its plan's single
     * sessions, no afternoons, no AI grid), so a test can prove the shipped grid path saves the same text.
     */
    static boolean legacy;

    private TrainingGrids() {
    }

    public static double pmGain() {
        return TrainingTuning.num(G, "pm-gain", PM_GAIN);
    }

    public static double pmDrain() {
        return TrainingTuning.num(G, "pm-drain", PM_DRAIN);
    }

    public static double pmStrain() {
        return TrainingTuning.num(G, "pm-strain", PM_STRAIN);
    }

    public static double pmKnock() {
        return TrainingTuning.num(G, "pm-knock", PM_KNOCK);
    }

    public static int aiHardCupAfternoons() {
        return (int) Math.round(TrainingTuning.num(G, "ai-hard-cup-afternoons", AI_HARD_CUP_AFTERNOONS));
    }

    /** cut {@code i} (0..3) of a forecast scale: {@code load}, {@code risk} or {@code sharp} */
    public static double cut(String scale, int i) {
        double[] code = "load".equals(scale) ? LOAD_CUTS : "risk".equals(scale) ? RISK_CUTS : SHARP_CUTS;
        return TrainingTuning.num(G, scale + "-cut-" + (i + 1), code[i]);
    }

    private static double[] cuts(String scale) {
        return new double[] { cut(scale, 0), cut(scale, 1), cut(scale, 2), cut(scale, 3) };
    }

    // ------------------------------------------------------------------------------------------------- the week

    /** @return the Monday of {@code day}'s week */
    public static LocalDate monday(LocalDate day) {
        return day.with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    /** @return the grid the club trains to in {@code day}'s week (never null; a fresh object for the plan's week) */
    public static TrainingGrid gridOn(Club club, LocalDate day, TrainingRules rules) {
        ClubTraining t = club.getTraining();
        if (legacy) {
            return TrainingGrid.single(Training.planDays(club, day.getYear(), rules),
                    Training.intensityOf(club, day.getYear(), rules));
        }
        if (t != null && t.getWeekGrid() != null && t.getWeekGridStart() != null
                && t.getWeekGridStart().toLocalDate().equals(monday(day))) {
            return t.getWeekGrid();
        }
        if (t != null && t.isChosen() && t.getGrid() != null) {
            return t.getGrid();
        }
        return TrainingGrid.single(Training.planDays(club, day.getYear(), rules),
                Training.intensityOf(club, day.getYear(), rules));
    }

    /** @return the grid as it stands for the week ahead (without a one-week grid): the template's or the player's */
    public static TrainingGrid standing(Club club, int year, TrainingRules rules) {
        ClubTraining t = club.getTraining();
        if (t != null && t.isChosen() && t.getGrid() != null) {
            return t.getGrid().copy();
        }
        return TrainingGrid.single(Training.planDays(club, year, rules), Training.intensityOf(club, year, rules));
    }

    /**
     * The player sets the week's grid: for every week from now ({@code everyWeek}, the club's own plan: its mornings
     * and pace become the plan, the rest is kept as the standing grid) or for {@code today}'s week only.
     */
    public static void setGrid(Club club, TrainingGrid grid, boolean everyWeek, LocalDateTime today) {
        TrainingGrid g = grid.copy();
        ClubTraining t = Training.of(club);
        t.setSettled(true); // playtest 4 Dec, bug 5: a grid set this week or every week answers the pre-season letter
        t.setTrainerWeek(false); // SHEET-ECS: his grid
        if (everyWeek) {
            Training.setPlan(club, g.getAm(), g.getIntensity());
            t.setGrid(g.hasExtras() ? g : null);
        } else {
            t.setWeekGrid(g, Training.weekStartOf(today));
        }
    }

    /** @return the pace (intensity id) of a morning: its own, else the grid's week pace, else the club's */
    public static String amPace(TrainingGrid g, int d, Club club, int year, TrainingRules rules) {
        String p = g.amPace(d);
        if (p == null) {
            p = g.getIntensity();
        }
        return p != null ? p : Training.intensityOf(club, year, rules);
    }

    /** @return the pace of an afternoon: its own, else the grid's week pace, else the club's */
    public static String pmPace(TrainingGrid g, int d, Club club, int year, TrainingRules rules) {
        String p = g.pmPace(d);
        if (p == null) {
            p = g.getIntensity();
        }
        return p != null ? p : Training.intensityOf(club, year, rules);
    }

    /**
     * @return the afternoon session that day, or null: none in the grid, Sunday, a match day, the eve of a match
     *         (the match-day rule) or a day of a week away
     */
    public static String afternoonOn(Club club, LocalDate day, TrainingRules rules) {
        if (legacy || day.getDayOfWeek() == DayOfWeek.SUNDAY || Training.weekOn(club, day) != null
                || Training.hasMatchOn(club, day) || Training.hasMatchOn(club, day.plusDays(1))) {
            return null;
        }
        String pm = gridOn(club, day, rules).pm(day.getDayOfWeek().getValue() - 1);
        return pm != null && !TrainingRules.REST.equals(rules.activity(pm).group()) ? pm : null;
    }

    // ---------------------------------------------------------------------------------------------------- AI

    /**
     * D31: an AI club's grid by its profile, on top of the template it trains to this week (already applied): a hard
     * club walks in the afternoons of a cup week; every other club keeps the single-session week.
     */
    public static void aiGrid(Club club, String template, LocalDate day, TrainingRules rules) {
        if (legacy) {
            return;
        }
        ClubTraining t = Training.of(club);
        t.setGrid(null);
        if (!TrainingProfiles.HARD.equals(TrainingProfiles.of(club)) || !Training.CUP_WEEK.equals(template)
                || !t.isChosen()) {
            return;
        }
        int n = aiHardCupAfternoons();
        if (n <= 0) {
            return;
        }
        TrainingGrid g = standing(club, day.getYear(), rules);
        int[] order = { 1, 3, 0, 2, 4 }; // Tuesday, Thursday, then Monday, Wednesday, Friday; never Saturday
        for (int i = 0; i < Math.min(n, order.length); i++) {
            g.setPm(order[i], "walking");
        }
        t.setGrid(g);
    }

    // ----------------------------------------------------------------------------------------------- forecast

    /** What a day of the grid is likely to do to a fit man, before the weather and the trainer's hand. */
    public record DayForecast(int weekday, double load, double riskPerThousand, double sharpening, boolean matchDay,
            boolean eve) {

        public int legsBand() {
            return 6 - PerceptionStars.band(load, cuts("load")); // 5 = fresh
        }

        public int riskBand() {
            return PerceptionStars.band(riskPerThousand, cuts("risk")); // 5 = a real risk
        }

        public int sharpBand() {
            return PerceptionStars.band(sharpening, cuts("sharp")); // 5 = much sharpening
        }
    }

    /**
     * @return the forecast of weekday {@code d} (0 = Monday) of a grid for the week of {@code monday}: the load
     *         (fatigue strain), the knock chance per thousand men and the sharpening work. No draw.
     */
    public static DayForecast forecast(Club club, TrainingGrid g, int d, LocalDate monday, TrainingRules rules) {
        LocalDate day = monday.plusDays(d);
        boolean match = Training.hasMatchOn(club, day);
        boolean eve = !match && Training.hasMatchOn(club, day.plusDays(1));
        if (match) {
            return new DayForecast(d, 0, 0, 0, true, false);
        }
        int year = day.getYear();
        double load = 0;
        double risk = 0;
        double sharp = 0;
        TrainingRules.Activity am = rules.activity(g.am(d));
        if (!TrainingRules.REST.equals(am.group())) {
            TrainingRules.Intensity in = rules.intensity(amPace(g, d, club, year, rules));
            load += in.injury() * ("sprints".equals(am.id()) ? Fatigue.sprintLoad() : 1.0);
            risk += am.injury() * in.injury();
            sharp += TrainingRules.TECHNICAL.equals(am.group()) ? 1.0 : 0.5;
        }
        String pmId = eve ? null : g.pm(d);
        TrainingRules.Activity pm = pmId != null ? rules.activity(pmId) : null;
        if (pm != null && !TrainingRules.REST.equals(pm.group())) {
            TrainingRules.Intensity in = rules.intensity(pmPace(g, d, club, year, rules));
            load += in.injury() * ("sprints".equals(pm.id()) ? Fatigue.sprintLoad() : 1.0) * pmStrain();
            risk += pm.injury() * in.injury() * pmKnock();
            sharp += (TrainingRules.TECHNICAL.equals(pm.group()) ? 1.0 : 0.5) * pmGain();
        }
        return new DayForecast(d, load, risk * 1000, sharp, false, eve);
    }

    /** D46: the trainer's forecast as stars: exact for a good trainer, wider the worse he is (no draw) */
    public static PerceptionStars.Rating stars(int band, int trainerSkill) {
        double spread = trainerSkill < 0 ? 2.0
                : Math.max(0, (Training.TRAINER_STAR_CUTS[2] - trainerSkill) * 0.25);
        return PerceptionStars.around(band, new double[] { 1.5, 2.5, 3.5, 4.5 }, spread);
    }
}
