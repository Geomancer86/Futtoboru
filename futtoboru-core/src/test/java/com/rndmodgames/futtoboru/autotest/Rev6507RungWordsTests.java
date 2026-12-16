package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.localization.LanguageModLoader;

/** REV65-07: key@manager words read for a manager-rung career; base rung unchanged; key@country wins over key@rung. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class Rev6507RungWordsTests extends BaseTest {

    @Test
    void rungWordsAfterCountryBeforePlainKey() {
        try {
            assertEquals("Committee", LanguageModLoader.getValue("committee"));

            LanguageModLoader.useRungSource(() -> null);
            LanguageModLoader.useCountry("england");
            assertEquals("Committee", LanguageModLoader.getValue("committee"), "base rung: 1888 words");

            LanguageModLoader.useRungSource(() -> "manager");
            assertEquals("Board", LanguageModLoader.getValue("committee"));
            assertEquals("Targets", LanguageModLoader.getValue("candidates"));
            assertEquals("Name", LanguageModLoader.getValue("committee_col_name"), "no override: plain key");

            LanguageModLoader.useCountry("argentina");
            assertEquals("Comisión directiva", LanguageModLoader.getValue("committee"), "country wins");
            assertEquals("Targets", LanguageModLoader.getValue("candidates"), "no country override: rung words");
        } finally {
            LanguageModLoader.useCountry(null);
            LanguageModLoader.useRungSource(null);
        }
    }

    /** REV-ARG67: an Argentine technical director is not called a secretary, nor sent to a "Job Comisión directiva". */
    @Test
    void argentineManagerWordsBeatTheCountrysSecretaryWords() {
        try {
            LanguageModLoader.useCountry("argentina");
            LanguageModLoader.useRungSource(() -> "manager");
            String text = LanguageModLoader.getValue("msg_committee_dismissal_text");
            assertEquals(true, text.contains("director t\u00e9cnico") && !text.contains("secretary")
                    && !text.contains("Job Comisi"), text);
        } finally {
            LanguageModLoader.useCountry(null);
            LanguageModLoader.useRungSource(null);
        }
    }
}
