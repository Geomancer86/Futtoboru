package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.tables.inbox.InboxData;
import com.rndmodgames.futtoboru.tables.national.NationalUx;
import com.rndmodgames.localization.GameFormat;

/** FIX-NATARG-B (NATARG-02, 04, 05, 07, 08): newspaper tab, period names, plurals, the national ledger, a filled year. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class FixNatargBTests extends BaseTest {

    private static GameData DATA = GameData.loadDefault();

    @Test
    void aNationalReportFilesUnderTheNewspaperTab() {
        Message m = new Message();
        m.setMessageType(NationalMatchDay.MSG_REPORT);
        assertEquals(InboxData.Tab.NEWSPAPER, InboxData.tabOf(m));
        m.setMessageType(NationalMatchDay.MSG_PREVIEW);
        assertEquals(InboxData.Tab.NEWSPAPER, InboxData.tabOf(m));
    }

    @Test
    void theWorldCupOf1966IsTheJulesRimetCupInEveryDisplay() {
        String name = NationalUx.competitionName("world-cup-1966", LocalDate.of(1967, 3, 1));
        assertTrue(name.contains("Jules Rimet"), name);
        assertTrue(NationalUx.competitionName("world-cup-1966").contains("Jules Rimet"));
    }

    @Test
    void thePoolCostReadsInTheSingular() {
        assertEquals("1 club", GameFormat.plural("uxp30_clubs", 1));
        assertEquals("11 men", GameFormat.plural("uxp30_men", 11));
        assertEquals("1 man", GameFormat.plural("uxp30_men", 1));
    }

    @Test
    void anAwayMatchBooksTheTripAndTheCampToTheNationalLedger() {
        SaveGame game = new SaveGame();
        game.setSeed(5L);
        LocalDate day = LocalDate.of(1967, 8, 16);
        CallUps.Fixture f = new CallUps.Fixture("t-1", day, "chile", "argentina", "Santiago", "friendly");
        InternationalPlay.matchCosts(game, null, f);
        boolean travel = false;
        boolean camp = false;
        for (NationalBudget.Entry e : NationalBudget.ledger(game, "argentina", 1967)) {
            travel |= NationalBudget.TRAVEL.equals(e.kind());
            camp |= NationalBudget.CAMP.equals(e.kind());
        }
        assertTrue(travel && camp, "the away side pays a trip and a camp");
        assertTrue(NationalBudget.position(game, "argentina", day).spent() > 0);
        boolean homeTravel = NationalBudget.ledger(game, "chile", 1967).stream()
                .anyMatch(e -> NationalBudget.TRAVEL.equals(e.kind()));
        assertTrue(!homeTravel, "the home side books no trip");
    }

    @Test
    void aSideWithFewSourcedDatesPlaysAYearFromItsConfederation() {
        AwayWindows windows = AwayWindows.of(DATA);
        assertNotNull(windows.friendlyWindow("argentina", LocalDate.of(1967, 5, 10)), "May 1967 is open from CONMEBOL");
        assertNull(windows.friendlyWindow("argentina", LocalDate.of(1967, 3, 10)), "March is outside every window");
    }
}
