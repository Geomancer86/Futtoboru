package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/**
 * NAT-D-CONF (D88, Q-NAT-9 A): a side with no window rows of its own plays friendlies in its confederation's default
 * window; a side with its own rows keeps them; a side with no confederation is a data error. The fictional-country
 * case of the nightly TestlandSeasonTest, as a fast unit test here: a side with only a confederation gets windows.
 */
@Tag("slow") // D111: 20 s, over the 2 s of a per-merge test
class ConfederationWindowTests extends BaseTest {

    private static final GameData.Source BASE = new GameData.ClasspathSource("gamedata");
    private static final String SRC = "\"confidence\": \"placeholder\", \"sources\": []";

    private static String side(String id, String country, String confederation) {
        return "{\"id\": \"" + id + "\", \"country\": \"" + country + "\", "
                + (confederation == null ? "" : "\"confederations\": [{\"id\": \"" + confederation
                        + "\", \"confidence\": \"placeholder\", \"sources\": []}], ")
                + "\"from\": \"1900-01-01\", \"tier\": 2, \"strength\": 0.5, " + SRC + "}";
    }

    private static final String SIDES = "[" + side("side-england", "england", "testconf") + ","
            + side("side-sweden", "sweden", "testconf") + "," + side("side-belgium", "belgium", "testconf") + "]";

    /**
     * England's own row: May only, six matches (NATARG-08: fewer than {@link AwayWindows#MIN_OWN_MATCHES} a year is a
     * sparse year the confederation fills). The confederation's default: October only.
     */
    private static final String WINDOWS = "[{\"id\": \"win-fa-may\", \"body\": \"football-association\","
            + " \"from\": \"1888-09-01\", \"kind\": \"friendly\", \"months\": [5], \"maxMatches\": 6, \"assembleDays\": 0,"
            + " \"releaseDays\": 0, " + SRC + "},"
            + " {\"id\": \"win-conf-test\", \"confederation\": \"testconf\", \"from\": \"1900-01-01\","
            + " \"kind\": \"friendly\", \"months\": [10], \"maxMatches\": 2, \"assembleDays\": 2, \"releaseDays\": 1, "
            + SRC + "}]";

    private static GameData load(String sides) {
        Map<String, String> files = new HashMap<>();
        files.put("core/internationals/windows.json", WINDOWS);
        files.put("core/internationals/sides.json", sides);
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                return files.containsKey(path) ? files.get(path) : BASE.read(path);
            }

            @Override
            public List<String> listJson(String folder) {
                return BASE.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return BASE.listFolders();
            }
        });
    }

    private static AwayWindows windows() {
        GameData data = load(SIDES);
        assertTrue(data.getReport().getErrors().isEmpty(), data.getReport().getErrors().toString());
        return AwayWindows.of(data);
    }

    @Test
    void aSideWithOnlyAConfederationGetsItsDefaultWindowAndPlaysInIt() {
        AwayWindows w = windows();
        assertNotNull(w.friendlyWindow("sweden", LocalDate.of(1960, 10, 5)));
        assertNull(w.friendlyWindow("sweden", LocalDate.of(1960, 5, 5)), "outside the default months");
        assertEquals(2, w.span(LocalDate.of(1960, 10, 5), "sweden", "friendly", null, null).assemble()
                .until(LocalDate.of(1960, 10, 5)).getDays(), "the default row's assemble days apply");
        List<CallUps.Fixture> oct = AiWindows.upcoming(w, RandomSource.seeded(3L), LocalDate.of(1960, 10, 1), 30,
                List.of(), 1000.0);
        assertFalse(oct.isEmpty(), "Sweden and Belgium arrange friendlies in the confederation's window");
        for (CallUps.Fixture f : oct) {
            assertEquals(10, f.date().getMonthValue());
            assertTrue(List.of("sweden", "belgium").containsAll(List.of(f.home(), f.away())), f.toString());
        }
    }

    @Test
    void aSideWithItsOwnRowsKeepsThemAndTheDefaultStepsAside() {
        AwayWindows w = windows();
        assertNotNull(w.friendlyWindow("england", LocalDate.of(1960, 5, 5)), "England's own May row");
        assertNull(w.friendlyWindow("england", LocalDate.of(1960, 10, 5)), "the default never fills an own-rows side");
        assertTrue(AiWindows.upcoming(w, RandomSource.seeded(3L), LocalDate.of(1960, 10, 1), 30, List.of(), 1000.0)
                .stream().noneMatch(f -> f.home().equals("england") || f.away().equals("england")));
    }

    @Test
    void aSideWithoutAConfederationIsADataError() {
        GameData data = load("[" + side("side-sweden", "sweden", null) + "]");
        assertFalse(data.getReport().getErrors().isEmpty(), "a side needs its confederation");
    }

    @Test
    void everyShippedSideGetsAWindowIn1965And1975() {
        GameData data = GameData.load(BASE);
        assertTrue(data.getReport().getErrors().isEmpty(), data.getReport().getErrors().toString());
        AwayWindows w = AwayWindows.of(data);
        for (String country : List.of("brazil", "uruguay", "west-germany", "italy", "spain")) {
            boolean any65 = false;
            boolean any75 = false;
            // every day: own rows drawn round printed match dates (NAT-D-BRURU2) are short, no longer a fixed 10th of a month
            for (LocalDate d = LocalDate.of(1965, 1, 1); d.getYear() == 1965; d = d.plusDays(1)) {
                any65 |= w.friendlyWindow(country, d) != null;
            }
            for (LocalDate d = LocalDate.of(1975, 1, 1); d.getYear() == 1975; d = d.plusDays(1)) {
                any75 |= w.friendlyWindow(country, d) != null;
            }
            assertTrue(any65 && any75, country + " has default friendly windows in 1965 and 1975");
        }
    }

    @Test
    void ownRowsWinOnlyForTheDatesTheyCover() {
        AwayWindows w = shipped();
        assertNotNull(w.friendlyWindow("england", LocalDate.of(1967, 5, 25)), "its own 1967 row");
        assertTrue(w.friendlyWindow("england", LocalDate.of(1967, 5, 25)).confederation() == null, "own row, not a default");
        boolean any1985 = false;
        for (int m = 1; m <= 12; m++) {
            NationalData.Window d = w.friendlyWindow("england", LocalDate.of(1985, m, 10));
            any1985 |= d != null && "uefa".equals(d.confederation());
        }
        assertTrue(any1985, "England in 1985 (no own rows after 1980) falls back to the UEFA default");
    }

    @Test
    void israelHasNoConfederationBetween1974And1994() {
        AwayWindows w = shipped();
        assertEquals("afc", w.national().side("israel").confederationOn(LocalDate.of(1965, 1, 1)));
        assertNull(w.national().side("israel").confederationOn(LocalDate.of(1980, 1, 1)));
        assertEquals("uefa", w.national().side("israel").confederationOn(LocalDate.of(1995, 1, 1)));
        for (int m = 1; m <= 12; m++) {
            assertNull(w.friendlyWindow("israel", LocalDate.of(1980, m, 10)), "no default windows in 1980");
        }
    }

    private static AwayWindows shipped() {
        GameData data = GameData.load(BASE);
        assertTrue(data.getReport().getErrors().isEmpty(), data.getReport().getErrors().toString());
        return AwayWindows.of(data);
    }
}
