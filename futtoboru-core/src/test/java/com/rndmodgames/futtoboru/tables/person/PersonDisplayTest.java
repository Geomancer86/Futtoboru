package com.rndmodgames.futtoboru.tables.person;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.system.save.SaveDefaults;

class PersonDisplayTest {

    @Test
    void personWithoutCountryOrBirthDateShowsUnknown() {
        Person p = new Person();
        assertEquals("Unknown", PersonDisplay.country(p.getCountry()));
        assertEquals("Unknown", PersonDisplay.country(p.getCurrentCountry()));
        assertEquals("Unknown", PersonDisplay.date(p.getBirthDate(), DateTimeFormatter.ISO_LOCAL_DATE));
        assertEquals("-", PersonDisplay.ageText(p, LocalDateTime.of(1888, 9, 8, 0, 0)));
    }

    @Test
    void fixUpGivesClubCountryElseFallback() {
        Country wales = new Country();
        wales.setCommonName("Wales");
        Country england = new Country();
        england.setCommonName("England");
        Club club = new Club();
        club.setCountry(wales);
        Person a = new Person();
        a.setCurrentClubId(7L);
        Person b = new Person();
        int n = SaveDefaults.fillMissingCountry(List.of(a, b), id -> id == 7L ? club : null, england);
        assertEquals(2, n);
        assertEquals(wales, a.getCountry());
        assertEquals(england, b.getCountry());
        assertEquals(england, b.getCurrentCountry());
    }
}
