package com.rndmodgames.localization;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.File;
import java.net.URISyntaxException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.I18NBundle;

/**
 * U-12: dates, decimals and month/day names follow the game language, not the machine's locale (the bug: a Spanish
 * Windows showed "13 oct. 1888" and "11,0" in an English game). Headless: the real bundles, no GL.
 */
class GameFormatTest {

    private static final LocalDateTime SATURDAY = LocalDateTime.of(1888, 10, 13, 15, 0);

    private I18NBundle previousBundle;
    private Locale previousDefault;

    @BeforeEach
    void spanishMachine() {
        previousBundle = LanguageModLoader.baseBundle;
        previousDefault = Locale.getDefault();
        Locale.setDefault(new Locale("es", "ES")); // a Spanish Windows: must not leak into any of these
    }

    @AfterEach
    void restore() {
        Locale.setDefault(previousDefault);
        LanguageModLoader.setBundle(previousBundle);
    }

    /** Loads one of the game's bundles the way the game does ({@code new Locale(<saved preference>)}). */
    static void load(String language) {
        try {
            File dir = new File(GameFormatTest.class.getResource("/mods/language/BaseBundle_en_us.properties").toURI())
                    .getParentFile();
            LanguageModLoader.setBundle(I18NBundle.createBundle(new FileHandle(new File(dir, "BaseBundle")),
                    new Locale(language)));
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void withoutABundleItIsEnglishUsWhateverTheMachine() {
        LanguageModLoader.setBundle(null);
        assertEquals(Locale.US, GameFormat.locale());
        assertEquals("Oct 13, 1888", GameFormat.mediumDate(SATURDAY));
        assertEquals("Oct 13", GameFormat.shortDate(SATURDAY));
        assertEquals("11.0", GameFormat.decimal(11.0, 1));
        assertEquals("12,000", GameFormat.integer(12000));
        assertEquals("[+1.5]", GameFormat.format("[+%.1f]", 1.5f));
    }

    @Test
    void englishUs() {
        load("en_US");
        assertEquals(Locale.US, GameFormat.locale());
        assertEquals("Oct 13, 1888", GameFormat.mediumDate(SATURDAY));
        assertEquals("Oct 13", GameFormat.shortDate(SATURDAY));
        assertEquals("Saturday, October 13, 1888", GameFormat.longDate(SATURDAY));
        assertEquals("Sat, Oct 13, 1888", GameFormat.weekdayDate(SATURDAY));
        assertEquals("3:00 PM", GameFormat.time(SATURDAY));
        assertEquals("11.0", GameFormat.decimal(11.0, 1));
    }

    @Test
    void englishUk() {
        load("en_UK");
        assertEquals(Locale.UK, GameFormat.locale());
        assertEquals("13 Oct 1888", GameFormat.mediumDate(SATURDAY));
        assertEquals("13 Oct", GameFormat.shortDate(SATURDAY));
        assertEquals("Saturday 13 October 1888", GameFormat.longDate(SATURDAY));
        assertEquals("15:00", GameFormat.time(SATURDAY));
        assertEquals("11.0", GameFormat.decimal(11.0, 1));
        assertEquals("12,000", GameFormat.integer(12000));
    }

    @Test
    void spanishSpain() {
        load("sp_SP");
        assertEquals("13 oct 1888", GameFormat.mediumDate(SATURDAY));
        assertEquals("13 oct", GameFormat.shortDate(SATURDAY));
        assertEquals("sábado 13 de octubre de 1888", GameFormat.longDate(SATURDAY));
        assertEquals("15:00", GameFormat.time(SATURDAY));
        assertEquals("11,0", GameFormat.decimal(11.0, 1));
        assertEquals("12.000", GameFormat.integer(12000));
    }

    @Test
    void spanishLatinAmerica() {
        load("sp_LA");
        assertEquals("13 oct 1888", GameFormat.mediumDate(SATURDAY));
        assertEquals("sábado 13 de octubre de 1888", GameFormat.longDate(SATURDAY));
        assertEquals("11.0", GameFormat.decimal(11.0, 1));
    }

    @Test
    void theSavedPreferenceSpellingsAllMap() {
        // the preference keeps Locale#getLanguage ("sp_la"), the language list uses "sp_LA"
        assertEquals(GameFormat.localeOf("sp_LA"), GameFormat.localeOf("sp_la"));
        assertEquals(Locale.UK, GameFormat.localeOf("en_uk"));
        assertEquals(Locale.US, GameFormat.localeOf("nonsense"));
        assertEquals(Locale.US, GameFormat.localeOf(null));
    }

    @Test
    void everyPatternParsesInEveryLanguage() {
        for (String language : List.of("en_US", "en_UK", "sp_SP", "sp_LA")) {
            load(language);
            for (String key : List.of(GameFormat.SHORT, GameFormat.MEDIUM, GameFormat.LONG, GameFormat.WEEKDAY,
                    GameFormat.TIME, GameFormat.CLOCK, "schedule_day_pattern")) {
                String pattern = LanguageModLoader.baseBundle.get(key);
                assertDoesNotThrow(() -> DateTimeFormatter.ofPattern(pattern), language + " " + key + "=" + pattern);
                // S-03: Latin American Spanish takes Spain's month/day names (es-419 abbreviations differ by JDK)
                java.util.Locale names = language.equals("sp_LA") ? GameFormat.localeOf("sp_SP") : GameFormat.locale();
                assertEquals(DateTimeFormatter.ofPattern(pattern, names).format(SATURDAY),
                        GameFormat.date(SATURDAY, key), language + " " + key);
            }
        }
    }

    @Test
    void aBadPatternFallsBackInsteadOfFailing() {
        LanguageModLoader.setBundle(null);
        // a key no bundle has: the built-in English (US) pattern
        assertEquals("Oct 13, 1888", GameFormat.formatter("no_such_pattern_key", "MMM d, yyyy").format(SATURDAY));
        assertEquals("13/10/1888", GameFormat.formatter("no_such_pattern_key", "dd/MM/yyyy").format(LocalDate.of(1888, 10, 13)));
        assertEquals("", GameFormat.mediumDate(null));
    }

    @Test
    void noGameDateIsNumeric() {
        // QOL2-U5: one date style, in words; a numeric M/d/yyyy never reaches the player
        for (String language : List.of("en_US", "en_UK", "sp_SP", "sp_LA")) {
            load(language);
            for (String shown : List.of(GameFormat.mediumDate(SATURDAY), GameFormat.longDate(SATURDAY),
                    GameFormat.weekdayDate(SATURDAY), GameFormat.shortDate(SATURDAY),
                    com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger.formatDate(SATURDAY),
                    com.rndmodgames.futtoboru.engine.contracts.ContractManager.formatDate(SATURDAY.toLocalDate()))) {
                assertFalse(shown.matches(".*\\d+/\\d+.*"), language + ": " + shown);
                assertFalse(shown.matches(".*\\d{4}-\\d{2}-\\d{2}.*"), language + ": " + shown);
            }
        }
    }

    @Test
    void aLetterTitleLosesItsOwnDateOnly() {
        load("en_US");
        java.time.LocalDate day = SATURDAY.toLocalDate();
        assertEquals("Injuries against Aston Villa", GameFormat.withoutOwnDate("Injuries against Aston Villa (Oct 13, 1888)", day));
        assertEquals("Season review (Oct 1, 1888)", GameFormat.withoutOwnDate("Season review (Oct 1, 1888)", day));
        assertEquals("No date", GameFormat.withoutOwnDate("No date", day));
        assertEquals("x", GameFormat.withoutOwnDate("x", null));
    }

    @Test
    void pluralsUseOneAndOther() {
        for (String language : List.of("en_US", "en_UK")) {
            load(language);
            assertEquals("1 club", GameFormat.plural("newcareer_country_clubs", 1));
            assertEquals("2 clubs", GameFormat.plural("newcareer_country_clubs", 2));
            assertEquals("0 clubs", GameFormat.plural("newcareer_country_clubs", 0));
            assertEquals("Send terms to 1 man", GameFormat.plural("retained_send_count", 1));
            assertEquals("Send terms to 3 men", GameFormat.plural("retained_send_count", 3));
            assertEquals("1 man", GameFormat.plural("candidates_count", 1));
            assertEquals("1 man, 11 in the eleven", GameFormat.plural("squad_depth_count", 1, 1, 11));
            assertEquals("2 exempt \u00b7 1 qualifying round", GameFormat.plural("cup_entry_line", 1, 2, 1));
            assertEquals("2 exempt \u00b7 4 qualifying rounds", GameFormat.plural("cup_entry_line", 4, 2, 4));
        }
        load("sp_SP");
        assertEquals("1 club", GameFormat.plural("newcareer_country_clubs", 1));
        assertEquals("2 clubes", GameFormat.plural("newcareer_country_clubs", 2));
        assertEquals("Enviar condiciones a 1 hombre", GameFormat.plural("retained_send_count", 1));
    }
}
