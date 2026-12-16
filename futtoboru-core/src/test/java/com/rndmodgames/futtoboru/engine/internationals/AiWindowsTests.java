package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
 * NAT-12 AI-WINDOWS (D88): inside a window an AI side arranges a friendly or a tour with a side whose window is open
 * the same day; outside any window nothing; a sourced fixture is never doubled; a day is deterministic.
 */
@Tag("slow") // D111: 18 s, over the 2 s of a per-merge test
class AiWindowsTests extends BaseTest {

    private static final GameData.Source BASE = new GameData.ClasspathSource("gamedata");
    private static final String SRC = "\"confidence\": \"placeholder\", \"sources\": []";

    /** England's body: a friendly slot in May; Scotland's: a tour slot in May and June. */
    private static final String WINDOWS = "[{\"id\": \"win-fa-may\", \"body\": \"football-association\","
            + " \"from\": \"1888-09-01\", \"kind\": \"friendly\", \"months\": [5], \"maxMatches\": 2, \"assembleDays\": 0, \"releaseDays\": 0, " + SRC + "},"
            + " {\"id\": \"win-sfa-tour\", \"body\": \"scottish-fa\", \"from\": \"1888-09-01\", \"kind\": \"tour\","
            + " \"months\": [5, 6], \"maxMatches\": 2, \"assembleDays\": 0, \"releaseDays\": 0, " + SRC + "}]";

    private static AwayWindows windows() {
        Map<String, String> files = new HashMap<>();
        files.put("core/internationals/windows.json", WINDOWS);
        GameData data = GameData.load(new GameData.Source() {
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
        assertTrue(data.getReport().getErrors().isEmpty(), data.getReport().getErrors().toString());
        return AwayWindows.of(data);
    }

    @Test
    void insideAWindowBothSidesOpenArrangeAMatchOutsideNone() {
        AwayWindows w = windows();
        RandomSource root = RandomSource.seeded(5L);
        List<CallUps.Fixture> may = AiWindows.upcoming(w, root, LocalDate.of(1889, 5, 1), 30, List.of(), 1000.0);
        assertFalse(may.isEmpty(), "a certain rate in an open window arranges matches");
        for (CallUps.Fixture f : may) {
            assertEquals(5, f.date().getMonthValue(), "only inside the slot (England's window is May only)");
            assertTrue(List.of(f.home(), f.away()).containsAll(List.of("england", "scotland")));
            assertTrue(AiWindows.KIND_FRIENDLY.equals(f.competition()) || AiWindows.KIND_TOUR.equals(f.competition()));
        }
        assertTrue(AiWindows.upcoming(w, root, LocalDate.of(1889, 7, 1), 60, List.of(), 1000.0).isEmpty(),
                "no window open, no match");
        // June: only Scotland's window is open, so there is no partner
        assertTrue(AiWindows.upcoming(w, root, LocalDate.of(1889, 6, 1), 29, List.of(), 1000.0).isEmpty());
    }

    @Test
    void aSourcedFixtureIsNotDoubledAndADayIsDeterministic() {
        AwayWindows w = windows();
        LocalDate day = LocalDate.of(1889, 5, 1); // FIX-NATREV-B: matches fall on the shared grid of days: the first that holds one
        while (AiWindows.on(w, RandomSource.seeded(5L), day, List.of(), 1000.0).isEmpty()) {
            day = day.plusDays(1);
        }
        assertEquals(5, day.getMonthValue());
        CallUps.Fixture sourced = new CallUps.Fixture("hc-x", day, "england", "scotland", "", "Home Championship");
        assertTrue(AiWindows.on(w, RandomSource.seeded(5L), day, List.of(sourced), 1000.0).isEmpty(),
                "both sides already play that day");
        List<CallUps.Fixture> a = AiWindows.on(w, RandomSource.seeded(5L), day, List.of(), 1000.0);
        List<CallUps.Fixture> b = AiWindows.on(w, RandomSource.seeded(5L), day, List.of(), 1000.0);
        assertEquals(1, a.size());
        assertEquals(a, b);
        assertTrue(AiWindows.on(w, RandomSource.seeded(5L), day, List.of(), 0.0).isEmpty(), "rate zero: none");
    }

    /** NAT-D-WIN: the shipped windows.json rows, no sourced fixture in the way. */
    private static AwayWindows shipped() {
        GameData data = GameData.load(BASE);
        assertTrue(data.getReport().getErrors().isEmpty(), data.getReport().getErrors().toString());
        return AwayWindows.of(data);
    }

    @Test
    void englandArrangesAFriendlyInsideTheSourced1969HomeChampionshipWindowAndNoneOutside() {
        AwayWindows w = shipped();
        RandomSource root = RandomSource.seeded(11L);
        List<CallUps.Fixture> april = AiWindows.upcoming(w, root, LocalDate.of(1969, 3, 1), 60, List.of(), 1000.0);
        assertTrue(april.stream().noneMatch(f -> f.home().equals("england") || f.away().equals("england")),
                "no England match from 1 Mar to 29 Apr 1969: no window is open");
        List<CallUps.Fixture> may = AiWindows.upcoming(w, root, LocalDate.of(1969, 5, 1), 12, List.of(), 1000.0);
        List<CallUps.Fixture> england = may.stream().filter(f -> f.home().equals("england") || f.away().equals("england")).toList();
        assertFalse(england.isEmpty(), "England plays in the 3-10 May window");
        for (CallUps.Fixture f : england) {
            assertTrue(!f.date().isBefore(LocalDate.of(1969, 5, 3)) && f.date().isBefore(LocalDate.of(1969, 5, 11)), f.toString());
        }
        assertTrue(AiWindows.upcoming(w, root, LocalDate.of(1969, 8, 1), 90, List.of(), 1000.0).stream()
                .noneMatch(f -> f.home().equals("england") || f.away().equals("england")),
                "no England window from August to October 1969");
    }

    @Test
    void argentinaGetsItsNineteenSixtySixEuropeTourWindow() {
        AwayWindows w = shipped();
        NationalData.Window tour = null;
        for (NationalData.Window x : w.national().windows("argentine-association-football-league", LocalDate.of(1966, 6, 20))) {
            tour = x;
        }
        assertEquals("tour", tour.kind());
        assertEquals("win-afa-1966-europe-tour", tour.id());
        List<CallUps.Fixture> may = AiWindows.upcoming(w, RandomSource.seeded(3L), LocalDate.of(1966, 6, 12), 18, List.of(), 1000.0);
        assertTrue(may.stream().anyMatch(f -> f.home().equals("argentina") || f.away().equals("argentina")),
                "Argentina plays inside its 1966 tour window");
        assertTrue(AiWindows.upcoming(w, RandomSource.seeded(3L), LocalDate.of(1966, 9, 1), 100, List.of(), 1000.0).stream()
                .noneMatch(f -> f.home().equals("argentina") || f.away().equals("argentina")), "none after the tour");
    }

    @Test
    void nothingBefore1965() {
        AwayWindows w = shipped();
        assertTrue(AiWindows.upcoming(w, RandomSource.seeded(3L), LocalDate.of(1888, 9, 1), 3000, List.of(), 1000.0).isEmpty());
    }
}
