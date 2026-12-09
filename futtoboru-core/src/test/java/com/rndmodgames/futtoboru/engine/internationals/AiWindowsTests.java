package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * NAT-12 AI-WINDOWS (D88): inside a window an AI side arranges a friendly or a tour with a side whose window is open
 * the same day; outside any window nothing; a sourced fixture is never doubled; a day is deterministic.
 */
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
        files.put("core/pack.json", BASE.read("core/pack.json").replace("\"internationals/sides.json\",",
                "\"internationals/sides.json\", \"internationals/windows.json\","));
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
        LocalDate day = LocalDate.of(1889, 5, 10);
        CallUps.Fixture sourced = new CallUps.Fixture("hc-x", day, "england", "scotland", "", "Home Championship");
        assertTrue(AiWindows.on(w, RandomSource.seeded(5L), day, List.of(sourced), 1000.0).isEmpty(),
                "both sides already play that day");
        List<CallUps.Fixture> a = AiWindows.on(w, RandomSource.seeded(5L), day, List.of(), 1000.0);
        List<CallUps.Fixture> b = AiWindows.on(w, RandomSource.seeded(5L), day, List.of(), 1000.0);
        assertEquals(1, a.size());
        assertEquals(a, b);
        assertTrue(AiWindows.on(w, RandomSource.seeded(5L), day, List.of(), 0.0).isEmpty(), "rate zero: none");
    }
}
