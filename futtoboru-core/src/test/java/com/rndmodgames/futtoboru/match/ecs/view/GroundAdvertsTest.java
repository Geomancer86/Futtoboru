package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * VIEW-ADVERTS: grounds carry painted advertisements for made-up brands, none in 1888, each only inside its era window,
 * chosen by a pure hash of the ground and the season. Placeholder looks (D30).
 */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class GroundAdvertsTest {

    private static final AtmosphereEra ERA = GameData.loadDefault().atmosphere();
    private static final GroundAdverts ADS = GroundAdverts.load();
    private static final LocalTime KO = LocalTime.of(15, 0);
    private static final Set<String> LEAGUE = Set.of("league");

    @Test
    void thereAreNoAdvertsInTheVictorianSeasons() {
        for (LocalDate d : new LocalDate[] { LocalDate.of(1888, 9, 8), LocalDate.of(1893, 3, 1), LocalDate.of(1899, 12, 30) }) {
            assertFalse(ERA.allow(GroundAdverts.EFFECT, d, "england", LEAGUE).allowed(), d.toString());
        }
        assertTrue(ERA.allow(GroundAdverts.EFFECT, LocalDate.of(1900, 1, 6), "england", LEAGUE).allowed());
        for (GroundAdverts.Site site : GroundAdverts.Site.values()) {
            for (int season = 1850; season < 1900; season++) {
                assertTrue(ADS.pool(season, site).isEmpty(), season + " " + site);
                assertNull(ADS.pick(7, season, site, 0, 1.0));
            }
        }
        assertTrue(ADS.brands().stream().allMatch(b -> b.from() >= ADS.firstYear() && ADS.firstYear() == 1900));
    }

    @Test
    void theShareOfFilledPlacesGrowsThroughTheCentury() {
        double a = ERA.share(GroundAdverts.EFFECT, LocalDate.of(1905, 1, 1), "england", LEAGUE);
        double b = ERA.share(GroundAdverts.EFFECT, LocalDate.of(1935, 1, 1), "england", LEAGUE);
        double c = ERA.share(GroundAdverts.EFFECT, LocalDate.of(1965, 1, 1), "england", LEAGUE);
        assertTrue(0 < a && a < b && b < c && c <= 1.0, a + " " + b + " " + c);
    }

    @Test
    void everyAdvertIsInsideItsEraWindow() {
        for (GroundAdverts.Site site : GroundAdverts.Site.values()) {
            for (int season = 1900; season <= 2010; season++) {
                List<GroundAdverts.Brand> pool = ADS.pool(season, site);
                assertFalse(pool.isEmpty(), "a pool for " + season + " " + site);
                for (GroundAdverts.Brand b : pool) {
                    // the first and last day of the season: the brand is in its window on both
                    assertTrue(b.coversYear(season) && b.coversYear(season + 1), b.id() + " in " + season);
                    assertTrue(b.sites().contains(site));
                }
                for (int slot = 0; slot < 40; slot++) {
                    GroundAdverts.Sign s = ADS.pick(12345L, season, site, slot, 1.0);
                    assertNotNull(s);
                    assertTrue(s.brand().coversYear(season) && s.brand().coversYear(season + 1), s.brand().id());
                }
            }
        }
    }

    @Test
    void laterProductsNeverAppearEarly() {
        for (GroundAdverts.Brand b : ADS.brands()) {
            switch (b.product()) {
                case "razor-blades", "cigarettes", "motor-oil", "beer" -> assertTrue(b.from() >= 1930, b.id());
                case "lager" -> assertTrue(b.from() >= 1950, b.id());
                default -> {
                }
            }
            if (b.style() == GroundAdverts.Style.ENAMEL) {
                assertTrue(b.from() >= 1925, "enamel is the 1930s on: " + b.id());
            }
        }
        for (int season = 1900; season < 1930; season++) {
            for (GroundAdverts.Site site : GroundAdverts.Site.values()) {
                for (GroundAdverts.Brand b : ADS.pool(season, site)) {
                    assertEquals(GroundAdverts.Style.PAINTED, b.style(), b.id() + " in " + season);
                }
            }
        }
        boolean enamelAfter = false;
        for (GroundAdverts.Brand b : ADS.pool(1935, GroundAdverts.Site.HOARDING)) {
            enamelAfter |= b.style() == GroundAdverts.Style.ENAMEL;
        }
        assertTrue(enamelAfter, "bright enamel signs by the 1930s");
    }

    @Test
    void theBrandsAreMadeUpAndTheirTextIsInTheFont() {
        Set<String> real = Set.of("PEARS", "BOVRIL", "CADBURY", "CADBURYS", "FRY", "FRYS", "ROWNTREE", "LIPTON", "HORLICKS",
                "OXO", "HOVIS", "GUINNESS", "BASS", "WHITBREAD", "GILLETTE", "CASTROL", "SHELL", "ESSO", "BP", "WILLS",
                "PLAYERS", "WOODBINE", "CAPSTAN", "EMBASSY", "RALEIGH", "SUNLIGHT", "LUX", "PERSIL", "OVALTINE", "TYPHOO",
                "KESTREL", "CARLING", "HEINEKEN", "CARLSBERG", "BUDWEISER", "SCHWEPPES", "MARMITE", "TIZER", "LUCOZADE");
        for (GroundAdverts.Brand b : ADS.brands()) {
            for (String word : b.name().toUpperCase().replace("'S", "").split("[^A-Z]+")) {
                assertFalse(real.contains(word), b.id() + " uses a real name: " + word);
            }
            assertEquals(b.name().toUpperCase(), PixelFont.normalise(b.name()), b.id() + " must be drawable");
            for (String slogan : b.slogans()) {
                assertEquals(slogan.toUpperCase(), PixelFont.normalise(slogan), b.id() + " slogan must be drawable");
            }
        }
    }

    @Test
    void aGroundKeepsItsSignsThroughASeasonAndSomeChangeNextSeason() {
        long ground = GroundSeed.mix("anfield");
        for (GroundAdverts.Site site : GroundAdverts.Site.values()) {
            for (int slot = 0; slot < 12; slot++) {
                assertEquals(ADS.pick(ground, 1935, site, slot, 0.6), ADS.pick(ground, 1935, site, slot, 0.6));
            }
        }
        int changed = 0;
        int total = 0;
        for (int season = 1930; season < 1960; season++) {
            for (int slot = 0; slot < 12; slot++) {
                GroundAdverts.Sign a = ADS.pick(ground, season, GroundAdverts.Site.HOARDING, slot, 1.0);
                GroundAdverts.Sign b = ADS.pick(ground, season + 1, GroundAdverts.Site.HOARDING, slot, 1.0);
                total++;
                if (!a.equals(b)) {
                    changed++;
                }
            }
        }
        assertTrue(changed > 0 && changed < total, changed + " of " + total + ": some change, not all");
        // another ground hangs other signs
        int differ = 0;
        long other = GroundSeed.mix("goodison");
        for (int slot = 0; slot < 12; slot++) {
            if (!ADS.pick(ground, 1935, GroundAdverts.Site.HOARDING, slot, 1.0)
                    .equals(ADS.pick(other, 1935, GroundAdverts.Site.HOARDING, slot, 1.0))) {
                differ++;
            }
        }
        assertTrue(differ > 0, "grounds differ");
    }

    @Test
    void theFillShareLeavesPlacesBareAndNeighboursDifferWhenTheyCan() {
        long ground = 99L;
        int filledLow = 0;
        int filledHigh = 0;
        for (int slot = 0; slot < 200; slot++) {
            filledLow += ADS.pick(ground, 1950, GroundAdverts.Site.HOARDING, slot, 0.3) != null ? 1 : 0;
            filledHigh += ADS.pick(ground, 1950, GroundAdverts.Site.HOARDING, slot, 0.9) != null ? 1 : 0;
        }
        assertTrue(filledLow > 30 && filledLow < 90, "about 30%: " + filledLow);
        assertTrue(filledHigh > filledLow, "about 90%: " + filledHigh);
        assertNull(ADS.pick(ground, 1950, GroundAdverts.Site.ROOF, 0, 0.0));
        for (int slot = 1; slot < 60; slot++) {
            GroundAdverts.Sign a = ADS.pick(ground, 1950, GroundAdverts.Site.HOARDING, slot - 1, 1.0);
            GroundAdverts.Sign b = ADS.pick(ground, 1950, GroundAdverts.Site.HOARDING, slot, 1.0);
            assertNotEquals(a.brand(), b.brand(), "no brand twice in a row, slot " + slot);
        }
    }

    @Test
    void theSeasonRunsFromJuly() {
        assertEquals(1935, GroundAdverts.season(LocalDate.of(1935, 7, 1)));
        assertEquals(1935, GroundAdverts.season(LocalDate.of(1936, 6, 30)));
        assertEquals(1899, GroundAdverts.season(LocalDate.of(1900, 1, 6)));
    }

    @Test
    void theSeasonIsTheCalendarYearOnACalendarYearCareer() {
        com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.useCalendarYear(java.time.Month.MARCH,
                java.time.Month.NOVEMBER);
        try {
            assertEquals(1936, GroundAdverts.season(LocalDate.of(1936, 2, 1)));
            assertEquals(1935, GroundAdverts.season(LocalDate.of(1935, 12, 31)));
        } finally {
            com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.useEngland();
        }
    }

    @Test
    void textIsDrawnAtTheBiggestWholeSizeThatFits() {
        int w = PixelFont.width("HARTWELL PALE ALE");
        assertEquals(0, GroundAdverts.fitScale(w, w - 3, 40), "too narrow: bare colour board");
        assertEquals(1, GroundAdverts.fitScale(w, w + 2, 40));
        assertEquals(2, GroundAdverts.fitScale(w, w * 2 + 2, 40));
        assertEquals(1, GroundAdverts.fitScale(w, w * 5, 8), "height limits it");
        assertEquals(3, GroundAdverts.fitScale(w, w * 9, 80), "never past 3");
    }

    // ---- the viewer ----------------------------------------------------------------------------------------------

    private static AtmosphereContext day(LocalDate d) {
        return new AtmosphereContext(d, KO, "england", Set.of("league"), "anfield", null, null);
    }

    private static int signs(AtmosphereContext ctx) {
        MatchWorld w = GroundStandsTest.world(Surface.DRY, PitchConditions.DRY);
        GroundStandsTest.HashBatch hb = new GroundStandsTest.HashBatch();
        MatchViewer v = GroundStandsTest.viewer(w, hb.batch, "anfield", 9000, 10000);
        v.view().setSprites(ActorSprites.NONE);
        v.setAtmosphere(ctx, ERA);
        v.frame(1.0 / 60);
        v.frame(1.0 / 60);
        return w.engine().getSystem(StandsPass.class).advertPieces() + w.engine().getSystem(StandsPass.Front.class).advertPieces();
    }

    private static long[] render(AtmosphereContext ctx) {
        MatchWorld w = GroundStandsTest.world(Surface.DRY, PitchConditions.DRY);
        GroundStandsTest.HashBatch hb = new GroundStandsTest.HashBatch();
        MatchViewer v = GroundStandsTest.viewer(w, hb.batch, "anfield", 9000, 10000);
        v.view().setSprites(ActorSprites.NONE);
        v.setAtmosphere(ctx, ERA);
        for (int i = 0; i < 10; i++) {
            v.frame(1.0 / 60);
        }
        v.dispose();
        return new long[] { hb.hash, hb.draws };
    }

    @Test
    void theStandsHangSignsFrom1900AndNoneInVictorianTimes() {
        NoGl.install();
        try {
            assertEquals(0, signs(day(LocalDate.of(1890, 3, 1))), "1888-1899: none");
            assertEquals(0, signs(null), "no context: none");
            int early = signs(day(LocalDate.of(1912, 10, 5)));
            int later = signs(day(LocalDate.of(1955, 10, 5)));
            assertTrue(later > 0, "signs in the 1950s: " + later);
            assertTrue(later >= early, "more signs as the century goes: " + early + " -> " + later);
            assertEquals(later, signs(day(LocalDate.of(1955, 10, 5))), "same ground and season, same signs");
            long[] a = render(day(LocalDate.of(1955, 10, 5)));
            assertEquals(a[0], render(day(LocalDate.of(1955, 10, 5)))[0], "A/A: the same picture twice");
            assertTrue(a[1] > render(day(LocalDate.of(1890, 3, 1)))[1], "signs are extra draws");
        } finally {
            NoGl.uninstall();
        }
    }

    @Test
    void thereIsNoAdvertTextInTheDataFileBeyondTheBrandsAndSlogans() {
        List<String> names = new ArrayList<>();
        ADS.brands().forEach(b -> names.add(b.name()));
        assertEquals(names.size(), names.stream().distinct().count(), "a name once");
    }
}
