package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;

/**
 * TRF-12 (D73, TRANSFERS_ABROAD 2.2 and 5.4): the residency clock of {@code RESIDENCY(n)} (the FA's two years from
 * 1931 to 1978). A man who moves to a club in another country arrives there: {@link Person#getResidentIn()} and
 * {@link Person#getResidentSince()} are set on the day. A man with no clock (every man before his first move abroad,
 * and every man of an old save) has always lived where he plays: he is resident in his club's country for good, and
 * nowhere else. The entry gate ({@link TransferGates}) and the team sheet ({@link ForeignSheet}) read the clock; no
 * draw, so nothing moves in domestic play.
 */
public final class Residency {

    /** a man who has always lived in a country: more years than any rule asks */
    static final int ALWAYS = 99;

    private Residency() {
    }

    /**
     * He moves from {@code from} to {@code to} on {@code day} (every club alike, D31): when the two clubs are in
     * different countries his clock starts in the new one. A move inside one country, or a free man (no club to
     * leave), keeps his clock as it is.
     */
    public static void arrive(Player man, Club from, Club to, LocalDate day) {
        Person person = man != null ? man.getPerson() : null;
        if (person == null || day == null || from == null || to == null) {
            return;
        }
        String x = ContractCalendar.countryOf(from);
        String y = ContractCalendar.countryOf(to);
        if (x == null || y == null || x.equals(y) || y.equals(person.getResidentIn())) {
            return;
        }
        person.setResidentIn(y);
        person.setResidentSince(day.atStartOfDay());
    }

    /**
     * @param club the club he plays for (null: a free man)
     * @return the whole years he has lived in {@code country} on {@code day}: {@link #ALWAYS} where he has always
     *         lived, 0 where he does not live
     */
    public static int years(Player man, Club club, String country, LocalDate day) {
        Person person = man != null ? man.getPerson() : null;
        if (country == null || day == null) {
            return 0;
        }
        if (person == null || person.getResidentIn() == null || person.getResidentSince() == null) {
            return club != null && country.equals(ContractCalendar.countryOf(club)) ? ALWAYS : 0;
        }
        if (!country.equals(person.getResidentIn())) {
            return 0;
        }
        LocalDate since = person.getResidentSince().toLocalDate();
        return day.isBefore(since) ? 0 : (int) ChronoUnit.YEARS.between(since, day);
    }

    /** @return true when he has lived {@code n} years in {@code country} on {@code day} */
    public static boolean served(Player man, Club club, String country, int n, LocalDate day) {
        return years(man, club, country, day) >= n;
    }
}
