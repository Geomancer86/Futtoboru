package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Properties;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Substitution;

/** GP-04: the paper's line for a substitute who came on, in the fragment's own words. */
class SubstitutePaperLineTests {

    private static final Function<String, String> TEXT = text();

    private static Function<String, String> text() {
        Properties p = new Properties();
        try (java.io.Reader r = java.nio.file.Files.newBufferedReader(java.nio.file.Paths.get(
                "src/main/resources/mods/language/fragments/en_uk/GP-04.properties"),
                java.nio.charset.StandardCharsets.UTF_8)) {
            p.load(r);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return p::getProperty;
    }

    @Test
    void anInjuryChangeReadsAsTheInjuredMan() {
        Club charlton = SubstituteWordsTests.charlton();
        Match m = SubstituteWordsTests.peacockMatch(SubstituteWordsTests.bolton(), charlton);
        assertEquals(List.of("Peacock came on for the injured Rose after 11 minutes."),
                SubstituteWords.paperLines(null, m, charlton, TEXT));
    }

    @Test
    void aTacticalChangeDropsTheInjuredAndOnlyTheClubsOwnAreTold() {
        Club charlton = SubstituteWordsTests.charlton();
        Club bolton = SubstituteWordsTests.bolton();
        Match m = SubstituteWordsTests.peacockMatch(bolton, charlton);
        m.addSubstitution(new Substitution(charlton.getId(), 70, 2L, 13L, Substitution.Reason.TACTICAL));
        m.addSubstitution(new Substitution(bolton.getId(), 80, 101L, 112L, Substitution.Reason.TACTICAL));
        List<String> lines = SubstituteWords.paperLines(null, m, charlton, TEXT);
        assertEquals(2, lines.size(), lines.toString());
        assertTrue(lines.get(1).startsWith("Bailey came on for") && !lines.get(1).contains("injured"), lines.get(1));
        assertTrue(SubstituteWords.paperLines(null, new Match(), charlton, TEXT).isEmpty());
    }
}
