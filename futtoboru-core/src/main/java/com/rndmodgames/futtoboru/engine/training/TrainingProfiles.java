package com.rndmodgames.futtoboru.engine.training;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TR-6a: an AI club's training profile (D31: the AI chooses among the player's own options). Drawn from its trainer's
 * judging skills (physical: drives hard, mental: careful) and its committee's character (patience, generosity) with a
 * small seeded jitter per club and trainer, kept on {@link ClubTraining} with the trainer it was drawn for: when
 * the trainer changes the profile is drawn again ("a new trainer, a new way").
 * <ul>
 * <li><b>hard</b>: more intensity (the cup week's hard sessions on alternate weeks), more weeks away, rests only when
 * the men are well worn, spends on roads and ball work, keeps the beer;</li>
 * <li><b>careful</b>: rest first (the recovery week comes earlier), the spa over the seaside, a fuller purse for
 * baths and the table, no hard weeks;</li>
 * <li><b>thrifty</b>: the cheap regimes, the inn or nothing for a week away, the captain takes two sessions a week.</li>
 * </ul>
 * Every number is a placeholder (D30).
 */
public final class TrainingProfiles {

    public static final String HARD = "hard";
    public static final String CAREFUL = "careful";
    public static final String THRIFTY = "thrifty";
    public static final List<String> ALL = List.of(HARD, CAREFUL, THRIFTY);

    /** placeholder (D30): the jitter on each score, so equal clubs still differ */
    static final double JITTER = 0.35;
    /** placeholder (D30): a balance under this many pounds pushes a club to thrift */
    static final double POOR_POUNDS = 150;
    /** placeholder (D30): the weekdays (0 = Monday) a thrifty club hands to its captain */
    static final List<Integer> THRIFTY_CAPTAIN_DAYS = List.of(1, 3);

    /** placeholder (D30): the week-away chance times, by profile */
    static final double HARD_WEEK = 1.6;
    static final double CAREFUL_WEEK = 0.9;
    static final double THRIFTY_WEEK = 0.5;
    /** placeholder (D30): the regime's weekly purse times, by profile */
    static final double HARD_PURSE = 1.0;
    static final double CAREFUL_PURSE = 1.5;
    static final double THRIFTY_PURSE = 0.25;
    /** placeholder (D30): a careful club rests this many points of mean condition sooner, a hard club this many later */
    static final double CAREFUL_EARLY = 8;
    static final double HARD_LATE = 12;
    /** placeholder (D30): fatigue points: careful rests this much sooner, hard this much later than Fatigue.AI_RECOVER */
    static final double CAREFUL_FATIGUE = 12;
    static final double HARD_FATIGUE = 12;

    private TrainingProfiles() {
    }

    /** @return the club's stored profile id, or null */
    public static String of(Club club) {
        return club != null && club.getTraining() != null ? club.getTraining().getProfile() : null;
    }

    /** @return the profile's score for these judges: trainer skills (3..23), committee means (0..1) */
    static double[] scores(int physical, int mental, double patience, double generosity, double poor) {
        double hard = (physical - 12) / 6.0 + (0.5 - patience) * 2;
        double careful = (mental - 10) / 6.0 + (patience - 0.5) * 2;
        double thrifty = (0.5 - generosity) * 3 + poor;
        return new double[] { hard, careful, thrifty };
    }

    /** @return the profile this club's trainer and committee draw (never stored; {@link #refresh} stores it) */
    public static String choose(SaveGame game, Club club) {
        Person trainer = StaffRoles.trainerOf(game, club);
        StaffJudgement j = trainer != null ? trainer.getJudgement() : null;
        int physical = j != null ? j.getPhysical() : 12;
        int mental = j != null ? j.getMental() : 10;
        double patience = 0.5;
        double generosity = 0.5;
        if (club.getCommittee() != null && club.getCommittee().getMembers() != null
                && !club.getCommittee().getMembers().isEmpty()) {
            double p = 0;
            double g = 0;
            int n = 0;
            for (CommitteeMember m : club.getCommittee().getMembers()) {
                if (m != null) {
                    p += m.getPatience();
                    g += m.getGenerosity();
                    n++;
                }
            }
            if (n > 0) {
                patience = p / n;
                generosity = g / n;
            }
        }
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        double poor = balance.doubleValue() < POOR_POUNDS ? 0.5 : 0;
        double[] s = scores(physical, mental, patience, generosity, poor);
        long seed = game != null && game.getSeed() != null ? game.getSeed() : 0L;
        RandomSource rng = RandomSource.seeded(seed).fork("training-profile:" + club.getId() + ":"
                + (trainer != null ? trainer.getId() : "none"));
        int best = 0;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < s.length; i++) {
            double v = s[i] + (rng.nextDouble() - 0.5) * 2 * JITTER;
            if (v > bestScore) {
                bestScore = v;
                best = i;
            }
        }
        return ALL.get(best);
    }

    /**
     * Draws the club's profile when it has none or its trainer changed since (a new man, a new way); a thrifty club's
     * captain days are set too. Run on an AI club's Mondays.
     *
     * @return true when the profile was (re)drawn
     */
    public static boolean refresh(SaveGame game, Club club) {
        ClubTraining t = Training.of(club);
        Person trainer = StaffRoles.trainerOf(game, club);
        Long id = trainer != null ? trainer.getId() : null;
        boolean drawn = t.getProfile() == null || !java.util.Objects.equals(id, t.getProfileTrainer());
        if (drawn) {
            t.setProfile(choose(game, club), id);
            t.getCaptainDays().clear();
            if (THRIFTY.equals(t.getProfile())) {
                for (int d : THRIFTY_CAPTAIN_DAYS) {
                    t.setCaptainDay(d, true);
                }
            }
        }
        return drawn;
    }

    // ---------------------------------------------------------------------------------------------- the choices

    /** @return the week-away chance times of the profile (1 without one) */
    public static double weekTimes(String profile) {
        return HARD.equals(profile) ? HARD_WEEK : CAREFUL.equals(profile) ? CAREFUL_WEEK
                : THRIFTY.equals(profile) ? THRIFTY_WEEK : 1;
    }

    /** @return the regime purse times of the profile (1 without one) */
    public static double purseTimes(String profile) {
        return HARD.equals(profile) ? HARD_PURSE : CAREFUL.equals(profile) ? CAREFUL_PURSE
                : THRIFTY.equals(profile) ? THRIFTY_PURSE : 1;
    }

    /** @return the kinds of regime this profile does not spend on (the neutral method stays) */
    public static Set<String> skipKinds(String profile) {
        return HARD.equals(profile) ? Set.of(TrainingMethods.BATHS, TrainingMethods.DRINK) : Set.of();
    }

    /** @return the week-away tier the profile takes in place of the tier the tie asks for */
    public static String tierFor(String profile, String wanted) {
        if (THRIFTY.equals(profile)) {
            return AwayVenues.INN;
        }
        if (CAREFUL.equals(profile) && AwayVenues.SEASIDE.equals(wanted)) {
            return AwayVenues.SPA; // spa over seaside
        }
        return wanted;
    }

    /**
     * @return the template an AI club of this profile trains to; {@code base} is what the plain rule chose (pre-season
     *         by date, a cup week near a tie, recovery when worn, else the era week)
     */
    static String template(String profile, String base, double condition, double fatigue, double pivot, java.time.LocalDate day,
            boolean hasRecovery, boolean hasCup) {
        if (profile == null) {
            return base;
        }
        boolean worn = condition < pivot || fatigue >= Fatigue.AI_RECOVER;
        if (HARD.equals(profile)) {
            if (Training.RECOVERY.equals(base)) {
                boolean wornBadly = condition < pivot - HARD_LATE / 2 || fatigue >= Fatigue.AI_RECOVER + HARD_FATIGUE;
                if (!wornBadly) {
                    return Training.ERA_WEEK; // rests only when worn
                }
            } else if (Training.ERA_WEEK.equals(base) && hasCup && !worn && weekOfYear(day) % 2 == 0) {
                return Training.CUP_WEEK; // the hard sessions on alternate weeks
            }
            return base;
        }
        if (CAREFUL.equals(profile)) {
            if (Training.CUP_WEEK.equals(base) && !hasRecovery) {
                return base;
            }
            if (Training.ERA_WEEK.equals(base) && hasRecovery
                    && (condition < pivot + CAREFUL_EARLY || fatigue >= Fatigue.AI_RECOVER - CAREFUL_FATIGUE)) {
                return Training.RECOVERY; // rest first
            }
        }
        return base;
    }

    private static int weekOfYear(java.time.LocalDate day) {
        return day.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR);
    }
}
