package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.localization.LanguageModLoader;

/** REV65-07: key@manager words read for a manager-rung career; base rung unchanged; key@country wins over key@rung. */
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
}
