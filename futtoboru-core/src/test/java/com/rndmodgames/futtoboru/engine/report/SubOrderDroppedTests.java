package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-SUBORDER: a tactical order given at the interval that the instant result did not carry out (the one substitute
 * already gone on for the hurt man) is found, stored on the match, and named in the report with the reason.
 */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class SubOrderDroppedTests {

    @Test
    void anOrderNotMadeIsDroppedAndOneMadeIsNot() {
        InstantSubstitutes.Order order = new InstantSubstitutes.Order(5L, 12L);
        List<Substitution> injuryOnly = List.of(new Substitution(7L, 45, 1L, 12L, Substitution.Reason.INJURY));
        Substitution d = InstantSubstitutes.dropped(7L, injuryOnly, order);
        assertNotNull(d, "the substitute went on for the hurt man: the order was dropped");
        assertEquals(5L, d.getOffId());
        assertEquals(12L, d.getOnId());
        assertEquals(Substitution.Reason.TACTICAL, d.getReason());
        assertNull(InstantSubstitutes.dropped(7L,
                List.of(new Substitution(7L, 45, 5L, 12L, Substitution.Reason.TACTICAL)), order), "made");
        assertNull(InstantSubstitutes.dropped(7L, injuryOnly, null), "the trainer's way: no order");
        assertNull(InstantSubstitutes.dropped(7L, injuryOnly, InstantSubstitutes.Order.KEEP), "keep: no order");
        assertNotNull(InstantSubstitutes.dropped(8L,
                List.of(new Substitution(7L, 45, 5L, 12L, Substitution.Reason.TACTICAL)), order),
                "the other side's change is not this side's order");
    }

    @Test
    void theReportSaysTheOrderWasNotCarriedOut() {
        Club bolton = SubstituteWordsTests.bolton();
        Club charlton = SubstituteWordsTests.charlton();
        Match m = SubstituteWordsTests.peacockMatch(bolton, charlton); // Peacock on for the hurt Rose
        m.setSubOrdersDropped(List.of(new Substitution(charlton.getId(), 45, 5L, 13L, Substitution.Reason.TACTICAL),
                new Substitution(bolton.getId(), 45, 105L, 112L, Substitution.Reason.TACTICAL)));
        SaveGame g = SubstituteWordsTests.game(bolton, charlton);
        List<String> lines = SubstituteWords.reportLines(g, m, LanguageModLoader::getValue);
        assertEquals(3, lines.size(), lines.toString());
        assertEquals("Charlton Athletic meant to send Bailey on for No5 at the interval, but the one substitute had "
                + "already gone on for the injured man.", lines.get(1));
        assertTrue(lines.get(2).startsWith("Bolton Wanderers meant to send Hill on for No105")
                && lines.get(2).contains("referee"), lines.get(2));
        String paragraph = MatchReport.of(g, m, LanguageModLoader::getValue).getParagraph();
        assertTrue(paragraph.contains("the one substitute had already gone on"), paragraph);
    }

    @Test
    void nothingDroppedStoresAndSaysNothing() {
        Match m = new Match();
        m.setSubOrdersDropped(List.of());
        assertTrue(m.getSubOrdersDropped().isEmpty());
        m.setSubOrdersDropped(null);
        assertTrue(m.getSubOrdersDropped().isEmpty());
    }
}
