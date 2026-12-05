package com.rndmodgames.futtoboru.tables.club;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMover;

/**
 * WHY-01b: why the committee feels as it does, read from what it kept (WHY-01a movers), pure: its last causes, the
 * League place against the target, and about how many weeks until the next warning at the recent rate.
 *
 * <p>The thresholds mirror {@code CommitteeManager}'s (placeholders, D30; {@code CommitteeMoversTests} checks they
 * agree). The rate is the raw weight of the kept weeks, without the committee's temper or its drift back to an even
 * mood: an estimate in words ("about three weeks"), never a promise.
 */
public final class CommitteeReadout {

    /** {@code CommitteeManager.WARNING_BELOW}, {@code FINAL_WARNING_BELOW}, {@code DISMISS_BELOW}. */
    public static final int WARNING_BELOW = 40;
    public static final int FINAL_WARNING_BELOW = 32;
    public static final int DISMISS_BELOW = 25;
    /** Causes shown. */
    public static final int LATELY = 3;
    /** Beyond this many weeks no warning is "in sight". */
    public static final int HORIZON_WEEKS = 12;

    private CommitteeReadout() {
    }

    /** @return the last {@link #LATELY} things that moved the committee, newest first */
    public static List<CommitteeMover> lately(ClubCommittee c) {
        List<CommitteeMover> all = c != null ? c.getMovers() : List.of();
        return new ArrayList<>(all.subList(0, Math.min(LATELY, all.size())));
    }

    /** RET-02g: a retained-list regret is named for about a year */
    public static final int REGRET_DAYS = 365;

    /**
     * RET-02g: the newest retained-list decision the committee disliked, while it still remembers it (within
     * {@link #REGRET_DAYS} of {@code now}), or null.
     */
    public static CommitteeMover retainedRegret(ClubCommittee c, LocalDateTime now) {
        if (c == null || c.getRetainedRegrets().isEmpty()) {
            return null;
        }
        CommitteeMover r = c.getRetainedRegrets().get(0);
        if (r == null || (now != null && r.getWeek() != null && r.getWeek().plusDays(REGRET_DAYS).isBefore(now))) {
            return null;
        }
        return r;
    }

    /** @return the bundle key of a mover's cause ({@code committee_mover_*}) */
    public static String moverKey(CommitteeMover mover) {
        return "committee_mover_" + mover.getCause();
    }

    /** @return true when the club stands below the place the committee asked for (false without both) */
    public static boolean belowTarget(Integer place, Integer target) {
        return place != null && target != null && place > target;
    }

    /** @return the confidence the next step (warning, final warning, dismissal) comes under */
    public static int nextThreshold(int warnings) {
        return warnings >= 2 ? DISMISS_BELOW : warnings == 1 ? FINAL_WARNING_BELOW : WARNING_BELOW;
    }

    /** @return the bundle key of the next step: {@code committee_why_next_*} */
    public static String nextStepKey(int warnings) {
        return warnings >= 2 ? "committee_why_next_dismissal"
                : warnings == 1 ? "committee_why_next_final" : "committee_why_next_warning";
    }

    /** @return the net weight a week of the kept movers (up minus down), averaged over the weeks they cover */
    public static double weeklyRate(List<CommitteeMover> movers) {
        Map<LocalDateTime, Integer> weeks = new LinkedHashMap<>();
        for (CommitteeMover m : movers) {
            if (m != null && m.getWeek() != null) {
                weeks.merge(m.getWeek(), m.isUp() ? m.getWeight() : -m.getWeight(), Integer::sum);
            }
        }
        if (weeks.isEmpty()) {
            return 0;
        }
        double sum = 0;
        for (int v : weeks.values()) {
            sum += v;
        }
        return sum / weeks.size();
    }

    /**
     * @return about how many weeks until the next step at the recent rate: 0 when the confidence is already under its
     *         line, null when it is not falling or the line is beyond {@link #HORIZON_WEEKS}
     */
    public static Integer weeksToNext(ClubCommittee c) {
        return weeksToNext(c, DISMISS_BELOW);
    }

    /** DIFF-02: the same with the confidence the player's level dismisses him under */
    public static Integer weeksToNext(ClubCommittee c, int dismissBelow) {
        if (c == null) {
            return null;
        }
        int threshold = c.getWarnings() >= 2 ? dismissBelow : nextThreshold(c.getWarnings());
        int confidence = c.getConfidence();
        if (confidence < threshold) {
            return 0;
        }
        double rate = weeklyRate(c.getMovers());
        if (rate >= 0) {
            return null;
        }
        int weeks = (int) Math.ceil((confidence - threshold + 1) / -rate);
        return weeks > HORIZON_WEEKS ? null : Math.max(1, weeks);
    }
}
