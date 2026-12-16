package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/** E-02: the atmosphere era gate resolver: default deny, date edges, region, event specificity, share curve, mod override. */
@Tag("slow") // D111: 10 s, over the 2 s of a per-merge test
class AtmosphereEraTest {

    private static final Set<String> NONE = Set.of();

    private static String row(String id, String effect, String from, String to, String region, String event,
            String share) {
        return "{\"id\":\"" + id + "\",\"effect\":\"" + effect + "\",\"from\":" + from + ",\"to\":" + to
                + ",\"region\":[" + region + "],\"event\":" + event + ",\"share\":" + share
                + ",\"rarity\":\"common\",\"status\":\"active\",\"confidence\":\"placeholder\",\"sources\":[]}";
    }

    private static AtmosphereEra table(String... rows) {
        return AtmosphereEra.parse(List.of("{\"rows\":[" + String.join(",", rows) + "]}"));
    }

    @Test
    void aCountryWithNoRowsReadsTheDefaultRegion() { // DC-06w (D80)
        String r = row("a", "band", "1892", "null", "\"england\"", "null", "null");
        AtmosphereEra t = AtmosphereEra.parse(List.of("{\"defaultRegion\":\"england\",\"rows\":[" + r + "]}"));
        assertEquals("england", t.region("england"));
        assertEquals("england", t.region("scotland"));
        assertEquals("england", t.region(null));
        assertEquals("scotland", table(r).region("scotland"), "no default: the country itself");
        assertEquals("england", t.region("freedonia"), "a made-up country with no rows reads the default");
        assertEquals("england", GameData.loadDefault().atmosphere().region("freedonia"), "the shipped table's default");
    }

    @Test
    void theFallbackIsPerEffect() { // a country with a row of its own still gets the default's other effects
        AtmosphereEra t = GameData.loadDefault().atmosphere();
        LocalDate day = LocalDate.of(1965, 1, 2);
        assertTrue(t.allow("pipe-haze", day, t.region("argentina"), NONE).allowed(), "pipe-haze from the default");
        assertTrue(t.allow("goal-toss-paper", day, t.region("argentina"), NONE).allowed(), "its own row");
        assertFalse(t.allow("goal-toss-paper", day, t.region("england"), NONE).allowed(), "never in England");
        AtmosphereEra m = AtmosphereEra.parse(List.of("{\"defaultRegion\":\"england\",\"rows\":["
                + row("a", "band", "1892", "null", "\"england\"", "null", "null") + ","
                + row("b", "pipe-haze", "1892", "null", "\"england\"", "null", "null") + ","
                + row("c", "pipe-haze", "1892", "null", "\"freedonia\"", "null", "null") + "]}"));
        assertTrue(m.allow("band", day, "freedonia", NONE).allowed(), "no own band row: the default's");
        assertTrue(m.allow("pipe-haze", day, "freedonia", NONE).allowed());
    }

    @Test
    void noRowMeansDeny() {
        AtmosphereEra t = table(row("pipe-haze", "pipe-haze", "\"1888-04-01\"", "null", "\"england\"", "null", "null"));
        assertFalse(t.allow("goal-toss-paper", LocalDate.of(1890, 1, 1), "england", NONE).allowed());
        assertFalse(AtmosphereEra.EMPTY.allow("pipe-haze", LocalDate.of(1890, 1, 1), "england", NONE).allowed());
        assertEquals(0, t.share("goal-toss-paper", LocalDate.of(1890, 1, 1), "england", NONE));
    }

    @Test
    void fromAndToAreInclusiveEdges() {
        AtmosphereEra t = table(row("a", "pitch-lamps", "\"1889-06-01\"", "\"1900-12-31\"", "\"england\"", "null", "null"));
        assertFalse(t.allow("pitch-lamps", LocalDate.of(1889, 5, 31), "england", NONE).allowed());
        assertTrue(t.allow("pitch-lamps", LocalDate.of(1889, 6, 1), "england", NONE).allowed());
        assertTrue(t.allow("pitch-lamps", LocalDate.of(1900, 12, 31), "england", NONE).allowed());
        assertFalse(t.allow("pitch-lamps", LocalDate.of(1901, 1, 1), "england", NONE).allowed());
    }

