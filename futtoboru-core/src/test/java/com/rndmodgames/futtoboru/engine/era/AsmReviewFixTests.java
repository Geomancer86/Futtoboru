package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.localization.LanguageModLoader;

/** REV-ASM: one test per fix the review made (blocs on a modern start, the trust line, the mandate in words + stars). */
class AsmReviewFixTests {

    @Test
    void aFlatStatureStartRanksTheBiggerGroundFirstAndReadsTheDivisionFromTheGivenFunction() {
        Country xx = new Country();
        xx.setDataId("xx");
        List<Club> clubs = new ArrayList<>();
        for (long i = 1; i <= 8; i++) {
            Club c = new Club();
            c.setId(i);
            c.setCountry(xx);
            c.setCurrentLeague(new League()); // a zone with no level of its own (Argentina 1967)
            c.setStature(53.0);               // every club at the era ceiling
            Stadium s = new Stadium();
            s.setCapacity((int) (10000 + i * 1000));
            c.setStadium(s);
            clubs.add(c);
        }
        Map<String, List<Long>> blocs = Blocs.compute(Blocs.data(), "xx", clubs, LocalDate.of(1967, 8, 1), c -> 1);
        assertEquals(List.of(4L, 5L, 6L, 7L, 8L), blocs.get("big"), "the five biggest grounds are the big clubs");
        assertEquals(List.of(1L, 2L, 3L), blocs.get("small-top"));
    }

    @Test
    void theTrustLineKeepsItsSpaceAndAMandateIsWordsPlusStars() {
        assertTrue(LanguageModLoader.format("asm_lobby_trust", "a", "b").startsWith(" "), "a space after the action's sentence");
        assertTrue(Mandate.words(4).contains("4"), Mandate.words(4));
        assertTrue(LanguageModLoader.format("mandate_now", Mandate.words(4)).startsWith("Your mandate now"));
    }
}
