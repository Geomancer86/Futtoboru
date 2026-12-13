package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import com.rndmodgames.localization.GameFormat;

/** REV-1888: small wording fixes found reading an 1888-89 career. */
class Rev1888Tests {

    @Test
    void attendanceHasItsThousandsSeparator() {
        assertEquals("4,250", GameFormat.integer(4250));
    }

    @Test
    void aMotionThatCostsNothingSaysSoInWords() throws Exception {
        String text = Files.readString(Path.of("src/main/resources/mods/language/fragments/en_uk/REV-1888.properties"));
        assertTrue(text.contains("tabled_cost_none=Cost to the club: nothing."));
    }
}
