package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.country.CountryFacts;
import com.rndmodgames.futtoboru.engine.injuries.TreatmentOptions;
import com.rndmodgames.futtoboru.engine.injuries.Treatments;

/**
 * DC-05 (D80): the market's country option sets come from country data alone. Two fictional countries given a shared
 * group, a language, a continent, a colonial body, an association and an exchange control work with no code change;
 * the real data still gives the home nations one market; a treatment's {@code countries} scope offers it only there.
 */
class CountryOptionsDataTest {

    @AfterEach
    void restore() {
        CountryFacts.install(null); // back to the core countries.json
    }

    private static Club club(String country) {
        Country c = new Country();
        c.setDataId(country);
        Club club = new Club();
        club.setCountry(c);
        return club;
    }

    @Test
    void fictionalCountriesWorkFromDataAlone() {
        CountryFacts.install(Map.of(
                "testland", CountryFacts.of("testish", "oceania", List.of(TransferGates.HOME_NATIONS), null, "tfa",
                        List.of(CountryFacts.control("1950-01-01", "1959-12-31", 9, "testbank"))),
                "otherland", CountryFacts.of("testish", "oceania", List.of(TransferGates.HOME_NATIONS), "testland",
                        null, null),
                "farland", CountryFacts.of("farish", "europe", null, null, null, null)));
        // one market for the group, a border for the rest
        assertFalse(TransferGates.crossBorder(club("testland"), club("otherland")));
        assertTrue(TransferGates.crossBorder(club("testland"), club("farland")));
        // language, continent, colony and association
        assertEquals("testish", CountryFacts.language("otherland"));
        assertEquals("oceania", ForeignAnswer.continent("testland", null));
        assertEquals("testland", CountryFacts.colonialOf("otherland"));
        assertEquals("testland", CountryFacts.countryOfAssociation("tfa"));
        // the exchange control's dated row
        assertEquals(9, CrossBorderFees.controlDays(club("testland"), LocalDate.of(1955, 6, 1)));
        assertEquals(0, CrossBorderFees.controlDays(club("testland"), LocalDate.of(1960, 1, 1)));
        assertEquals(0, CrossBorderFees.controlDays(club("farland"), LocalDate.of(1955, 6, 1)));
    }

    @Test
    void poachedCountryFromDataAlone() {
        // DC-05b: a fictional poacher and the country whose men its clubs poach (the Scotch professors' roles)
        CountryFacts.install(Map.of(
                "northland", CountryFacts.of("testish", "europe", null, null, "nfa", null, null, "southland"),
                "southland", CountryFacts.of("testish", "europe", null, null, "sfa2", null, null),
                "farland", CountryFacts.of("farish", "europe", null, null, null, null)));
        assertTrue(ScotchProfessors.isScottishClub(club("northland")));
        assertTrue(ScotchProfessors.isEnglishClub(club("southland")));
        assertFalse(ScotchProfessors.isScottishClub(club("farland")));
        assertFalse(ScotchProfessors.isEnglishClub(club("farland")));
        assertEquals("northland", CountryFacts.poachSourceOf("southland"));
        com.rndmodgames.futtoboru.data.Person man = new com.rndmodgames.futtoboru.data.Person();
        man.setCountry(club("northland").getCountry());
        assertTrue(Perception.ofPoachedCountry(man));
        man.setCountry(club("southland").getCountry());
        assertFalse(Perception.ofPoachedCountry(man));
        // the real data: the Scots, poached by England
        CountryFacts.install(null);
        assertTrue(ScotchProfessors.isScottishClub(club("scotland")));
        assertTrue(ScotchProfessors.isEnglishClub(club("england")));
        assertFalse(ScotchProfessors.isEnglishClub(club("argentina")));
    }

    @Test
    void coreDataKeepsTheHomeNationsAndTheirRows() {
        assertFalse(TransferGates.crossBorder(club("england"), club("scotland")));
        assertTrue(TransferGates.crossBorder(club("england"), club("argentina")));
        assertEquals("spanish", CountryFacts.language("argentina"));
        assertEquals("scotland", CountryFacts.countryOfAssociation("sfa"));
        assertEquals("portugal", CountryFacts.colonialOf("angola"));
        assertEquals("ireland", CandidatePools.nameCountryOf("republic-of-ireland"));
        assertEquals("italy", CandidatePools.nameCountryOf("italy"));
        assertEquals(14, CrossBorderFees.controlDays(club("england"), LocalDate.of(1979, 10, 23)));
        assertEquals(0, CrossBorderFees.controlDays(club("england"), LocalDate.of(1979, 10, 24)));
        assertNull(CountryFacts.exchangeControl("italy", LocalDate.of(1965, 1, 1)));
    }

    @Test
    void treatmentScopeOffersOnlyToItsCountries() {
        TreatmentOptions.Spec spec = new TreatmentOptions.Spec("x", Treatments.Option.REST, LocalDate.of(1900, 1, 1),
                null, "k", "k", "k", null, null, null, null, null, Map.of(), Map.of(), Set.of(), false, 0,
                Set.of("testland"));
        assertTrue(spec.coversCountry("testland"));
        assertFalse(spec.coversCountry("england"));
        TreatmentOptions.Spec everywhere = new TreatmentOptions.Spec("y", Treatments.Option.REST,
                LocalDate.of(1900, 1, 1), null, "k", "k", "k", null, null, null, null, null, Map.of(), Map.of(),
                Set.of(), false, 0, Set.of());
        assertTrue(everywhere.coversCountry("england"));
    }
}
