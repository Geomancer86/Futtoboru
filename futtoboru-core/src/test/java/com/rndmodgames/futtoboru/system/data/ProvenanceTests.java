package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.localization.LanguageModLoader;

/**
 * FILLER-MARK (D57 Q-H3): a made-up man is told from a recorded one by the data alone, and a figure's source line says
 * "Source: ..." for a sourced record, "An estimate" for an estimate and "A guess" for a guess with no source.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class ProvenanceTests {

    private static GameData data;

    @BeforeAll
    static void load() {
        data = GameData.loadDefault();
    }

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    @Test
    void aFillerIsMadeUpAndASourcedManIsNot() {
        DataRecord filler = null;
        DataRecord recorded = null;
        for (DataRecord r : data.all(GameData.PERSON)) {
            if (filler == null && (Boolean.TRUE.equals(r.bool("generated", false))
                    || Provenance.GUESS.equals(r.str("confidence")) && r.strs("sources").isEmpty())) {
                filler = r;
            }
            if (recorded == null && !Provenance.GUESS.equals(r.str("confidence")) && !r.strs("sources").isEmpty()
                    && !Boolean.TRUE.equals(r.bool("generated", false))) {
                recorded = r;
            }
        }
        assertTrue(filler != null && recorded != null, "core has both kinds of men");
        assertTrue(Provenance.madeUp(data, filler.id()), filler.id() + " is a filler");
        assertFalse(Provenance.madeUp(data, recorded.id()), recorded.id() + " is on record");
        assertFalse(Provenance.madeUp(data, "no-such-man-1800"), "an unknown man is not marked");
        assertFalse(Provenance.madeUp(null, filler.id()), "no data, no mark");
        assertFalse(Provenance.madeUp(data, null), "a generated recruit with no data id is not marked");
    }

    @Test
    void theCoreFillersAreTheEightyTwoGuesses() {
        long marked = data.all(GameData.PERSON).stream().filter(r -> Provenance.madeUp(data, r.id())).count();
        long guesses = data.all(GameData.PERSON).stream()
                .filter(r -> Provenance.GUESS.equals(r.str("confidence")) && r.strs("sources").isEmpty()
                        || Boolean.TRUE.equals(r.bool("generated", false)))
                .count();
        assertEquals(guesses, marked);
        assertTrue(marked > 0);
    }

    @Test
    void aSourcedRecordNamesItsSource() {
        String line = Provenance.line("verified", List.of("https://en.wikipedia.org/wiki/Shin_guard"));
        assertEquals(LanguageModLoader.format("provenance_source",
                LanguageModLoader.format("provenance_wikipedia", "Shin guard")), line);
        assertEquals(Provenance.Kind.SOURCE, Provenance.kind("high", List.of("https://spartacus-educational.com/Ftransfer.htm")));
        assertEquals("spartacus-educational.com", Provenance.shortRef("https://spartacus-educational.com/Ftransfer.htm"));
        assertEquals(LanguageModLoader.format("provenance_wikipedia", "1888" + (char) 0x2013 + "89 Football League"),
                Provenance.shortRef("https://en.wikipedia.org/wiki/1888%E2%80%9389_Football_League"));
        assertEquals("GROUNDS_1888-89",
                Provenance.shortRef("docs/data/history/GROUNDS_1888-89.md: Burnley 4d admission in 1888-89"));
    }

    @Test
    void anEstimateAndAGuessSaySo() {
        assertEquals(t("provenance_estimate"), Provenance.line("estimate", List.of()));
        assertEquals(t("provenance_guess"), Provenance.line(Provenance.GUESS, List.of()));
        assertEquals(t("provenance_estimate"), Provenance.line(Provenance.GUESS, List.of("docs/data/x.md: a reason")),
                "a guess reasoned from sources is an estimate");
        assertEquals(t("provenance_guess"), Provenance.line(null), "no record: a guess");
        assertEquals("Gate\n" + t("provenance_guess"), Provenance.append("Gate", Provenance.GUESS, List.of()));
    }

    @Test
    void theDataGivesEachMoneyAndEraLine() {
        // ECO-16b: Bank Rate of 1888 is sourced (R-411) but the overdraft margin is still a guess: the weaker is shown
        DataRecord rate = Provenance.bankRate(data, "1888-01-01");
        DataRecord margin = data.get(GameData.FINANCE_RULE, "overdraft-margin");
        assertTrue(rate != null && margin != null);
        assertNotEquals(t("provenance_guess"), Provenance.line(rate), "the 1888 rate names its source");
        assertEquals(t("provenance_guess"), Provenance.weakest(rate, margin));
        assertEquals(t("provenance_guess"), Provenance.weakest(rate, null), "a missing record is a guess");
        // a sourced era event names its source
        EraProfile.Event points = data.era().events().stream().filter(e -> e.id().equals("league-1888-points-system"))
                .findFirst().orElseThrow();
        assertEquals("verified", points.confidence());
        assertTrue(Provenance.line(points.confidence(), points.sources()).contains("Wikipedia"),
                Provenance.line(points.confidence(), points.sources()));
    }
}
