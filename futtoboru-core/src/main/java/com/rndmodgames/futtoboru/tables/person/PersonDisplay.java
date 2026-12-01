package com.rndmodgames.futtoboru.tables.person;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.localization.LanguageModLoader;

/** PT-E01: null-safe texts of a person's optional fields ("Unknown" when the field is not there, e.g. an old save). */
public final class PersonDisplay {

    private PersonDisplay() {
    }

    public static String unknown() {
        return LanguageModLoader.getValue("unknown");
    }

    public static String orUnknown(String value) {
        return value == null || value.isEmpty() ? unknown() : value;
    }

    public static String country(Country country) {
        return orUnknown(country == null ? null : country.getCommonName());
    }

    public static String date(LocalDateTime date, DateTimeFormatter formatter) {
        return date == null ? unknown() : formatter.format(date);
    }

    /**
     * D36-9b: the post a person is shown with. The player is the secretary of his club: an old save that began as a
     * manager (or director, scout) reads "Secretary" too.
     */
    public static String postName(Person person, Person owner) {
        if (person != null && person == owner) {
            return LanguageModLoader.getValue("role_secretary_display");
        }
        return orUnknown(person == null || person.getPrimaryProfession() == null ? null
                : person.getPrimaryProfession().getName());
    }

    /** @return the age in years on {@code day}, or -1 when the birth date or the day is missing */
    public static long age(Person person, LocalDateTime day) {
        if (person == null || person.getBirthDate() == null || day == null) {
            return -1;
        }
        return ChronoUnit.YEARS.between(person.getBirthDate(), day);
    }

    public static String ageText(Person person, LocalDateTime day) {
        long age = age(person, day);
        return age < 0 ? "-" : String.valueOf(age);
    }
}
