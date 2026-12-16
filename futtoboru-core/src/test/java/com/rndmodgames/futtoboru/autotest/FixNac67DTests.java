package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;
import com.rndmodgames.localization.BundleFragments;
import com.rndmodgames.localization.LanguageModLoader;

/** FIX-NAC67-D: NAC67-05/06/07/09/10/12, one check per card on the data and the calls the cards changed. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class FixNac67DTests extends BaseTest {

    @Test
    void nac05ArgentineWordsHaveNoPubOrPavilionOrStation() {
        try {
            LanguageModLoader.useCountry("argentina");
            LanguageModLoader.useRungSource(() -> "manager");
            for (String key : List.of("rumour_text_trainer", "rumour_text_committee", "rumour_text_reporter",
                    "rumour_text_supporter", "discipline_kind_drink", "drink_letter_second", "drink_why_pledge",
                    "motion_kind_ban_drink", "tabled_why_ban_drink", "training_trainer_4", "family_marriage_why",
                    "press_reporter_body")) {
                String v = LanguageModLoader.getValue(key).toLowerCase();
                for (String bad : List.of("public house", "worse for drink", "pavilion", "temperance", "pedestrian",
                        "station", "sir,")) {
                    assertFalse(v.contains(bad), key + " says '" + bad + "': " + v);
                }
            }
            assertEquals("Sunday", LanguageModLoader.getValue("report_weekday_7"));
            assertTrue(LanguageModLoader.format("press_reporter_body", "Clarín", "Racing Club", "Clarín", "Sunday")
                    .contains("Sunday's defeat"));
            // a ground is named by its own name
            assertTrue(LanguageModLoader.format("hazard_crowd_collapse_news_title", "Racing Club", "", "", "", "", "",
                    "", "", "", "El Cilindro").contains("El Cilindro"));
        } finally {
            LanguageModLoader.useRungSource(null);
            LanguageModLoader.useCountry(null);
        }
        // England 1888 keeps its words
        assertTrue(LanguageModLoader.getValue("rumour_text_trainer").contains("public house"));
    }

    @Test
    void nac06EachArgentinePaperHasItsOwnVoice() {
        Properties en = BundleFragments.builtIn("en_uk");
        for (String key : List.of("paper_results", "paper_talk", "paper_tp_big_win", "paper_tp_derby",
                "paper_else_result", "paper_house")) {
            Set<String> seen = new HashSet<>();
            for (String paper : List.of("el_grafico", "clarin", "la_nacion", "cronica", "la_razon")) {
                String v = en.getProperty(key + "_p_" + paper);
                assertTrue(v != null && !v.isEmpty(), key + " for " + paper);
                assertTrue(seen.add(v), key + " is the same in two papers: " + v);
            }
        }
    }

    @Test
    void nac07GeneratedNamesNeverReuseAWorldName() {
        Country argentina = DatabaseLoader.getInstance().getCountryByDataId("argentina");
        Profession trainer = DatabaseLoader.getInstance().getProfessionByDataId(Profession.TRAINER);
        long seed = 5L; // JUJ-07: a draw that is not a famous coach's barred surname
        while (DatabaseLoader.getInstance().getOwnNamePool(argentina).isBarredSurname(
                NameGenerator.generateForCountry(argentina, 1927, RandomSource.seeded(seed))[1])) {
            seed++;
        }
        String[] first = NameGenerator.generateForCountry(argentina, 1927, RandomSource.seeded(seed));
        Person real = new Person();
        real.setName(first[0]);
        real.setLastname(first[1]);
        real.setPrimaryProfession(trainer);
        String[] again = NameGenerator.generateInWorld(argentina, 1927, RandomSource.seeded(seed), List.of(real),
                trainer.getId(), null);
        assertNotEquals((first[0] + " " + first[1]).toLowerCase(), (again[0] + " " + again[1]).toLowerCase());
        assertNotEquals(first[1].toLowerCase(), again[1].toLowerCase(), "no second trainer of that surname");
        // free draw is kept as is
        assertEquals(first[0] + first[1], NameGenerator.generateInWorld(argentina, 1927, RandomSource.seeded(seed),
                List.of(), trainer.getId(), null)[0] + first[1]);
    }

    @Test
    void nac09ClubsOfTheSameNameCarryTheirTown() throws Exception {
        String json = new String(getClass().getClassLoader().getResourceAsStream("gamedata/season-1965/clubs.json")
                .readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        for (String name : List.of("\"name\": \"Racing (Córdoba)\"", "\"name\": \"San Lorenzo (Mar del Plata)\"",
                "\"name\": \"Argentinos del Norte (Salta)\"")) {
            assertTrue(json.contains(name), name);
        }
        assertTrue(json.indexOf("\"name\": \"San Lorenzo\"") == json.lastIndexOf("\"name\": \"San Lorenzo\""),
                "one plain San Lorenzo");
    }

    @Test
    void nac10RoleLineHasAKeyForAnyRung() {
        assertTrue(LanguageModLoader.format("new_game_role_post_only", "Director técnico").contains("Director técnico"));
    }

    @Test
    void nac12SocioDuesAreAQuarterOfAYear() {
        com.rndmodgames.futtoboru.engine.finances.MemberClubs.Row r = com.rndmodgames.futtoboru.engine.finances
                .MemberClubs.row("argentina", java.time.LocalDate.of(1967, 1, 1));
        // Racing 1967: 62,100 socios, wage bill m$n 36.2M a year: a year of dues is well under the wages
        double year = 12.0 * 62100 * r.duesTop();
        assertTrue(year < 36_216_000 * 0.8, "a year of dues m$n " + year);
        assertTrue(year > 36_216_000 * 0.2, "a year of dues m$n " + year);
    }
}
