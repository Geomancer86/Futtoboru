package com.rndmodgames.futtoboru.engine.career;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Family;
import com.rndmodgames.futtoboru.data.Kin;

/**
 * SUCC-13 (D83 Q-5): the dated events of the player's man's family for the family screen: his wedding and each birth,
 * newest first (a wedding sorts after a birth of the same day: it came first in life).
 */
public final class FamilyEvents {

    public static final String MARRIAGE = "marriage";
    public static final String BIRTH = "birth";
    /** SUCC-14: a child's life */
    public static final String LEFT_SCHOOL = "left-school";
    public static final String FIRST_MATCH = "first-match";
    public static final String CHILD_MARRIAGE = "child-marriage";

    /** one line of the list: when, what, and who (the wife, or the child) */
    public record Event(LocalDate date, String kind, Kin who) {
    }

    private FamilyEvents() {
    }

    /** @return the marriage and the births of {@code family}, newest first; empty for none */
    public static List<Event> of(Family family) {
        List<Event> out = new ArrayList<>();
        if (family == null) {
            return out;
        }
        if (family.getSpouse() != null && family.getMarriedOn() != null) {
            out.add(new Event(family.getMarriedOn(), MARRIAGE, family.getSpouse()));
        }
        for (Kin child : family.getChildren()) {
            if (child.getBirthDate() != null) {
                out.add(new Event(child.getBirthDate(), BIRTH, child));
            }
            if (child.getLeftSchoolOn() != null) {
                out.add(new Event(child.getLeftSchoolOn(), LEFT_SCHOOL, child));
            }
            if (child.getFirstMatchOn() != null) {
                out.add(new Event(child.getFirstMatchOn(), FIRST_MATCH, child));
            }
            if (child.getMarriedOn() != null) {
                out.add(new Event(child.getMarriedOn(), CHILD_MARRIAGE, child));
            }
        }
        out.sort(Comparator.comparing(Event::date).reversed()
                .thenComparing(e -> MARRIAGE.equals(e.kind()) ? 1 : 0));
        return out;
    }

    /**
     * @return the age at which his next marriage letter is due, or -1 when none will come (married, said "not for me",
     *         a letter open, or past the last age letters are written)
     */
    public static int nextLetterAge(Family family, int age, int thisYear, String country) {
        if (family != null && (family.isMarried() || FamilyLife.NEVER.equals(family.getMarriageAnswer())
                || FamilyLife.PENDING.equals(family.getMarriageAnswer())
                || FamilyLife.MARRY.equals(family.getMarriageAnswer()))) {
            return -1;
        }
        int min = FamilyRules.marryAgeMin(country, thisYear);
        int last = FamilyRules.marryOfferAgeLast(country, thisYear);
        int next = age < min ? min : age + (family != null && family.getLastOfferYear() != null
                && family.getLastOfferYear() >= thisYear ? 1 : 0);
        return next > last ? -1 : next;
    }
}
