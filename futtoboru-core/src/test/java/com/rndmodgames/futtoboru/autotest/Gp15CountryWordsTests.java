package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-15: a Boca 1965 career's letters read in Argentine words ("key@argentina" overrides); the same key reads English
 * under an English club, and a key with no override falls back to its own text.
 */
@Tag("slow")
class Gp15CountryWordsTests extends BaseTest {

    @Test
    void bocaLetterReadsComisionAndEnglishKeyAndFallbackStayPut() {
        Career1965 run = Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false);
        try {
            run.playTo(LocalDate.of(1965, 4, 8));
            Message chairman = null;
            for (Message m : run.game.getAllMessages()) {
                if ("CHAIRMAN_FIRST_WEEK".equals(m.getMessageType())) {
                    chairman = m;
                }
            }
            assertTrue(chairman != null, "the chairman's first-week letter reached Boca");
            assertTrue(chairman.getPlainTextMessage().contains("comisión directiva"), chairman.getPlainTextMessage());
            assertFalse(chairman.getPlainTextMessage().contains("The board"), chairman.getPlainTextMessage());
            assertTrue(chairman.getPlainTextMessage().endsWith("The Presidente"), chairman.getPlainTextMessage());

            LanguageModLoader.useCountry("england");
            assertTrue(LanguageModLoader.getValue("chairman_letter_body").contains("The board has set"));
            assertEquals("The Chairman", LanguageModLoader.getValue("chairman_letter_signed"));
            assertTrue(LanguageModLoader.getValue("gp02_text").contains("transfer list"));

            LanguageModLoader.useCountry("argentina");
            assertTrue(LanguageModLoader.format("gp02_text", "X", "y").contains("pase"));
            assertEquals(LanguageModLoader.getValue("tabled_cost"), LanguageModLoader.getValue("tabled_cost"));
            assertEquals("Cost to the club: {0}.", LanguageModLoader.getValue("tabled_cost"), "no override: the plain key");
        } finally {
            LanguageModLoader.useCountry(null);
            Career1965.finish();
        }
    }
}
