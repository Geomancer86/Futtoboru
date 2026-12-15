package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-15b: Committee/Transfers screen keys and the letters of months 2-6 of a Boca 1965 career read in Argentine words;
 * English clubs keep their own words and a key with no override falls back to its own text.
 */
@Tag("slow")
class Gp15bCountryWordsTests extends BaseTest {

    private static final Pattern ENGLISH_BOARD = Pattern.compile("(?i)\\b(committee|board|chairman)\\b");

    @Test
    void screenKeysReadComisionForBocaAndEnglishElseAndFallbackStays() {
        try {
            LanguageModLoader.useCountry("argentina");
            assertEquals("Vocales", LanguageModLoader.getValue("committee_members"));
            assertEquals("Pases", LanguageModLoader.getValue("gaps1_paper_transfers"));
            assertTrue(LanguageModLoader.format("rec_read_vote", "x").startsWith("Comisión directiva"));
            assertEquals("Of course, Presidente", LanguageModLoader.getValue("board_ask_reply_yes"));
            assertEquals(LanguageModLoader.getValue("committee_col_name"), "Name", "no override: the plain key");

            LanguageModLoader.useCountry("england");
            assertEquals("Members", LanguageModLoader.getValue("committee_members"));
            assertEquals("Transfers", LanguageModLoader.getValue("gaps1_paper_transfers"));
            assertEquals("Of course, Chairman", LanguageModLoader.getValue("board_ask_reply_yes"));
        } finally {
            LanguageModLoader.useCountry(null);
        }
    }

    @Test
    void bocaLettersOfMonthsTwoToSixSayComisionDirectivaNotCommittee() {
        Career1965 run = Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false);
        try {
            run.playTo(LocalDate.of(1965, 6, 30));
            int checked = 0;
            for (Message m : run.game.getAllMessages()) {
                String text = m.getTitle() + " | " + m.getPlainTextMessage();
                if ("NEWSPAPER".equals(m.getMessageType())) {
                    continue; // the paper names other clubs' committees (generated rumour lines): not this key set
                }
                assertFalse(ENGLISH_BOARD.matcher(text).find(), m.getMessageType() + ": " + text);
                checked++;
            }
            assertTrue(checked > 20, "months 2-6 produced letters: " + checked);
        } finally {
            LanguageModLoader.useCountry(null);
            Career1965.finish();
        }
    }
}
