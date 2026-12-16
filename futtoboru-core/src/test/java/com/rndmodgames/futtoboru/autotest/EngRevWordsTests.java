package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.era.SeasonLaws;
import com.rndmodgames.futtoboru.tables.authority.AuthorityScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/** ENG-REV: the small word fixes the England 1965-66 review found (ENGREV-02..05 and the manager-rung words). */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class EngRevWordsTests extends BaseTest {

    @Test
    void deadlineReadsAsADateNotARawMonthDay() {
        assertEquals("March 17", SeasonLaws.deadlineText("03-17")); // ENGREV-18: BaseTest is en_us; en_uk reads "17 March"
        assertEquals("junk", SeasonLaws.deadlineText("junk"));
    }

    @Test
    void keysChosenForDoubledWords() {
        assertEquals("minutes_title_named",
                com.rndmodgames.futtoboru.engine.era.Minutes.titleKey("Football League annual general meeting"));
        assertEquals("minutes_title", com.rndmodgames.futtoboru.engine.era.Minutes.titleKey("The Football League"));
        assertEquals("gp02_text_said",
                com.rndmodgames.futtoboru.engine.morale.UnrestRequests.requestTextKey("He says he is tired of losing."));
        assertEquals("gp02_text",
                com.rndmodgames.futtoboru.engine.morale.UnrestRequests.requestTextKey("he is too good for this club"));
    }

    @Test
    void councilNameLosesItsArticle() {
        assertEquals("Football Association", AuthorityScreenTable.bare("The Football Association"));
        assertEquals("International Football Association Board",
                AuthorityScreenTable.bare("International Football Association Board"));
    }

    @Test
    void managerRungHasBoardWordsAndNoEmptyVenueOrDoubledWords() {
        try {
            LanguageModLoader.useRungSource(() -> "manager");
            assertEquals("by the board's own choice", LanguageModLoader.getValue("trainer_reason_committee"));
            assertEquals("The board's confidence in the manager", LanguageModLoader.getValue("board_confidence"));
            assertFalse(LanguageModLoader.getValue("save_step_game").contains("secretary"));
            assertFalse(LanguageModLoader.format("msg_league_welcome_accepted", "Hull City", "Football League")
                    .contains("accepted"));
            assertFalse(LanguageModLoader.format("msg_callup_why_novenue", "Hunt", "England", "Scotland")
                    .contains(" at "));
            assertEquals("Minutes of the Football League annual general meeting",
                    LanguageModLoader.format("minutes_title_named", "Football League annual general meeting"));
            assertTrue(LanguageModLoader.format("gp02_text_said", "Smith", "He says he is tired of losing.")
                    .endsWith("transfer list. He says he is tired of losing."));
        } finally {
            LanguageModLoader.useRungSource(null);
        }
    }
}
