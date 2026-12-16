package com.rndmodgames.futtoboru.autotest;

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
 * ARG67R-04: every Argentine "<key>@argentina" text that says "secretary" has a "<key>@argentina@manager" twin, so an
 * Argentine technical director is not called a secretary by the 1890s comisión-directiva letters.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class Arg67rManagerWordsTests extends BaseTest {

    /** the club's own secretary is still a secretary in these (the manager hands the books over to one) */
    private static final List<String> STAYS = List.of("handover_letter_secretary", "tip_ux_finances_expense_secretary",
            "newcareer_desk_secretary_why", "secretary_move_line", "secretary_poach_line", "secretary_move_why_former");

    @Test
    void anArgentineTechnicalDirectorIsNoSecretary() {
        Properties en = BundleFragments.builtIn("en_uk");
        List<String> shadowed = new ArrayList<>();
        List<String> left = new ArrayList<>();
        try {
            LanguageModLoader.useCountry("argentina");
            LanguageModLoader.useRungSource(() -> "manager");
            for (String full : en.stringPropertyNames()) {
                if (!full.endsWith("@argentina")) {
                    continue;
                }
                String key = full.substring(0, full.length() - "@argentina".length());
                if (STAYS.contains(key) || !Pattern.compile("secretary", Pattern.CASE_INSENSITIVE)
                        .matcher(en.getProperty(full)).find()) {
                    continue;
                }
                shadowed.add(key);
                if (Pattern.compile("secretary", Pattern.CASE_INSENSITIVE).matcher(LanguageModLoader.getValue(key))
                        .find()) {
                    left.add(key + "=" + LanguageModLoader.getValue(key));
                }
            }
        } finally {
            LanguageModLoader.useRungSource(null);
            LanguageModLoader.useCountry(null);
        }
        assertTrue(shadowed.size() >= 15, "the shadowing keys found: " + shadowed);
        assertTrue(left.isEmpty(), "still a secretary to a technical director: " + left);
    }
}
