package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;

/** TAC66-31: the dated CAL-66 bands are well formed and cover England and Argentina 1965-75 (no engine runs). */
class Cal66BandsDataTest {

    @Test
    void bandsCoverBothCountriesWithoutGapsAndAreLabelled() {
        List<Cal66BandsAdvisoryTest.Band> bands = Cal66BandsAdvisoryTest.bands();
        for (String country : List.of("england", "argentina")) {
            for (int season = 1965; season <= 1975; season++) {
                int s = season;
                long n = bands.stream().filter(b -> b.country().equals(country) && b.from() <= s && s <= b.to())
                        .count();
                assertEquals(1, n, country + " " + season);
            }
        }
        for (Cal66BandsAdvisoryTest.Band b : bands) {
            assertTrue(b.goalsLo() < b.goalsHi() && b.homeLo() < b.homeHi() && b.drawLo() < b.drawHi(), b.id());
            assertTrue(Set.of("sourced", "placeholder").contains(b.confidence()), b.id());
            assertFalse(b.source().isBlank(), b.id());
        }
    }

    @Test
    void expectedShapesAreCatalogueShapes() {
        TacticCatalogue cat = TacticCatalogue.loadDefault();
        for (Cal66BandsAdvisoryTest.Expect e : Cal66BandsAdvisoryTest.expectations()) {
            assertTrue(cat.setting(TacticCatalogue.SHAPE).steps().stream().anyMatch(s -> s.id().equals(e.shape())),
                    e.shape());
            assertTrue(Set.of("lower", "higher", "neutral").contains(e.goals()), e.shape());
        }
    }
}
