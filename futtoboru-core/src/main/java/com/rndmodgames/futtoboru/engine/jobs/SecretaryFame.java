package com.rndmodgames.futtoboru.engine.jobs;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.CareerRecord;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * CAREER-01 (D31): a secretary's standing with the football world ({@code Person.reputation}, 0-100) moves once a
 * season, when his committee judges the season, for the player and every AI secretary alike. A pure function: no
 * dice, so no random stream changes. Inputs: the league finish against the committee's target, a title, the cup
 * ties against what was expected, the books, the years in the post and the size of the club (a bigger club's step
 * counts more); a dismissal takes a fixed drop. Every number is a placeholder (D30).
 *
 * <p>MGR-03b (D73): the man judged is the club's top post (the committee's judged man,
 * {@code CommitteeManager.judgedId} over {@code StaffRoles.topPostOf}), whatever its rung calls it: a secretary, a secretary-manager, a manager.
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

    /** the annual meeting re-engaging him */
    public static final int REELECTED_STEP = 1;
    /** a month out of work takes this off, down to the floor */
    public static final int IDLE_STEP = 1;
    public static final int IDLE_FLOOR = 30;
    /** backfill of an old career: per season served (up to a cap), per cup won (up to a cap), at most this in all */
    static final int BACKFILL_SEASON = 2;
    static final int BACKFILL_SEASONS_CAP = 10;
    static final int BACKFILL_CUP = 3;
    static final int BACKFILL_CUPS_CAP = 3;
    static final int MAX_BACKFILL = 30;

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
        return season(place, target, cupMet, balanceMet, yearsInPost, rank).delta();
    }

    /** a season's change and the reasons behind it ({@link FameLog} keys) */
    public record Season(int delta, List<String> reasons) {
    }

    /** {@link #seasonDelta} with its reasons (CAREER-02) */
    public static Season season(Integer place, Integer target, int cupMet, boolean balanceMet, int yearsInPost,
            int rank) {
        List<String> why = new ArrayList<>();
        double d = 0;
        if (place != null && target != null) {
            if (place <= target) {
                d += 2 + Math.min(4, target - place);
                why.add(FameLog.FINISH_MET);
            } else {
                d -= Math.min(5, 1 + (place - target));
                why.add(FameLog.FINISH_MISSED);
            }
        }
        if (place != null && place == 1) {
            d += TITLE;
            why.add(FameLog.TITLE);
        }
        d += Integer.signum(cupMet);
        if (cupMet != 0) {
            why.add(cupMet > 0 ? FameLog.CUP_MET : FameLog.CUP_MISSED);
        }
        d += balanceMet ? 1 : -2;
        why.add(balanceMet ? FameLog.BOOKS_MET : FameLog.BOOKS_MISSED);
        if (d > 0) {
            d *= 1 + 0.25 * Math.max(0, Math.min(2, rank)); // a step at a bigger club counts more
            if (yearsInPost >= YEARS_FOR_STEADY) {
                d += 1;
                why.add(FameLog.STEADY);
            }
        }
        return new Season((int) Math.max(-MAX_FALL, Math.min(MAX_RISE, Math.round(d))), why);
    }

    /** moves his standing by a season's change and logs it; @return the change made */
    public static int applySeason(Person person, int year, Season season) {
        int made = move(person, season.delta());
        FameLog.add(person, year, made, season.reasons());
        return made;
    }

    /** a dismissal: the fixed drop, logged */
    public static void dismissed(Person person, int year) {
        FameLog.add(person, year, move(person, -DISMISSED_DROP), List.of(FameLog.DISMISSED));
    }

    /** the committee re-engages him at the annual meeting: a small step up, logged */
    public static void reelected(Person person, int year) {
        FameLog.add(person, year, move(person, REELECTED_STEP), List.of(FameLog.REELECTED));
    }

    /** out of work: a month of slow drift down (to a floor), logged and merged into the year's idle line */
    public static void idleMonth(Person person, int year) {
        if (person != null && person.getCurrentClubId() == null && person.getReputation() > IDLE_FLOOR) {
            FameLog.add(person, year, move(person, -IDLE_STEP), List.of(FameLog.IDLE));
        }
    }

    /**
     * On the 1st of a month: every man who has been judged (he has a log) and has no club, and the player if he has
     * none, drifts down a little. Draw-free; nothing to do on any other day.
     */
    public static void monthly(SaveGame game) {
        if (game == null || game.getGameDate() == null || game.getGameDate().getDayOfMonth() != 1
                || game.getAllPersons() == null) {
            return;
        }
        int year = CommitteeManager.seasonOf(game, game.getGameDate());
        Person owner = game.getOwner();
        for (Person p : game.getAllPersons()) {
            if (p != null && (p == owner || !p.getFameLog().isEmpty())
                    && !(p == owner && com.rndmodgames.futtoboru.engine.internationals.NationalJob.holds(game))) { // REV-NAT66: a national manager is not idle
                idleMonth(p, year);
            }
        }
    }

    /**
     * A career older than the fame log (save 6 or less): the player's standing was frozen at 50, so it is rebuilt from
     * his career record: each season served, each cup won, each dismissal. One "history" line; nothing if the record
     * is empty or his standing has already moved. Draw-free; placeholder numbers (D30).
     */
    public static void backfill(SaveGame game) {
        Person owner = game == null ? null : game.getOwner();
        CareerRecord r = game == null ? null : game.getCareerRecord();
        if (owner == null || r == null || !owner.getFameLog().isEmpty() || owner.getReputation() != 50) {
            return;
        }
        int d = Math.min(BACKFILL_SEASONS_CAP, r.getSeasons()) * BACKFILL_SEASON
                + Math.min(BACKFILL_CUPS_CAP, r.getCups()) * BACKFILL_CUP
                - r.getDismissedBy().size() * DISMISSED_DROP;
        if (d == 0) {
            return;
        }
        int year = game.getGameDate() != null ? CommitteeManager.seasonOf(game, game.getGameDate()) : 1888;
        FameLog.add(owner, year, move(owner, Math.max(-20, Math.min(MAX_BACKFILL, d))), List.of(FameLog.HISTORY));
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
