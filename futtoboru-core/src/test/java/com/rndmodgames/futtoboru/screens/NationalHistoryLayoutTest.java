package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.engine.internationals.Caps;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.futtoboru.engine.internationals.NationalRecord;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.national.NationalDeskScreenTable;
import com.rndmodgames.futtoboru.tables.national.NationalHistoryScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/** NAT-23, headless at 1280x720 and 2560x1440: the side's history lists a played match and a capped man. */
@Tag("slow")
class NationalHistoryLayoutTest extends SaveScreenHarness {

    private static final LocalDate DAY = LocalDate.of(1889, 3, 4);

    @Test
    void theHistoryPageListsResultsAndCapsAndFits() {
        game.setGameDate(DAY.atTime(9, 0));
        Player p = game.getCurrentClub().getPlayers().get(0);
        NationalJob.appoint(game, "scotland", DAY.minusDays(30), true, null);
        game.getNationalRecord().add(new NationalRecord.Entry("test-past", DAY.minusDays(10).toString(), "", "",
                "scotland", "wales", 3, 1, List.of("Smith"), List.of("Jones"), List.of(20), List.of(70), "instant"));
        Caps.award(List.of(p), List.of(), "scotland", "wales", DAY.minusDays(10).toString());
        String name = (p.getPerson().getName() + " " + p.getPerson().getLastname()).trim();
        for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
            String at = " at " + size[0] + "x" + size[1];
            openScreen(size[0], size[1]);
            open(GameScreenId.NATIONAL_DESK);
            assertNotNull(find(NationalDeskScreenTable.HISTORY_LINK_PREFIX + "scotland"), "the link" + at);
            screen.menuManager.setSelectedNationalSide("scotland");
            open(GameScreenId.NATIONAL_HISTORY);
            for (String piece : new String[] { NationalHistoryScreenTable.RECORD_NAME,
                    NationalHistoryScreenTable.RESULTS_NAME, NationalHistoryScreenTable.CAPS_NAME,
                    NationalHistoryScreenTable.SCORERS_NAME, NationalHistoryScreenTable.HONOURS_NAME }) {
                assertNotNull(find(piece), piece + at);
            }
            String text = text(stage().getRoot());
            assertTrue(text.contains(CallUps.countryName("wales")), "the match" + at);
            assertTrue(text.contains(name), "the capped man" + at);
            assertFalse(text.contains(LanguageModLoader.getValue("nat23_no_results")), "results listed" + at);
            assertSound("national history" + at);
        }
    }
}
