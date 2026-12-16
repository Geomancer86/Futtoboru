package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.localization.LanguageModLoader;

/** REV65-R3: Argentine words for money, season and laws-year lines; no "of null" for a referee with no town. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class Rev65R3Tests extends BaseTest {

    @Test
    void argentinaHasItsOwnWordsAndEnglandKeepsHers() {
        try {
            LanguageModLoader.useCountry("argentina");
            assertFalse(LanguageModLoader.getValue("motion_reason_close_fisted").contains("shilling"));
            assertFalse(LanguageModLoader.getValue("finances_wage_bill_season").contains("Sep"));
            assertFalse(LanguageModLoader.getValue("ground_works_heading").contains("August"));
            assertFalse(LanguageModLoader.getValue("season_laws_changes").contains("season ends"));
            for (String k : new String[] { "uxp21_club_expects", "uxp27_club_facts", "uxp22_sheet_why_ready", "asm_club_office_board",
                    "company_members_club", "who_holder_chairman" }) {
                assertFalse(LanguageModLoader.getValue(k).matches("(?is).*\\b(board|committee|chairman)\\b.*"), k);
            }
            assertEquals("1 star", LanguageModLoader.format("stars_text_one", "1"));
            LanguageModLoader.useCountry("england");
            assertEquals("A week in the season (Sep-Apr)", LanguageModLoader.getValue("finances_wage_bill_season"));
            assertEquals("he is close with a shilling", LanguageModLoader.getValue("motion_reason_close_fisted"));
        } finally {
            LanguageModLoader.useCountry(null);
        }
        assertNotEquals("referee_town_none", LanguageModLoader.getValue("referee_town_none"));
    }
}
