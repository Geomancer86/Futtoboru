package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.ui.HelpPanel;
import com.rndmodgames.localization.LanguageModLoader;

/** HELP-ERA: the "?" help of the nine playtest-order screens has no off-era word in 1888 England, 1965 England or 1967 Argentina. */
class HelpEraWordsTests extends BaseTest {

    private static final GameScreenId[] NINE = { GameScreenId.HOME, GameScreenId.INBOX, GameScreenId.MAIN_SQUAD,
            GameScreenId.MATCH_PREVIEW, GameScreenId.TACTICS, GameScreenId.TRAINING, GameScreenId.FINANCES,
            GameScreenId.TRANSFERS, GameScreenId.CLUB_INFO };

    private static final Pattern SECRETARY_ERA = Pattern.compile("secretar|committee", Pattern.CASE_INSENSITIVE);
    private static final Pattern MANAGER = Pattern.compile("\\bmanager|(?<!on )the board\\b|\\bdirectors?\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern POUNDS = Pattern.compile("pounds?\\b|\u00a3|\\bcommittee|\\bsecretar|\\btrainer|(?<!on )the board\\b",
            Pattern.CASE_INSENSITIVE);

    private static List<String> off(Pattern bad) {
        List<String> found = new ArrayList<>();
        for (GameScreenId screen : NINE) {
            assertTrue(HelpPanel.has(screen), screen + " has no help");
            for (String part : HelpPanel.PARTS) {
                String key = HelpPanel.key(screen, part);
                String value = LanguageModLoader.getValue(key);
                if (value == null || value.isBlank() || bad.matcher(value).find()) {
                    found.add(key + "=" + value);
                }
            }
        }
        return found;
    }

    @Test
    void helpSpeaksInTheCareersEraWords() {
        try {
            LanguageModLoader.useCountry("england");
            LanguageModLoader.useRungSource(() -> null);
            assertTrue(off(MANAGER).isEmpty(), "manager words on 1888: " + off(MANAGER));

            LanguageModLoader.useRungSource(() -> "manager");
            assertTrue(off(SECRETARY_ERA).isEmpty(), "secretary/committee on 1965: " + off(SECRETARY_ERA));
            assertTrue(LanguageModLoader.getValue("help_finances_why").contains("the board"));

            LanguageModLoader.useCountry("argentina");
            assertTrue(off(POUNDS).isEmpty(), "off-era on Argentina 1967: " + off(POUNDS));
            assertTrue(LanguageModLoader.getValue("help_club_info_what").contains("comisi\u00f3n directiva"));
            assertTrue(LanguageModLoader.getValue("help_finances_what").contains("pesos"));
            assertTrue(LanguageModLoader.getValue("help_training_what").contains("coach"));
        } finally {
            LanguageModLoader.useCountry(null);
            LanguageModLoader.useRungSource(null);
        }
    }
}