    @Test
    void yearBoundsMeanFirstAndLastDay() {
        AtmosphereEra t = table(row("a", "band", "1892", "1893", "\"england\"", "null", "null"));
        assertFalse(t.allow("band", LocalDate.of(1891, 12, 31), "england", NONE).allowed());
        assertTrue(t.allow("band", LocalDate.of(1892, 1, 1), "england", NONE).allowed());
        assertTrue(t.allow("band", LocalDate.of(1893, 12, 31), "england", NONE).allowed());
        assertFalse(t.allow("band", LocalDate.of(1894, 1, 1), "england", NONE).allowed());
    }

    @Test
    void regionIsMatchedAndStarMeansEverywhere() {
        AtmosphereEra t = table(row("a", "fog", "\"1888-04-01\"", "null", "\"england\"", "null", "null"),
                row("b", "band", "\"1888-04-01\"", "null", "\"*\"", "null", "null"));
        assertTrue(t.allow("fog", LocalDate.of(1890, 1, 1), "england", NONE).allowed());
        assertFalse(t.allow("fog", LocalDate.of(1890, 1, 1), "scotland", NONE).allowed());
        assertFalse(t.allow("fog", LocalDate.of(1890, 1, 1), null, NONE).allowed());
        assertTrue(t.allow("band", LocalDate.of(1890, 1, 1), "scotland", NONE).allowed());
    }

    @Test
    void eventRowAppliesOnlyToItsKindAndBeatsTheGeneralRow() {
        AtmosphereEra t = table(row("lamps", "pitch-lamps", "\"1888-04-01\"", "null", "\"england\"", "\"exhibition\"", "null"),
                row("band", "band", "\"1888-04-01\"", "null", "\"england\"", "null", "null"),
                row("band-gala", "band", "\"1888-04-01\"", "null", "\"england\"", "\"gala\"", "null"));
        LocalDate d = LocalDate.of(1890, 3, 10);
        assertFalse(t.allow("pitch-lamps", d, "england", Set.of("friendly")).allowed());
        assertTrue(t.allow("pitch-lamps", d, "england", Set.of("friendly", "exhibition")).allowed());
        assertEquals("band", t.allow("band", d, "england", Set.of("league")).rowId());
        assertEquals("band-gala", t.allow("band", d, "england", Set.of("friendly", "gala")).rowId());
    }

    @Test
    void laterRowsAreValidatedButIgnored() {
        String later = row("sq", "fireworks-squibs", "1893", "null", "\"england\"", "\"away-excursion\"", "null")
                .replace("\"active\"", "\"later\"");
        AtmosphereEra t = table(later);
        assertEquals(1, t.rows().size());
        assertFalse(t.allow("fireworks-squibs", LocalDate.of(1895, 1, 1), "england", Set.of("away-excursion")).allowed());
    }

    @Test
    void shareCurveIsInterpolatedByYearAndClamped() {
        AtmosphereEra t = table(row("c", "cigarette-embers", "\"1888-04-01\"", "null", "\"england\"", "null",
                "[[1888,0.05],[1895,0.15],[1900,0.25],[1914,0.5]]"));
        assertEquals(0.15, t.share("cigarette-embers", LocalDate.of(1895, 1, 1), "england", NONE), 1e-9);
        // 2 of 5 years between 1895 (0.15) and 1900 (0.25)
        assertEquals(0.19, t.share("cigarette-embers", LocalDate.of(1897, 1, 1), "england", NONE), 0.002);
        assertEquals(0.05, t.share("cigarette-embers", LocalDate.of(1888, 4, 1), "england", NONE), 0.005);
        assertEquals(0.5, t.share("cigarette-embers", LocalDate.of(1920, 1, 1), "england", NONE), 1e-9);
        assertEquals(1.0, table(row("h", "pipe-haze", "1888", "null", "\"*\"", "null", "null"))
                .share("pipe-haze", LocalDate.of(1890, 1, 1), "england", NONE), 1e-9);
    }

