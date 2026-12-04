package com.rndmodgames.futtoboru.engine.jobs;

import com.rndmodgames.futtoboru.data.Person;

/**
 * CAREER-01 (D31): a secretary's standing with the football world ({@code Person.reputation}, 0-100) moves once a
 * season, when his committee judges the season, for the player and every AI secretary alike. A pure function: no
 * dice, so no random stream changes. Inputs: the league finish against the committee's target, a title, the cup
 * ties against what was expected, the books, the years in the post and the size of the club (a bigger club's step
 * counts more); a dismissal takes a fixed drop. Every number is a placeholder (D30).
 */
public final class SecretaryFame {

    /** the most a season adds / takes off */
    public static final int MAX_RISE = 10;
    public static final int MAX_FALL = 8;
    /** a dismissal takes this off at once */
    public static final int DISMISSED_DROP = 6;
    /** a title adds this, before the club's weight */
    static final int TITLE = 4;
    /** years in post (full seasons) from which a steady man gains one more a season */
    static final int YEARS_FOR_STEADY = 2;

    private SecretaryFame() {
    }

    /**
     * The season's change in standing.
     *
     * @param place his club's final place, or null when unknown
     * @param target the place the committee asked for, or null
     * @param cupMet cup ties: positive met, negative missed, 0 none played
     * @param balanceMet the books met the committee's expectation
     * @param yearsInPost full years he has held the post
     * @param rank 0 small, 1 middling, 2 leading club
     */
    public static int seasonDelta(Integer place, Integer target, int cupMet, boolean balanceMet, int yearsInPost,
            int rank) {
        double d = 0;
        if (place != null && target != null) {
            if (place <= target) {
                d += 2 + Math.min(4, target - place);
            } else {
                d -= Math.min(5, 1 + (place - target));
            }
        }
        if (place != null && place == 1) {
            d += TITLE;
        }
        d += Integer.signum(cupMet);
        d += balanceMet ? 1 : -2;
        if (d > 0) {
            d *= 1 + 0.25 * Math.max(0, Math.min(2, rank)); // a step at a bigger club counts more
            if (yearsInPost >= YEARS_FOR_STEADY) {
                d += 1;
            }
        }
        return (int) Math.max(-MAX_FALL, Math.min(MAX_RISE, Math.round(d)));
    }

    /** adds {@code delta} to his standing, kept within 0..100; @return the change made */
    public static int move(Person person, int delta) {
        if (person == null || delta == 0) {
            return 0;
        }
        int before = person.getReputation();
        int after = Math.max(0, Math.min(100, before + delta));
        person.setReputation(after);
        return after - before;
    }
}
