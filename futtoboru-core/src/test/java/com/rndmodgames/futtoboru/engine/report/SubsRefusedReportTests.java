package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.simulation.MatchOutcome;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-UI65: a substitute the foreigners-per-sheet limit refused at the interval (FIX-QUOTA2) reaches the match: the
 * outcome carries the man, the stored match keeps him (nothing stored when none), and the report names him and his
 * club in one line.
 */
class SubsRefusedReportTests {

    @Test
    void theReportNamesTheManWhoHadToStayOn() {
        Club bolton = SubstituteWordsTests.bolton();
        Club charlton = SubstituteWordsTests.charlton();
        Match m = SubstituteWordsTests.peacockMatch(bolton, charlton);
        // Charlton's No5 (player 5, person 1005) was kept on
        m.setSubsRefused(List.of(1005L));
        SaveGame g = SubstituteWordsTests.game(bolton, charlton);
        List<String> lines = SubstituteWords.reportLines(g, m, LanguageModLoader::getValue);
        assertEquals(2, lines.size(), lines.toString());
        assertTrue(lines.get(1).startsWith("No5 of Charlton Athletic had to stay on"), lines.get(1));
        String paragraph = MatchReport.of(g, m, LanguageModLoader::getValue).getParagraph();
        assertTrue(paragraph.contains("No5 of Charlton Athletic had to stay on"), paragraph);
    }

    @Test
    void nothingRefusedStoresAndSaysNothing() {
        Match m = new Match();
        m.setSubsRefused(List.of());
        assertTrue(m.getSubsRefused().isEmpty());
        m.setSubsRefused(null);
        assertTrue(m.getSubsRefused().isEmpty());
        Club bolton = SubstituteWordsTests.bolton();
        Club charlton = SubstituteWordsTests.charlton();
        Match played = SubstituteWordsTests.peacockMatch(bolton, charlton);
        assertEquals(1, SubstituteWords.reportLines(SubstituteWordsTests.game(bolton, charlton), played,
                LanguageModLoader::getValue).size());
    }

    @Test
    void theOutcomeCarriesTheRefusedMen() {
        MatchOutcome outcome = new MatchOutcome(0, 0, List.of(), List.of(), null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, List.of(1005L));
        assertEquals(List.of(1005L), outcome.subsRefused());
        assertTrue(new MatchOutcome(0, 0, List.of(), List.of()).subsRefused().isEmpty());
    }
}