    @Test
    void laterPackReplacesARowById() {
        String core = "{\"rows\":[" + row("hats", "goal-toss-hats", "\"1888-04-01\"", "null", "\"england\"", "null", "null") + "]}";
        String mod = "{\"rows\":[" + row("hats", "goal-toss-hats", "\"1900-01-01\"", "null", "\"england\"", "null", "null") + "]}";
        AtmosphereEra t = AtmosphereEra.parse(List.of(core, mod));
        assertEquals(1, t.rows().size());
        assertFalse(t.allow("goal-toss-hats", LocalDate.of(1890, 1, 1), "england", NONE).allowed());
        assertTrue(t.allow("goal-toss-hats", LocalDate.of(1901, 1, 1), "england", NONE).allowed());
    }

    @Test
    void badRowsAreRefused() {
        String ok = "\"1888-04-01\"";
        assertThrows(IllegalArgumentException.class, () -> table(row("x", "goal-toss-confetti", ok, "null", "\"*\"", "null", "null")));
        assertThrows(IllegalArgumentException.class, () -> table(row("x", "band", ok, "null", "\"*\"", "\"carnival\"", "null")));
        assertThrows(IllegalArgumentException.class, () -> table(row("x", "band", ok, "\"1880-01-01\"", "\"*\"", "null", "null")));
        assertThrows(IllegalArgumentException.class, () -> table(row("x", "band", ok, "null", "", "null", "null")));
        assertThrows(IllegalArgumentException.class, () -> table(row("x", "band", ok, "null", "\"*\"", "null", "[[1900,0.2],[1890,0.1]]")));
        assertThrows(IllegalArgumentException.class, () -> table(row("x", "band", ok, "null", "\"*\"", "null", "[[1890,1.5]]")));
        assertThrows(IllegalArgumentException.class, () -> table(
                row("x", "band", ok, "null", "\"england\"", "null", "null"),
                row("y", "band", "\"1890-01-01\"", "null", "\"england\"", "null", "null")));
    }

    /** 4.7 (first part): the shipped table says no paper, no flares-and-smoke-bombs, no glowing insects in England. */
    @Test
    void shippedTableDeniesAnachronismsInEngland() {
        AtmosphereEra t = GameData.loadDefault().atmosphere();
        assertNotNull(t);
        assertFalse(t.rows().isEmpty());
        for (String effect : List.of("goal-toss-paper", "flares-smoke-bombs", "glowing-insects", "crowd-bugles")) {
            for (int y = 1888; y <= 1900; y++) {
                assertFalse(t.allow(effect, LocalDate.of(y, 10, 1), "england", Set.of("league", "cup", "friendly",
                        "cup-tie-big", "exhibition", "ground-opening", "gala")).allowed(), effect + " " + y);
            }
        }
        LocalDate d = LocalDate.of(1889, 3, 25);
        assertTrue(t.allow("goal-toss-hats", d, "england", Set.of("league")).allowed());
        assertFalse(t.allow("pitch-lamps", d, "england", Set.of("friendly")).allowed());
        assertTrue(t.allow("pitch-lamps", d, "england", Set.of("friendly", "exhibition")).allowed());
        assertFalse(t.allow("fireworks-display", d, "england", Set.of("league")).allowed());
        assertTrue(t.allow("fireworks-display", LocalDate.of(1892, 8, 24), "england", Set.of("friendly", "ground-opening")).allowed());
        assertEquals(0.15, t.share("cigarette-embers", LocalDate.of(1895, 1, 1), "england", Set.of("league")), 1e-9);
        // umpires with flags give way to linesmen on the 1891-09-01 changeover
        assertTrue(t.allow("umpires-with-flags", LocalDate.of(1891, 8, 31), "england", Set.of("league")).allowed());
        assertFalse(t.allow("umpires-with-flags", LocalDate.of(1891, 9, 1), "england", Set.of("league")).allowed());
        assertTrue(t.allow("referee-linesmen", LocalDate.of(1891, 9, 1), "england", Set.of("league")).allowed());
    }
}
