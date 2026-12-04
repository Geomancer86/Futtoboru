package com.rndmodgames.futtoboru.engine.training;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.SpecialTrainingWeek;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.engine.team.MatchFitness;
import com.rndmodgames.futtoboru.engine.temporal.Postponements;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * TR-3a: a man's hidden fatigue, 0..100, apart from his condition (training and matches wear and win it) and from his
 * match fitness ({@link MatchFitness}, days since a game). Hard training days, runs and matches build it (more for an
 * older man, more after a week away); rest days and ordinary days drain it. High fatigue costs the side a little on
 * Saturday ({@link #sideFactor}) and lifts the knock chance a little ({@link #knockFactor}); a man who has done
 * little work is rusty ({@link #edge}): the secretary trades a hard week (sharp, tired) against an easy one (fresh,
 * rusty). Weather: a frozen ground stops ball work and softens runs, a heavy wet ground makes running harder
 * ({@link #groundOn}). Shown in words and stars only. All numbers are <b>placeholder</b> (D30).
 */
public final class Fatigue {

    /** placeholder (D30): what a man starts at before any day counted him (a settled week's level) */
    public static final double START = 30;
    /** placeholder (D30): fatigue a session builds at normal strain (times the intensity's strain, the age factor) */
    public static final double SESSION_BUILD = 4;
    /** placeholder (D30): sprints are harder on the legs than the other work */
    public static final double SPRINT_LOAD = 1.25;
    /** placeholder (D30): fatigue a day of a week away builds at normal strain (the travel and the change of air) */
    public static final double AWAY_BUILD = 5;
    /** placeholder (D30): fatigue a match builds (times the age factor) */
    public static final double MATCH_BUILD = 10;
    /** placeholder (D30): a match within {@link #AFTER_AWAY_DAYS} of a week away builds this much more (x 1 + this) */
    public static final double AFTER_AWAY_EXTRA = 0.3;
    public static final int AFTER_AWAY_DAYS = 4;
    /** placeholder (D30): a tired man tires more in a match (x 1 + this x fatigue / 100) */
    public static final double MATCH_TIRED_EXTRA = 0.5;
    /** placeholder (D30): a rest day (or a day out injured) keeps this share of what he has, less {@link #REST_DROP} */
    public static final double REST_KEEP = 0.82;
    public static final double REST_DROP = 2;
    /** placeholder (D30): an ordinary day keeps this share */
    public static final double DAY_KEEP = 0.96;
    /** placeholder (D30): frost halves the strain of a run; a heavy ground adds this share to it */
    public static final double FROST_RUN_STRAIN = 0.5;
    public static final double HEAVY_EXTRA = 0.4;
    /** placeholder (D30): frost softens a run's gain (the condition it wins and the drift it trains) to this share */
    public static final double FROST_RUN_GAIN = 0.6;
    /** placeholder (D30): the instant result: x (1 - weight x (fatigue - pivot) / 100) above the pivot */
    public static final double RESULT_WEIGHT = 0.10;
    public static final double RESULT_PIVOT = 45;
    /** placeholder (D30): the instant result: x (1 - weight x (100 - edge) / 100), the rust of a man short of work */
    public static final double RUST_WEIGHT = 0.05;
    /** placeholder (D30): a man at or above this fatigue has done the work that keeps him sharp; below, he is rusty */
    public static final double WORK_FOR_EDGE = 25;
    /** placeholder (D30): the knock chance x (1 + this x (fatigue - START) / 100) */
    public static final double KNOCK_EXTRA = 0.5;
    /** placeholder (D30): the AI club rests its men (recovery week) at or above this squad mean */
    public static final double AI_RECOVER = 55;
    /** placeholder (D30): the cuts of the fatigue words, fresh to worn out (0..100) */
    public static final double[] CUTS = { 15, 35, 55, 75 };
    private static final String[] WORDS = { "training_fatigue_1", "training_fatigue_2", "training_fatigue_3",
            "training_fatigue_4", "training_fatigue_5" };

    /** What the ground is for training on a day. */
    public enum Ground {
        FINE, FROST, HEAVY
    }


    private static final String G = "fatigue";

    /** TR-1: start (data, else {@link #START}) */
    public static double start() {
        return TrainingTuning.num(G, "start", START);
    }

    /** TR-1: session-build (data, else {@link #SESSION_BUILD}) */
    public static double sessionBuild() {
        return TrainingTuning.num(G, "session-build", SESSION_BUILD);
    }

    /** TR-1: sprint-load (data, else {@link #SPRINT_LOAD}) */
    public static double sprintLoad() {
        return TrainingTuning.num(G, "sprint-load", SPRINT_LOAD);
    }

    /** TR-1: away-build (data, else {@link #AWAY_BUILD}) */
    public static double awayBuild() {
        return TrainingTuning.num(G, "away-build", AWAY_BUILD);
    }

    /** TR-1: match-build (data, else {@link #MATCH_BUILD}) */
    public static double matchBuild() {
        return TrainingTuning.num(G, "match-build", MATCH_BUILD);
    }

    /** TR-1: after-away-extra (data, else {@link #AFTER_AWAY_EXTRA}) */
    public static double afterAwayExtra() {
        return TrainingTuning.num(G, "after-away-extra", AFTER_AWAY_EXTRA);
    }

    /** TR-1: after-away-days (data, else {@link #AFTER_AWAY_DAYS}) */
    public static int afterAwayDays() {
        return (int) Math.round(TrainingTuning.num(G, "after-away-days", AFTER_AWAY_DAYS));
    }

    /** TR-1: match-tired-extra (data, else {@link #MATCH_TIRED_EXTRA}) */
    public static double matchTiredExtra() {
        return TrainingTuning.num(G, "match-tired-extra", MATCH_TIRED_EXTRA);
    }

    /** TR-1: rest-keep (data, else {@link #REST_KEEP}) */
    public static double restKeep() {
        return TrainingTuning.num(G, "rest-keep", REST_KEEP);
    }

    /** TR-1: rest-drop (data, else {@link #REST_DROP}) */
    public static double restDrop() {
        return TrainingTuning.num(G, "rest-drop", REST_DROP);
    }

    /** TR-1: day-keep (data, else {@link #DAY_KEEP}) */
    public static double dayKeep() {
        return TrainingTuning.num(G, "day-keep", DAY_KEEP);
    }

    /** TR-1: frost-run-strain (data, else {@link #FROST_RUN_STRAIN}) */
    public static double frostRunStrain() {
        return TrainingTuning.num(G, "frost-run-strain", FROST_RUN_STRAIN);
    }

    /** TR-1: heavy-extra (data, else {@link #HEAVY_EXTRA}) */
    public static double heavyExtra() {
        return TrainingTuning.num(G, "heavy-extra", HEAVY_EXTRA);
    }

    /** TR-1: frost-run-gain (data, else {@link #FROST_RUN_GAIN}) */
    public static double frostRunGain() {
        return TrainingTuning.num(G, "frost-run-gain", FROST_RUN_GAIN);
    }

    /** TR-1: result-weight (data, else {@link #RESULT_WEIGHT}) */
    public static double resultWeight() {
        return TrainingTuning.num(G, "result-weight", RESULT_WEIGHT);
    }

    /** TR-1: result-pivot (data, else {@link #RESULT_PIVOT}) */
    public static double resultPivot() {
        return TrainingTuning.num(G, "result-pivot", RESULT_PIVOT);
    }

    /** TR-1: rust-weight (data, else {@link #RUST_WEIGHT}) */
    public static double rustWeight() {
        return TrainingTuning.num(G, "rust-weight", RUST_WEIGHT);
    }

    /** TR-1: work-for-edge (data, else {@link #WORK_FOR_EDGE}) */
    public static double workForEdge() {
        return TrainingTuning.num(G, "work-for-edge", WORK_FOR_EDGE);
    }

    /** TR-1: knock-extra (data, else {@link #KNOCK_EXTRA}) */
    public static double knockExtra() {
        return TrainingTuning.num(G, "knock-extra", KNOCK_EXTRA);
    }

    /** TR-1: ai-recover (data, else {@link #AI_RECOVER}) */
    public static double aiRecover() {
        return TrainingTuning.num(G, "ai-recover", AI_RECOVER);
    }

    /** TR-1: cut {@code i} (0..3) of the fatigue words (data, else {@link #CUTS}) */
    public static double cut(int i) {
        return TrainingTuning.num(G, "cut-" + (i + 1), CUTS[i]);
    }

    private static double[] cuts() {
        return new double[] { cut(0), cut(1), cut(2), cut(3) };
    }

    private Fatigue() {
    }

    /** @return the man's fatigue 0..100 ({@link #START} before a day counted him) */
    public static double of(Player p) {
        return p != null && p.getFatigue() != null ? p.getFatigue() : start();
    }

    /** TRAVEL-01: a journey tires a man (more when {@code delta} is positive), kept within 0..100. */
    public static void add(Player p, double delta) {
        if (p != null && delta != 0) {
            set(p, of(p) + delta);
        }
    }

    static void set(Player p, double f) {
        p.setFatigue(Math.round(Math.max(0, Math.min(100, f)) * 100) / 100.0);
    }

    /** 0.9 for a lad of 21 or less, 1 to 28, then 5 % more a year to 1.4 (null day or birth: 1). */
    public static double ageFactor(Player p, LocalDate day) {
        if (p == null || day == null || p.getPerson() == null || p.getPerson().getBirthDate() == null) {
            return 1.0;
        }
        long age = ChronoUnit.YEARS.between(p.getPerson().getBirthDate().toLocalDate(), day);
        double prime = TrainingTuning.num(G, "age-prime-to", 28);
        return age <= TrainingTuning.num(G, "age-young-to", 21) ? TrainingTuning.num(G, "age-young-factor", 0.9)
                : age <= prime ? 1.0 : Math.min(TrainingTuning.num(G, "age-max-factor", 1.4),
                        1.0 + TrainingTuning.num(G, "age-step", 0.05) * (age - prime));
    }

    // ----------------------------------------------------------------------------------------- the day's steps

    /** A man's day of training: {@code strain} = the intensity's strain x the work's load (the weather's too). */
    static void trainingDay(Player p, LocalDate day, double strain) {
        set(p, of(p) * dayKeep() + sessionBuild() * strain * ageFactor(p, day));
    }

    /** A day of a week away at the week's strain. */
    static void awayDay(Player p, LocalDate day, double strain) {
        set(p, of(p) * dayKeep() + awayBuild() * strain * ageFactor(p, day));
    }

    /** A rest day, a match day or a day out injured: he drains faster, an older man slower. */
    static void restDay(Player p, LocalDate day) {
        double age = ageFactor(p, day);
        set(p, of(p) * (1 - (1 - restKeep()) / age) - restDrop() / age);
    }

    /** He played on {@code day}: more for an older man, a tired man and after a week away. */
    static void afterMatch(Club club, Player p, LocalDate day) {
        if (p == null) {
            return;
        }
        double build = matchBuild() * ageFactor(p, day) * (1 + matchTiredExtra() * of(p) / 100);
        if (wasAway(club, day)) {
            build *= 1 + afterAwayExtra();
        }
        set(p, of(p) + build);
    }

    /** @return true when the club's men came back from a week away within {@link #AFTER_AWAY_DAYS} days of {@code day} */
    static boolean wasAway(Club club, LocalDate day) {
        if (club == null || day == null || club.getTraining() == null) {
            return false;
        }
        for (SpecialTrainingWeek w : club.getTraining().getWeeks()) {
            if (w.getEnd() != null) {
                long gap = ChronoUnit.DAYS.between(w.getEnd().toLocalDate(), day);
                if (gap >= 0 && gap <= afterAwayDays()) {
                    return true;
                }
            }
        }
        return false;
    }

    // ---------------------------------------------------------------------------------------------- weather

    /** The club's training ground on {@code day}: frozen (ball work off, runs soft), heavy and wet, or fine. */
    public static Ground groundOn(RandomSource root, Club club, LocalDate day) {
        if (root == null || club == null || day == null) {
            return Ground.FINE;
        }
        MatchWeather w = Postponements.weatherOn(root, day, MatchWeather.groundOf(club));
        if (w.surface() == Surface.FROZEN) {
            return Ground.FROST;
        }
        if (w.surface() == Surface.MUDDY || w.surface() == Surface.WET && w.wetness() >= PitchConditions.RAIN) {
            return Ground.HEAVY;
        }
        return Ground.FINE;
    }

    // ----------------------------------------------------------------------------------------- Saturday's cost

    /** @return how worked he is, 0..100: his match fitness, capped by the work he has done lately (rusty when idle) */
    public static double edge(Player p, LocalDate day) {
        double work = MatchFitness.FLOOR + (100 - MatchFitness.FLOOR) * Math.min(1, of(p) / workForEdge());
        return Math.min(MatchFitness.of(p, day), work);
    }

    /**
     * The instant result: x (1 - {@link #RESULT_WEIGHT} x (mean fatigue - pivot) / 100) above the pivot, x
     * (1 - {@link #RUST_WEIGHT} x (100 - mean edge) / 100) for rust; 1 for nobody. At most about -5.5 % and -3 %.
     */
    public static double sideFactor(List<Player> onField, LocalDate day) {
        if (onField == null || onField.isEmpty()) {
            return 1.0;
        }
        double f = 0;
        double e = 0;
        for (Player p : onField) {
            f += of(p);
            e += day != null ? edge(p, day) : 100;
        }
        f /= onField.size();
        e /= onField.size();
        return (1.0 - resultWeight() * Math.max(0, f - resultPivot()) / 100.0) * (1.0 - rustWeight() * (100 - e) / 100.0);
    }

    /**
     * ENG-SIDE: one man's share of {@link #sideFactor}, for the ECS engine, which plays men, not a side: x (1 -
     * {@link #RESULT_WEIGHT} x (fatigue - pivot) / 100) above the pivot, x (1 - {@link #RUST_WEIGHT} x (100 - edge) /
     * 100) for rust (null day: no rust). Exactly 1 for a settled man (fatigue at or below the pivot, match fit).
     */
    public static double manFactor(Player p, LocalDate day) {
        if (p == null) {
            return 1.0;
        }
        double tired = Math.max(0, of(p) - resultPivot());
        double rust = day != null ? 100 - edge(p, day) : 0;
        if (tired == 0 && rust == 0) {
            return 1.0;
        }
        return (1.0 - resultWeight() * tired / 100.0) * (1.0 - rustWeight() * rust / 100.0);
    }

    /** @return the factor on the man's knock chance: 1 at the settled level ({@link #START}, so the calibrated knock rate holds), less when fresh, up to 1 + 0.7 x {@link #KNOCK_EXTRA} worn out */
    public static double knockFactor(Player p) {
        return 1 + knockExtra() * (of(p) - start()) / 100.0;
    }

    // ------------------------------------------------------------------------------------------------- squad

    /** @return the squad's mean fatigue ({@link #START} for an empty squad) */
    public static double mean(Club club) {
        double sum = 0;
        int n = 0;
        if (club != null && club.getPlayers() != null) {
            for (Player p : club.getPlayers()) {
                if (p != null) {
                    sum += of(p);
                    n++;
                }
            }
        }
        return n > 0 ? sum / n : start();
    }

    /** @return the squad's mean edge on {@code day} (100 for an empty squad) */
    public static double meanEdge(Club club, LocalDate day) {
        double sum = 0;
        int n = 0;
        if (club != null && club.getPlayers() != null) {
            for (Player p : club.getPlayers()) {
                if (p != null) {
                    sum += edge(p, day);
                    n++;
                }
            }
        }
        return n > 0 ? sum / n : 100;
    }

    /** the bundle key of the word for a fatigue of 0..100 (fresh to worn out) */
    public static String wordKey(double fatigue) {
        return WORDS[PerceptionStars.band(fatigue, cuts()) - 1];
    }

    /** D46: freshness as exact stars (five stars = fresh: the fatigue scale turned about) */
    public static PerceptionStars.Rating freshStars(double fatigue) {
        return PerceptionStars.onScale(100 - fatigue,
                new double[] { 100 - cut(3), 100 - cut(2), 100 - cut(1), 100 - cut(0) });
    }
}
