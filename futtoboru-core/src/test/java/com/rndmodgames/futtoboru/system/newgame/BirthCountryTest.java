package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Season;

/** U-20 polish: the new-manager form starts on the career's first country, not the first in the list. */
class BirthCountryTest {

    private static Country country(String name, boolean isDefault) {
        Country c = new Country();
        c.setCommonName(name);
        c.setDefaultCountry(isDefault);
        return c;
    }

    private final Country afghanistan = country("Afghanistan", false);
    private final Country england = country("England", false);
    private final Country wales = country("Wales", false);
    private final Country argentina = country("Argentina", true);
    private final List<Country> all = List.of(afghanistan, argentina, england, wales);

    @Test
    void theFirstChosenCountryWins() {
        Season season = new Season();
        season.setCountries(List.of(wales, england));
        assertSame(england, NewCareerBuilder.birthCountry(List.of(england, wales), season, all));
    }

    @Test
    void withoutAChoiceTheSeasonsFirstCountry() {
        Season season = new Season();
        season.setCountries(List.of(england, wales));
        assertSame(england, NewCareerBuilder.birthCountry(Collections.emptyList(), season, all));
    }

    @Test
    void thenTheDataDefaultThenTheFirst() {
        assertSame(argentina, NewCareerBuilder.birthCountry(null, null, all));
        assertSame(afghanistan, NewCareerBuilder.birthCountry(null, null, List.of(afghanistan, england)));
        assertNull(NewCareerBuilder.birthCountry(null, null, Collections.emptyList()));
    }

    @Test
    void aChosenCountryNotInTheListIsSkipped() {
        assertSame(england, NewCareerBuilder.birthCountry(List.of(country("Ireland", false), england), null, all));
    }
}
