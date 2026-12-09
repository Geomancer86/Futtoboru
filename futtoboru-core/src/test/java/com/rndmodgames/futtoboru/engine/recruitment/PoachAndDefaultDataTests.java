package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.country.CountryContext;
import com.rndmodgames.futtoboru.engine.country.CountryFacts;

/**
 * DC-06r (D80): the Scotch-professor pointer's first day is the poached country's {@code poachPointerFrom} and a
 * game with no countries builds the data's default country's pools, no date or country named in the code.
 */
class PoachAndDefaultDataTests {

    @AfterEach
    void restore() {
        CountryFacts.install(null);
    }

    private static Club club(String country) {
        Country c = new Country();
        c.setDataId(country);
        Club club = new Club();
        club.setCountry(c);
        return club;
    }

    @Test
    void pointerDayComesFromThePoachedCountry() {
        CountryFacts.install(Map.of(
                "northland", CountryFacts.of("testish", "europe", null, null, "nfa", null, "southland",
                        LocalDate.of(1901, 3, 1)),
                "southland", CountryFacts.of("testish", "europe", null, null, "sfa2", null, null)));
        assertEquals(LocalDate.of(1901, 3, 1), ScotchProfessors.pointerFrom(club("southland")));
        assertNull(ScotchProfessors.pointerFrom(club("northland"))); // nobody poaches for it
        CountryFacts.install(null); // the shipped data: the Scots, from the 1890-91 preseason
        assertEquals(LocalDate.of(1890, 8, 1), ScotchProfessors.pointerFrom(club("england")));
    }

    @Test
    void noCountriesChosenIsTheDataDefault() {
        assertEquals(Set.of(CountryContext.economyDefault()), CandidatePools.careerCountries(null));
        assertEquals("england", CountryContext.economyDefault()); // the shipped `default` market row
    }
}
