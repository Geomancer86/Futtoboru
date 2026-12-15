package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.tactics.AiLeanings;

/** AI-IDENT-B: the researched identity rows (Estudiantes and San Lorenzo shapes, Everton and Leeds tags) rest on a source. */
class AiIdentBTests {

    private static AiLeanings.Row shapeRow(String club) {
        return AiLeanings.loadDefault().rows(club).stream().filter(r -> r.shape() != null).findFirst().orElseThrow();
    }

    @Test
    void estudiantes1968IsAFourThreeThreeWithASourceThatNamesTheLineups() {
        AiLeanings data = AiLeanings.loadDefault();
        assertEquals(TeamShape.FOUR_THREE_THREE, data.identity("estudiantes-la-plata", LocalDate.of(1968, 5, 1)).shape());
        AiLeanings.Row r = shapeRow("estudiantes-la-plata");
        assertEquals("M", r.sourceTag());
        assertFalse(r.sourceRef().contains("placeholder"), r.sourceRef());
        assertTrue(r.sourceRef().contains("Poletti") && r.sourceRef().contains("Intercontinental"), r.sourceRef());
        AiLeanings.Row sl = shapeRow("san-lorenzo-de-almagro");
        assertEquals(TeamShape.FOUR_THREE_THREE, sl.shape());
        assertEquals("M", sl.sourceTag());
        assertFalse(sl.sourceRef().contains("placeholder"), sl.sourceRef());
    }

    @Test
    void evertonAndLeedsTagsFollowTheResearch() {
        AiLeanings data = AiLeanings.loadDefault();
        var everton = data.identity("everton", LocalDate.of(1966, 1, 1)).tags();
        assertTrue(everton.contains("cultured") && everton.contains("attacking") && !everton.contains("compact"),
                everton.toString());
        assertTrue(data.identity("leeds-united", LocalDate.of(1970, 1, 1)).tags().contains("defend a lead"));
    }
}
