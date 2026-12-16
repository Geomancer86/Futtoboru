package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyReach;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/** FIX-SCO65-C (SCO65-02/04): a Scottish career reads Scotland's papers; the neighbour's sides are occasional visitors. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class Sco65PressAndReachTests extends BaseTest {

    @BeforeAll
    static void load1965() {
        DatabaseLoader.chooseStartSeason("1965-66");
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @AfterAll
    static void reset() {
        EraRules.useGame(null);
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Club club(String id, String country) {
        Club c = new Club(id);
        c.setDataId(id);
        c.setCountry(DatabaseLoader.getInstance().getCountryByDataId(country));
        return c;
    }

    @Test
    void aScottishClubReadsOnlyScotlandsPapers() {
        SaveGame g = new SaveGame();
        g.setCandidatePoolSeason(1965);
        EraRules.useGame(g);
        Press press = DatabaseLoader.getInstance().getPress();
        List<String> printed = WeeklyPaper.pressOf(club("kilmarnock", "scotland"), press).all().stream()
                .map(Press.Paper::id).toList();
        assertTrue(printed.containsAll(List.of("glasgow-herald", "the-scotsman", "sunday-post", "daily-record",
                "evening-times")), printed.toString());
        assertFalse(printed.contains("red-rose-football-final"), printed.toString());
        assertFalse(printed.contains("ulster-football-sun"), printed.toString());
        assertEquals("glasgow-herald", WeeklyPaper.paperOf(club("celtic", "scotland"), press).id());
    }

    @Test
    void aNeighbourCountrysSideIsOnlyAnOccasionalPairing() {
        Club celtic = club("celtic", "scotland");
        Club rangers = club("rangers", "scotland");
        Club preston = club("preston", "england");
        FriendlyReach.install(java.util.Map.of("scotland", "british-isles", "england", "british-isles"));
        int visits = 0;
        for (int d = 0; d < 400; d++) {
            LocalDate day = LocalDate.of(1965, 5, 1).plusDays(d);
            assertTrue(FriendlyReach.pairingAllowed(celtic, rangers, day));
            if (FriendlyReach.pairingAllowed(celtic, preston, day)) {
                visits++;
            }
        }
        assertTrue(visits > 0 && visits < 100, "occasional, not weekly: " + visits);
    }
}
