package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.localization.BundleFragments;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ENGREV-12: a 1965 English career (the manager rung) reads board / director / manager / chairman where the 1888 text
 * says committee / secretary; the base rung keeps its words. Only the real bodies' own words stay (a management,
 * selection or cup committee; a League, Association or Alliance secretary).
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class EngRev12ManagerWordsTests extends BaseTest {

    private static final Pattern OLD = Pattern.compile("committee|secretar", Pattern.CASE_INSENSITIVE);

    /** History supports these: a real body's committee, a League / Association secretary. */
    private static final Pattern REAL_BODY = Pattern.compile(
            "(management|selection|normalisation|cup|alliance|league|association|disciplinary|appeals?|referees'?|football|international"
                    + "|executive)\\s+committee|(league|association|FA|alliance)\\s+secretar"
                    + "|secretar\\w*\\s+of\\s+the\\s+(league|association|football|FA|alliance)",
            Pattern.CASE_INSENSITIVE);

    /** The keys the card names: Home, Candidates, Personal Details, recruit tips, chairman, HYPE_STAFF, the desk. */
    private static final String[] NAMED = { "candidates_col_committee", "candidates_pick_hint", "candidates_help_what",
            "candidates_filter_favoured", "pd_warnings", "pd_target", "pd_no_club_note", "pd_responsibilities_assign_committee",
            "recruit_local_body", "recruit_advert_wording", "hype_role_secretary", "hype_role_committee",
            "desk_overview_title", "club_desk_own_text", "club_desk_own_open", "committee_role_president",
            "letter_help_chairman_ask", "msg_committee_praise_text", "newcareer_desk_secretary", "newcareer_step_manager" };

    @Test
    void aSixtyFiveEnglishCareerReadsInItsEraWords() {
        try {
            LanguageModLoader.useCountry("england");
            LanguageModLoader.useRungSource(() -> "manager");

            assertEquals("The manager's desk", LanguageModLoader.getValue("desk_overview_title"));
            assertEquals("Chairman", LanguageModLoader.getValue("committee_role_president"));
            assertEquals("The manager", LanguageModLoader.getValue("hype_role_secretary"));
            assertEquals("A director", LanguageModLoader.getValue("hype_role_committee"));
            assertTrue(LanguageModLoader.getValue("msg_committee_praise_text").endsWith("Chairman"));

            List<String> left = new ArrayList<>();
            for (String key : NAMED) {
                String value = LanguageModLoader.getValue(key);
                if (OLD.matcher(value).find()) {
                    left.add(key + "=" + value);
                }
            }
            Properties en = BundleFragments.builtIn("en_uk");
            for (String key : en.stringPropertyNames()) {
                String plain = en.getProperty(key);
                if (key.indexOf('@') >= 0 || key.startsWith("era.") || key.contains("1888") /* a 1888 pitch is never shown on the manager rung */ || !OLD.matcher(plain).find()
                        || REAL_BODY.matcher(plain).find() || en.containsKey(key + "@argentina")) {
                    continue;
                }
                String value = LanguageModLoader.getValue(key);
                if (OLD.matcher(value).find()) {
                    left.add(key + "=" + value);
                }
            }
            assertTrue(left.isEmpty(), "1888 words left on the manager rung: " + left);

            LanguageModLoader.useRungSource(() -> null);
            assertEquals("The secretary's desk", LanguageModLoader.getValue("desk_overview_title"), "1888 keeps its words");
            assertEquals("President", LanguageModLoader.getValue("committee_role_president"));
        } finally {
            LanguageModLoader.useCountry(null);
            LanguageModLoader.useRungSource(null);
        }
    }
}
