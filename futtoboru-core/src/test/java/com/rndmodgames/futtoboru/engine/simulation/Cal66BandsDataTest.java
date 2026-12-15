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
    /**
     * CAL-INSTANT-ARG: a band's fixture reads its country's and league's scoring row (the Argentine band read the
     * general post-war row before: the instant result's 3.6 goals smoke hint against Argentina's real 2.3).
     */
    @Test
    void bandFixturesReadTheirCountrysScoringRow() {
        for (Cal66BandsAdvisoryTest.Band b : Cal66BandsAdvisoryTest.bands()) {
            assertFalse(b.competition() == null || b.competition().isBlank(), b.id());
            java.time.LocalDateTime when = java.time.LocalDateTime.of(b.from(), 8, 21, 15, 0);
            MatchFixture f = Cal66BandsAdvisoryTest.fixture(b, 1, 0, null, null, when);
            EraScoring.Row row = EraScoring.table().at(when.toLocalDate(), b.country(), b.competition());
            assertEquals(row.goals(), EraScoring.goals(f), 1e-9, b.id());
            assertEquals(row.drawPull(), EraScoring.drawPull(f), 1e-9, b.id());
        }
        Cal66BandsAdvisoryTest.Band arg = Cal66BandsAdvisoryTest.bands().stream()
                .filter(b -> b.country().equals("argentina")).findFirst().orElseThrow();
        MatchFixture f = Cal66BandsAdvisoryTest.fixture(arg, 1, 0, null, null,
                java.time.LocalDateTime.of(arg.from(), 8, 21, 15, 0));
        assertTrue(EraScoring.goals(f) < EraScoring.table().at(f.kickOff().toLocalDate(), null).goals(),
                "Argentina's row scores below the general post-war row");
    }
}
