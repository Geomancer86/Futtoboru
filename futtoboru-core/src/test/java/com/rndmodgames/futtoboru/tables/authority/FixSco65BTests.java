package com.rndmodgames.futtoboru.tables.authority;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.localization.LanguageModLoader;

/** FIX-SCO65-B: the league's article comes from its long name; a sectional cup's opening letter names its sections. */
class FixSco65BTests extends BaseTest {

    @Test
    void theLeagueTakesItsArticleFromTheLongName() {
        assertEquals("the Scottish League", AuthoritiesScreenTable.withArticle("Scottish League", "The Scottish Football League"));
        assertEquals("Primera Division", AuthoritiesScreenTable.withArticle("Primera Division", "Primera Division"));
        assertEquals("Primera Division", AuthoritiesScreenTable.withArticle("Primera Division", null));
    }

    @Test
    void aSectionalCupOpensWithItsSections() {
        String text = LanguageModLoader.format("msg_cup_opened_sections_text", "Scottish League Cup", 37, 9, "2 August 1965");
        assertTrue(text.contains("37 clubs"), text);
        assertTrue(text.contains("9 sections"), text);
        assertFalse(text.contains("qualifying"), text);
    }
}
