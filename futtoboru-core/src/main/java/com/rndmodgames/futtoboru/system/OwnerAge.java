package com.rndmodgames.futtoboru.system;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.SuccessionOffer;

/**
 * FIX-OWNER-AGE: the player's man is of an age to run a club. A manager profile made for an earlier start season (born
 * 1858 for 1888-89) reused for a 1965 career made a man of 107 the Succession job retired at once. New careers move an
 * out-of-range birth year to {@link #DEFAULT_AGE} at the start; a loaded save with an impossible owner age is repaired.
 */
public final class OwnerAge {

    /** the youngest and oldest a man starts a career at (placeholder, D30; the New Career birth-year box offers these) */
    public static final int MIN_AGE = 20;
    public static final int MAX_AGE = 60;
    /** the age a moved birth year gives at the start, and the age the New Career year box starts at */
    public static final int DEFAULT_AGE = 35;
    /** a loaded save's owner outside these ages is impossible for a manager and is repaired */
    public static final int LOAD_MIN_AGE = 18;
    public static final int LOAD_MAX_AGE = 70;

    private OwnerAge() {
    }

    /** whole years from birth to the day; -1 when either is unknown */
    public static int ageAt(LocalDateTime birth, LocalDateTime day) {
        if (birth == null || day == null) {
            return -1;
        }
        return (int) ChronoUnit.YEARS.between(birth.toLocalDate(), day.toLocalDate());
    }

    /** the birth date moved by whole years so the man is {@link #DEFAULT_AGE} on the day (day and month kept) */
    public static LocalDateTime atDefaultAge(LocalDateTime birth, LocalDateTime day) {
        LocalDateTime base = birth != null ? birth : day;
        return base.plusYears((long) day.getYear() - DEFAULT_AGE - base.getYear());
    }

    /**
     * A new career: an owner whose age at the start is outside {@link #MIN_AGE}-{@link #MAX_AGE} (or unknown) gets
     * a birth year giving {@link #DEFAULT_AGE}. True when it moved.
     */
    public static boolean fitForStart(Person owner, LocalDateTime start) {
        if (owner == null || start == null) {
            return false;
        }
        int age = ageAt(owner.getBirthDate(), start);
        if (age >= MIN_AGE && age <= MAX_AGE) {
            return false;
        }
        LocalDateTime was = owner.getBirthDate();
        owner.setBirthDate(atDefaultAge(was, start));
        Log.warn(Log.UI_MENU, "OwnerAge", "owner " + owner.getName() + " " + owner.getLastname() + " born " + was
                + " is " + age + " at the start " + start.toLocalDate() + ": birth moved to "
                + owner.getBirthDate().toLocalDate());
        return true;
    }

    /**
     * A loaded save: an owner over {@link #LOAD_MAX_AGE} or under {@link #LOAD_MIN_AGE} on the game day gets a birth
     * year giving {@link #DEFAULT_AGE}. True when it moved.
     */
    public static boolean repairOnLoad(SaveGame game) {
        if (game == null || game.getOwner() == null) {
            return false;
        }
        LocalDateTime day = game.getGameDate() != null ? game.getGameDate() : game.getGameStartDate();
        Person owner = game.getOwner();
        if (day == null || owner.getBirthDate() == null) {
            return false;
        }
        int age = ageAt(owner.getBirthDate(), day);
        if (age >= LOAD_MIN_AGE && age <= LOAD_MAX_AGE) {
            return false;
        }
        LocalDateTime was = owner.getBirthDate();
        owner.setBirthDate(atDefaultAge(was, day));
        owner.setRetirementLetter(0);
        // the forced retirement (or death) his false age brought on is withdrawn; a jobless offer stays
        SuccessionOffer pending = game.getSuccession();
        if (pending != null && (SuccessionOffer.RETIRED.equals(pending.getReason())
                || SuccessionOffer.DIED.equals(pending.getReason()))) {
            game.setSuccession(null);
        }
        Log.warn(Log.SYSTEM_INIT, "OwnerAge", "save owner " + owner.getName() + " " + owner.getLastname() + " born "
                + was.toLocalDate() + " is " + age + " on " + day.toLocalDate() + ": birth repaired to "
                + owner.getBirthDate().toLocalDate());
        return true;
    }
}
