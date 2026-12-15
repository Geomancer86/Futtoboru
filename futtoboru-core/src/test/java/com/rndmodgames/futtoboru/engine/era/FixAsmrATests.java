package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.localization.LanguageModLoader;

/** FIX-ASMR-A (ASMR-01, 02, 04, 05, 06): dated body names, format words, clean-tool money, cool-down, resigning a club office. */
class FixAsmrATests {

    private static final LivingHistoryData DATA = Meetings.data();

    @Test
    void aLetterNamesTheBodyAsItWasCalledThatDay() { // ASMR-01
        LivingHistoryData.Body b = DATA.body("aafl");
        assertEquals("Asociación del Fútbol Argentino", Bodies.nameOf(DATA, b, LocalDate.of(1967, 5, 1)));
        assertEquals("Argentine Association Football League", Bodies.nameOf(DATA, b, LocalDate.of(1893, 3, 1)));
        assertEquals(b.name(), Bodies.nameOf(null, b, LocalDate.of(1967, 5, 1)), "no data: the record name");
    }

    @Test
    void theFormatTextHasSingularPluralAndNoEmptyMoves() { // ASMR-04
        String one = FormatProposal.describe(new FormatProposal.Proposal("aafl", "c", 1968, 20, 1, 0, 0, 0, null));
        assertTrue(one.contains("one section"), one);
        assertFalse(one.contains("up") || one.contains("down"), one);
        String many = FormatProposal.describe(new FormatProposal.Proposal("aafl", "c", 1968, 20, 2, 0, 2, 0, null));
        assertTrue(many.contains("2 sections") && many.contains("2 up") && !many.contains("down"), many);
        String both = FormatProposal.describe(new FormatProposal.Proposal("aafl", "c", 1968, 20, 2, 0, 2, 3, null));
        assertTrue(both.contains("2 up and 3 down"), both);
    }

    @Test
    void theCostIsInTheDatedMoneyOfTheCountry() { // ASMR-05
        CleanTools.Tool t = CleanTools.available("argentina", LocalDate.of(1969, 6, 1)).get(0);
        String before = CleanTools.costText(t, "argentina", LocalDate.of(1969, 6, 1));
        String after = CleanTools.costText(t, "argentina", LocalDate.of(1972, 6, 1));
        assertFalse(after.contains("m$n"), after);
        assertTrue(before.contains("m$n") || !before.equals(after), before + " / " + after);
    }

    @Test
    void aRefusedTemptationIsNotRepeatedWithinTheCoolDown() { // ASMR-06
        SaveGame g = PresidencyTests.game();
        LocalDate d = LocalDate.of(1969, 3, 1);
        com.rndmodgames.futtoboru.engine.era.PoliticsState.of(g).temptations().put("assoc/player/1969-03",
                "x|y|1969-03-01|" + Exposure.DECLINED + "|1969-03-10");
        assertTrue(Exposure.coolingDown(g, "assoc", Presidency.CAST_PLAYER, d.plusMonths(2)));
        assertFalse(Exposure.coolingDown(g, "assoc", Presidency.CAST_PLAYER, d.plusMonths(8)));
    }

    @Test
    void resigningTheClubOfficeLeavesNone() { // ASMR-02
        SaveGame g = PresidencyTests.game();
        com.rndmodgames.futtoboru.data.Club club = g.getCurrentClub();
        assertFalse(ClubBoardElection.resign(g), "nothing to resign");
        g.getBlocs().put("clubboard/office/" + ClubBoardElection.bodyId(club), ClubBoardElection.BOARD);
        assertTrue(ClubBoardElection.resign(g));
        assertEquals(ClubBoardElection.NONE, ClubBoardElection.held(g, club));
        assertTrue(LanguageModLoader.format("pres_resign_why", "x", "y").contains("forbids"));
    }
}
